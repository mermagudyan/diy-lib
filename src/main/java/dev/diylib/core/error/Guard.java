package dev.diylib.core.error;

import java.util.Collection;
import java.util.Objects;

public final class Guard {
    private Guard() {
    }

    public static <T> T notNull(T value, String name) {
        if (value == null) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must not be null");
        }
        return value;
    }

    public static String notBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must not be blank");
        }
        return value;
    }

    public static <T extends Collection<?>> T notEmpty(T value, String name) {
        notNull(value, name);
        if (value.isEmpty()) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must not be empty");
        }
        return value;
    }

    public static int positive(int value, String name) {
        if (value <= 0) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must be positive, got " + value);
        }
        return value;
    }

    public static long positive(long value, String name) {
        if (value <= 0L) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must be positive, got " + value);
        }
        return value;
    }

    public static double positive(double value, String name) {
        if (!(value > 0.0) || Double.isInfinite(value)) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "'" + name + "' must be positive, got " + value);
        }
        return value;
    }

    public static double inRange(double value, double min, double max, String name) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT,
                    "'" + name + "' must be in [" + min + ", " + max + "], got " + value);
        }
        return value;
    }

    public static void argument(boolean condition, String message) {
        if (!condition) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, message);
        }
    }

    public static void state(boolean condition, String message) {
        if (!condition) {
            throw new DiyException(DiyErrorCode.INVALID_STATE, message);
        }
    }

    public static void supported(boolean condition, String message) {
        if (!condition) {
            throw new DiyException(DiyErrorCode.UNSUPPORTED, message);
        }
    }

    public static DiyException fail(DiyErrorCode code, String message) {
        throw new DiyException(code, message);
    }
}
