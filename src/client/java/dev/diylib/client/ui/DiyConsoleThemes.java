/*
package dev.diylib.client.ui;

import dev.diylib.Diy;
import dev.diylib.client.DiyClientState;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeColor;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Function;

final class DiyConsoleThemes {
    private static final int TAB_HEIGHT = 20;

    private static final String[] PALETTE = {
            ThemeTokens.BACKGROUND, ThemeTokens.SURFACE, ThemeTokens.SURFACE_ALT,
            ThemeTokens.SURFACE_HOVER, ThemeTokens.BORDER, ThemeTokens.BORDER_STRONG,
            ThemeTokens.TEXT, ThemeTokens.TEXT_MUTED, ThemeTokens.ACCENT,
            ThemeTokens.ACCENT_HOVER, ThemeTokens.ACCENT_CONTRAST, ThemeTokens.SUCCESS,
            ThemeTokens.WARNING, ThemeTokens.DANGER, ThemeTokens.INFO,
            ThemeTokens.BACKDROP, ThemeTokens.GRID
    };

    private final Function<DiyVanillaButton, DiyVanillaButton> addRenderableWidget;
    private final Runnable rebuildWidgets;
    private int themeScroll;
    private int maxThemeScroll;
    private long themeRevision;

    DiyConsoleThemes(Function<DiyVanillaButton, DiyVanillaButton> addRenderableWidget, Runnable rebuildWidgets) {
        this.addRenderableWidget = addRenderableWidget;
        this.rebuildWidgets = rebuildWidgets;
    }

    int scrollPosition() { return themeScroll; }

    void restoreScroll(int position) { themeScroll = position; }

    boolean needsRefresh() { return themeRevision != Diy.themes().revision(); }

    void buildThemeControls(int x, int y, int width) {
        themeRevision = Diy.themes().revision();
        List<Theme> themes = Diy.themes().themes();
        int gap = 4;
        int available = Math.max(1, width);
        int columns = Math.max(1, Math.min(4, (available + gap) / 68));
        boolean overflow = themes.size() > columns;
        int arrowWidth = 18;
        int span = overflow ? Math.max(1, available - 2 * (arrowWidth + gap)) : available;
        int visible = Math.max(1, Math.min(Math.min(themes.size(), columns), (span + gap) / 48));
        maxThemeScroll = themes.size() - visible;
        themeScroll = Math.clamp(themeScroll, 0, maxThemeScroll);
        if (maxThemeScroll > 0) {
            var previous = addRenderableWidget.apply(consoleButton(x, y, arrowWidth, TAB_HEIGHT, "<", () -> scrollThemes(-1)));
            var next = addRenderableWidget.apply(consoleButton(x + available - arrowWidth, y, arrowWidth, TAB_HEIGHT, ">",
                    () -> scrollThemes(1)));
            previous.active = themeScroll > 0;
            next.active = themeScroll < maxThemeScroll;
            x += arrowWidth + gap;
        }
        int buttonWidth = Math.max(1, (span - gap * (visible - 1)) / visible);
        for (int i = 0; i < visible; i++) {
            Theme candidate = themes.get(themeScroll + i);
            DiyVanillaButton button = consoleButton(x + i * (buttonWidth + gap), y, buttonWidth, TAB_HEIGHT,
                    candidate.name(), () -> {
                        DiyClientState.setTheme(candidate.id());
                        DiyClientState.save();
                        rebuildWidgets.run();
                    });
            if (candidate.id().equals(Diy.themes().activeId())) select(button);
            addRenderableWidget.apply(button);
        }
    }

    boolean scrollThemes(int direction) {
        int next = Math.clamp(themeScroll + direction, 0, maxThemeScroll);
        if (next == themeScroll) return false;
        themeScroll = next;
        rebuildWidgets.run();
        return true;
    }

    void renderThemes(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int width, int height) {
        Theme active = Diy.themes().active();
        int gap = 8;
        int leftWidth = (int) (width * 0.56);
        int rightWidth = width - leftWidth - gap;

        drawPanel(graphics, theme, "Palette: " + active.name(), x, y, leftWidth, height);
        int columnWidth = (leftWidth - 24) / 2;
        for (int i = 0; i < PALETTE.length; i++) {
            int column = i % 2;
            int rowIndex = i / 2;
            int swatchX = x + 10 + column * (columnWidth + 8);
            int swatchY = y + 24 + rowIndex * 11;
            if (swatchY + 8 > y + height - 8) {
                break;
            }
            ThemeColor color = active.color(PALETTE[i], ThemeColor.TRANSPARENT);
            graphics.fill(swatchX, swatchY, swatchX + 8, swatchY + 8, color.argb());
            graphics.outline(swatchX, swatchY, 8, 8, theme.color(ThemeTokens.BORDER_STRONG).argb());
            DiyRenderer.text(graphics, DiyRenderer.clip(PALETTE[i], columnWidth - 16),
                    swatchX + 13, swatchY, theme.color(ThemeTokens.TEXT).argb());
        }

        int rightX = x + leftWidth + gap;
        drawPanel(graphics, theme, "Selection", rightX, y, rightWidth, height);
        int row = y + 24;
        DiyRenderer.keyValue(graphics, theme, "Id", active.id(), rightX + 8, row, rightWidth - 16);
        row += 11;
        DiyRenderer.keyValue(graphics, theme, "Name", active.name(), rightX + 8, row, rightWidth - 16);
        row += 11;
        DiyRenderer.keyValue(graphics, theme, "Mode", active.dark() ? "dark" : "light", rightX + 8, row, rightWidth - 16);
        row += 11;
        DiyRenderer.keyValue(graphics, theme, "Colors", String.valueOf(active.colors().size()), rightX + 8, row, rightWidth - 16);
        row += 11;
        DiyRenderer.keyValue(graphics, theme, "Metrics", String.valueOf(active.metrics().size()), rightX + 8, row, rightWidth - 16);
    }

    private static DiyVanillaButton consoleButton(int x, int y, int width, int height, String label, Runnable action) {
        return DiyVanillaButton.create(x, y, width, height, Component.literal(label), button -> action.run());
    }

    private static void select(DiyVanillaButton button) {
        button.outlines(DiyOutline.solid(0xFFC9C9C9), DiyOutline.solid(0xFFFFFFFF));
    }

    private static void drawPanel(GuiGraphicsExtractor graphics, Theme theme, String title,
                                  int x, int y, int width, int height) {
        if (width <= 0 || height < 19) return;
        DiyRenderer.tile(graphics, x, y, width, height, theme.color(ThemeTokens.SURFACE).argb(),
                DiyOutline.solid(theme.color(ThemeTokens.BORDER).argb()));
        DiyRenderer.text(graphics, title, x + 8, y + 7, theme.color(ThemeTokens.TEXT).argb());
    }
}
*/
