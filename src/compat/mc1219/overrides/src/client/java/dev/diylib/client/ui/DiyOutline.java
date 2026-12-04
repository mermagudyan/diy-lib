package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Objects;

@FunctionalInterface
public interface DiyOutline {
    enum Mode { STROKE, UNDERLAY }

    void draw(GuiGraphics graphics, int x, int y, int width, int height);

    default Mode mode() { return Mode.STROKE; }

    static DiyOutline solid(int argb) {
        return (g, x, y, width, height) -> DiyOutline.drawSolid(g, x, y, width, height, argb);
    }

    static void drawSolid(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        if (width <= 0 || height <= 0) return;
        int right = x + width, bottom = y + height;
        graphics.fill(x, y, right, y + 1, color);
        if (height > 1) graphics.fill(x, bottom - 1, right, bottom, color);
        if (height > 2) {
            graphics.fill(x, y + 1, x + 1, bottom - 1, color);
            if (width > 1) graphics.fill(right - 1, y + 1, right, bottom - 1, color);
        }
    }

    static DiyOutline solid(int argb, Mode mode) {
        return switch (mode) {
            case STROKE -> solid(argb);
            case UNDERLAY -> underlay((g, x, y, w, h) -> g.fill(x, y, x + w, y + h, argb));
        };
    }

    static DiyOutline linearGradient(int top, int bottom, Mode mode) {
        DiyOutline fill = (g, x, y, w, h) -> g.fillGradient(x, y, x + w, y + h, top, bottom);
        return switch (mode) {
            case STROKE -> stroke(fill);
            case UNDERLAY -> underlay(fill);
        };
    }

    static DiyOutline underlay(DiyOutline painter) {
        Objects.requireNonNull(painter);
        return new DiyOutline() {
            @Override public Mode mode() { return Mode.UNDERLAY; }

            @Override public void draw(GuiGraphics g, int x, int y, int width, int height) {
                painter.draw(g, x, y, width, height);
            }
        };
    }

    static DiyOutline stroke(DiyOutline painter) {
        Objects.requireNonNull(painter);
        return (g, x, y, width, height) -> {
            if (width <= 0 || height <= 0) return;
            // sample the same gradient on every edge so the corners match
            Runnable surface = () -> painter.draw(g, x, y, width, height);
            if (width <= 2 || height <= 2) {
                surface.run();
                return;
            }
            DiyUiLayers.clip(g, new DiyUiLayers.Area(x, y, width, 1), surface);
            DiyUiLayers.clip(g, new DiyUiLayers.Area(x, y + height - 1, width, 1), surface);
            DiyUiLayers.clip(g, new DiyUiLayers.Area(x, y + 1, 1, height - 2), surface);
            DiyUiLayers.clip(g, new DiyUiLayers.Area(x + width - 1, y + 1, 1, height - 2), surface);
        };
    }

    static DiyOutline monochrome(int color) {
        return gradient(DiyAccent.tone(color, -.18f), DiyAccent.tone(color, .26f));
    }

    static DiyOutline gradient(int first, int second) {
        return (g, x, y, width, height) ->
                DiyAccent.frame(g, x, y, width, height, 1, first, second, System.nanoTime(), 0, 1);
    }
}
