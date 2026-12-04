package dev.diylib.api;

import dev.diylib.math.DiyMath;

public final class Scrollbar {
    private Scrollbar() {}

    public static int overflow(int viewport, int content) {
        return Math.max(0, content - viewport);
    }

    public static int thumbHeight(int viewport, int content, int minimum) {
        if (viewport <= 0) return 0;
        if (content <= viewport) return viewport;
        return Math.min(viewport, Math.max(minimum, (int) ((long) viewport * viewport / content)));
    }

    public static int thumbOffset(int viewport, int content, int minimum, int value) {
        int range = overflow(viewport, content);
        if (range == 0) return 0;
        int travel = viewport - thumbHeight(viewport, content, minimum);
        return (int) ((long) DiyMath.clamp(value, 0, range) * travel / range);
    }
}
