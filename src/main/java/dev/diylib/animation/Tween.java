package dev.diylib.animation;

import dev.diylib.core.error.Guard;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public final class Tween {
    private final double from;
    private final double to;
    private final int durationTicks;
    private final Easing easing;
    private final CopyOnWriteArrayList<Runnable> finishListeners = new CopyOnWriteArrayList<>();
    private int elapsedTicks;
    private boolean running = true;
    private boolean finished;

    public Tween(double from, double to, int durationTicks, Easing easing) {
        this.from = from;
        this.to = to;
        Guard.argument(durationTicks >= 0, "durationTicks must be >= 0");
        this.durationTicks = durationTicks;
        this.easing = Objects.requireNonNull(easing, "easing");
    }

    public static Tween of(double from, double to, int durationTicks) {
        return new Tween(from, to, durationTicks, Easing.EASE_IN_OUT);
    }

    public static Tween of(double from, double to, int durationTicks, Easing easing) {
        return new Tween(from, to, durationTicks, easing);
    }

    public int elapsedTicks() {
        return elapsedTicks;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public double progress() {
        if (durationTicks == 0) {
            return finished ? 1.0 : 0.0;
        }
        return Math.min(1.0, elapsedTicks / (double) durationTicks);
    }

    public double value() {
        if (durationTicks == 0) {
            return finished ? to : from;
        }
        return from + (to - from) * easing.applyClamped(progress());
    }

    public Tween tick() {
        if (!running || finished) {
            return this;
        }
        elapsedTicks++;
        if (elapsedTicks >= durationTicks) {
            elapsedTicks = durationTicks;
            finished = true;
            running = false;
            for (Runnable listener : finishListeners) {
                listener.run();
            }
        }
        return this;
    }

    public Tween start() {
        running = true;
        finished = false;
        elapsedTicks = 0;
        return this;
    }

    public Tween stop() {
        running = false;
        return this;
    }

    public Tween reverse() {
        return new Tween(to, from, durationTicks, easing);
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isFinished() {
        return finished;
    }

    public Tween onFinished(Runnable listener) {
        finishListeners.add(Objects.requireNonNull(listener, "listener"));
        return this;
    }
}
