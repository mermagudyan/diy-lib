package dev.diylib.cache;

public record CacheStats(
        long hits,
        long misses,
        long evictions,
        long expirations,
        int size,
        int capacity
) {
    public double hitRate() {
        long lookups = hits + misses;
        return lookups == 0 ? 0.0 : (double) hits / lookups;
    }

    public String asText() {
        return String.format(java.util.Locale.ROOT,
                "size=%d/%d hits=%d misses=%d evictions=%d expirations=%d hitRate=%.1f%%",
                size, capacity, hits, misses, evictions, expirations, hitRate() * 100.0);
    }
}
