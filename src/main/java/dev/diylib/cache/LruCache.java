package dev.diylib.cache;

import dev.diylib.core.error.Guard;

import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class LruCache<K, V> implements Cache<K, V> {
    private final String name;
    private final int capacity;
    private final long ttlNanos;
    private final LinkedHashMap<K, Entry<V>> entries;
    private long hits;
    private long misses;
    private long evictions;
    private long expirations;

    public LruCache(String name, int capacity) {
        this(name, capacity, Duration.ZERO);
    }

    public LruCache(String name, int capacity, Duration ttl) {
        this.name = Guard.notBlank(name, "name");
        this.capacity = Guard.positive(capacity, "capacity");
        this.ttlNanos = ttl == null ? 0L : Math.max(0L, ttl.toNanos());
        this.entries = new LinkedHashMap<>(Math.min(capacity, 256), 0.75f, true);
    }

    public static <K, V> LruCache<K, V> of(String name, int capacity) {
        return new LruCache<>(name, capacity);
    }

    @Override
    public synchronized Optional<V> get(K key) {
        Guard.notNull(key, "key");
        Entry<V> entry = entries.get(key);
        if (entry == null) {
            misses++;
            return Optional.empty();
        }
        if (isExpired(entry)) {
            entries.remove(key);
            expirations++;
            misses++;
            return Optional.empty();
        }
        hits++;
        return Optional.of(entry.value);
    }

    @Override
    public synchronized V get(K key, V fallback) {
        return get(key).orElse(fallback);
    }

    @Override
    public synchronized void put(K key, V value) {
        Guard.notNull(key, "key");
        Guard.notNull(value, "value");
        pruneExpired();
        if (!entries.containsKey(key) && entries.size() >= capacity) {
            Iterator<K> iterator = entries.keySet().iterator();
            if (iterator.hasNext()) {
                iterator.next();
                iterator.remove();
                evictions++;
            }
        }
        entries.put(key, new Entry<>(value, ttlNanos == 0L ? 0L : System.nanoTime() + ttlNanos));
    }

    @Override
    public synchronized Optional<V> remove(K key) {
        Guard.notNull(key, "key");
        Entry<V> removed = entries.remove(key);
        return removed == null ? Optional.empty() : Optional.of(removed.value);
    }

    @Override
    public synchronized V computeIfAbsent(K key, Function<? super K, ? extends V> loader) {
        Guard.notNull(key, "key");
        Guard.notNull(loader, "loader");
        Optional<V> present = get(key);
        if (present.isPresent()) {
            return present.get();
        }
        V loaded = Guard.notNull(loader.apply(key), "loader result");
        put(key, loaded);
        return loaded;
    }

    @Override
    public synchronized void invalidateAll() {
        entries.clear();
    }

    @Override
    public synchronized int size() {
        return entries.size();
    }

    @Override
    public int capacity() {
        return capacity;
    }

    @Override
    public synchronized CacheStats stats() {
        return new CacheStats(hits, misses, evictions, expirations, entries.size(), capacity);
    }

    @Override
    public String name() {
        return name;
    }

    private boolean isExpired(Entry<V> entry) {
        return entry.expiresAtNanos != 0L && System.nanoTime() >= entry.expiresAtNanos;
    }

    private void pruneExpired() {
        if (ttlNanos == 0L) {
            return;
        }
        Iterator<Map.Entry<K, Entry<V>>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            if (isExpired(iterator.next().getValue())) {
                iterator.remove();
                expirations++;
            }
        }
    }

    private record Entry<V>(V value, long expiresAtNanos) {
    }

    @Override
    public String toString() {
        return "LruCache{" + name + ", " + stats().asText() + "}";
    }
}
