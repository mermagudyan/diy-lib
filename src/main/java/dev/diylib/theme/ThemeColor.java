package dev.diylib.theme;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;

public record ThemeColor(int argb) {
    public static final ThemeColor TRANSPARENT = new ThemeColor(0x00000000);
    public static final ThemeColor WHITE = new ThemeColor(0xFFFFFFFF);
    public static final ThemeColor BLACK = new ThemeColor(0xFF000000);

    public static ThemeColor rgb(int rgb) {
        return new ThemeColor(0xFF000000 | (rgb & 0x00FFFFFF));
    }

    public static ThemeColor argb(int alpha, int red, int green, int blue) {
        return new ThemeColor((clamp(alpha) << 24) | (clamp(red) << 16) | (clamp(green) << 8) | clamp(blue));
    }

    public static ThemeColor hex(String hex) {
        String value = Guard.notBlank(hex, "hex").trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        try {
            if (value.length() == 6) {
                return rgb((int) Long.parseLong(value, 16));
            }
            if (value.length() == 8) {
                return new ThemeColor((int) Long.parseLong(value, 16));
            }
        } catch (NumberFormatException error) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "Invalid color: " + hex, error);
        }
        throw new DiyException(DiyErrorCode.INVALID_ARGUMENT,
                "Color must be #RRGGBB or #AARRGGBB: " + hex);
    }

    public int alpha() {
        return (argb >>> 24) & 0xFF;
    }

    public int red() {
        return (argb >>> 16) & 0xFF;
    }

    public int green() {
        return (argb >>> 8) & 0xFF;
    }

    public int blue() {
        return argb & 0xFF;
    }

    public ThemeColor withAlpha(int alpha) {
        return new ThemeColor((clamp(alpha) << 24) | (argb & 0x00FFFFFF));
    }

    public ThemeColor withAlpha(double multiplier) {
        return withAlpha((int) Math.round(alpha() * Math.max(0.0, Math.min(1.0, multiplier))));
    }

    public ThemeColor mix(ThemeColor other, double amount) {
        double t = Math.max(0.0, Math.min(1.0, amount));
        return new ThemeColor(
                (int) Math.round(alpha() + (other.alpha() - alpha()) * t) << 24
                        | (int) Math.round(red() + (other.red() - red()) * t) << 16
                        | (int) Math.round(green() + (other.green() - green()) * t) << 8
                        | (int) Math.round(blue() + (other.blue() - blue()) * t)
        );
    }

    public String toHex() {
        return String.format(java.util.Locale.ROOT, "#%08X", argb);
    }

    @Override
    public String toString() {
        return toHex();
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
