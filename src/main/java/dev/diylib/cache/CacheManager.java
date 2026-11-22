package dev.diylib.cache;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CacheManager {
    private final Map<String, Cache<?, ?>> caches = new LinkedHashMap<>();
    private final DiyLog log;

    public CacheManager(DiyLog log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public synchronized <K, V> Cache<K, V> create(String name, int capacity) {
        return create(name, capacity, Duration.ZERO);
    }

    public synchronized <K, V> Cache<K, V> create(String name, int capacity, Duration ttl) {
        return register(new LruCache<K, V>(name, capacity, ttl));
    }

    public synchronized <K, V> Cache<K, V> create(String name, CacheBuilder builder) {
        Guard.notNull(builder, "builder");
        return create(name, builder.capacity(), builder.ttl());
    }

    public synchronized <K, V> AdaptiveCache<K, V> create(String name, AdaptiveCache.Builder<K, V> builder) {
        return register(Objects.requireNonNull(builder, "builder").build(name));
    }

    private <T extends Cache<?, ?>> T register(T cache) {
        String id = cache.name();
        if (caches.putIfAbsent(id, cache) != null) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED, "Cache already exists: " + id);
        }
        log.debug("Created cache {} (capacity={})", id, cache.capacity());
        return cache;
    }

    @SuppressWarnings("unchecked")
    public synchronized <K, V> Cache<K, V> get(String name) {
        Cache<?, ?> cache = caches.get(name);
        if (cache == null) {
            throw new DiyException(DiyErrorCode.NOT_FOUND, "Unknown cache: " + name);
        }
        return (Cache<K, V>) cache;
    }

    public synchronized Cache<?, ?> find(String name) {
        return caches.get(name);
    }

    public synchronized List<Cache<?, ?>> caches() {
        return List.copyOf(caches.values());
    }

    public synchronized void invalidateAll() {
        caches.values().forEach(Cache::invalidateAll);
    }

    public synchronized List<CacheStats> stats() {
        List<CacheStats> stats = new ArrayList<>(caches.size());
        caches.values().forEach(cache -> stats.add(cache.stats()));
        return Collections.unmodifiableList(stats);
    }

    public synchronized int size() {
        return caches.size();
    }
}
