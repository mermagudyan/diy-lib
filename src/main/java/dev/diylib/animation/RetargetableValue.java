package dev.diylib.animation;

import dev.diylib.math.DiyMath;

public final class RetargetableValue {
    private final long duration;
    private double start, target;
    private long startedAt;

    public RetargetableValue(double initial, long durationNanos) {
        if (durationNanos <= 0) throw new IllegalArgumentException("Duration must be positive");
        duration = durationNanos;
        reset(initial);
    }

    public void reset(double value) {
        start = target = value;
    }

    public void target(double value, long now) {
        if (value == target) return;
        // start each transition at the current value
        start = value(now);
        target = value;
        startedAt = now;
    }

    public double value(long now) {
        if (start == target) return target;
        double time = DiyMath.clamp((now - startedAt) / (double) duration, 0, 1);
        return time >= 1 ? target : start + (target - start) * Easing.SINE_IN_OUT.apply(time);
    }
}
