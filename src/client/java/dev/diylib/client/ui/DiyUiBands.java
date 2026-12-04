package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import net.minecraft.client.gui.GuiGraphics;

public record DiyUiBands(int width, int height, int header, int footer) {
    @FunctionalInterface
    public interface Painter {
        void draw(GuiGraphics graphics, DiyUiLayers.Area area);
    }

    public DiyUiBands {
        width = Math.max(0, width);
        height = Math.max(0, height);
        header = DiyMath.clamp(header, 0, height);
        footer = DiyMath.clamp(footer, header, height);
    }

    public DiyUiLayers.Area content() {
        return new DiyUiLayers.Area(0, header, width, footer - header);
    }

    public void clipContent(GuiGraphics graphics, Runnable draw) {
        DiyUiLayers.clip(graphics, content(), draw);
    }

    public void add(DiyUiLayers layers, DiyUiLayers.Plane plane, int headerPriority, int footerPriority,
                    Painter headerPainter, Painter footerPainter) {
        var top = new DiyUiLayers.Area(0, 0, width, header);
        var bottom = new DiyUiLayers.Area(0, footer, width, height - footer);
        layers.add(plane, headerPriority, (g, x, y, tick) -> DiyUiLayers.clip(g, top, () -> headerPainter.draw(g, top)));
        layers.add(plane, footerPriority, (g, x, y, tick) -> DiyUiLayers.clip(g, bottom, () -> footerPainter.draw(g, bottom)));
    }
}
