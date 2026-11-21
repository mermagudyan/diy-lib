package dev.diylib.spatial;

public record GridPos(int x, int y, int z) {
    public GridPos add(int dx, int dy, int dz) {
        return new GridPos(x + dx, y + dy, z + dz);
    }

    public GridPos add(GridPos other) {
        return add(other.x, other.y, other.z);
    }

    public long distanceSquared(GridPos other) {
        long dx = (long) x - other.x;
        long dy = (long) y - other.y;
        long dz = (long) z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public double distance(GridPos other) {
        return Math.sqrt(distanceSquared(other));
    }

    @Override
    public String toString() {
        return x + ", " + y + ", " + z;
    }
}
