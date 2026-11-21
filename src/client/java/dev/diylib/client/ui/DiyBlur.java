package dev.diylib.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;

public final class DiyBlur {
    public static final int MAX_RADIUS = GameRenderer.MAX_BLUR_RADIUS;
    private static final ThreadLocal<Integer> REQUEST = ThreadLocal.withInitial(() -> 0);

    private DiyBlur() {}

    public static int vanillaRadius() {
        return Minecraft.getInstance().options.getMenuBackgroundBlurriness();
    }

    public static void fullScreen(GuiGraphicsExtractor graphics, int radius) {
        behind(graphics, new DiyUiLayers.Area(0, 0, graphics.guiWidth(), graphics.guiHeight()), radius);
    }

    public static void behind(GuiGraphicsExtractor graphics, DiyUiLayers.Area area) {
        behind(graphics, area, vanillaRadius());
    }

    public static void behind(GuiGraphicsExtractor graphics, DiyUiLayers.Area area, int radius) {
        if (radius < 0 || radius > MAX_RADIUS) throw new IllegalArgumentException("Blur radius must be in [0, " + MAX_RADIUS + "]");
        if (radius == 0 || area.width() == 0 || area.height() == 0) return;
        graphics.nextStratum();
        int previous = REQUEST.get();
        REQUEST.set(radius);
        try {
            graphics.fill(area.x(), area.y(), area.right(), area.bottom(), 0);
        } finally {
            REQUEST.set(previous);
        }
        graphics.nextStratum();
    }

    public static int pendingRadius() {

        return REQUEST.get();
    }
}
