package dev.diylib.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import dev.diylib.client.mixin.GuiGraphicsInvoker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.concurrent.ThreadLocalRandom;

public enum DiyBlockPanel {
    STONE("stone", "coal_ore", "iron_ore", "copper_ore", "gold_ore", "diamond_ore"),
    DEEPSLATE("deepslate", "deepslate_iron_ore", "deepslate_gold_ore", "deepslate_diamond_ore", "deepslate_redstone_ore"),
    NETHERRACK("netherrack", "nether_quartz_ore", "nether_gold_ore", "ancient_debris_top"),
    DIRT("dirt"),
    GRAVEL("gravel"),
    SANDSTONE("sandstone"),
    TUFF("tuff"),
    QUARTZ("quartz_block_side"),
    DIAMOND("diamond_block"),
    PRISMARINE("prismarine");

    private static final int[] PRISMARINE_FRAMES = {0, 1, 0, 2, 0, 3, 0, 1, 2, 1, 3, 1, 0, 2, 1, 2, 3, 2, 0, 3, 1, 3};
    private static final DiyBlockPanel[] SOLIDS = {STONE, DEEPSLATE, NETHERRACK, GRAVEL, SANDSTONE, TUFF, QUARTZ, DIAMOND};

    private final Identifier texture;
    private final Identifier[] ores;

    DiyBlockPanel(String block, String... ores) {
        texture = texture(block);
        this.ores = java.util.Arrays.stream(ores).map(DiyBlockPanel::texture).toArray(Identifier[]::new);
    }

    public static DiyBlockPanel random() {
        return SOLIDS[ThreadLocalRandom.current().nextInt(SOLIDS.length)];
    }

    public static DiyBlockPanel history() {
        var skins = values();
        return skins[ThreadLocalRandom.current().nextInt(skins.length)];
    }

    private static Identifier texture(String name) {
        return Identifier.withDefaultNamespace("textures/block/" + name + ".png");
    }

    public void draw(GuiGraphics g, int x, int y, int width, int height, long seed) {
        if (width <= 0 || height <= 0) return;
        var area = new DiyUiLayers.Area(x, y, width, height);
        if (this == PRISMARINE) {
            DiyUiLayers.clip(g, area, () -> drawPrismarine(g, area));
            return;
        }

        var block = Minecraft.getInstance().getTextureManager().getTexture(texture);
        var sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
        ((GuiGraphicsInvoker) g).diy$submitBlit(RenderPipelines.GUI_TEXTURED, block.getTextureView(), sampler,
                x, y, area.right(), area.bottom(), 0, width / 16f, 0, height / 16f, 0xFFFFFFFF);
        if (ores.length == 0) return;

        DiyUiLayers.clip(g, area, () -> {
            for (int dy = 0; dy < height; dy += 16) for (int dx = 0; dx < width; dx += 16) {
                long hash = seed + dx * 37799L + dy * 74197L;
                hash = (hash ^ hash >>> 16) * 0x45d9f3bL;
                if (Math.floorMod(hash, 47) != 0) continue;
                Identifier ore = ores[Math.floorMod(hash >>> 16, ores.length)];
                g.blit(RenderPipelines.GUI_TEXTURED, ore, x + dx, y + dy, 0, 0, 16, 16, 16, 16);
            }
        });
    }

    private void drawPrismarine(GuiGraphics graphics, DiyUiLayers.Area area) {
        long now = System.currentTimeMillis();
        int frame = (int) ((now / 5000) % PRISMARINE_FRAMES.length);
        int next = PRISMARINE_FRAMES[(frame + 1) % PRISMARINE_FRAMES.length];
        int tint = (Math.round(255 * (now % 5000) / 5000f) << 24) | 0xFFFFFF;
        for (int y = area.y(); y < area.bottom(); y += 16) for (int x = area.x(); x < area.right(); x += 16) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 16 * PRISMARINE_FRAMES[frame], 16, 16, 16, 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 16 * next, 16, 16, 16, 64, tint);
        }
    }

    public DiyModal.Panel modal(int first, int last, java.util.function.IntSupplier overlay) {
        return (graphics, x, y, width, height) -> {
            panel(graphics, this, x, y, width, height, first, last);
            graphics.fill(x, y, x + width, y + height, overlay.getAsInt());
        };
    }

    public static void panel(GuiGraphics g, DiyBlockPanel skin, int x, int y, int width, int height, int a, int b) {
        skin.draw(g, x, y, width, height, skin.ordinal() * 17L);
        g.fill(x, y, x + width, y + height, skin == PRISMARINE ? 0x9A102422 : 0xBC171712);
        DiyAccent.frame(g, x - 1, y - 1, width + 2, height + 2, 1,
                a, b, System.nanoTime(), skin.ordinal(), 1);
    }
}
