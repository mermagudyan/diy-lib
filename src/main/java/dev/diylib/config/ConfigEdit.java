package dev.diylib.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.data.JsonData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public final class ConfigEdit {
    private record Rule(Predicate<JsonElement> allowed, String message) {}

    private final ConfigDocument document;
    private final JsonObject original;
    private final JsonObject defaults;
    private final JsonObject draft;
    private final Map<String, Rule> rules = new LinkedHashMap<>();
    private boolean closed;

    ConfigEdit(ConfigDocument document, JsonObject original, JsonObject defaults) {
        this.document = document;
        this.original = original;
        this.defaults = defaults;
        this.draft = original.deepCopy();
    }

    public JsonObject copy() { return draft.deepCopy(); }

    public boolean hasChanges() { return !original.equals(draft); }

    public ConfigEdit set(String path, JsonElement value) {
        requireOpen();
        JsonData.set(draft, path, Objects.requireNonNull(value).deepCopy());
        return this;
    }

    public ConfigEdit setBoolean(String path, boolean value) { return set(path, new JsonPrimitive(value)); }

    public ConfigEdit setDouble(String path, double value) { return set(path, new JsonPrimitive(value)); }

    public ConfigEdit reset(String path) {
        requireOpen();
        var value = JsonData.get(defaults, path);
        if (value == null) JsonData.remove(draft, path);
        else set(path, value);
        return this;
    }

    public ConfigEdit validate(String path, Predicate<JsonElement> allowed, String message) {
        requireOpen();
        rules.put(Guard.notBlank(path, "path"), new Rule(Objects.requireNonNull(allowed), Guard.notBlank(message, "message")));
        return this;
    }

    public Map<String, String> errors() {
        Map<String, String> errors = new LinkedHashMap<>();
        rules.forEach((path, rule) -> {
            var value = JsonData.get(draft, path);
            if (value == null || !rule.allowed.test(value.deepCopy())) errors.put(path, rule.message);
        });
        return Collections.unmodifiableMap(errors);
    }

    public boolean apply() {
        requireOpen();
        var errors = errors();
        if (!errors.isEmpty()) throw new DiyException(DiyErrorCode.CONFIG_INVALID, errors.toString());
        boolean changed = hasChanges();
        if (changed) document.commit(original, draft.deepCopy());
        closed = true;
        return changed;
    }

    public void discard() { closed = true; }

    private void requireOpen() {
        if (closed) throw new DiyException(DiyErrorCode.INVALID_STATE, "Config edit is closed");
    }
}
