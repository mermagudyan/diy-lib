package dev.diylib.theme;

import dev.diylib.core.error.Guard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record Theme(String id, String name, boolean dark,
                    Map<String, ThemeColor> colors,
                    Map<String, Integer> metrics) {
    public Theme {
        id = Guard.notBlank(id, "id");
        name = Guard.notBlank(name, "name");
        colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
        metrics = Collections.unmodifiableMap(new LinkedHashMap<>(metrics));
    }

    public ThemeColor color(String token) {
        ThemeColor color = colors.get(token);
        if (color == null) {
            throw new IllegalArgumentException("Unknown theme color token: " + token);
        }
        return color;
    }

    public ThemeColor color(String token, ThemeColor fallback) {
        return colors.getOrDefault(token, fallback);
    }

    public int metric(String token, int fallback) {
        return metrics.getOrDefault(token, fallback);
    }

    public Builder toBuilder() {
        Builder builder = new Builder(id, name, dark);
        colors.forEach(builder::color);
        metrics.forEach(builder::metric);
        return builder;
    }

    public static Builder builder(String id, String name) {
        return new Builder(id, name, true);
    }

    public static final class Builder {
        private final String id;
        private final String name;
        private boolean dark;
        private final Map<String, ThemeColor> colors = new LinkedHashMap<>();
        private final Map<String, Integer> metrics = new LinkedHashMap<>();

        private Builder(String id, String name, boolean dark) {
            this.id = Guard.notBlank(id, "id");
            this.name = Guard.notBlank(name, "name");
            this.dark = dark;
        }

        public Builder dark(boolean dark) {
            this.dark = dark;
            return this;
        }

        public Builder color(String token, ThemeColor color) {
            colors.put(Guard.notBlank(token, "token"), Objects.requireNonNull(color, "color"));
            return this;
        }

        public Builder color(String token, String hex) {
            return color(token, ThemeColor.hex(hex));
        }

        public Builder metric(String token, int value) {
            metrics.put(Guard.notBlank(token, "token"), value);
            return this;
        }

        public Theme build() {
            return new Theme(id, name, dark, colors, metrics);
        }
    }
}
