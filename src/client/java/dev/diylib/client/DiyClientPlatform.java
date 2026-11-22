package dev.diylib.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.state.GameRenderState;
import org.joml.Matrix4f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class DiyClientPlatform {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();
    private static final MethodHandle GUI_SCREEN = optional(Gui.class, "screen", Screen.class);
    private static final MethodHandle SCREEN = GUI_SCREEN == null ? screenField() : GUI_SCREEN;
    private static final MethodHandle GLINT = method(TextureTransform.class,
            Matrix4f.class, "createMatrix", "getMatrix");
    private static final MethodHandle RENDER_STATE = method(GameRenderer.class, GameRenderState.class,
            "gameRenderState", "getGameRenderState");

    private DiyClientPlatform() {}

    public static Screen screen(Minecraft client) {
        try {
            return (Screen) SCREEN.invoke(GUI_SCREEN == null ? client : client.gui);
        } catch (RuntimeException | Error error) {
            throw error;
        } catch (Throwable error) {
            throw new IllegalStateException(error);
        }
    }

    public static float panoramaBearing(Minecraft client) {
        try {
            var state = (GameRenderState) RENDER_STATE.invokeExact(client.gameRenderer);
            var panorama = state.guiRenderState.panoramaRenderState;
            return panorama == null ? 0 : panorama.spin();
        } catch (RuntimeException | Error error) {
            throw error;
        } catch (Throwable error) {
            throw new IllegalStateException(error);
        }
    }

    public static Matrix4f glintMatrix() {
        try {
            return (Matrix4f) GLINT.invokeExact(TextureTransform.GLINT_TEXTURING);
        } catch (RuntimeException | Error error) {
            throw error;
        } catch (Throwable error) {
            throw new IllegalStateException(error);
        }
    }

    public static TabNavigationBar navigation(TabManager manager, int width, Tab... tabs) {
        try {
            boolean menuBar = GUI_SCREEN != null;
            Class<?> type = menuBar ? Class.forName("net.minecraft.client.gui.components.tabs.MenuTabBar") : TabNavigationBar.class;
            Object builder = type.getMethod("builder", TabManager.class, int.class).invoke(null, manager, width);
            builder.getClass().getMethod("addTabs", Tab[].class).invoke(builder, (Object) tabs);
            var bar = (TabNavigationBar) builder.getClass().getMethod("build").invoke(builder);
            if (menuBar) type.getMethod("arrangeElements", int.class).invoke(bar, width);
            else type.getMethod("arrangeElements").invoke(bar);
            return bar;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not create the Minecraft tab bar", error);
        }
    }

    private static MethodHandle optional(Class<?> owner, String name, Class<?> result) {
        try {
            return LOOKUP.findVirtual(owner, name, MethodType.methodType(result));
        } catch (NoSuchMethodException missing) {
            return null;
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }

    private static MethodHandle method(Class<?> owner, Class<?> result, String current, String previous) {
        MethodHandle handle = optional(owner, current, result);
        if (handle == null) handle = optional(owner, previous, result);
        if (handle == null) throw new IllegalStateException("No compatible " + current + " in " + owner.getName());
        return handle;
    }

    private static MethodHandle screenField() {
        try {
            return LOOKUP.findGetter(Minecraft.class, "screen", Screen.class);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not access the Minecraft screen", error);
        }
    }
}
