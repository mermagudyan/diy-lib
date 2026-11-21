package dev.diylib.tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class BackgroundWork implements AutoCloseable {
    public enum Lane { CPU, IO }

    private final ThreadPoolExecutor cpu;
    private final ThreadPoolExecutor io;

    public BackgroundWork(int cpuThreads, int ioThreads, int queueCapacity) {
        if (cpuThreads < 1 || ioThreads < 1 || queueCapacity < 1) {
            throw new IllegalArgumentException("Worker counts and queue capacity must be positive");
        }
        cpu = pool("DIYLib-CPU-", cpuThreads, queueCapacity);
        io = pool("DIYLib-IO-", ioThreads, queueCapacity);
    }

    public static BackgroundWork defaults() {
        int available = Runtime.getRuntime().availableProcessors();
        return new BackgroundWork(Math.clamp((available - 2) / 2, 1, 4), 2, 128);
    }

    private static ThreadPoolExecutor pool(String name, int size, int queueCapacity) {
        var threads = Thread.ofPlatform().daemon().priority(Thread.MIN_PRIORITY).name(name, 0).factory();
        var pool = new ThreadPoolExecutor(size, size, 15, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueCapacity), threads);
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }

    public synchronized void setParallelism(Lane lane, int threads) {
        if (threads < 1) throw new IllegalArgumentException("Worker count must be positive");
        var pool = pool(lane);
        // keep the core pool size within the maximum during resizing
        if (threads > pool.getMaximumPoolSize()) {
            pool.setMaximumPoolSize(threads);
            pool.setCorePoolSize(threads);
        } else {
            pool.setCorePoolSize(threads);
            pool.setMaximumPoolSize(threads);
        }
    }

    public int pending(Lane lane) { return pool(lane).getQueue().size(); }

    public int active(Lane lane) { return pool(lane).getActiveCount(); }

    public <T> CompletableFuture<T> submit(Lane lane, Supplier<T> action) {
        var executor = pool(lane);
        var task = new Job<>(Objects.requireNonNull(action));
        // cancelled jobs free their queue slots before they start
        task.result.whenComplete((value, error) -> {
            if (task.result.isCancelled()) executor.remove(task);
        });
        try {
            executor.execute(task);
        } catch (RejectedExecutionException error) {
            task.result.completeExceptionally(error);
        }
        return task.result;
    }

    public CompletableFuture<Void> run(Lane lane, Runnable action) {
        Objects.requireNonNull(action);
        return submit(lane, () -> {
            action.run();
            return null;
        });
    }

    private ThreadPoolExecutor pool(Lane lane) {
        return switch (lane) {
            case CPU -> cpu;
            case IO -> io;
        };
    }

    @Override
    public void close() {
        List<Runnable> queued = new ArrayList<>(cpu.shutdownNow());
        queued.addAll(io.shutdownNow());
        for (Runnable task : queued) {
            ((Job<?>) task).result.cancel(false);
        }
    }

    private static final class Job<T> implements Runnable {
        private final Supplier<T> action;
        private final CompletableFuture<T> result = new CompletableFuture<>();

        private Job(Supplier<T> action) { this.action = action; }

        @Override
        public void run() {
            if (result.isDone()) return;
            try {
                result.complete(action.get());
            } catch (RuntimeException | Error failure) {
                result.completeExceptionally(failure);
                if (failure instanceof VirtualMachineError fatal) throw fatal;
            }
        }
    }
}
