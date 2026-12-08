package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class DiyToggle extends AbstractWidget {
    private boolean checked;
    private final Consumer<Boolean> change;

    public DiyToggle(int x, int y, int width, int height, Component label, boolean checked, Consumer<Boolean> change) {
        super(x, y, width, height, label);
        this.checked = checked;
        this.change = change;
    }

    public boolean checked() { return checked; }

    public void setChecked(boolean checked) { this.checked = checked; }

    public static void drawBox(GuiGraphicsExtractor g, int x, int y, int width, int height,
                               boolean checked, boolean highlighted, boolean enabled) {
        if (width <= 0 || height <= 0) return;
        if (enabled) g.outline(x, y, width, height, highlighted ? 0xFFFFFFFF : 0xFFA5A5A5);
        else DiyControlSkin.enchanted(g, x, y, width, height);
        int inset = Math.max(2, Math.min(width, height) / 4);
        if (checked && width > inset * 2 && height > inset * 2) {
            g.fill(x + inset, y + inset, x + width - inset, y + height - inset,
                    enabled ? 0xFFE6E6E6 : 0xFF929292);
        }
    }

    private void toggle() {
        if (active) {
            checked = !checked;
            change.accept(checked);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) { toggle(); }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!active || !event.isSelection()) return false;
        toggle();
        return true;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        int mx = g.mouseX();
        int my = g.mouseY();
        float delta = g.partialTicks();
        drawBox(g, getX(), getY(), getWidth(), getHeight(), checked, isHighlighted(), active);
        handleCursor(g);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        output.add(NarratedElementType.USAGE, Component.translatable(checked ? "options.on" : "options.off"));
    }
}
