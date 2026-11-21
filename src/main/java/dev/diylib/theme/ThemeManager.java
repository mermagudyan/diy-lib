package dev.diylib.theme;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class ThemeManager {
    private static final Theme DEFAULT_DARK = darkTheme();
    private final Map<String, Theme> themes = new LinkedHashMap<>();
    private final Set<String> resourceIds = new LinkedHashSet<>();
    private final CopyOnWriteArrayList<Consumer<Theme>> listeners = new CopyOnWriteArrayList<>();
    private volatile Theme active;
    private volatile long revision;

    public ThemeManager() {
        registerDefaults();
    }

    public synchronized void register(Theme theme) {
        Guard.notNull(theme, "theme");
        if (themes.containsKey(theme.id())) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED, "Theme already registered: " + theme.id());
        }
        themes.put(theme.id(), theme);
        revision++;
        if (active == null) {
            active = theme;
        }
    }

    public synchronized void replace(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        resourceIds.remove(theme.id());
        themes.put(theme.id(), theme);
        revision++;
        if (active != null && active.id().equals(theme.id())) {
            active = theme;
            notifyListeners(theme);
        }
    }

    public synchronized void replaceResourceThemes(Map<String, Theme> loaded, Set<String> invalid,
                                                   String preferredId) {
        var candidates = new LinkedHashMap<String, Theme>();
        for (var entry : loaded.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Resource theme ID mismatch: " + entry.getKey());
            }
            var theme = entry.getValue();
            var base = themes.get(theme.dark() ? "diylib:dark" : "diylib:light");
            var colors = new LinkedHashMap<>(base.colors());
            var metrics = new LinkedHashMap<>(base.metrics());
            colors.putAll(theme.colors());
            metrics.putAll(theme.metrics());
            candidates.put(theme.id(), new Theme(theme.id(), theme.name(), theme.dark(), colors, metrics));
        }
        // keep the last working theme if a reload fails to parse it
        for (String id : resourceIds) {
            if (invalid.contains(id)) candidates.putIfAbsent(id, themes.get(id));
        }
        var nextThemes = new LinkedHashMap<>(themes);
        resourceIds.forEach(nextThemes::remove);
        resourceIds.clear();
        // keep themes registered by code when a resource pack uses the same id
        candidates.forEach((id, theme) -> {
            if (nextThemes.putIfAbsent(id, theme) == null) resourceIds.add(id);
        });
        boolean registryChanged = !themes.equals(nextThemes);
        if (registryChanged) {
            themes.clear();
            themes.putAll(nextThemes);
        }
        Theme next = preferredId == null ? null : themes.get(preferredId);
        if (next == null) next = themes.getOrDefault(active.id(), themes.get("diylib:dark"));
        boolean selectionChanged = !next.equals(active);
        if (registryChanged || selectionChanged) revision++;
        if (selectionChanged) {
            active = next;
            notifyListeners(next);
        }
    }

    public long revision() { return revision; }

    public synchronized List<Theme> themes() {
        return List.copyOf(themes.values());
    }

    public synchronized Theme get(String id) {
        Theme theme = themes.get(id);
        if (theme == null) {
            throw new DiyException(DiyErrorCode.NOT_FOUND, "Unknown theme: " + id);
        }
        return theme;
    }

    public Theme active() {
        return active;
    }

    public String activeId() {
        return active.id();
    }

    public synchronized void setActive(String id) {
        Theme theme = get(id);
        if (active == theme) {
            return;
        }
        active = theme;
        revision++;
        notifyListeners(theme);
    }

    public void setActive(Theme theme) {
        Guard.notNull(theme, "theme");
        setActive(theme.id());
    }

    public ThemeColor color(String token) {
        Theme theme = active;
        ThemeColor color = theme.colors().get(token);
        return color == null ? ThemeColor.WHITE : color;
    }

    public ThemeColor color(String token, ThemeColor fallback) {
        return active.colors().getOrDefault(token, fallback);
    }

    public int metric(String token, int fallback) {
        return active.metric(token, fallback);
    }

    public AutoCloseable onChange(Consumer<Theme> listener) {
        Guard.notNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void notifyListeners(Theme theme) {
        for (Consumer<Theme> listener : listeners) {
            try {
                listener.accept(theme);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void registerDefaults() {
        register(DEFAULT_DARK);
        register(lightTheme());
        register(contrastTheme());
    }

    public static Theme defaultDark() { return DEFAULT_DARK; }

    private static Theme darkTheme() {
        return Theme.builder("diylib:dark", "DIY Dark")
                .dark(true)
                .color(ThemeTokens.BACKGROUND, "#1C1C1C")
                .color(ThemeTokens.BACKDROP, "#A81C1C1C")
                .color(ThemeTokens.SURFACE, "#252525")
                .color(ThemeTokens.SURFACE_ALT, "#323232")
                .color(ThemeTokens.SURFACE_HOVER, "#414141")
                .color(ThemeTokens.SURFACE_ACTIVE, "#4A4A4A")
                .color(ThemeTokens.BORDER, "#646464")
                .color(ThemeTokens.BORDER_STRONG, "#959595")
                .color(ThemeTokens.TEXT, "#F0F0F0")
                .color(ThemeTokens.TEXT_MUTED, "#C9C9C9")
                .color(ThemeTokens.TEXT_INVERSE, "#242424")
                .color(ThemeTokens.ACCENT, "#C9C9C9")
                .color(ThemeTokens.ACCENT_HOVER, "#E3E3E3")
                .color(ThemeTokens.ACCENT_CONTRAST, "#242424")
                .color(ThemeTokens.SUCCESS, "#C9C9C9")
                .color(ThemeTokens.WARNING, "#A9A9A9")
                .color(ThemeTokens.DANGER, "#D7C5C5")
                .color(ThemeTokens.INFO, "#C7C7C7")
                .color(ThemeTokens.SHADOW, "#80000000")
                .color(ThemeTokens.GRID, "#383838")
                .metric(ThemeTokens.SPACING_UNIT, 4)
                .metric(ThemeTokens.RADIUS_SMALL, 3)
                .metric(ThemeTokens.RADIUS_MEDIUM, 6)
                .metric(ThemeTokens.FONT_SMALL, 8)
                .metric(ThemeTokens.FONT_BODY, 9)
                .metric(ThemeTokens.FONT_TITLE, 12)
                .build();
    }

    private static Theme lightTheme() {
        return Theme.builder("diylib:light", "DIY Light")
                .dark(false)
                .color(ThemeTokens.BACKGROUND, "#F4F6FA")
                .color(ThemeTokens.BACKDROP, "#CCE8EDF5")
                .color(ThemeTokens.SURFACE, "#FFFFFF")
                .color(ThemeTokens.SURFACE_ALT, "#E9EDF4")
                .color(ThemeTokens.SURFACE_HOVER, "#DCE4F0")
                .color(ThemeTokens.SURFACE_ACTIVE, "#C8D6EA")
                .color(ThemeTokens.BORDER, "#C6D0DE")
                .color(ThemeTokens.BORDER_STRONG, "#8C9DB5")
                .color(ThemeTokens.TEXT, "#1A2230")
                .color(ThemeTokens.TEXT_MUTED, "#5C6B80")
                .color(ThemeTokens.TEXT_INVERSE, "#FFFFFF")
                .color(ThemeTokens.ACCENT, "#0B6FD8")
                .color(ThemeTokens.ACCENT_HOVER, "#0A5DB4")
                .color(ThemeTokens.ACCENT_CONTRAST, "#FFFFFF")
                .color(ThemeTokens.SUCCESS, "#12805C")
                .color(ThemeTokens.WARNING, "#9A6700")
                .color(ThemeTokens.DANGER, "#B42335")
                .color(ThemeTokens.INFO, "#1D4ED8")
                .color(ThemeTokens.SHADOW, "#33000000")
                .color(ThemeTokens.GRID, "#D8E0EC")
                .metric(ThemeTokens.SPACING_UNIT, 4)
                .metric(ThemeTokens.RADIUS_SMALL, 3)
                .metric(ThemeTokens.RADIUS_MEDIUM, 6)
                .metric(ThemeTokens.FONT_SMALL, 8)
                .metric(ThemeTokens.FONT_BODY, 9)
                .metric(ThemeTokens.FONT_TITLE, 12)
                .build();
    }

    private static Theme contrastTheme() {
        return Theme.builder("diylib:contrast", "High Contrast")
                .dark(true)
                .color(ThemeTokens.BACKGROUND, "#000000")
                .color(ThemeTokens.BACKDROP, "#E6000000")
                .color(ThemeTokens.SURFACE, "#0A0A0A")
                .color(ThemeTokens.SURFACE_ALT, "#151515")
                .color(ThemeTokens.SURFACE_HOVER, "#242424")
                .color(ThemeTokens.SURFACE_ACTIVE, "#333333")
                .color(ThemeTokens.BORDER, "#FFFFFF")
                .color(ThemeTokens.BORDER_STRONG, "#FFFFFF")
                .color(ThemeTokens.TEXT, "#FFFFFF")
                .color(ThemeTokens.TEXT_MUTED, "#D0D0D0")
                .color(ThemeTokens.TEXT_INVERSE, "#000000")
                .color(ThemeTokens.ACCENT, "#FFE45C")
                .color(ThemeTokens.ACCENT_HOVER, "#FFF3A0")
                .color(ThemeTokens.ACCENT_CONTRAST, "#000000")
                .color(ThemeTokens.SUCCESS, "#66FF99")
                .color(ThemeTokens.WARNING, "#FFD166")
                .color(ThemeTokens.DANGER, "#FF6B7A")
                .color(ThemeTokens.INFO, "#7FD1FF")
                .color(ThemeTokens.SHADOW, "#80000000")
                .color(ThemeTokens.GRID, "#3A3A3A")
                .metric(ThemeTokens.SPACING_UNIT, 4)
                .metric(ThemeTokens.RADIUS_SMALL, 0)
                .metric(ThemeTokens.RADIUS_MEDIUM, 0)
                .metric(ThemeTokens.FONT_SMALL, 8)
                .metric(ThemeTokens.FONT_BODY, 9)
                .metric(ThemeTokens.FONT_TITLE, 12)
                .build();
    }

    public synchronized Map<String, Theme> asMap() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(themes));
    }
}
