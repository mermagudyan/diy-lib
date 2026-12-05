package dev.diylib.client.ui;

import dev.diylib.Diy;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class DiyScreen extends Screen {
    protected DiyScreen(String title) {
        super(Component.literal(title));
    }

    protected Theme theme() {
        return Diy.themes().active();
    }

    protected int color(String token) {
        return theme().color(token).argb();
    }

    protected int muted() {
        return color(ThemeTokens.TEXT_MUTED);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        Theme theme = theme();
        graphics.fill(0, 0, width, height, theme.color(ThemeTokens.BACKDROP).argb());
    }

    protected void extractPanoramaBackdrop(GuiGraphicsExtractor graphics, float partialTick) {
        extractPanorama(graphics);
        graphics.fill(0, 0, width, height, 0x3A1C1C1C);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    protected void drawTitle(GuiGraphicsExtractor graphics, String subtitle) {
        Theme theme = theme();
        graphics.text(DiyRenderer.font(), DiyAccent.heading(title.getString()), 16, 14, 0xFFFFFFFF, true);
        DiyRenderer.text(graphics, subtitle, 16 + DiyRenderer.font().width(title.getString()) + 8, 15, muted());
        graphics.fill(16, 29, width - 16, 30, theme.color(ThemeTokens.BORDER).argb());
    }
}
