package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class DiyContextMenu {
    public record Entry(Component label, Runnable action, boolean enabled) {
        public Entry(Component label, Runnable action) {
            this(label, action, true);
        }
    }

    private static final int MARGIN = 6;
    private final Font font;
    private final List<Entry> entries;
    private final DiyMenuRows rows = new DiyMenuRows();
    private int focused = -1;

    public DiyContextMenu(Font font, int screenWidth, int screenHeight,
                          double mouseX, double mouseY, List<Entry> entries) {
        this.font = font;
        this.entries = List.copyOf(entries);
        int rowHeight = font.lineHeight + 7;
        int contentWidth = this.entries.stream().mapToInt(entry -> font.width(entry.label())).max().orElse(0);
        int width = Math.min(Math.max(0, screenWidth - 2 * MARGIN), contentWidth + 16);
        int height = Math.min(this.entries.size() * rowHeight, Math.max(0, screenHeight - 2 * MARGIN));
        int x = DiyMath.clamp((int) mouseX, MARGIN, Math.max(MARGIN, screenWidth - width - MARGIN));
        int preferredY = mouseY + height <= screenHeight - MARGIN ? (int) mouseY : (int) mouseY - height;
        int y = DiyMath.clamp(preferredY, MARGIN, Math.max(MARGIN, screenHeight - height - MARGIN));
        rows.bounds(x, y, width, height, rowHeight, this.entries.size());
    }

    public static boolean keyboardShortcut(KeyEvent event) {
        return event.key() == InputConstants.KEY_F10 && event.hasShiftDown();
    }

    public boolean contains(double x, double y) {
        return rows.contains(x, y);
    }

    public boolean click(MouseButtonEvent event) {
        if (!contains(event.x(), event.y())) {
            return false;
        }
        if (event.button() == org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (rows.scrollbarHit(event.x(), event.y())) {
                rows.beginDrag(event.y());
            } else {
                activate(rows.rowAt(event.x(), event.y()));
            }
        }
        return true;
    }

    public boolean drag(double mouseY) {
        return rows.drag(mouseY);
    }

    public boolean release() {
        return rows.release();
    }

    public boolean scroll(double mouseX, double mouseY, double amount) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        rows.scroll(amount);
        return true;
    }

    public boolean key(KeyEvent event) {
        if (event.isUp() || event.isDown()) {
            int direction = event.isDown() ? 1 : -1;
            int next = focused < 0 && direction < 0 ? 0 : focused;
            for (int i = 0; i < entries.size(); i++) {
                next = Math.floorMod(next + direction, entries.size());
                if (entries.get(next).enabled()) {
                    focused = next;
                    rows.reveal(focused);
                    break;
                }
            }
            return true;
        }
        return event.isSelection() && activate(focused);
    }

    private boolean activate(int row) {
        if (row >= 0 && entries.get(row).enabled()) {
            entries.get(row).action().run();
            return true;
        }
        return false;
    }

    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.flush();
        drawInLayer(graphics, mouseX, mouseY);
    }

    void drawInLayer(GuiGraphics graphics, int mouseX, int mouseY) {
        rows.draw(graphics, mouseX, mouseY, -1, focused,
                (g, row, x, y, width, color) -> DiyMenuRows.drawLabel(g, font, entries.get(row).label(),
                        x, y + 3, width, color),
                row -> entries.get(row).enabled(), 1);
    }
}
