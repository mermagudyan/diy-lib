package dev.diylib.tasks;

import dev.diylib.math.DiyMath;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.IntFunction;
import java.util.function.Supplier;

public final class SynchronBondage {
    private final BackgroundWork work;
    private final int cpuReserve;

    SynchronBondage(BackgroundWork work) {
        this(work, Integer.getInteger("diylib.synchronBondage.reserve", 1));
    }

    SynchronBondage(BackgroundWork work, int cpuReserve) {
        this.work = work;
        this.cpuReserve = Math.max(0, cpuReserve);
    }

    public <T> CompletableFuture<T> cpu(String modId, Supplier<T> action) {
        Objects.requireNonNull(action);
        return cpu(modId, 1, ignored -> action.get());
    }

    public <T> CompletableFuture<T> cpu(String modId, int requestedWorkers, IntFunction<T> action) {
        return work.submit(owner(modId), BackgroundWork.Lane.CPU, requestedWorkers, action);
    }

    public <T> CompletableFuture<T> io(String modId, Supplier<T> action) {
        Objects.requireNonNull(action);
        return work.submit(owner(modId), BackgroundWork.Lane.IO, 1, ignored -> action.get());
    }

    private static String owner(String modId) {
        if (Objects.requireNonNull(modId, "modId").isBlank()) throw new IllegalArgumentException("Empty mod id");
        return modId;
    }

    public int cpuAllowance(int requestedWorkers) {
        if (requestedWorkers < 1) throw new IllegalArgumentException("Worker count must be positive");
        int available = Runtime.getRuntime().availableProcessors();
        int withoutReserved = Math.max(1, available - cpuReserve);
        return DiyMath.clamp(withoutReserved - work.cpuDemand(), 1, requestedWorkers);
    }

    public static final class Revision {
        private volatile long value;

        public synchronized long advance() { return ++value; }

        public boolean isCurrent(long expected) { return value == expected; }

        public synchronized boolean publish(long expected, Runnable action) {
            if (!isCurrent(expected)) return false;
            action.run();
            return true;
        }

        public void publishOn(long expected, Executor target, Runnable action) {
            if (isCurrent(expected)) target.execute(() -> publish(expected, action));
        }
    }
}
