package dev.diylib.cache;

import dev.diylib.core.error.Guard;

import java.time.Duration;

public final class CacheBuilder {
    private int capacity = 256;
    private Duration ttl = Duration.ZERO;

    private CacheBuilder() {
    }

    public static CacheBuilder create() {
        return new CacheBuilder();
    }

    public CacheBuilder capacity(int capacity) {
        this.capacity = Guard.positive(capacity, "capacity");
        return this;
    }

    public CacheBuilder ttl(Duration ttl) {
        this.ttl = ttl == null ? Duration.ZERO : ttl;
        return this;
    }

    public int capacity() {
        return capacity;
    }

    public Duration ttl() {
        return ttl;
    }
}
