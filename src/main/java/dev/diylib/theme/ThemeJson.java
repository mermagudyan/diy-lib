package dev.diylib.theme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.data.DataCodec;
import dev.diylib.data.JsonData;

import java.util.Map;

public final class ThemeJson {
    public static final DataCodec<Theme> CODEC = new DataCodec<>() {
        @Override public JsonElement encode(Theme value) { return toJson(value); }

        @Override public Theme decode(JsonElement json) {
            if (json == null || !json.isJsonObject()) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected a theme object");
            }
            JsonObject root = json.getAsJsonObject();
            requireFields(root, "id", "name");
            if (root.has("dark") && (!root.get("dark").isJsonPrimitive()
                    || !root.get("dark").getAsJsonPrimitive().isBoolean())) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected a boolean theme field: dark");
            }
            requireTokens(root, "colors", true);
            requireTokens(root, "metrics", false);
            return fromJson(root);
        }
    };

    private ThemeJson() {
    }

    public static JsonObject toJson(Theme theme) {
        JsonObject root = new JsonObject();
        root.addProperty("id", theme.id());
        root.addProperty("name", theme.name());
        root.addProperty("dark", theme.dark());
        JsonObject colors = new JsonObject();
        theme.colors().forEach((token, color) -> colors.addProperty(token, color.toHex()));
        root.add("colors", colors);
        JsonObject metrics = new JsonObject();
        theme.metrics().forEach(metrics::addProperty);
        root.add("metrics", metrics);
        return root;
    }

    public static Theme fromJson(JsonObject root) {
        String id = string(root, "id", "diylib:custom");
        String name = string(root, "name", id);
        boolean dark = root.has("dark") && root.get("dark").getAsBoolean();
        Theme.Builder builder = Theme.builder(id, name).dark(dark);
        if (root.has("colors") && root.get("colors").isJsonObject()) {
            JsonObject colors = root.getAsJsonObject("colors");
            for (Map.Entry<String, JsonElement> entry : colors.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    builder.color(entry.getKey(), entry.getValue().getAsString());
                }
            }
        }
        if (root.has("metrics") && root.get("metrics").isJsonObject()) {
            JsonObject metrics = root.getAsJsonObject("metrics");
            for (Map.Entry<String, JsonElement> entry : metrics.entrySet()) {
                if (entry.getValue().isJsonPrimitive()) {
                    builder.metric(entry.getKey(), entry.getValue().getAsInt());
                }
            }
        }
        return builder.build();
    }

    public static Theme fromJson(String json) {
        return fromJson(JsonData.parseObject(json));
    }

    private static void requireFields(JsonObject root, String... fields) {
        for (String field : fields) {
            if (!root.has(field)) continue;
            JsonElement value = root.get(field);
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected a theme string: " + field);
            }
        }
    }

    private static void requireTokens(JsonObject root, String field, boolean text) {
        if (!root.has(field)) return;
        JsonElement value = root.get(field);
        if (!value.isJsonObject()) {
            throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected theme tokens: " + field);
        }
        for (var token : value.getAsJsonObject().entrySet()) {
            var entry = token.getValue();
            if (!entry.isJsonPrimitive()
                    || (text ? !entry.getAsJsonPrimitive().isString() : !entry.getAsJsonPrimitive().isNumber())) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Invalid theme token: " + token.getKey());
            }
            if (!text) entry.getAsBigDecimal().intValueExact();
        }
    }

    private static String string(JsonObject root, String key, String fallback) {
        return root.has(key) && root.get(key).isJsonPrimitive()
                ? root.get(key).getAsString()
                : fallback;
    }
}
