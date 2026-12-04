package dev.diylib.tasks;

import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;
import dev.diylib.core.metrics.MetricsRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

public final class TaskScheduler implements AutoCloseable {
    private final PriorityQueue<ScheduledTask> queue = new PriorityQueue<>(
            Comparator.comparingLong((ScheduledTask task) -> task.runAtTick)
                    .thenComparingInt(task -> task.priority.ordinal())
                    .thenComparingLong(task -> task.sequence));
    private final HashSet<ScheduledTask> inFlight = new HashSet<>();
    private final DiyLog log;
    private final MetricsRegistry metrics;
    private final BackgroundWork background = BackgroundWork.defaults();
    private final SynchronBondage synchronBondage = new SynchronBondage(background);
    private final AtomicInteger asyncPending = new AtomicInteger();
    private long currentTick;
    private long nextId;
    private long sequence;
    private boolean stopped;

    public TaskScheduler(DiyLog log, MetricsRegistry metrics) {
        this.log = Objects.requireNonNull(log, "log");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
        metrics.gauge("tasks.pending", this::pendingCount);
        metrics.gauge("tasks.current_tick", this::currentTick);
        metrics.gauge("tasks.async_pending", this::activeAsyncCount);
        metrics.gauge("synchron_bondage.cpu_pending", () -> background.pending(BackgroundWork.Lane.CPU));
        metrics.gauge("synchron_bondage.cpu_active", () -> background.active(BackgroundWork.Lane.CPU));
        metrics.gauge("synchron_bondage.io_pending", () -> background.pending(BackgroundWork.Lane.IO));
        metrics.gauge("synchron_bondage.io_active", () -> background.active(BackgroundWork.Lane.IO));
        metrics.counter("tasks.scheduled");
        metrics.counter("tasks.completed");
        metrics.counter("tasks.failed");
        metrics.counter("tasks.cancelled");
        metrics.timer("tasks.duration");
    }

    public TaskHandle schedule(Runnable action) {
        return schedule("task", 0, TaskPriority.NORMAL, action);
    }

    public TaskHandle schedule(String name, Runnable action) {
        return schedule(name, 0, TaskPriority.NORMAL, action);
    }

    public TaskHandle schedule(String name, int delayTicks, TaskPriority priority, Runnable action) {
        Guard.argument(delayTicks >= 0, "delayTicks must be >= 0");
        return enqueue(name, delayTicks, 0, priority, action);
    }

    public TaskHandle delay(int delayTicks, Runnable action) {
        return delay("delayed-task", delayTicks, TaskPriority.NORMAL, action);
    }

    public TaskHandle delay(String name, int delayTicks, TaskPriority priority, Runnable action) {
        Guard.argument(delayTicks >= 0, "delayTicks must be >= 0");
        return enqueue(name, delayTicks, 0, priority, action);
    }

    public TaskHandle repeat(int intervalTicks, Runnable action) {
        return repeat("repeating-task", intervalTicks, TaskPriority.NORMAL, action);
    }

    public TaskHandle repeat(String name, int intervalTicks, TaskPriority priority, Runnable action) {
        Guard.positive(intervalTicks, "intervalTicks");
        return enqueue(name, intervalTicks, intervalTicks, priority, action);
    }

    public TaskHandle scheduleAt(long tick, Runnable action) {
        return scheduleAt("scheduled-task", tick, TaskPriority.NORMAL, action);
    }

    public synchronized TaskHandle scheduleAt(String name, long tick, TaskPriority priority, Runnable action) {
        return enqueueAt(name, Math.max(currentTick, tick), 0, priority, action);
    }

    private synchronized TaskHandle enqueue(String name, int delayTicks, int intervalTicks,
                                            TaskPriority priority, Runnable action) {
        return enqueueAt(name, currentTick + delayTicks, intervalTicks, priority, action);
    }

    private TaskHandle enqueueAt(String name, long tick, int intervalTicks,
                                 TaskPriority priority, Runnable action) {
        if (stopped) throw new RejectedExecutionException("DIY task scheduler is stopped");
        Guard.notBlank(name, "task name");
        Guard.notNull(priority, "priority");
        Guard.notNull(action, "action");
        ScheduledTask task = new ScheduledTask(
                nextId++,
                sequence++,
                name,
                tick,
                intervalTicks,
                priority,
                action
        );
        queue.add(task);
        metrics.counter("tasks.scheduled").increment();
        return task;
    }

    public void tick() {
        List<ScheduledTask> due = new ArrayList<>();
        synchronized (this) {
            if (stopped) return;
            currentTick++;
            while (!queue.isEmpty() && queue.peek().runAtTick <= currentTick) {
                ScheduledTask task = queue.poll();
                if (task.state == TaskState.SCHEDULED) {
                    inFlight.add(task);
                    due.add(task);
                }
            }
        }
        // run user callbacks outside the scheduler lock
        for (ScheduledTask task : due) {
            synchronized (this) {
                if (task.state == TaskState.CANCELLED) {
                    inFlight.remove(task);
                    continue;
                }
                task.state = TaskState.RUNNING;
            }
            execute(task);
        }
    }

    private void execute(ScheduledTask task) {
        boolean failed = false;
        long started = System.nanoTime();
        try {
            task.action.run();
        } catch (RuntimeException | LinkageError error) {
            failed = true;
            task.failure = error;
            log.error("Task '" + task.name + "' (#" + task.id + ") failed", error);
        } finally {
            metrics.timer("tasks.duration").record(System.nanoTime() - started);
        }

        synchronized (this) {
            inFlight.remove(task);
            // a cancellation during the callback must prevent rescheduling
            if (task.state == TaskState.CANCELLED) {
                return;
            }
            if (failed) {
                task.state = TaskState.FAILED;
                metrics.counter("tasks.failed").increment();
            } else {
                metrics.counter("tasks.completed").increment();
                if (task.intervalTicks > 0) {
                    task.state = TaskState.SCHEDULED;
                    task.runAtTick = currentTick + task.intervalTicks;
                    queue.add(task);
                } else {
                    task.state = TaskState.COMPLETED;
                }
            }
        }
    }

    public synchronized long currentTick() {
        return currentTick;
    }

    public synchronized int pendingCount() {
        return queue.size();
    }

    public BackgroundWork background() { return background; }

    public SynchronBondage synchronBondage() { return synchronBondage; }

    public int activeAsyncCount() {
        return asyncPending.get();
    }

    public CompletableFuture<Void> submitAsync(Runnable action) {
        return submitAsync("async-task", action);
    }

    public CompletableFuture<Void> submitAsync(String name, Runnable action) {
        Guard.notBlank(name, "name");
        Guard.notNull(action, "action");
        asyncPending.incrementAndGet();
        metrics.counter("tasks.async.submitted").increment();
        var submitted = background.run(BackgroundWork.Lane.CPU, action);
        submitted.whenComplete((value, error) -> {
            asyncPending.decrementAndGet();
            if (error == null) {
                metrics.counter("tasks.async.completed").increment();
            } else if (!submitted.isCancelled()) {
                metrics.counter("tasks.async.failed").increment();
                log.error("Async task '" + name + "' failed", error);
            }
        });
        return submitted;
    }

    public synchronized List<TaskHandle> pendingTasks() {
        return List.copyOf(queue);
    }

    public synchronized void cancelAll() {
        for (ScheduledTask task : queue) {
            task.state = TaskState.CANCELLED;
            metrics.counter("tasks.cancelled").increment();
        }
        queue.clear();
        for (ScheduledTask task : inFlight) task.cancel();
    }

    @Override
    public void close() {
        shutdown();
    }

    public void shutdown() {
        synchronized (this) {
            if (stopped) return;
            stopped = true;
            cancelAll();
        }
        background.close();
        log.debug("Task scheduler stopped");
    }

    private final class ScheduledTask implements TaskHandle {
        private final long id;
        private final long sequence;
        private final String name;
        private final int intervalTicks;
        private final TaskPriority priority;
        private final Runnable action;
        private volatile TaskState state = TaskState.SCHEDULED;
        private volatile long runAtTick;
        private volatile Throwable failure;

        private ScheduledTask(long id, long sequence, String name, long runAtTick,
                              int intervalTicks, TaskPriority priority, Runnable action) {
            this.id = id;
            this.sequence = sequence;
            this.name = name;
            this.runAtTick = runAtTick;
            this.intervalTicks = intervalTicks;
            this.priority = priority;
            this.action = action;
        }

        @Override
        public long id() {
            return id;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public TaskState state() {
            return state;
        }

        @Override
        public long runAtTick() {
            return runAtTick;
        }

        public Throwable failure() {
            return failure;
        }

        @Override
        public boolean cancel() {
            synchronized (TaskScheduler.this) {
                if (state.isTerminal()) {
                    return false;
                }
                state = TaskState.CANCELLED;
                queue.remove(this);
                metrics.counter("tasks.cancelled").increment();
                return true;
            }
        }

        @Override
        public String toString() {
            return "Task{" + name + ", #" + id + ", " + state + ", at=" + runAtTick + "}";
        }
    }
}
