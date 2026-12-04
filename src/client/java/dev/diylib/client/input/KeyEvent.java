package dev.diylib.client.input;

import org.lwjgl.glfw.GLFW;

public record KeyEvent(int key, int scanCode, int modifiers) {
    public boolean isEscape() { return key == GLFW.GLFW_KEY_ESCAPE; }
    public boolean isSelection() { return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE; }
    public boolean isUp() { return key == GLFW.GLFW_KEY_UP; }
    public boolean isDown() { return key == GLFW.GLFW_KEY_DOWN; }
    public boolean isLeft() { return key == GLFW.GLFW_KEY_LEFT; }
    public boolean isRight() { return key == GLFW.GLFW_KEY_RIGHT; }
    public boolean hasShiftDown() { return (modifiers & GLFW.GLFW_MOD_SHIFT) != 0; }
}
