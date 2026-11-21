package dev.diylib.core.metrics;

public record TimerSample(long count, long totalNanos, long maxNanos, long lastNanos) {
    public double averageNanos() {
        return count == 0 ? 0.0 : (double) totalNanos / count;
    }

    public double averageMillis() {
        return averageNanos() / 1_000_000.0;
    }

    public double maxMillis() {
        return maxNanos / 1_000_000.0;
    }

    public double lastMillis() {
        return lastNanos / 1_000_000.0;
    }
}
