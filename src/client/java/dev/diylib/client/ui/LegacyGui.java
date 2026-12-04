package dev.diylib.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class LegacyGui {
    private LegacyGui() {}

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
                     int width, int height, int textureWidth, int textureHeight) {
        graphics.blit(id, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
                     int width, int height, int textureWidth, int textureHeight, int tint) {
        blit(graphics, id, x, y, u, v, width, height, width, height, textureWidth, textureHeight, tint);
    }

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v, int width, int height,
                     int sourceWidth, int sourceHeight, int textureWidth, int textureHeight, int tint) {
        tinted(tint, () -> graphics.blit(id, x, y, width, height, u, v, sourceWidth, sourceHeight, textureWidth, textureHeight));
    }

    static void sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
        var atlas = net.minecraft.client.gui.components.AbstractWidget.WIDGETS_LOCATION;
        switch (id.getPath()) {
            case "widget/button", "widget/button_highlighted", "widget/button_disabled" -> {
                int sourceY = switch (id.getPath()) {
                    case "widget/button_highlighted" -> 86;
                    case "widget/button_disabled" -> 46;
                    default -> 66;
                };
                graphics.blitNineSliced(atlas, x, y, width, height, 20, 4, 200, 20, 0, sourceY);
            }
            case "widget/slider_handle", "widget/slider_handle_highlighted" -> {
                int sourceY = id.getPath().endsWith("highlighted") ? 86 : 66;
                sliderHandle(graphics, atlas, x, y, width, height, sourceY);
            }
            default -> throw new IllegalArgumentException("Unknown legacy widget sprite " + id);
        }
    }

    static void sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height, int tint) {
        tinted(tint, () -> sprite(graphics, id, x, y, width, height));
    }

    private static void sliderHandle(GuiGraphics graphics, ResourceLocation atlas,
                                      int x, int y, int width, int height, int sourceY) {
        int left = width / 2;
        int right = width - left;
        if (left > 0) graphics.blit(atlas, x, y, left, height, 0f, sourceY, 4, 20, 256, 256);
        graphics.blit(atlas, x + left, y, right, height, 196f, sourceY, 4, 20, 256, 256);
    }

    static void tile(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
        for (int dy = 0; dy < height; dy += 16) for (int dx = 0; dx < width; dx += 16)
            graphics.blit(id, x + dx, y + dy, 0, 0, Math.min(16, width - dx), Math.min(16, height - dy), 16, 16);
    }

    private static void tinted(int tint, Runnable draw) {
        var original = RenderSystem.getShaderColor().clone();
        try {
            RenderSystem.setShaderColor((tint >>> 16 & 255) / 255f, (tint >>> 8 & 255) / 255f,
                    (tint & 255) / 255f, (tint >>> 24) / 255f);
            draw.run();
        } finally {
            RenderSystem.setShaderColor(original[0], original[1], original[2], original[3]);
        }
    }
}
