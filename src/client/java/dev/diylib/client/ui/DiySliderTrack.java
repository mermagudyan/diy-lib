package dev.diylib.client.ui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class DiySliderTrack {
    static void cursor(GuiGraphicsExtractor graphics, boolean hovered, boolean movable, boolean dragging) {
        if (hovered) graphics.requestCursor(cursor(movable, dragging, CursorTypes.RESIZE_EW));
    }

    static void verticalCursor(GuiGraphicsExtractor graphics, boolean hovered, boolean dragging) {
        if (hovered || dragging) graphics.requestCursor(cursor(true, dragging, CursorTypes.RESIZE_NS));
    }

    private static CursorType cursor(boolean movable, boolean dragging, CursorType dragCursor) {
        return !movable ? CursorTypes.NOT_ALLOWED : dragging ? dragCursor : CursorTypes.POINTING_HAND;
    }
    public enum HandleStyle { VANILLA, ENCHANTED, BEDROCK }
    private static final Identifier HANDLE = Identifier.withDefaultNamespace("widget/slider_handle");
    private static final Identifier HIGHLIGHT = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");

    private DiySliderTrack() {}

    public static int position(int x, int width, double fraction) {
        int inset = Math.min(4, width / 2);
        return x + inset + (int) Math.round(Math.max(0, width - 2 * inset) * Math.clamp(fraction, 0, 1));
    }

    public static double fraction(int x, int width, double pointer) {
        int left = position(x, width, 0);
        return Math.clamp((pointer - left) / Math.max(1, position(x, width, 1) - left), 0, 1);
    }

    public static void draw(GuiGraphicsExtractor g, Font font, int x, int y, int width, int height,
                            double value, Component label, boolean hovered, boolean enabled, HandleStyle style) {
        line(g, x, y, width, height, 0, value, enabled);
        int center = position(x, width, value);
        handle(g, center, y, width, height, hovered, enabled, style);
        int half = font.width(label) / 2;
        int labelX = Math.clamp(center, x + Math.min(half, width / 2), x + Math.max(width - half, width / 2));
        g.centeredText(font, label, labelX, y - font.lineHeight - 2,
                enabled ? 0xFFFFFFFF : 0xFF969696);
    }

    public static void line(GuiGraphicsExtractor g, int x, int y, int width, int height,
                            double first, double last, boolean enabled) {
        int middle = y + height / 2;
        g.fill(position(x, width, 0), middle - 2, position(x, width, 1), middle + 2, 0xFF414141);
        g.fill(position(x, width, first), middle - 2, position(x, width, last), middle + 2,
                enabled ? 0xFFB5B5B5 : 0xFF777777);
    }

    public static void handle(GuiGraphicsExtractor g, int center, int y, int width, int height,
                              boolean hovered, boolean enabled, HandleStyle style) {
        int handleWidth = Math.min(8, width);
        if (handleWidth <= 0 || height <= 0) return;
        int x = center - handleWidth / 2;
        if (style == HandleStyle.BEDROCK) {
            int tint = enabled ? 0xFFFFFFFF : 0xFF777777;
            g.blit(RenderPipelines.GUI_TEXTURED, DiyControlSkin.BEDROCK, x, y, 3, 0,
                    handleWidth, height, Math.min(8, handleWidth), 16, 16, 16, tint);
        } else {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, hovered ? HIGHLIGHT : HANDLE,
                    x, y, handleWidth, height, enabled ? 0xFFFFFFFF : 0xFF777777);
            if (!enabled || style == HandleStyle.ENCHANTED) DiyControlSkin.enchanted(g, x, y, handleWidth, height);
        }
        if (style == HandleStyle.BEDROCK) g.outline(x, y, handleWidth, height, 0xFF222222);
    }
}
