package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class DiySliderTrack {
    static void cursor(GuiGraphics graphics, boolean hovered, boolean movable, boolean dragging) {
        if (hovered) LegacyCursor.request(movable ? dragging ? GLFW.GLFW_HRESIZE_CURSOR : GLFW.GLFW_HAND_CURSOR : GLFW.GLFW_ARROW_CURSOR);
    }

    static void verticalCursor(GuiGraphics graphics, boolean hovered, boolean dragging) {
        if (hovered || dragging) LegacyCursor.request(dragging ? GLFW.GLFW_VRESIZE_CURSOR : GLFW.GLFW_HAND_CURSOR);
    }

    public enum HandleStyle { VANILLA, ENCHANTED, BEDROCK }
    private static final ResourceLocation HANDLE = new ResourceLocation("minecraft", "widget/slider_handle");
    private static final ResourceLocation HIGHLIGHT = new ResourceLocation("minecraft", "widget/slider_handle_highlighted");

    private DiySliderTrack() {}

    public static int position(int x, int width, double fraction) {
        int inset = Math.min(4, width / 2);
        return x + inset + (int) Math.round(Math.max(0, width - 2 * inset) * DiyMath.clamp(fraction, 0, 1));
    }

    public static double fraction(int x, int width, double pointer) {
        int left = position(x, width, 0);
        return DiyMath.clamp((pointer - left) / Math.max(1, position(x, width, 1) - left), 0, 1);
    }

    public static void draw(GuiGraphics g, Font font, int x, int y, int width, int height,
                            double value, Component label, boolean hovered, boolean enabled, HandleStyle style) {
        line(g, x, y, width, height, 0, value, enabled);
        int center = position(x, width, value);
        handle(g, center, y, width, height, hovered, enabled, style);
        int half = font.width(label) / 2;
        int labelX = DiyMath.clamp(center, x + Math.min(half, width / 2), x + Math.max(width - half, width / 2));
        g.drawCenteredString(font, label, labelX, y - font.lineHeight - 2,
                enabled ? 0xFFFFFFFF : 0xFF969696);
    }

    public static void line(GuiGraphics g, int x, int y, int width, int height,
                            double first, double last, boolean enabled) {
        int middle = y + height / 2;
        g.fill(position(x, width, 0), middle - 2, position(x, width, 1), middle + 2, 0xFF414141);
        g.fill(position(x, width, first), middle - 2, position(x, width, last), middle + 2,
                enabled ? 0xFFB5B5B5 : 0xFF777777);
    }

    public static void handle(GuiGraphics g, int center, int y, int width, int height,
                              boolean hovered, boolean enabled, HandleStyle style) {
        int handleWidth = Math.min(8, width);
        if (handleWidth <= 0 || height <= 0) return;
        int x = center - handleWidth / 2;
        if (style == HandleStyle.BEDROCK) {
            int tint = enabled ? 0xFFFFFFFF : 0xFF777777;
            LegacyGui.blit(g, DiyControlSkin.BEDROCK, x, y, 3, 0,
                    handleWidth, height, Math.min(8, handleWidth), 16, 16, 16, tint);
        } else {
            LegacyGui.sprite(g, hovered ? HIGHLIGHT : HANDLE,
                    x, y, handleWidth, height, enabled ? 0xFFFFFFFF : 0xFF777777);
            if (!enabled || style == HandleStyle.ENCHANTED) DiyControlSkin.enchanted(g, x, y, handleWidth, height);
        }
        if (style == HandleStyle.BEDROCK) g.renderOutline(x, y, handleWidth, height, 0xFF222222);
    }
}
