package dev.diylib.animation;

import dev.diylib.core.error.Guard;

public final class Spring implements Animatable {
    private final double stiffness;
    private final double damping;
    private final double epsilon;
    private volatile double target;
    private volatile double value;
    private volatile double velocity;

    public Spring(double initialValue, double stiffness, double damping) {
        this(initialValue, initialValue, stiffness, damping, 0.0001);
    }

    public Spring(double initialValue, double target, double stiffness, double damping, double epsilon) {
        this.value = initialValue;
        this.target = target;
        this.stiffness = Guard.positive(stiffness, "stiffness");
        Guard.argument(damping >= 0.0, "damping must be >= 0");
        this.damping = damping;
        this.epsilon = Guard.positive(epsilon, "epsilon");
    }

    public double value() {
        return value;
    }

    public double target() {
        return target;
    }

    public double velocity() {
        return velocity;
    }

    public Spring target(double target) {
        this.target = target;
        return this;
    }

    public Spring snapTo(double value) {
        this.value = value;
        this.velocity = 0.0;
        return this;
    }

    @Override
    public boolean tick(double deltaSeconds) {
        double dt = Math.max(0.0, Math.min(0.1, deltaSeconds));
        if (dt == 0.0) {
            return !settled();
        }
        double acceleration = stiffness * (target - value) - damping * velocity;
        velocity += acceleration * dt;
        value += velocity * dt;
        return !settled();
    }

    public boolean settled() {
        return Math.abs(target - value) <= epsilon && Math.abs(velocity) <= epsilon;
    }
}
