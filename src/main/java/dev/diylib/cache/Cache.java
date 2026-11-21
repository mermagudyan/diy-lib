package dev.diylib.cache;

import java.util.Optional;
import java.util.function.Function;

public interface Cache<K, V> {
    Optional<V> get(K key);

    V get(K key, V fallback);

    void put(K key, V value);

    Optional<V> remove(K key);

    V computeIfAbsent(K key, Function<? super K, ? extends V> loader);

    void invalidateAll();

    int size();

    int capacity();

    CacheStats stats();

    String name();
}
