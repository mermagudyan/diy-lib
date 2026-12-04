package dev.diylib.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import java.io.IOException;

public final class DiyBlur {
    private static final ResourceLocation SHADER = new ResourceLocation("shaders/post/blur.json");
    private static PostChain effect;
    private static int width;
    private static int height;
    private static boolean unavailable;

    private DiyBlur() {}

    public static int vanillaRadius() {
        return unavailable ? 0 : 4;
    }

    public static void fullScreen(GuiGraphics graphics) {
        if (unavailable) return;
        var client = Minecraft.getInstance();
        var target = client.getMainRenderTarget();
        graphics.flush();
        if (effect == null) {
            try {
                effect = new PostChain(client.getTextureManager(), client.getResourceManager(), target, SHADER);
            } catch (IOException | com.google.gson.JsonParseException error) {
                unavailable = true;
                org.slf4j.LoggerFactory.getLogger(DiyBlur.class).warn("Could not load the legacy menu blur", error);
                return;
            }
        }
        if (target.width != width || target.height != height) {
            width = target.width;
            height = target.height;
            effect.resize(width, height);
        }
        try {
            effect.process(client.getFrameTime());
        } finally {
            target.bindWrite(false);
        }
    }

    public static void reset() {
        if (effect != null) effect.close();
        effect = null;
        width = 0;
        height = 0;
        unavailable = false;
    }
}
