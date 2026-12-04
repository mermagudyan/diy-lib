package dev.diylib.client.ui;

import dev.diylib.theme.ThemeTokens;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class DiyButton extends AbstractWidget {
    private final Runnable action;
    private boolean selected;
    private DiyOutline normal, focus;

    public DiyButton(int x, int y, int width, int height, String label, Runnable action) {
        super(x, y, width, height, Component.literal(label));
        this.action = action;
    }

    public static DiyButton of(int x, int y, int width, int height, String label, Runnable action) {
        return new DiyButton(x, y, width, height, label, action);
    }

    public DiyButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public DiyButton compact(boolean compact) {
        this.normal = compact ? DiyOutline.solid(0xFF646464) : null;
        return this;
    }

    public DiyButton outlines(DiyOutline normal, DiyOutline focus) {
        this.normal = normal;
        this.focus = focus;
        return this;
    }

    public boolean isSelected() {
        return selected;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var theme = DiyRenderer.theme();
        DiyOutline outline = selected && normal == null ? DiyOutline.solid(theme.color(ThemeTokens.ACCENT).argb()) : normal;
        DiyControlSkin.button(graphics, getX(), getY(), getWidth(), getHeight(), active, isHoveredOrFocused(), outline, focus);
        int foreground = theme.color(active ? ThemeTokens.TEXT : ThemeTokens.TEXT_MUTED).argb();
        Font font = DiyRenderer.font();
        String label = DiyRenderer.clip(getMessage().getString(), getWidth() - 8);
        int textX = getX() + (getWidth() - font.width(label)) / 2;
        int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
        graphics.drawString(font, label, textX, textY, foreground, false);
        if (isHovered()) LegacyCursor.request(active ? org.lwjgl.glfw.GLFW.GLFW_HAND_CURSOR : org.lwjgl.glfw.GLFW.GLFW_ARROW_CURSOR);
    }

    @Override
    public void onClick(double x, double y) {
        var event = new MouseButtonEvent(x, y, 0);
        if (active) {
            playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
            action.run();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        var event = new KeyEvent(keyCode, scanCode, modifiers);
        if (!active) {
            return false;
        }
        int key = event.key();
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER
                || key == InputConstants.KEY_SPACE) {
            playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
            action.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}
