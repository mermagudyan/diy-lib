package dev.diylib.animation;

import dev.diylib.core.error.Guard;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class AnimationManager {
    private final CopyOnWriteArrayList<Animatable> animations = new CopyOnWriteArrayList<>();

    public <T extends Animatable> T add(T animation) {
        Guard.notNull(animation, "animation");
        animations.add(animation);
        return animation;
    }

    public boolean remove(Animatable animation) {
        return animations.remove(animation);
    }

    public void tick(double deltaSeconds) {
        for (Animatable animation : animations) {
            try {
                if (!animation.tick(deltaSeconds)) {
                    animations.remove(animation);
                }
            } catch (RuntimeException ignored) {
                animations.remove(animation);
            }
        }
    }

    public List<Animatable> active() {
        return List.copyOf(animations);
    }

    public int size() {
        return animations.size();
    }

    public void clear() {
        animations.clear();
    }
}
