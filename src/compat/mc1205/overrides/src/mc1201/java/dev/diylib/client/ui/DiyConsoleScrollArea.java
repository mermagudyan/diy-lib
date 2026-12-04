package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollWidget;
import net.minecraft.network.chat.Component;

abstract class DiyConsoleScrollArea extends AbstractScrollWidget {
    DiyConsoleScrollArea(int x, int y, int width, int height, Component label) {
        super(x, y, width, height, label);
    }

    final int layoutWidth() {
        return Math.max(1, getWidth() - (scrollbarVisible() ? scrollbarWidth() + 3 : 0));
    }

    final int maxScroll() {
        return getMaxScrollAmount();
    }

    @Override
    protected final int getInnerHeight() {
        return pageHeight();
    }

    @Override
    protected final void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        DiyUiLayers.clip(graphics, new DiyUiLayers.Area(getX(), getY(), layoutWidth(), getHeight()), () -> {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(-4, -4, 0);
                renderPage(graphics);
            } finally {
                pose.popPose();
            }
        });
    }

    protected abstract int pageHeight();

    protected abstract void renderPage(GuiGraphics graphics);
}
