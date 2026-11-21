package dev.diylib.client.ui;

import dev.diylib.Diy;
import dev.diylib.ascii.AsciiCanvas;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeColor;
import dev.diylib.theme.ThemeManager;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class DiyRenderer {
    private static final ThreadLocal<Theme> LOCAL_THEME = new ThreadLocal<>();
    static final Theme DARK = ThemeManager.defaultDark();

    static Theme theme() {
        Theme local = LOCAL_THEME.get();
        return local != null ? local : Diy.themes().active();
    }

    static void withTheme(Theme theme, Runnable draw) {
        Theme previous = LOCAL_THEME.get();
        LOCAL_THEME.set(theme);
        try {
            draw.run();
        } finally {
            if (previous == null) LOCAL_THEME.remove();
            else LOCAL_THEME.set(previous);
        }
    }

    private DiyRenderer() {
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static void tile(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int background,
                            DiyOutline outline) {
        if (width <= 0 || height <= 0) return;
        if (outline != null && outline.mode() == DiyOutline.Mode.UNDERLAY) {
            outline.draw(graphics, x, y, width, height);
            if (width > 2 && height > 2) graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, background);
            return;
        }
        graphics.fill(x, y, x + width, y + height, background);
        if (outline != null) outline.draw(graphics, x, y, width, height);
    }

    public static void panel(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, theme.color(ThemeTokens.SURFACE).argb());
        graphics.outline(x, y, width, height, theme.color(ThemeTokens.BORDER).argb());
        graphics.horizontalLine(x + 1, x + width - 1, y + 1,
                theme.color(ThemeTokens.SURFACE_ALT).withAlpha(0.6).argb());
    }

    public static void card(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, theme.color(ThemeTokens.SURFACE_ALT).argb());
        graphics.outline(x, y, width, height, theme.color(ThemeTokens.BORDER).argb());
    }

    public static void text(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(font(), text, x, y, color, false);
    }

    public static void textShadow(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(font(), text, x, y, color, true);
    }

    public static void ascii(GuiGraphicsExtractor graphics, AsciiCanvas canvas,
                             int x, int y, int cellWidth, int lineHeight, int color) {
        for (int row = 0; row < canvas.height(); row++) {
            for (int column = 0; column < canvas.width(); column++) {
                char character = canvas.cell(column, row).character();
                if (character == ' ' || character == '\0') {
                    continue;
                }
                graphics.text(font(), String.valueOf(character),
                        x + column * cellWidth, y + row * lineHeight, color, false);
            }
        }
    }

    public static void label(GuiGraphicsExtractor graphics, Theme theme, String text, int x, int y) {
        text(graphics, text, x, y, theme.color(ThemeTokens.TEXT_MUTED).argb());
    }

    public static void keyValue(GuiGraphicsExtractor graphics, Theme theme,
                                String key, String value, int x, int y, int width) {
        label(graphics, theme, key, x, y);
        String clipped = clip(value, width - font().width(key) - 12);
        int valueWidth = font().width(clipped);
        text(graphics, clipped, x + width - valueWidth, y, theme.color(ThemeTokens.TEXT).argb());
    }

    public static int wrappedText(GuiGraphicsExtractor graphics, Theme theme, String text,
                                  int x, int y, int width, int color, int lineHeight) {
        for (String line : wrap(text, width)) {
            text(graphics, line, x, y, color);
            y += lineHeight;
        }
        return y;
    }

    public static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            lines.add("");
            return lines;
        }
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (font().width(candidate) <= width) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    if (!line.isEmpty()) {
                        lines.add(line.toString());
                    }
                    line.setLength(0);
                    line.append(clip(word, width));
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    public static String clip(String text, int width) {
        if (text == null) {
            return "";
        }
        if (font().width(text) <= width) {
            return text;
        }
        String ellipsis = "...";
        int available = Math.max(0, width - font().width(ellipsis));
        return font().plainSubstrByWidth(text, available) + ellipsis;
    }

    public static void chip(GuiGraphicsExtractor graphics, Theme theme, String label, int x, int y) {
        int width = font().width(label) + 10;
        graphics.fill(x, y, x + width, y + 14, theme.color(ThemeTokens.SURFACE_ALT).argb());
        graphics.outline(x, y, width, 14, theme.color(ThemeTokens.BORDER).argb());
        text(graphics, label, x + 5, y + 3, theme.color(ThemeTokens.TEXT).argb());
    }

    public static int chipWidth(String label) {
        return font().width(label) + 10;
    }

    public static void statusDot(GuiGraphicsExtractor graphics, Theme theme, int x, int y, ThemeColor color) {
        graphics.fill(x, y, x + 5, y + 5, color.argb());
        graphics.outline(x, y, 5, 5, theme.color(ThemeTokens.BORDER_STRONG).argb());
    }

    public static void progress(GuiGraphicsExtractor graphics, Theme theme, int x, int y,
                                int width, int height, double progress, ThemeColor fill) {
        graphics.fill(x, y, x + width, y + height, theme.color(ThemeTokens.SURFACE_ALT).argb());
        int filled = (int) Math.round(Math.max(0.0, Math.min(1.0, progress)) * width);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, fill.argb());
        }
        graphics.outline(x, y, width, height, theme.color(ThemeTokens.BORDER).argb());
    }

    public static void scrollbar(GuiGraphicsExtractor graphics, Theme theme, int x, int y,
                                 int height, double progress, double visibleFraction) {
        graphics.fill(x, y, x + 3, y + height, theme.color(ThemeTokens.SURFACE_ALT).argb());
        int thumb = Math.max(12, (int) Math.round(height * Math.max(0.1, visibleFraction)));
        int travel = height - thumb;
        int offset = (int) Math.round(travel * Math.max(0.0, Math.min(1.0, progress)));
        graphics.fill(x, y + offset, x + 3, y + offset + thumb,
                theme.color(ThemeTokens.BORDER_STRONG).argb());
    }

    public static void dim(GuiGraphicsExtractor graphics, int width, int height, ThemeColor color) {
        graphics.fill(0, 0, width, height, color.argb());
    }

    public static void divider(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int width) {
        graphics.fill(x, y, x + width, y + 1, theme.color(ThemeTokens.BORDER).argb());
    }

    public static String percent(double value) {
        return String.format(java.util.Locale.ROOT, "%.0f%%", value * 100.0);
    }

    public static String millis(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f ms", value);
    }
}
