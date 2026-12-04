package dev.diylib.client.ui;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class LegacyGui {
    private LegacyGui() {}

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
                     int width, int height, int textureWidth, int textureHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
                     int width, int height, int textureWidth, int textureHeight, int tint) {
        blit(graphics, id, x, y, u, v, width, height, width, height, textureWidth, textureHeight, tint);
    }

    static void blit(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v, int width, int height,
                     int sourceWidth, int sourceHeight, int textureWidth, int textureHeight, int tint) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, width, height, sourceWidth, sourceHeight, textureWidth, textureHeight, tint);
    }

    static void sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, width, height);
    }

    static void sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height, int tint) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, width, height, tint);
    }

    static void tile(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
        for (int dy = 0; dy < height; dy += 16) for (int dx = 0; dx < width; dx += 16)
            graphics.blit(RenderPipelines.GUI_TEXTURED, id, x + dx, y + dy, 0, 0, Math.min(16, width - dx), Math.min(16, height - dy), 16, 16);
    }
}
