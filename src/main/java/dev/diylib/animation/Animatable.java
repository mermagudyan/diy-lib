package dev.diylib.animation;

@FunctionalInterface
public interface Animatable {
    boolean tick(double deltaSeconds);
}
