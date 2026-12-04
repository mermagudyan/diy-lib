package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public final class DiyMenuBands {
    public static void draw(GuiGraphics g, int width, int height, int header, int footer) {
        g.fill(0, header, width, footer, 0x33000000);
        LegacyGui.blit(g, Screen.HEADER_SEPARATOR, 0, header - 2,
                0, 0, width, 2, 32, 2);
        LegacyGui.blit(g, Screen.FOOTER_SEPARATOR, 0, footer,
                0, 0, width, 2, 32, 2);
    }
    private DiyMenuBands() {}
}
