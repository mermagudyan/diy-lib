package dev.diylib.client;

import dev.diylib.client.mixin.PanoramaRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.joml.Matrix4f;

public final class DiyClientPlatform {
    private DiyClientPlatform() {}

    public static Screen screen(Minecraft client) { return client.screen; }

    public static float panoramaBearing(Minecraft client) {
        return ((PanoramaRendererAccessor) client.gameRenderer.getPanorama()).diy$getSpin();
    }

    public static Matrix4f glintMatrix() { return TextureTransform.GLINT_TEXTURING.getMatrix(); }

    public static TabNavigationBar navigation(TabManager manager, int width, Tab... tabs) {
        var bar = TabNavigationBar.builder(manager, width).addTabs(tabs).build();
        bar.arrangeElements();
        return bar;
    }
}
