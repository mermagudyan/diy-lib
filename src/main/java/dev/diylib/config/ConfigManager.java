package dev.diylib.config;

import com.google.gson.JsonObject;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ConfigManager {
    private final Path directory;
    private final DiyLog log;
    private final Map<String, ConfigDocument> documents = new LinkedHashMap<>();

    public ConfigManager(DiyEnvironment environment, DiyLog log) {
        this.directory = environment.dataDirectory();
        this.log = Objects.requireNonNull(log, "log");
    }

    public synchronized ConfigDocument register(String id, JsonObject defaults) {
        String key = normalizeId(id);
        ConfigDocument existing = documents.get(key);
        if (existing != null) {
            return existing;
        }
        Path file = directory.resolve(key + ".json");
        ConfigDocument document = new ConfigDocument(key, file, defaults, log);
        documents.put(key, document);
        return document;
    }

    public synchronized ConfigDocument get(String id) {
        ConfigDocument document = documents.get(normalizeId(id));
        if (document == null) {
            throw new DiyException(DiyErrorCode.NOT_FOUND, "Unknown config document: " + id);
        }
        return document;
    }

    public synchronized ConfigDocument find(String id) {
        return documents.get(normalizeId(id));
    }

    public synchronized List<ConfigDocument> documents() {
        return List.copyOf(documents.values());
    }

    public synchronized void saveAll() {
        List<String> failures = new ArrayList<>();
        for (ConfigDocument document : documents.values()) {
            try {
                if (document.isDirty()) {
                    document.save();
                }
            } catch (RuntimeException error) {
                failures.add(document.id());
                log.error("Failed to save config " + document.id(), error);
            }
        }
        if (!failures.isEmpty()) {
            throw new DiyException(DiyErrorCode.IO,
                    "Could not save config documents: " + String.join(", ", failures));
        }
    }

    public synchronized void reloadAll() {
        for (ConfigDocument document : documents.values()) {
            document.reload();
        }
    }

    public Path directory() {
        return directory;
    }

    private static String normalizeId(String id) {
        Guard.notBlank(id, "config id");
        String normalized = id.replace(':', '/').replace('\\', '/');
        if (normalized.contains("..") || normalized.startsWith("/")) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "Unsafe config id: " + id);
        }
        return normalized;
    }
}
