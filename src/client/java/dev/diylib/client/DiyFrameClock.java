package dev.diylib.client;

import dev.diylib.Diy;

public final class DiyFrameClock {
    private static final long MIN_SAMPLE_NANOS = 1_500_000L;

    private static long lastSampleNanos;

    private DiyFrameClock() {
    }

    public static void reset() {
        lastSampleNanos = 0;
    }

    public static void sample() {
        if (!Diy.isInstalled() || !Diy.isRunning()) {
            return;
        }
        long now = System.nanoTime();
        long previous = lastSampleNanos;
        lastSampleNanos = now;
        if (previous == 0L) {
            return;
        }
        long delta = now - previous;
        if (delta >= MIN_SAMPLE_NANOS) {
            Diy.profiler().recordFrame(delta);
        }
    }
}
