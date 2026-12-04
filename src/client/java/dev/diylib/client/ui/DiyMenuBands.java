package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;

public final class DiyMenuBands {
    public static void draw(GuiGraphics g, int width, int height, int header, int footer) {
        g.fill(0, header, width, footer, 0x33000000);
        g.fillGradient(0, header - 2, width, header, 0x4AFFFFFF, 0x16000000);
        g.fillGradient(0, footer, width, footer + 2, 0x16000000, 0x4AFFFFFF);
    }
    private DiyMenuBands() {}
}
