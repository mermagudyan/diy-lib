package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import dev.diylib.api.Scrollbar;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.function.IntPredicate;

final class DiyMenuRows {
    @FunctionalInterface
    interface RowContent {
        void draw(GuiGraphics graphics, int row, int x, int y, int width, int textColor);
    }

    private static final int BAR = 4;
    private static final int PAD = 6;

    private int x, y, width, height, rowHeight, count;
    private int scroll;
    private double grab = -1;

    void bounds(int x, int y, int width, int height, int rowHeight, int count) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.rowHeight = rowHeight;
        this.count = count;
        scrollTo(scroll);
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    int rowAt(double mx, double my) {
        if (!contains(mx, my) || inScrollbar(mx)) {
            return -1;
        }
        int row = ((int) (my - y) + scroll) / rowHeight;
        return row < count ? row : -1;
    }

    void reset() {
        scroll = 0;
        release();
    }

    void reveal(int row) {
        if (row >= 0) {
            scrollTo(Math.min(row * rowHeight, Math.max(scroll, (row + 1) * rowHeight - height)));
        }
    }

    void scroll(double amount) {
        scrollTo(scroll - (int) Math.round(amount * rowHeight));
    }

    boolean scrollbarHit(double mx, double my) {
        return contains(mx, my) && inScrollbar(mx);
    }

    void beginDrag(double my) {
        grab = my - thumbTop();
        if (grab < 0 || grab >= thumbHeight()) {
            grab = thumbHeight() / 2.0;
            drag(my);
        }
    }

    boolean drag(double my) {
        if (!dragging()) {
            return false;
        }
        int travel = height - thumbHeight();
        if (travel > 0) {
            scrollTo((int) Math.round((my - y - grab) * maxScroll() / travel));
        }
        return true;
    }

    boolean release() {
        boolean wasDragging = dragging();
        grab = -1;
        return wasDragging;
    }

    boolean dragging() {
        return grab >= 0;
    }

    void draw(GuiGraphics graphics, int mx, int my, int selected, int focused,
              RowContent content, IntPredicate enabled, float scrollbarAlpha) {
        draw(graphics, mx, my, selected, focused, content, enabled, scrollbarAlpha, null);
        if (width > 0 && height > 0)
            graphics.renderOutline(x, y, width, height, DiyRenderer.theme().color(ThemeTokens.BORDER_STRONG).argb());
    }

    void draw(GuiGraphics graphics, int mx, int my, int selected, int focused,
              RowContent content, IntPredicate enabled, float scrollbarAlpha, DiyUiLayers.Area mask) {
        if (width <= 0 || height <= 0) {
            return;
        }
        Theme theme = DiyRenderer.theme();
        int contentWidth = width - (scrollable() ? BAR : 0);
        int hovered = rowAt(mx, my);
        graphics.fill(x, y, x + width, y + height, theme.color(ThemeTokens.SURFACE).argb());
        graphics.enableScissor(x, y, x + width, y + height);
        int topLimit = mask == null ? y : mask.y();
        int bottomLimit = mask == null ? y + height : mask.y() + mask.height();
        for (int row = (scroll + topLimit - y) / rowHeight; row < count; row++) {
            int top = y + row * rowHeight - scroll;
            if (top >= bottomLimit) {
                break;
            }
            boolean available = enabled.test(row);
            boolean highlighted = available && (row == hovered || row == focused);
            if (row == selected || highlighted) {
                String token = highlighted ? ThemeTokens.SURFACE_HOVER : ThemeTokens.SURFACE_ACTIVE;
                graphics.fill(x + 1, top, x + contentWidth, top + rowHeight, theme.color(token).argb());
            }
            if (row == selected || row == focused) {
                graphics.fill(x + 1, top + 3, x + 3, top + rowHeight - 3,
                        theme.color(ThemeTokens.ACCENT).argb());
            }
            int textColor = theme.color(available ? ThemeTokens.TEXT : ThemeTokens.TEXT_MUTED).argb();
            content.draw(graphics, row, x + PAD, top, contentWidth - 2 * PAD, textColor);
        }
        if (scrollable() && scrollbarAlpha > 0) {
            int thumb = thumbTop();
            boolean insideMask = mask == null || mask.contains(mx, my);
            DiySliderTrack.verticalCursor(graphics, insideMask && scrollbarHit(mx, my), dragging());
            graphics.fill(x + width - BAR, y, x + width, y + height, theme.color(ThemeTokens.SURFACE_ALT).argb());
            graphics.fill(x + width - BAR, thumb, x + width - 1, thumb + thumbHeight(),
                    theme.color(ThemeTokens.BORDER_STRONG).withAlpha(Math.min(1, scrollbarAlpha)).argb());
        }
        graphics.disableScissor();
    }

    static void drawLabel(GuiGraphics graphics, Font font, Component label,
                          int x, int y, int width, int color) {
        if (width > 0) {
            graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(label, width)),
                    x, y, color, false);
        }
    }

    private boolean inScrollbar(double mx) {
        return scrollable() && mx >= x + width - BAR;
    }

    private boolean scrollable() {
        return maxScroll() > 0;
    }

    private int maxScroll() {
        return Scrollbar.overflow(height, count * rowHeight);
    }

    private void scrollTo(int value) {
        scroll = DiyMath.clamp(value, 0, maxScroll());
    }

    private int thumbHeight() {
        return Scrollbar.thumbHeight(height, count * rowHeight, 8);
    }

    private int thumbTop() {
        return y + Scrollbar.thumbOffset(height, count * rowHeight, 8, scroll);
    }
}
