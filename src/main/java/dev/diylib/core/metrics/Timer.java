package dev.diylib.core.metrics;

import dev.diylib.core.error.Guard;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

public final class Timer implements Metric {
    private final String name;
    private final LongAdder count = new LongAdder();
    private final LongAdder totalNanos = new LongAdder();
    private final AtomicLong maxNanos = new AtomicLong();
    private final AtomicLong lastNanos = new AtomicLong();

    Timer(String name) {
        this.name = Guard.notBlank(name, "name");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String type() {
        return "timer";
    }

    public void record(long nanos) {
        if (nanos < 0L) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "Timer duration must not be negative");
        }
        count.increment();
        totalNanos.add(nanos);
        lastNanos.set(nanos);
        maxNanos.accumulateAndGet(nanos, Math::max);
    }

    public void record(Runnable action) {
        long started = System.nanoTime();
        try {
            action.run();
        } finally {
            record(System.nanoTime() - started);
        }
    }

    public <T> T measure(Supplier<T> action) {
        long started = System.nanoTime();
        try {
            return action.get();
        } finally {
            record(System.nanoTime() - started);
        }
    }

    public TimerSample sample() {
        return new TimerSample(count.sum(), totalNanos.sum(), maxNanos.get(), lastNanos.get());
    }

    @Override
    public String value() {
        TimerSample sample = sample();
        return String.format(java.util.Locale.ROOT,
                "count=%d avg=%.3fms max=%.3fms last=%.3fms",
                sample.count(), sample.averageMillis(), sample.maxMillis(), sample.lastMillis());
    }
}
