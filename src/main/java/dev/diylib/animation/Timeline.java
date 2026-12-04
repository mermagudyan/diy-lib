package dev.diylib.animation;

import dev.diylib.core.error.Guard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class Timeline implements Animatable {
    private final List<Keyframe> keyframes = new ArrayList<>();
    private boolean looping;
    private double time;
    private boolean finished;

    public Timeline add(double time, double value) {
        return add(time, value, Easing.LINEAR);
    }

    public Timeline add(double time, double value, Easing easing) {
        Guard.argument(time >= 0.0, "time must be >= 0");
        keyframes.add(new Keyframe(time, value, Objects.requireNonNull(easing, "easing")));
        keyframes.sort(Comparator.comparingDouble(Keyframe::time));
        return this;
    }

    public Timeline loop(boolean looping) {
        this.looping = looping;
        return this;
    }

    public double time() {
        return time;
    }

    public double value() {
        if (keyframes.isEmpty()) {
            return 0.0;
        }
        if (keyframes.size() == 1 || time <= keyframes.get(0).time()) {
            return keyframes.get(0).value();
        }
        for (int i = 1; i < keyframes.size(); i++) {
            Keyframe next = keyframes.get(i);
            if (time <= next.time()) {
                Keyframe previous = keyframes.get(i - 1);
                double span = next.time() - previous.time();
                double progress = span <= 0.0 ? 1.0 : (time - previous.time()) / span;
                return previous.value() + (next.value() - previous.value())
                        * next.easing().applyClamped(progress);
            }
        }
        return keyframes.get(keyframes.size() - 1).value();
    }

    public double duration() {
        return keyframes.isEmpty() ? 0.0 : keyframes.get(keyframes.size() - 1).time();
    }

    public boolean isFinished() {
        return finished;
    }

    @Override
    public boolean tick(double deltaSeconds) {
        if (finished) {
            return false;
        }
        time += Math.max(0.0, deltaSeconds);
        double duration = duration();
        if (duration > 0.0 && time >= duration) {
            if (looping) {
                time %= duration;
            } else {
                time = duration;
                finished = true;
                return false;
            }
        }
        return true;
    }

    public Timeline reset() {
        time = 0.0;
        finished = false;
        return this;
    }

    public record Keyframe(double time, double value, Easing easing) {
    }
}
