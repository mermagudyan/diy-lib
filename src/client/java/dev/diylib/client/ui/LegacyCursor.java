package dev.diylib.client.ui;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

public final class LegacyCursor {
    private static final Map<Integer, Long> cursors = new HashMap<>();
    private static int requested;
    private static int applied;

    private LegacyCursor() {}

    public static void request(int shape) { requested = shape; }

    public static void finishFrame() {
        if (requested != applied) {
            long cursor = requested == 0 ? 0L : cursors.computeIfAbsent(requested, GLFW::glfwCreateStandardCursor);
            GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), cursor);
            applied = requested;
        }
        requested = 0;
    }

    public static void close() {
        if (applied != 0) GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), 0);
        cursors.values().stream().filter(cursor -> cursor != 0).forEach(GLFW::glfwDestroyCursor);
        cursors.clear();
        requested = applied = 0;
    }
}
