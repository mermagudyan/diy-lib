package dev.diylib.client.ui;

import dev.diylib.client.mixin.ScreenAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class DiyLegacyScreen extends Screen {
    protected DiyLegacyScreen(Component title) {
        super(title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.flush();
        drawForeground(graphics, mouseX, mouseY, delta);
    }

    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics);
    }

    protected void drawForeground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        drawWidgets(graphics, mouseX, mouseY, delta);
    }

    protected final void drawWidgets(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.flush();
        for (var renderable : ((ScreenAccessor)this).diy$getRenderables()) {
            renderable.render(graphics, mouseX, mouseY, delta);
        }
        graphics.flush();
    }
}
