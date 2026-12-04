package dev.diylib.tasks;

import dev.diylib.math.DiyMath;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public final class BackgroundWork implements AutoCloseable {
    public enum Lane { CPU, IO }

    private final Pool cpu;
    private final Pool io;

    public BackgroundWork(int cpuThreads, int ioThreads, int queueCapacity) {
        if (cpuThreads < 1 || ioThreads < 1 || queueCapacity < 1) {
            throw new IllegalArgumentException("Worker counts and queue capacity must be positive");
        }
        cpu = new Pool("DIYLib-CPU-", cpuThreads, queueCapacity);
        io = new Pool("DIYLib-IO-", ioThreads, queueCapacity);
    }

    public static BackgroundWork defaults() {
        int available = Runtime.getRuntime().availableProcessors();
        return new BackgroundWork(DiyMath.clamp((available - 2) / 2, 1, 4), 2, 128);
    }

    public void setParallelism(Lane lane, int threads) {
        if (threads < 1) throw new IllegalArgumentException("Worker count must be positive");
        pool(lane).resize(threads);
    }

    public int pending(Lane lane) { return pool(lane).pending(); }

    public int active(Lane lane) { return pool(lane).active(); }

    int cpuDemand() { return cpu.demand(); }

    public <T> CompletableFuture<T> submit(Lane lane, Supplier<T> action) {
        Objects.requireNonNull(action);
        return submit(null, lane, 1, ignored -> action.get());
    }

    public CompletableFuture<Void> run(Lane lane, Runnable action) {
        Objects.requireNonNull(action);
        return submit(lane, () -> {
            action.run();
            return null;
        });
    }

    <T> CompletableFuture<T> submit(String owner, Lane lane, int workers, IntFunction<T> action) {
        if (workers < 1) throw new IllegalArgumentException("Worker count must be positive");
        return pool(lane).submit(new Job<>(owner, workers, Objects.requireNonNull(action)));
    }

    private Pool pool(Lane lane) {
        return switch (lane) {
            case CPU -> cpu;
            case IO -> io;
        };
    }

    @Override
    public void close() {
        cpu.close();
        io.close();
    }

    private static final class Pool {
        private final ThreadPoolExecutor executor;
        private final int queueCapacity;
        private final LinkedHashMap<String, ArrayDeque<Job<?>>> waiting = new LinkedHashMap<>();
        private final HashSet<Job<?>> running = new HashSet<>();
        private int capacity;
        private int pending;
        private int leased;
        private boolean closed;
        private String lastOwner;

        private Pool(String name, int threads, int queueCapacity) {
            this.capacity = threads;
            this.queueCapacity = queueCapacity;
            var factory = DiyThreads.daemonFactory(name, Thread.MIN_PRIORITY);
            executor = new ThreadPoolExecutor(threads, threads, 15, TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(), factory);
            executor.allowCoreThreadTimeOut(true);
        }

        private synchronized <T> CompletableFuture<T> submit(Job<T> job) {
            var lane = waiting.get(job.owner);
            int ownerLimit = Math.max(1, job.owner == null ? queueCapacity - 1 : queueCapacity / 2);
            if (closed || pending >= queueCapacity || lane != null && lane.size() >= ownerLimit) {
                return CompletableFuture.failedFuture(new RejectedExecutionException("DIY background queue unavailable"));
            }
            waiting.computeIfAbsent(job.owner, ignored -> new ArrayDeque<>()).addLast(job);
            pending++;
            job.result.whenComplete((result, error) -> {
                if (job.result.isCancelled()) remove(job);
            });
            dispatch();
            return job.result;
        }

        private synchronized void remove(Job<?> job) {
            var lane = waiting.get(job.owner);
            if (lane != null && lane.remove(job)) {
                pending--;
                if (lane.isEmpty()) waiting.remove(job.owner);
            }
        }

        // revisit busy owners after peers and keep capacity for peers already waiting
        private java.util.Map.Entry<String, ArrayDeque<Job<?>>> removeFirstOwner() {
            var owners = waiting.entrySet().iterator();
            var first = owners.next();
            var snapshot = new java.util.AbstractMap.SimpleImmutableEntry<>(first);
            owners.remove();
            return snapshot;
        }

        private void dispatch() {
            while (!closed && !waiting.isEmpty() && leased < capacity) {
                var entry = removeFirstOwner();
                if (!waiting.isEmpty() && Objects.equals(entry.getKey(), lastOwner)) {
                    waiting.put(entry.getKey(), entry.getValue());
                    entry = removeFirstOwner();
                }
                var lane = entry.getValue();
                var job = lane.removeFirst();
                int room = capacity - leased;
                int workers = Math.min(job.workers, waiting.isEmpty() ? room : 1);
                if (!lane.isEmpty()) waiting.put(job.owner, lane);
                pending--;
                if (job.result.isCancelled()) continue;
                lastOwner = job.owner;
                leased += workers;
                running.add(job);
                executor.execute(() -> {
                    try {
                        job.run(workers);
                    } finally {
                        release(job, workers);
                    }
                });
            }
        }

        private synchronized void release(Job<?> job, int workers) {
            running.remove(job);
            leased -= workers;
            dispatch();
        }

        private synchronized void resize(int threads) {
            if (threads > capacity) {
                executor.setMaximumPoolSize(threads);
                executor.setCorePoolSize(threads);
            } else {
                executor.setCorePoolSize(threads);
                executor.setMaximumPoolSize(threads);
            }
            capacity = threads;
            dispatch();
        }

        private synchronized int pending() { return pending; }

        private synchronized int active() { return running.size(); }

        private synchronized int demand() { return leased + Math.min(pending, Math.max(0, capacity - leased)); }

        private void close() {
            ArrayList<Job<?>> cancelled;
            synchronized (this) {
                if (closed) return;
                closed = true;
                cancelled = new ArrayList<>(running);
                waiting.values().forEach(cancelled::addAll);
                waiting.clear();
                pending = 0;
                running.clear();
            }
            for (var job : cancelled) job.result.cancel(false);
            executor.shutdownNow();
        }
    }

    private static final class Job<T> {
        private final String owner;
        private final int workers;
        private final IntFunction<T> action;
        private final CompletableFuture<T> result = new CompletableFuture<>();

        private Job(String owner, int workers, IntFunction<T> action) {
            this.owner = owner;
            this.workers = workers;
            this.action = action;
        }

        private void run(int granted) {
            if (result.isDone()) return;
            try {
                result.complete(action.apply(granted));
            } catch (RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                if (failure instanceof VirtualMachineError fatal) throw fatal;
            }
        }
    }
}
