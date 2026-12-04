package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class DiyControlSkin {
    static final Identifier BEDROCK = Identifier.withDefaultNamespace("textures/block/bedrock.png");

    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final Identifier DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");

    private DiyControlSkin() {}

    public static void button(GuiGraphicsExtractor g, int x, int y, int width, int height,
                              boolean active, boolean highlighted, DiyOutline normal, DiyOutline focus) {
        button(g, x, y, width, height, active, highlighted, normal, focus, DiyOutline.Mode.UNDERLAY);
    }

    public static void button(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean active,
                              boolean highlighted, DiyOutline normal, DiyOutline focus, DiyOutline.Mode enchantedMode) {
        if (width <= 0 || height <= 0) return;
        if (!active) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, DISABLED, x, y, width, height);
            enchanted(g, x, y, width, height, enchantedMode);
            long millis = System.nanoTime() / 1_000_000L;
            int light = 0xFFA48AC2, dark = 0xFF604780;
            int top = DiyAccent.mix(light, dark, dev.diylib.theme.DiyColorMath.borderBlend(millis, 0));
            int bottom = DiyAccent.mix(light, dark, dev.diylib.theme.DiyColorMath.borderBlend(millis, .5));
            DiyOutline.linearGradient(top, bottom, DiyOutline.Mode.STROKE).draw(g, x, y, width, height);
            return;
        }
        var outline = highlighted && focus != null ? focus : normal;
        Identifier texture = highlighted && outline == null ? HIGHLIGHTED : BUTTON;
        if (outline != null && outline.mode() == DiyOutline.Mode.UNDERLAY) {
            outline.draw(g, x, y, width, height);
            if (width > 2 && height > 2) {
                DiyUiLayers.clip(g, new DiyUiLayers.Area(x + 1, y + 1, width - 2, height - 2),
                        () -> g.blitSprite(RenderPipelines.GUI_TEXTURED, texture, x, y, width, height));
            }
            return;
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, texture, x, y, width, height);
        if (outline != null) outline.draw(g, x, y, width, height);
    }

    public static void enchanted(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        enchanted(g, x, y, width, height, DiyOutline.Mode.UNDERLAY);
    }

    public static void enchanted(GuiGraphicsExtractor g, int x, int y, int width, int height, DiyOutline.Mode mode) {
        if (width < 2 || height < 2) return;
        // use the same phase for the underlay and texture
        var motion = DiyItemGlint.sample(g);
        switch (mode) {
            case UNDERLAY -> enchantedUnderlay(g, x, y, width, height, motion);
            case STROKE -> DiyOutline.stroke((graphics, left, top, w, h) ->
                    enchantedUnderlay(graphics, left, top, w, h, motion)).draw(g, x, y, width, height);
        }
        motion.draw(g, x, y, width, height, 1, 0xA8FFFFFF);
    }

    private static void enchantedUnderlay(GuiGraphicsExtractor g, int x, int y, int width, int height,
                                          DiyItemGlint motion) {
        g.fillGradient(x, y, x + width, y + height, 0xFF8468A8, 0xFF523F68);
        motion.draw(g, x, y, width, height, 0, 0x2CFFFFFF);
    }

    public static void glint(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        if (width <= 2 || height <= 2) return;
        DiyItemGlint.sample(g).draw(g, x, y, width, height, 1, 0xA8FFFFFF);
    }
}
