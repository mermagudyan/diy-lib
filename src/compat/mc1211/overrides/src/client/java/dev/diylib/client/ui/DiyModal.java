package dev.diylib.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.BooleanSupplier;

public class DiyModal {
    @FunctionalInterface
    public interface Panel {
        void draw(GuiGraphics graphics, int x, int y, int width, int height);
    }

    private static final int MARGIN = 8;
    private static final int PAD = 12;
    private static final int GAP = 4;
    private final Font font;
    private final Component title;
    private final Component body;
    private final BooleanSupplier firstEnabled;
    private final Runnable dismiss;
    private final List<AbstractWidget> buttons;
    private final Panel panel;
    private DiyOutline outline;
    private boolean animatedHeading;
    private List<FormattedCharSequence> lines = List.of();
    private int x, y, width, height, screenWidth, screenHeight;
    private int focus = -1;

    public DiyModal(Font font, Component title, Component body, BooleanSupplier firstEnabled,
                    Runnable dismiss, AbstractWidget... buttons) {
        this((graphics, x, y, width, height) -> DiyRenderer.tile(graphics, x, y, width, height, DiyRenderer.theme().color(ThemeTokens.SURFACE).argb(), null),
                font, title, body, firstEnabled, dismiss, buttons);
        outline = (graphics, x, y, width, height) -> graphics.renderOutline(x, y, width, height,
                DiyRenderer.theme().color(ThemeTokens.BORDER).argb());
    }

    public DiyModal(Panel panel, Font font, Component title, Component body, BooleanSupplier firstEnabled,
                    Runnable dismiss, AbstractWidget... buttons) {
        this.panel = panel;
        this.font = font;
        this.title = title;
        this.body = body;
        this.firstEnabled = firstEnabled;
        this.dismiss = dismiss;
        this.buttons = List.of(buttons);
    }

    public void animatedHeading() {
        animatedHeading = true;
    }

    public DiyModal outline(DiyOutline style) {
        outline = java.util.Objects.requireNonNull(style);
        return this;
    }

    public void bounds(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        width = Math.max(1, Math.min(400, screenWidth - 2 * MARGIN));
        int textWidth = Math.max(1, width - 2 * PAD);
        int buttonsHeight = buttons.stream().mapToInt(button -> button.getHeight() + GAP).sum();
        int fixedHeight = 2 * PAD + font.lineHeight + buttonsHeight + GAP;
        int availableHeight = Math.max(1, screenHeight - 2 * MARGIN);
        int maxLines = Math.max(0, (availableHeight - fixedHeight) / font.lineHeight);
        List<FormattedCharSequence> wrapped = font.split(body, textWidth);
        lines = wrapped.subList(0, Math.min(maxLines, wrapped.size()));
        height = Math.min(availableHeight, fixedHeight + lines.size() * font.lineHeight);
        x = (screenWidth - width) / 2;
        y = (screenHeight - height) / 2;

        int top = y + PAD + (lines.size() + 1) * font.lineHeight + GAP;
        for (AbstractWidget button : buttons) {
            button.setX(x + PAD);
            button.setY(top);
            button.setWidth(textWidth);
            top += button.getHeight() + GAP;
        }
        syncFocus();
    }

    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        DiyUiLayers.drawLayer(graphics, () -> drawInLayer(graphics, mouseX, mouseY, delta));
    }

    void drawInLayer(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        syncFocus();
        Theme theme = DiyRenderer.theme();
        DiyRenderer.dim(graphics, screenWidth, screenHeight, theme.color(ThemeTokens.BACKDROP));
        panel.draw(graphics, x, y, width, height);
        if (outline != null) outline.draw(graphics, x, y, width, height);
        graphics.enableScissor(x, y, x + width, y + height);
        DiyMenuRows.drawLabel(graphics, font, animatedHeading ? DiyAccent.heading(title.getString()) : title, x + PAD, y + PAD, width - 2 * PAD,
                theme.color(ThemeTokens.TEXT).argb());
        int baseline = y + PAD + font.lineHeight + 1;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, x + PAD, baseline, theme.color(ThemeTokens.TEXT).argb(), false);
            baseline += font.lineHeight;
        }
        for (AbstractWidget button : buttons) {
            button.render(graphics, mouseX, mouseY, delta);
        }
        graphics.disableScissor();
    }

    public boolean click(MouseButtonEvent event, boolean doubleClick) {
        syncFocus();
        if (event.button() == org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT && event.x() >= x && event.x() < x + width
                && event.y() >= y && event.y() < y + height) {
            for (int i = 0; i < buttons.size(); i++) {
                AbstractWidget button = buttons.get(i);
                if (canFocus(i) && button.isMouseOver(event.x(), event.y())) {
                    focus(i);
                    button.mouseClicked(event.x(), event.y(), event.button());
                    break;
                }
            }
        }
        return true;
    }

    public boolean key(KeyEvent event) {
        syncFocus();
        if (event.isEscape()) {
            dismiss.run();
        } else if (event.key() == InputConstants.KEY_TAB || event.isDown() || event.isUp()) {
            boolean backwards = event.isUp() || event.key() == InputConstants.KEY_TAB && event.hasShiftDown();
            moveFocus(backwards ? -1 : 1);
        } else if (event.isSelection() && focus >= 0) {
            buttons.get(focus).keyPressed(event.key(), event.scanCode(), event.modifiers());
        }
        return true;
    }

    private void syncFocus() {
        if (!buttons.isEmpty()) {
            buttons.getFirst().active = firstEnabled.getAsBoolean();
            if (focus < 0 || !canFocus(focus)) {
                moveFocus(1);
            }
        }
    }

    private boolean canFocus(int index) {
        AbstractWidget button = buttons.get(index);
        return button.active && button.visible && button.getY() < y + height;
    }

    private void moveFocus(int direction) {
        int next = focus < 0 && direction < 0 ? 0 : focus;
        for (int i = 0; i < buttons.size(); i++) {
            next = Math.floorMod(next + direction, buttons.size());
            if (canFocus(next)) {
                focus(next);
                return;
            }
        }
        focus(-1);
    }

    private void focus(int index) {
        if (focus >= 0) {
            buttons.get(focus).setFocused(false);
        }
        focus = index;
        if (focus >= 0) {
            buttons.get(focus).setFocused(true);
        }
    }
}
