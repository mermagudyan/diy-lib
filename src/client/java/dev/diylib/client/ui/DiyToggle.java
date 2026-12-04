package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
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

    public static void drawBox(GuiGraphics g, int x, int y, int width, int height,
                               boolean checked, boolean highlighted, boolean enabled) {
        if (width <= 0 || height <= 0) return;
        if (enabled) g.renderOutline(x, y, width, height, highlighted ? 0xFFFFFFFF : 0xFFA5A5A5);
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
    public void onClick(double x, double y) {
        var event = new MouseButtonEvent(x, y, 0); toggle(); }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        var event = new KeyEvent(keyCode, scanCode, modifiers);
        if (!active || !event.isSelection()) return false;
        toggle();
        return true;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float delta) {
        drawBox(g, getX(), getY(), getWidth(), getHeight(), checked, isHoveredOrFocused(), active);
        if (isHovered()) LegacyCursor.request(active ? org.lwjgl.glfw.GLFW.GLFW_HAND_CURSOR : org.lwjgl.glfw.GLFW.GLFW_ARROW_CURSOR);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
        output.add(NarratedElementType.USAGE, Component.translatable(checked ? "options.on" : "options.off"));
    }
}
