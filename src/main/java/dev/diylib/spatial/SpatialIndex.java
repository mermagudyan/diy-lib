package dev.diylib.spatial;

import dev.diylib.core.error.Guard;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class SpatialIndex<T> {
    private final int cellSize;
    private final Map<CellKey, Set<T>> cells = new HashMap<>();
    private final Map<T, Set<CellKey>> memberships = new HashMap<>();
    private final Map<T, Region> bounds = new HashMap<>();

    public SpatialIndex(int cellSize) {
        this.cellSize = Guard.positive(cellSize, "cellSize");
    }

    public synchronized void add(T value, Region region) {
        Guard.notNull(value, "value");
        Guard.notNull(region, "region");
        remove(value);
        Set<CellKey> occupied = new HashSet<>();
        for (long x = floorDiv(region.minX(), cellSize); x <= floorDiv(region.maxX(), cellSize); x++) {
            for (long y = floorDiv(region.minY(), cellSize); y <= floorDiv(region.maxY(), cellSize); y++) {
                for (long z = floorDiv(region.minZ(), cellSize); z <= floorDiv(region.maxZ(), cellSize); z++) {
                    CellKey key = new CellKey((int) x, (int) y, (int) z);
                    cells.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(value);
                    occupied.add(key);
                }
            }
        }
        memberships.put(value, occupied);
        bounds.put(value, region);
    }

    public synchronized boolean remove(T value) {
        Guard.notNull(value, "value");
        Set<CellKey> occupied = memberships.remove(value);
        bounds.remove(value);
        if (occupied == null) {
            return false;
        }
        for (CellKey key : occupied) {
            Set<T> bucket = cells.get(key);
            if (bucket != null) {
                bucket.remove(value);
                if (bucket.isEmpty()) {
                    cells.remove(key);
                }
            }
        }
        return true;
    }

    public synchronized Set<T> query(Region region) {
        Guard.notNull(region, "region");
        Set<T> result = new LinkedHashSet<>();
        for (long x = floorDiv(region.minX(), cellSize); x <= floorDiv(region.maxX(), cellSize); x++) {
            for (long y = floorDiv(region.minY(), cellSize); y <= floorDiv(region.maxY(), cellSize); y++) {
                for (long z = floorDiv(region.minZ(), cellSize); z <= floorDiv(region.maxZ(), cellSize); z++) {
                    Set<T> bucket = cells.get(new CellKey((int) x, (int) y, (int) z));
                    if (bucket == null) {
                        continue;
                    }
                    for (T value : bucket) {
                        Region stored = bounds.get(value);
                        if (stored != null && stored.intersects(region)) {
                            result.add(value);
                        }
                    }
                }
            }
        }
        return Collections.unmodifiableSet(result);
    }

    public synchronized Set<T> queryPoint(GridPos point) {
        return query(Region.of(point));
    }

    public synchronized Optional<T> nearest(GridPos point, double maxDistance) {
        Guard.notNull(point, "point");
        Guard.argument(maxDistance >= 0.0, "maxDistance must be >= 0");
        double bestDistance = maxDistance * maxDistance;
        T best = null;
        for (Map.Entry<T, Region> entry : bounds.entrySet()) {
            double distance = entry.getValue().distanceSquaredTo(point);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = entry.getKey();
            }
        }
        return Optional.ofNullable(best);
    }

    public synchronized Optional<Region> boundsOf(T value) {
        return Optional.ofNullable(bounds.get(value));
    }

    public synchronized Collection<T> values() {
        return List.copyOf(bounds.keySet());
    }

    public synchronized int size() {
        return bounds.size();
    }

    public synchronized int occupiedCells() {
        return cells.size();
    }

    public synchronized void clear() {
        cells.clear();
        memberships.clear();
        bounds.clear();
    }

    private static long floorDiv(int value, int divisor) {
        return Math.floorDiv(value, divisor);
    }

    private record CellKey(int x, int y, int z) {
    }
}
