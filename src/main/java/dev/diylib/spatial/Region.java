package dev.diylib.spatial;

import dev.diylib.core.error.Guard;

import java.util.Objects;

public record Region(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public Region {
        if (minX > maxX) {
            int swap = minX;
            minX = maxX;
            maxX = swap;
        }
        if (minY > maxY) {
            int swap = minY;
            minY = maxY;
            maxY = swap;
        }
        if (minZ > maxZ) {
            int swap = minZ;
            minZ = maxZ;
            maxZ = swap;
        }
    }

    public static Region of(GridPos point) {
        Objects.requireNonNull(point, "point");
        return new Region(point.x(), point.y(), point.z(), point.x(), point.y(), point.z());
    }

    public static Region of(GridPos first, GridPos second) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        return new Region(first.x(), first.y(), first.z(), second.x(), second.y(), second.z());
    }

    public static Region around(GridPos center, int radius) {
        Guard.argument(radius >= 0, "radius must be >= 0");
        return new Region(
                center.x() - radius, center.y() - radius, center.z() - radius,
                center.x() + radius, center.y() + radius, center.z() + radius
        );
    }

    public boolean contains(GridPos point) {
        return point.x() >= minX && point.x() <= maxX
                && point.y() >= minY && point.y() <= maxY
                && point.z() >= minZ && point.z() <= maxZ;
    }

    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean intersects(Region other) {
        return minX <= other.maxX && maxX >= other.minX
                && minY <= other.maxY && maxY >= other.minY
                && minZ <= other.maxZ && maxZ >= other.minZ;
    }

    public Region expand(int amount) {
        Guard.argument(amount >= 0, "amount must be >= 0");
        return new Region(minX - amount, minY - amount, minZ - amount,
                maxX + amount, maxY + amount, maxZ + amount);
    }

    public Region union(Region other) {
        return new Region(
                Math.min(minX, other.minX), Math.min(minY, other.minY), Math.min(minZ, other.minZ),
                Math.max(maxX, other.maxX), Math.max(maxY, other.maxY), Math.max(maxZ, other.maxZ)
        );
    }

    public GridPos center() {
        return new GridPos((minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2);
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public long distanceSquaredTo(GridPos point) {
        long dx = axisDistance(point.x(), minX, maxX);
        long dy = axisDistance(point.y(), minY, maxY);
        long dz = axisDistance(point.z(), minZ, maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private static long axisDistance(int value, int min, int max) {
        if (value < min) {
            return (long) min - value;
        }
        if (value > max) {
            return (long) value - max;
        }
        return 0L;
    }
}
