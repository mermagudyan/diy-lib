package dev.diylib.theme;

import dev.diylib.math.DiyMath;

public final class DiyColorMath {
    private DiyColorMath() {}

    public static int mix(int first, int last, float progress) {
        float t = DiyMath.clamp(progress, 0, 1);
        int color = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = first >>> shift & 255;
            int b = last >>> shift & 255;
            color |= Math.round(a * (1 - t) + b * t) << shift;
        }
        return color;
    }

    public static int tone(int color, float lightness) {
        float t = DiyMath.clamp(lightness, -1f, 1f);
        int toned = color & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = color >>> shift & 255;
            toned |= Math.round(t >= 0 ? channel + (255 - channel) * t : channel * (1 + t)) << shift;
        }
        return toned;
    }

    public static long textSampleTime(long millis) {
        // both the 5120 ms tonal wave and 6400 ms color sway return to the same phase here
        return Math.floorMod(millis, 25_600) / 16 * 16;
    }

    public static float borderBlend(long millis, double position) {
        double sway = Math.sin(Math.floorMod(millis, 6400) * (2 * Math.PI) / 6400) * .18;
        double blend = .5 + .5 * Math.cos((position - sway) * (2 * Math.PI));
        return (float) (blend * blend * (3 - 2 * blend));
    }

    public static float wave(long millis, float position) {
        return (float) (.5 + .5 * Math.sin(position * (2 * Math.PI) - Math.floorMod(millis, 5120) / 5120d * (2 * Math.PI)));
    }
}
