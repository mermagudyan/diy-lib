package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import dev.diylib.client.DiyClientPlatform;
import net.minecraft.resources.ResourceLocation;

record DiyItemGlint(float texelsX, float texelsY, float angle, float u, float v) {
    private static final int UV_UNITS = 128;
    private static final float ITEM_PIXELS = 16;
    private static final ResourceLocation GLINT = ResourceLocation.withDefaultNamespace("textures/misc/enchanted_glint_item.png");

    static DiyItemGlint sample(GuiGraphics graphics) {
        var matrix = DiyClientPlatform.glintMatrix();
        var sprite = net.minecraft.client.Minecraft.getInstance().getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).apply(ResourceLocation.withDefaultNamespace("item/diamond_sword"));
        float scale = (float) Math.hypot(matrix.m00(), matrix.m01()) * UV_UNITS / ITEM_PIXELS;
        float u = (matrix.m00() * sprite.getU0() + matrix.m10() * sprite.getV0() + matrix.m30()) * UV_UNITS;
        float v = (matrix.m01() * sprite.getU0() + matrix.m11() * sprite.getV0() + matrix.m31()) * UV_UNITS;
        // use the sword icon's atlas density to match its motion per gui pixel
        return new DiyItemGlint(scale * (sprite.getU1() - sprite.getU0()),
                scale * (sprite.getV1() - sprite.getV0()),
                (float) Math.atan2(matrix.m01(), matrix.m00()), u, v);
    }

    void draw(GuiGraphics graphics, int x, int y, int width, int height, int inset, int color) {
        if (width <= inset * 2 || height <= inset * 2) return;
        int extent = (int) Math.ceil(Math.hypot(width * texelsX, height * texelsY)) + 1;
        graphics.enableScissor(x + inset, y + inset, x + width - inset, y + height - inset);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            // draw in texture space and let the scissor define the button shape
            pose.translate(x, y, 0);
            pose.scale(1 / texelsX, 1 / texelsY, 1);
            pose.mulPose(com.mojang.math.Axis.ZP.rotation(-angle));
            LegacyGui.blit(graphics, GLINT,
                    -extent, -extent, u - extent, v - extent, extent * 2, extent * 2, UV_UNITS, UV_UNITS, color);
        } finally {
            pose.popPose();
            graphics.disableScissor();
        }
    }
}
