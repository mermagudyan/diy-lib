package dev.diylib.data;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class DataRegistry<T> {
    private final String name;
    private final DataCodec<T> codec;
    private final Map<String, T> entries = new LinkedHashMap<>();

    public DataRegistry(String name, DataCodec<T> codec) {
        this.name = Guard.notBlank(name, "name");
        this.codec = Guard.notNull(codec, "codec");
    }

    public synchronized T register(String id, T value) {
        String key = Guard.notBlank(id, "id");
        if (entries.containsKey(key)) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED,
                    "Entry already registered in " + name + ": " + key);
        }
        entries.put(key, Guard.notNull(value, "value"));
        return value;
    }

    public synchronized void replace(String id, T value) {
        entries.put(Guard.notBlank(id, "id"), Guard.notNull(value, "value"));
    }

    public synchronized Optional<T> find(String id) {
        return Optional.ofNullable(entries.get(id));
    }

    public synchronized T require(String id) {
        T value = entries.get(id);
        if (value == null) {
            throw new DiyException(DiyErrorCode.NOT_FOUND, "No entry '" + id + "' in " + name);
        }
        return value;
    }

    public synchronized Map<String, T> entries() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    public synchronized int size() {
        return entries.size();
    }

    public String name() {
        return name;
    }

    public DataCodec<T> codec() {
        return codec;
    }
}
