package dev.diylib.client;

import dev.diylib.Diy;
import dev.diylib.config.ConfigDocument;
import dev.diylib.data.ScreenStateStore;

public final class DiyClientState {
    private static final ScreenStateStore SCREENS = new ScreenStateStore(128);
    private static volatile boolean debug = false;
    private static volatile double uiScale = 1.0;

    private DiyClientState() {
    }

    public static ScreenStateStore screens() {
        return SCREENS;
    }

    public static void load() {
        if (!Diy.isInstalled()) {
            return;
        }
        ConfigDocument document = config();
        if (document == null) {
            return;
        }
        debug = document.getBoolean("ui.debug", false);
        uiScale = document.getDouble("ui.scale", 1.0);
        applyTheme(document.getString("ui.theme", Diy.themes().activeId()));
    }

    public static boolean debug() {
        return debug;
    }

    public static void setDebug(boolean value) {
        debug = value;
        ConfigDocument document = config();
        if (document != null) {
            document.setBoolean("ui.debug", value);
        }
    }

    public static double uiScale() {
        return uiScale;
    }

    public static void setUiScale(double value) {
        uiScale = Math.max(0.5, Math.min(2.0, value));
        ConfigDocument document = config();
        if (document != null) {
            document.setDouble("ui.scale", uiScale);
        }
    }

    public static String themeId() {
        return Diy.isInstalled() ? Diy.themes().activeId() : "diylib:dark";
    }

    public static void setTheme(String id) {
        applyTheme(id);
        ConfigDocument document = config();
        if (document != null && Diy.isInstalled()) {
            document.setString("ui.theme", Diy.themes().activeId());
        }
    }

    public static void save() {
        ConfigDocument document = config();
        if (document != null && document.isDirty()) {
            document.save();
        }
    }

    private static void applyTheme(String id) {
        if (!Diy.isInstalled()) {
            return;
        }
        try {
            Diy.themes().setActive(id);
        } catch (RuntimeException ignored) {
        }
    }

    private static ConfigDocument config() {
        if (!Diy.isInstalled()) {
            return null;
        }
        try {
            return Diy.config().find("diylib");
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}
