package dev.diylib.core.service;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ServiceRegistry {
    private final Map<Class<?>, Object> services = new ConcurrentHashMap<>();
    private final DiyLog log;

    public ServiceRegistry(DiyLog log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public <T> T register(Class<T> type, T service) {
        Guard.notNull(type, "type");
        Guard.notNull(service, "service");
        Object previous = services.putIfAbsent(type, service);
        if (previous != null) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED,
                    "Service already registered for " + type.getName());
        }
        log.debug("Registered service {}", type.getName());
        return service;
    }

    public <T> T register(Class<T> type, Supplier<T> factory) {
        Guard.notNull(factory, "factory");
        return register(type, factory.get());
    }

    public <T> T replace(Class<T> type, T service) {
        Guard.notNull(type, "type");
        Guard.notNull(service, "service");
        Object previous = services.put(type, service);
        if (previous != null) {
            log.debug("Replaced service {}", type.getName());
        }
        return service;
    }

    public <T> Optional<T> find(Class<T> type) {
        Guard.notNull(type, "type");
        Object service = services.get(type);
        return service == null ? Optional.empty() : Optional.of(type.cast(service));
    }

    public <T> T get(Class<T> type) {
        return find(type).orElseThrow(() -> new DiyException(DiyErrorCode.NOT_FOUND,
                "No service registered for " + type.getName()));
    }

    public <T> T require(Class<T> type) {
        return get(type);
    }

    public <T> T computeIfAbsent(Class<T> type, Supplier<T> factory) {
        Guard.notNull(type, "type");
        Object value = services.computeIfAbsent(type, ignored -> {
            T created = Guard.notNull(factory.get(), "factory result");
            log.debug("Created service {}", type.getName());
            return created;
        });
        return type.cast(value);
    }

    public boolean contains(Class<?> type) {
        return services.containsKey(type);
    }

    public <T> Optional<T> unregister(Class<T> type) {
        Guard.notNull(type, "type");
        Object removed = services.remove(type);
        if (removed != null) {
            log.debug("Unregistered service {}", type.getName());
            return Optional.of(type.cast(removed));
        }
        return Optional.empty();
    }

    public Set<Class<?>> keys() {
        return Collections.unmodifiableSet(services.keySet());
    }

    public int size() {
        return services.size();
    }

    public void clear() {
        services.clear();
    }
}
