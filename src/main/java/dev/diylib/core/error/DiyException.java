package dev.diylib.core.error;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DiyException extends RuntimeException {
    private final DiyErrorCode code;
    private final Map<String, String> context;

    public DiyException(DiyErrorCode code, String message) {
        this(code, message, null, Map.of());
    }

    public DiyException(DiyErrorCode code, String message, Throwable cause) {
        this(code, message, cause, Map.of());
    }

    public DiyException(DiyErrorCode code, String message, Throwable cause, Map<String, String> context) {
        super(message, cause);
        this.code = code == null ? DiyErrorCode.UNKNOWN : code;
        this.context = context == null || context.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(context));
    }

    public DiyErrorCode code() {
        return code;
    }

    public Map<String, String> context() {
        return context;
    }

    public DiyException with(String key, Object value) {
        Map<String, String> merged = new LinkedHashMap<>(context);
        merged.put(key, String.valueOf(value));
        return new DiyException(code, getMessage(), getCause(), merged);
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder()
                .append(getClass().getSimpleName())
                .append("[")
                .append(code.id())
                .append("]: ")
                .append(getMessage());
        if (!context.isEmpty()) {
            result.append(" ").append(context);
        }
        return result.toString();
    }
}
