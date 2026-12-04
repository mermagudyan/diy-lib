package dev.diylib.client;

import dev.diylib.client.mixin.PanoramaRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.Util;
import org.joml.Matrix4f;

public final class DiyClientPlatform {
    private DiyClientPlatform() {}

    public static Screen screen(Minecraft client) { return client.screen; }

    public static float panoramaBearing(Minecraft client) {
        return ((PanoramaRendererAccessor) dev.diylib.client.mixin.ScreenAccessor.diy$getPanorama()).diy$getSpin();
    }

    public static Matrix4f glintMatrix() {
        long time = (long) (Util.getMillis() * Minecraft.getInstance().options.glintSpeed().get() * 8);
        return new Matrix4f().translation(-(time % 110000) / 110000f, (time % 30000) / 30000f, 0)
                .rotateZ((float) (Math.PI / 18)).scale(8);
    }

    public static TabNavigationBar navigation(TabManager manager, int width, Tab... tabs) {
        var bar = TabNavigationBar.builder(manager, width).addTabs(tabs).build();
        bar.arrangeElements();
        return bar;
    }
}
