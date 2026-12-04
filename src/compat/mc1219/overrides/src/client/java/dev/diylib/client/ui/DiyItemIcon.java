package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DiyItemIcon {
    public static void draw(GuiGraphics g, Item item, int x, int y) {
        if (item.builtInRegistryHolder().isBound()) {
            g.renderFakeItem(new ItemStack(item), x, y);
            return;
        }
        var id = BuiltInRegistries.ITEM.getKey(item);
        var texture = ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                "textures/" + (item instanceof BlockItem ? "block/" : "item/") + id.getPath() + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16);
    }

    private DiyItemIcon() {}
}
