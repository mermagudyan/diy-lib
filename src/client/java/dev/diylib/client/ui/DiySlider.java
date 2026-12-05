package dev.diylib.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.DoubleConsumer;

public class DiySlider extends AbstractWidget {

    private final double min;
    private final double max;
    private final double step;
    private final DoubleConsumer onChange;
    private double value;
    private java.util.function.DoubleFunction<Component> display = value ->
            Component.literal(String.format(java.util.Locale.ROOT, "%.2f", value));
    private boolean snap;

    public DiySlider(int x, int y, int width, int height, String label,
                     double min, double max, double value, DoubleConsumer onChange) {
        super(x, y, width, height, Component.literal(label));
        if (!(max > min)) {
            throw new IllegalArgumentException("max must be greater than min");
        }
        this.min = min;
        this.max = max;
        this.step = (max - min) / 40.0;
        this.onChange = onChange;
        this.value = normalize(value);
    }

    public DiySlider display(java.util.function.DoubleFunction<Component> formatter) {
        display = java.util.Objects.requireNonNull(formatter);
        return this;
    }

    public DiySlider stepped() {
        snap = true;
        setValue(value);
        return this;
    }

    public double value() {
        return value;
    }

    public void setValue(double value) {
        this.value = normalize(value);
    }

    private boolean dragging;
    private DiySliderTrack.HandleStyle handleStyle = DiySliderTrack.HandleStyle.VANILLA;

    public DiySlider handleStyle(DiySliderTrack.HandleStyle style) {
        handleStyle = java.util.Objects.requireNonNull(style);
        return this;
    }

    private boolean movable() {
        return active && handleStyle != DiySliderTrack.HandleStyle.BEDROCK;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        DiySliderTrack.draw(graphics, DiyRenderer.font(), getX(), getY(), getWidth(), getHeight(),
                ratio(), display.apply(value), isHighlighted(), movable(), handleStyle);
        DiySliderTrack.cursor(graphics, isHovered(), movable(), dragging);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (!movable()) {
            return;
        }
        dragging = true;
        setFromMouse(event.x());
        playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (movable()) {
            setFromMouse(event.x());
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        dragging = false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) dragging = false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!movable()) return false;
        int key = event.key();
        if (key == InputConstants.KEY_LEFT) {
            update(value - (snap ? 1 : step));
            return true;
        }
        if (key == InputConstants.KEY_RIGHT) {
            update(value + (snap ? 1 : step));
            return true;
        }
        return false;
    }

    private void setFromMouse(double mouseX) {
        update(min + DiySliderTrack.fraction(getX(), getWidth(), mouseX) * (max - min));
    }

    private void update(double candidate) {
        double next = normalize(candidate);
        if (next == value) {
            return;
        }
        value = next;
        if (onChange != null) {
            onChange.accept(value);
        }
    }

    private double ratio() {
        return (value - min) / (max - min);
    }

    private double normalize(double candidate) {
        return Math.clamp(snap ? Math.round(candidate) : candidate, min, max);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}
