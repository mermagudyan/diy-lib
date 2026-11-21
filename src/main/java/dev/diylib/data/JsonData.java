package dev.diylib.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class JsonData {
    public static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private JsonData() {
    }

    public static JsonObject parseObject(String json) {
        Guard.notBlank(json, "json");
        try {
            JsonElement element = JsonParser.parseString(json);
            if (!element.isJsonObject()) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Root JSON value must be an object");
            }
            return element.getAsJsonObject();
        } catch (RuntimeException error) {
            if (error instanceof DiyException diyException) {
                throw diyException;
            }
            throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Invalid JSON", error);
        }
    }

    public static JsonObject copy(JsonObject source) {
        return source == null ? new JsonObject() : source.deepCopy();
    }

    public static JsonObject object(JsonObject root, String path, boolean create) {
        Guard.notNull(root, "root");
        Guard.notBlank(path, "path");
        JsonObject current = root;
        for (String segment : segments(path)) {
            JsonElement child = current.get(segment);
            if (child == null) {
                if (!create) {
                    return null;
                }
                JsonObject created = new JsonObject();
                current.add(segment, created);
                current = created;
            } else if (child.isJsonObject()) {
                current = child.getAsJsonObject();
            } else {
                if (!create) {
                    return null;
                }
                JsonObject created = new JsonObject();
                current.add(segment, created);
                current = created;
            }
        }
        return current;
    }

    public static JsonElement get(JsonObject root, String path) {
        Guard.notNull(root, "root");
        List<String> segments = segments(path);
        JsonObject current = root;
        for (int i = 0; i < segments.size(); i++) {
            JsonElement child = current.get(segments.get(i));
            if (child == null) {
                return null;
            }
            if (i == segments.size() - 1) {
                return child;
            }
            if (!child.isJsonObject()) {
                return null;
            }
            current = child.getAsJsonObject();
        }
        return null;
    }

    public static void set(JsonObject root, String path, JsonElement value) {
        Guard.notNull(root, "root");
        List<String> segments = segments(path);
        if (segments.isEmpty()) {
            throw new DiyException(DiyErrorCode.INVALID_ARGUMENT, "JSON path must not be empty");
        }
        JsonObject parent = root;
        for (int i = 0; i < segments.size() - 1; i++) {
            String segment = segments.get(i);
            JsonElement child = parent.get(segment);
            if (child == null || !child.isJsonObject()) {
                JsonObject created = new JsonObject();
                parent.add(segment, created);
                parent = created;
            } else {
                parent = child.getAsJsonObject();
            }
        }
        String leaf = segments.get(segments.size() - 1);
        if (value == null) {
            parent.remove(leaf);
        } else {
            parent.add(leaf, value);
        }
    }

    public static boolean remove(JsonObject root, String path) {
        Guard.notNull(root, "root");
        List<String> segments = segments(path);
        if (segments.isEmpty()) {
            return false;
        }
        JsonObject parent = root;
        for (int i = 0; i < segments.size() - 1; i++) {
            JsonElement child = parent.get(segments.get(i));
            if (child == null || !child.isJsonObject()) {
                return false;
            }
            parent = child.getAsJsonObject();
        }
        return parent.remove(segments.get(segments.size() - 1)) != null;
    }

    public static boolean has(JsonObject root, String path) {
        return get(root, path) != null;
    }

    public static void mergeDefaults(JsonObject target, JsonObject defaults) {
        Guard.notNull(target, "target");
        Guard.notNull(defaults, "defaults");
        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            JsonElement existing = target.get(entry.getKey());
            if (existing == null) {
                target.add(entry.getKey(), entry.getValue().deepCopy());
            } else if (existing.isJsonObject() && entry.getValue().isJsonObject()) {
                mergeDefaults(existing.getAsJsonObject(), entry.getValue().getAsJsonObject());
            }
        }
    }

    public static List<String> segments(String path) {
        Guard.notBlank(path, "path");
        List<String> segments = new ArrayList<>();
        for (String segment : path.split("\\.")) {
            if (!segment.isEmpty()) {
                segments.add(segment);
            }
        }
        return segments;
    }

    public static JsonArray toArray(Iterable<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    public static Set<String> toStringSet(JsonElement element) {
        Set<String> result = new LinkedHashSet<>();
        if (element == null || !element.isJsonArray()) {
            return result;
        }
        for (JsonElement value : element.getAsJsonArray()) {
            if (value.isJsonPrimitive()) {
                result.add(value.getAsString());
            }
        }
        return result;
    }
}
