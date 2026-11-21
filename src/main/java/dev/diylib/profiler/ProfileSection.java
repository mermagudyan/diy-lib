package dev.diylib.profiler;

public record ProfileSection(long calls, long totalNanos, long maxNanos, long lastNanos) {
    public double averageMillis() {
        return calls == 0 ? 0.0 : totalNanos / (double) calls / 1_000_000.0;
    }

    public double maxMillis() {
        return maxNanos / 1_000_000.0;
    }

    public double lastMillis() {
        return lastNanos / 1_000_000.0;
    }

    public double totalMillis() {
        return totalNanos / 1_000_000.0;
    }
}
