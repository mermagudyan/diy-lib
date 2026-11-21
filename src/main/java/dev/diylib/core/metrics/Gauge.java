package dev.diylib.core.metrics;

import dev.diylib.core.error.Guard;

import java.util.Objects;
import java.util.function.DoubleSupplier;

public final class Gauge implements Metric {
    private final String name;
    private volatile DoubleSupplier supplier;

    Gauge(String name, DoubleSupplier supplier) {
        this.name = Guard.notBlank(name, "name");
        this.supplier = Objects.requireNonNull(supplier, "supplier");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String type() {
        return "gauge";
    }

    public double get() {
        return supplier.getAsDouble();
    }

    public void setSupplier(DoubleSupplier supplier) {
        this.supplier = Objects.requireNonNull(supplier, "supplier");
    }

    public Averages averages() {
        return new Averages();
    }

    @Override
    public String value() {
        return String.format(java.util.Locale.ROOT, "%.3f", get());
    }

    public final class Averages {
        private double min = Double.POSITIVE_INFINITY;
        private double max = Double.NEGATIVE_INFINITY;
        private double total;
        private long samples;

        public Averages sample() {
            double value = get();
            min = Math.min(min, value);
            max = Math.max(max, value);
            total += value;
            samples++;
            return this;
        }

        public double min() {
            return samples == 0 ? 0.0 : min;
        }

        public double max() {
            return samples == 0 ? 0.0 : max;
        }

        public double average() {
            return samples == 0 ? 0.0 : total / samples;
        }

        public long samples() {
            return samples;
        }
    }
}
