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
        graphics.blitSprite(id, x, y, width, height);
    }

    static void sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height, int tint) {
        tinted(tint, () -> graphics.blitSprite(id, x, y, width, height));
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
