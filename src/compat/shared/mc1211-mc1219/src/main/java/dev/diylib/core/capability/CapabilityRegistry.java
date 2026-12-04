package dev.diylib.core.capability;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.event.Subscription;
import dev.diylib.core.log.DiyLog;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class CapabilityRegistry {
    private final Map<ResourceLocation, Entry<?>> entries = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Consumer<ResourceLocation>> changeListeners = new CopyOnWriteArrayList<>();
    private final DiyLog log;

    public CapabilityRegistry(DiyLog log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public <T> void register(CapabilityKey<T> key, T value) {
        Guard.notNull(key, "key");
        Guard.notNull(value, "value");
        registerEntry(key, new Entry<>(key, value, null));
    }

    public <T> void register(CapabilityKey<T> key, Supplier<T> supplier) {
        Guard.notNull(key, "key");
        Guard.notNull(supplier, "supplier");
        registerEntry(key, new Entry<>(key, null, supplier));
    }

    public <T> void replace(CapabilityKey<T> key, T value) {
        Guard.notNull(key, "key");
        Guard.notNull(value, "value");
        entries.put(key.id(), new Entry<>(key, value, null));
        notifyChanged(key.id());
    }

    private void registerEntry(CapabilityKey<?> key, Entry<?> entry) {
        Entry<?> previous = entries.putIfAbsent(key.id(), entry);
        if (previous != null) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED,
                    "Capability already registered: " + key.id());
        }
        log.debug("Registered capability {} ({})", key.id(), key.type().getSimpleName());
        notifyChanged(key.id());
    }

    public <T> Optional<T> get(CapabilityKey<T> key) {
        Guard.notNull(key, "key");
        Entry<?> entry = entries.get(key.id());
        if (entry == null) {
            return Optional.empty();
        }
        try {
            Object value = entry.resolve();
            if (value == null) {
                return Optional.empty();
            }
            if (!key.type().isInstance(value)) {
                throw new DiyException(DiyErrorCode.INVALID_STATE,
                        "Capability " + key.id() + " is " + value.getClass().getName()
                                + ", expected " + key.type().getName());
            }
            return Optional.of(key.type().cast(value));
        } catch (DiyException error) {
            throw error;
        } catch (RuntimeException error) {
            log.error("Capability supplier for " + key.id() + " failed", error);
            return Optional.empty();
        }
    }

    public <T> T require(CapabilityKey<T> key) {
        return get(key).orElseThrow(() -> new DiyException(DiyErrorCode.CAPABILITY_MISSING,
                "Required capability is missing: " + key.id()));
    }

    public boolean isPresent(CapabilityKey<?> key) {
        return entries.containsKey(key.id());
    }

    public <T> Optional<T> revoke(CapabilityKey<T> key) {
        Entry<?> removed = entries.remove(key.id());
        if (removed == null) {
            return Optional.empty();
        }
        notifyChanged(key.id());
        return Optional.ofNullable(key.type().cast(removed.peek()));
    }

    public Set<ResourceLocation> ids() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    public int size() {
        return entries.size();
    }

    public Subscription onChange(Consumer<ResourceLocation> listener) {
        Guard.notNull(listener, "listener");
        changeListeners.add(listener);
        return new Subscription() {
            private volatile boolean active = true;

            @Override
            public boolean active() {
                return active;
            }

            @Override
            public void close() {
                if (active) {
                    active = false;
                    changeListeners.remove(listener);
                }
            }
        };
    }

    private void notifyChanged(ResourceLocation id) {
        for (Consumer<ResourceLocation> listener : changeListeners) {
            try {
                listener.accept(id);
            } catch (RuntimeException error) {
                log.error("Capability change listener failed", error);
            }
        }
    }

    public void clear() {
        entries.clear();
        changeListeners.clear();
    }

    private static final class Entry<T> {
        private final CapabilityKey<T> key;
        private final Object value;
        private final Supplier<T> supplier;
        private volatile Object resolved;

        private Entry(CapabilityKey<T> key, T value, Supplier<T> supplier) {
            this.key = key;
            this.value = value;
            this.supplier = supplier;
            this.resolved = value;
        }

        private Object resolve() {
            Object result = resolved;
            if (result != null) {
                return result;
            }
            synchronized (this) {
                result = resolved;
                if (result == null) {
                    result = supplier == null ? null : supplier.get();
                    resolved = result;
                }
            }
            return result;
        }

        private Object peek() {
            return resolved;
        }
    }
}
