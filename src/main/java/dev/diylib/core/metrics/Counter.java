package dev.diylib.core.metrics;

import dev.diylib.core.error.Guard;

import java.util.concurrent.atomic.LongAdder;

public final class Counter implements Metric {
    private final String name;
    private final LongAdder value = new LongAdder();

    Counter(String name) {
        this.name = Guard.notBlank(name, "name");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String type() {
        return "counter";
    }

    public void increment() {
        value.increment();
    }

    public void add(long delta) {
        value.add(delta);
    }

    public long get() {
        return value.sum();
    }

    public void reset() {
        value.reset();
    }

    @Override
    public String value() {
        return Long.toString(get());
    }
}
