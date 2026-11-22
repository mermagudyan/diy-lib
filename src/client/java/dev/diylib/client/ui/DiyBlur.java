package dev.diylib.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DiyBlur {
    private DiyBlur() {}

    public static int vanillaRadius() {
        return Minecraft.getInstance().options.getMenuBackgroundBlurriness();
    }

    public static void fullScreen(GuiGraphicsExtractor graphics) {
        if (vanillaRadius() > 0) graphics.blurBeforeThisStratum();
    }
}
