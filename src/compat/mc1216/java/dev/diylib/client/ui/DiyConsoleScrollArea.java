package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.network.chat.Component;

abstract class DiyConsoleScrollArea extends AbstractScrollArea {
    DiyConsoleScrollArea(int x, int y, int width, int height, Component label) {
        super(x, y, width, height, label);
    }

    final int layoutWidth() {
        return Math.max(1, getWidth() - (scrollbarVisible() ? SCROLLBAR_WIDTH + 3 : 0));
    }

    final int maxScroll() {
        return maxScrollAmount();
    }

    @Override
    protected final int contentHeight() {
        return pageHeight();
    }

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        return updateScrolling(x, y, button);
    }

    @Override
    protected final void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        refreshScrollAmount();
        DiyUiLayers.clip(graphics, new DiyUiLayers.Area(getX(), getY(), layoutWidth(), getHeight()), () -> {
            var pose = graphics.pose();
            pose.pushMatrix();
            try {
                pose.translate(0, -(int) scrollAmount());
                renderPage(graphics);
            } finally {
                pose.popMatrix();
            }
        });
        renderScrollbar(graphics);
    }

    protected abstract int pageHeight();

    protected abstract void renderPage(GuiGraphics graphics);
}
