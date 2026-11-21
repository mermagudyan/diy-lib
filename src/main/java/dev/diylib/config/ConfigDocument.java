package dev.diylib.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;
import dev.diylib.data.JsonData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class ConfigDocument {
    private final String id;
    private final Path path;
    private final DiyLog log;
    private final JsonObject defaults;
    private final CopyOnWriteArrayList<Consumer<String>> listeners = new CopyOnWriteArrayList<>();
    private JsonObject root;
    private boolean dirty;

    ConfigDocument(String id, Path path, JsonObject defaults, DiyLog log) {
        this.id = Guard.notBlank(id, "id");
        this.path = Objects.requireNonNull(path, "path");
        this.log = Objects.requireNonNull(log, "log");
        this.defaults = JsonData.copy(defaults);
        this.root = JsonData.copy(defaults);
        load();
    }

    public String id() {
        return id;
    }

    public Path path() {
        return path;
    }

    public synchronized boolean isDirty() {
        return dirty;
    }

    public synchronized JsonObject copy() {
        return root.deepCopy();
    }

    public synchronized JsonElement getElement(String path) {
        JsonElement element = JsonData.get(root, path);
        return element == null ? null : element.deepCopy();
    }

    public synchronized String getString(String path, String fallback) {
        JsonElement element = JsonData.get(root, path);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    public synchronized boolean getBoolean(String path, boolean fallback) {
        JsonElement element = JsonData.get(root, path);
        return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : fallback;
    }

    public synchronized int getInt(String path, int fallback) {
        JsonElement element = JsonData.get(root, path);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsInt() : fallback;
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    public synchronized long getLong(String path, long fallback) {
        JsonElement element = JsonData.get(root, path);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsLong() : fallback;
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    public synchronized double getDouble(String path, double fallback) {
        JsonElement element = JsonData.get(root, path);
        try {
            return element != null && element.isJsonPrimitive() ? element.getAsDouble() : fallback;
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    public synchronized ConfigDocument set(String path, JsonElement value) {
        JsonData.set(root, path, value == null ? null : value.deepCopy());
        dirty = true;
        notifyListeners(path);
        return this;
    }

    public synchronized ConfigDocument setString(String path, String value) {
        return set(path, new JsonPrimitive(value));
    }

    public synchronized ConfigDocument setBoolean(String path, boolean value) {
        return set(path, new JsonPrimitive(value));
    }

    public synchronized ConfigDocument setInt(String path, int value) {
        return set(path, new JsonPrimitive(value));
    }

    public synchronized ConfigDocument setLong(String path, long value) {
        return set(path, new JsonPrimitive(value));
    }

    public synchronized ConfigDocument setDouble(String path, double value) {
        return set(path, new JsonPrimitive(value));
    }

    public synchronized boolean remove(String path) {
        boolean removed = JsonData.remove(root, path);
        if (removed) {
            dirty = true;
            notifyListeners(path);
        }
        return removed;
    }

    public synchronized ConfigEdit beginEdit() {
        return new ConfigEdit(this, root.deepCopy(), defaults.deepCopy());
    }

    synchronized void commit(JsonObject expected, JsonObject next) {
        // prevent stale drafts from overwriting newer settings
        if (!root.equals(expected))
            throw new DiyException(DiyErrorCode.INVALID_STATE, "Config changed while editing: " + id);
        // publish the new config only after it is saved
        write(next);
        root = next;
        dirty = false;
        notifyListeners("*");
    }

    public synchronized void save() {
        write(root);
        dirty = false;
    }

    private void write(JsonObject value) {
        try {
            Files.createDirectories(path.getParent());
            Path temporary = Files.createTempFile(path.getParent(), ".diy-config-", ".tmp");
            try {
                Files.writeString(temporary, JsonData.GSON.toJson(value), StandardCharsets.UTF_8);
                try {
                    Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            log.debug("Saved config {} to {}", id, path);
        } catch (IOException error) {
            throw new DiyException(DiyErrorCode.IO,
                    "Failed to save config '" + id + "' to " + path, error);
        }
    }

    public synchronized void reload() {
        load();
        notifyListeners("*");
    }

    private void load() {
        if (!Files.exists(path)) {
            dirty = true;
            return;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            if (content.isBlank()) {
                return;
            }
            JsonObject loaded = JsonData.parseObject(content);
            JsonData.mergeDefaults(loaded, defaults);
            root = loaded;
            dirty = false;
            log.debug("Loaded config {} from {}", id, path);
        } catch (IOException error) {
            log.error("Failed to read config " + path + "; defaults will be used", error);
        } catch (DiyException error) {
            log.error("Invalid config " + path + "; defaults will be used: " + error.getMessage());
        }
    }

    public AutoCloseable onChange(Consumer<String> listener) {
        Guard.notNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void notifyListeners(String changedPath) {
        for (Consumer<String> listener : listeners) {
            try {
                listener.accept(changedPath);
            } catch (RuntimeException error) {
                log.error("Config listener failed for " + id, error);
            }
        }
    }
}
