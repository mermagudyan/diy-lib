package dev.diylib.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public interface DataCodec<T> {
    JsonElement encode(T value);

    T decode(JsonElement json);

    default DataCodec<List<T>> list() {
        DataCodec<T> elementCodec = this;
        return new DataCodec<>() {
            @Override
            public JsonElement encode(List<T> value) {
                JsonArray array = new JsonArray();
                for (T element : value) {
                    array.add(elementCodec.encode(element));
                }
                return array;
            }

            @Override
            public List<T> decode(JsonElement json) {
                requireArray(json);
                List<T> values = new ArrayList<>();
                for (JsonElement element : json.getAsJsonArray()) {
                    values.add(elementCodec.decode(element));
                }
                return List.copyOf(values);
            }
        };
    }

    default DataCodec<Set<T>> set() {
        DataCodec<T> elementCodec = this;
        return new DataCodec<>() {
            @Override
            public JsonElement encode(Set<T> value) {
                JsonArray array = new JsonArray();
                for (T element : value) {
                    array.add(elementCodec.encode(element));
                }
                return array;
            }

            @Override
            public Set<T> decode(JsonElement json) {
                requireArray(json);
                Set<T> values = new LinkedHashSet<>();
                for (JsonElement element : json.getAsJsonArray()) {
                    values.add(elementCodec.decode(element));
                }
                return Set.copyOf(values);
            }
        };
    }

    default T decode(JsonElement json, T fallback) {
        try {
            return decode(json);
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    private static void requireArray(JsonElement json) {
        if (json == null || !json.isJsonArray()) {
            throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected a JSON array");
        }
    }

    static void requirePrimitive(JsonElement json) {
        if (json == null || !json.isJsonPrimitive()) {
            throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Expected a JSON primitive");
        }
    }
}
