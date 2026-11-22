package dev.diylib.cache;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.Scheduler;
import dev.diylib.core.error.Guard;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.ToIntBiFunction;

public final class AdaptiveCache<K, V> implements Cache<K, V> {
    public enum Removal { EXPLICIT, REPLACED, COLLECTED, EXPIRED, SIZE }

    @FunctionalInterface
    public interface RemovalListener<K, V> {
        void removed(K key, V value, Removal reason);
    }

    private final String name;
    private final int capacity;
    private final AsyncCache<K, V> async;
    private final AsyncLoadingCache<K, V> loading;
    private final com.github.benmanes.caffeine.cache.Cache<K, V> values;
    private final LongAdder expirations = new LongAdder();

    private AdaptiveCache(String name, Builder<K, V> builder) {
        this.name = Guard.notBlank(name, "cache name");
        capacity = builder.weigher == null ? builder.capacity : builder.weight;
        Caffeine<K, V> policy = Caffeine.newBuilder().recordStats().<K, V>evictionListener((key, value, cause) -> {
            if (cause == RemovalCause.EXPIRED) expirations.increment();
        });
        if (builder.weigher == null) {
            policy.maximumSize(builder.capacity);
        } else {
            var weigher = builder.weigher;
            policy.maximumWeight(builder.weight).weigher((K key, V value) -> Math.max(1, weigher.applyAsInt(key, value)));
        }
        if (builder.writeExpiry != null) policy.expireAfterWrite(builder.writeExpiry);
        if (builder.accessExpiry != null) policy.expireAfterAccess(builder.accessExpiry);
        if (builder.refresh != null) policy.refreshAfterWrite(builder.refresh);
        if (builder.executor != null) policy.executor(builder.executor);
        if (builder.ticker != null) policy.ticker(builder.ticker::getAsLong);
        if (builder.promptExpiry) policy.scheduler(Scheduler.systemScheduler());
        if (builder.listener != null) {
            var listener = builder.listener;
            policy.removalListener((key, value, cause) -> listener.removed(key, value, Removal.valueOf(cause.name())));
        }

        if (builder.loader == null) {
            if (builder.refresh != null) throw new IllegalStateException("Refresh requires a cache loader");
            loading = null;
            async = policy.buildAsync();
        } else {
            loading = policy.buildAsync(builder.loader::apply);
            async = loading;
        }
        values = async.synchronous();
    }

    public static <K, V> Builder<K, V> builder(int capacity) {
        return new Builder<>(capacity);
    }

    @Override public Optional<V> get(K key) { return Optional.ofNullable(values.getIfPresent(key)); }
    @Override public V get(K key, V fallback) { return get(key).orElse(fallback); }
    @Override public void put(K key, V value) { values.put(key, value); }

    @Override public Optional<V> remove(K key) {
        var old = async.asMap().remove(key);
        return old == null || !old.isDone() || old.isCompletedExceptionally()
                ? Optional.empty() : Optional.ofNullable(old.getNow(null));
    }

    @Override public V computeIfAbsent(K key, Function<? super K, ? extends V> loader) {
        Objects.requireNonNull(loader, "loader");
        return values.get(key, missing -> Objects.requireNonNull(loader.apply(missing), "loader result"));
    }

    public CompletableFuture<V> getAsync(K key, Function<? super K, ? extends V> loader) {
        Objects.requireNonNull(loader, "loader");
        // cancellation only affects this caller's handle
        return async.get(key, (missing, executor) -> CompletableFuture.supplyAsync(
                () -> Objects.requireNonNull(loader.apply(missing), "loader result"), executor)).copy();
    }

    public CompletableFuture<V> getAsync(K key) { return loader().get(key).copy(); }
    public CompletableFuture<Map<K, V>> getAllAsync(Iterable<? extends K> keys) { return loader().getAll(keys).copy(); }
    public CompletableFuture<V> refresh(K key) { return loader().synchronous().refresh(key).copy(); }

    private AsyncLoadingCache<K, V> loader() {
        if (loading == null) throw new IllegalStateException("No cache loader configured");
        return loading;
    }

    @Override public void invalidateAll() { async.asMap().clear(); }

    public void invalidate(Iterable<? extends K> keys) {
        for (K key : keys) async.asMap().remove(key);
    }

    public void cleanUp() { values.cleanUp(); }

    public long weightedSize() {
        return values.policy().eviction().orElseThrow().weightedSize().orElseGet(values::estimatedSize);
    }

    @Override public int size() { return Math.toIntExact(values.estimatedSize()); }
    @Override public int capacity() { return capacity; }
    @Override public String name() { return name; }

    @Override public CacheStats stats() {
        var stats = values.stats();
        long expired = expirations.sum();
        return new CacheStats(stats.hitCount(), stats.missCount(), Math.max(0, stats.evictionCount() - expired),
                expired, size(), capacity);
    }

    public static final class Builder<K, V> {
        private final int capacity;
        private int weight;
        private ToIntBiFunction<? super K, ? super V> weigher;
        private Duration accessExpiry, writeExpiry, refresh;
        private boolean promptExpiry;
        private Executor executor;
        private LongSupplier ticker;
        private Function<? super K, ? extends V> loader;
        private RemovalListener<? super K, ? super V> listener;

        private Builder(int capacity) { this.capacity = Guard.positive(capacity, "capacity"); }

        public Builder<K, V> maximumWeight(int maximum, ToIntBiFunction<? super K, ? super V> weigh) {
            weight = Guard.positive(maximum, "maximum weight");
            weigher = Objects.requireNonNull(weigh, "weigher");
            return this;
        }

        public Builder<K, V> expireAfterWrite(Duration duration) {
            writeExpiry = Objects.requireNonNull(duration, "duration");
            return this;
        }

        public Builder<K, V> expireAfterAccess(Duration duration) {
            accessExpiry = Objects.requireNonNull(duration, "duration");
            return this;
        }

        public Builder<K, V> refreshAfterWrite(Duration duration) {
            refresh = Objects.requireNonNull(duration, "duration");
            return this;
        }

        public Builder<K, V> promptExpiry() {
            promptExpiry = true;
            return this;
        }

        public Builder<K, V> executor(Executor executor) {
            this.executor = Objects.requireNonNull(executor, "executor");
            return this;
        }

        public Builder<K, V> loader(Function<? super K, ? extends V> loader) {
            this.loader = Objects.requireNonNull(loader, "loader");
            return this;
        }

        public Builder<K, V> onRemoval(RemovalListener<? super K, ? super V> listener) {
            this.listener = Objects.requireNonNull(listener, "listener");
            return this;
        }

        Builder<K, V> ticker(LongSupplier ticker) {
            this.ticker = Objects.requireNonNull(ticker, "ticker");
            return this;
        }

        public AdaptiveCache<K, V> build(String name) { return new AdaptiveCache<>(name, this); }
    }
}
