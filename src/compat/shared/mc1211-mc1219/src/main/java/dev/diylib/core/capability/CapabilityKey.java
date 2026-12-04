package dev.diylib.core.capability;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record CapabilityKey<T>(ResourceLocation id, Class<T> type) {
    public CapabilityKey {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
    }

    public static <T> CapabilityKey<T> of(String namespace, String path, Class<T> type) {
        Guard.notBlank(namespace, "namespace");
        Guard.notBlank(path, "path");
        return new CapabilityKey<>(ResourceLocation.fromNamespaceAndPath(namespace, path), type);
    }

    public static <T> CapabilityKey<T> of(String id, Class<T> type) {
        Guard.notBlank(id, "id");
        int separator = id.indexOf(':');
        if (separator < 0) {
            return of("diylib", id, type);
        }
        if (separator == 0 || separator == id.length() - 1) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "Malformed capability id: " + id);
        }
        return of(id.substring(0, separator), id.substring(separator + 1), type);
    }

    public String asString() {
        return id.toString();
    }
}
