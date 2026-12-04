package dev.diylib.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class DiyBlur {
    private DiyBlur() {}

    public static int vanillaRadius() {
        return (int) Math.floor(Minecraft.getInstance().options.getMenuBackgroundBlurriness() * 10);
    }

    public static void fullScreen(GuiGraphics graphics) {
        if (vanillaRadius() > 0) {
            graphics.flush();
            Minecraft.getInstance().gameRenderer.processBlurEffect(0);
            Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        }
    }
}
