package dev.diylib.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

public final class DataCodecs {
    public static final DataCodec<String> STRING = new DataCodec<>() {
        @Override
        public JsonElement encode(String value) {
            return new JsonPrimitive(value);
        }

        @Override
        public String decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsString();
        }
    };

    public static final DataCodec<Boolean> BOOLEAN = new DataCodec<>() {
        @Override
        public JsonElement encode(Boolean value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Boolean decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsBoolean();
        }
    };

    public static final DataCodec<Integer> INT = new DataCodec<>() {
        @Override
        public JsonElement encode(Integer value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Integer decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsInt();
        }
    };

    public static final DataCodec<Long> LONG = new DataCodec<>() {
        @Override
        public JsonElement encode(Long value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Long decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsLong();
        }
    };

    public static final DataCodec<Float> FLOAT = new DataCodec<>() {
        @Override
        public JsonElement encode(Float value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Float decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsFloat();
        }
    };

    public static final DataCodec<Double> DOUBLE = new DataCodec<>() {
        @Override
        public JsonElement encode(Double value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Double decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            return json.getAsDouble();
        }
    };

    public static final DataCodec<ResourceLocation> IDENTIFIER = new DataCodec<>() {
        @Override
        public JsonElement encode(ResourceLocation value) {
            return new JsonPrimitive(value.toString());
        }

        @Override
        public ResourceLocation decode(JsonElement json) {
            DataCodec.requirePrimitive(json);
            String value = json.getAsString();
            try {
                return ResourceLocation.parse(value);
            } catch (RuntimeException error) {
                throw new DiyException(DiyErrorCode.CONFIG_INVALID, "Invalid identifier: " + value, error);
            }
        }
    };

    private DataCodecs() {
    }

    public static <E extends Enum<E>> DataCodec<E> enumCodec(Class<E> type) {
        return new DataCodec<>() {
            @Override
            public JsonElement encode(E value) {
                return new JsonPrimitive(value.name().toLowerCase(Locale.ROOT));
            }

            @Override
            public E decode(JsonElement json) {
                DataCodec.requirePrimitive(json);
                String name = json.getAsString().toUpperCase(Locale.ROOT);
                try {
                    return Enum.valueOf(type, name);
                } catch (IllegalArgumentException error) {
                    throw new DiyException(DiyErrorCode.CONFIG_INVALID,
                            "Unknown " + type.getSimpleName() + " value: " + name, error);
                }
            }
        };
    }
}
