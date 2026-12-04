package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class DiyRangeSlider extends AbstractWidget {
    public record Range(double lower, double upper) {
        public Range {
            if (!Double.isFinite(lower) || !Double.isFinite(upper) || lower < 0 || upper > 1 || lower > upper)
                throw new IllegalArgumentException("Range must be ordered within 0..1");
        }
    }

    private Range range;
    private final Consumer<Range> change;
    private boolean upper;

    public DiyRangeSlider(int x, int y, int width, int height, Component label, Range range, Consumer<Range> change) {
        super(x, y, width, height, label);
        this.range = range;
        this.change = change;
    }

    private boolean dragging;
    private DiySliderTrack.HandleStyle handleStyle = DiySliderTrack.HandleStyle.VANILLA;

    public DiyRangeSlider handleStyle(DiySliderTrack.HandleStyle style) {
        handleStyle = java.util.Objects.requireNonNull(style);
        return this;
    }

    private boolean movable() {
        return active && handleStyle != DiySliderTrack.HandleStyle.BEDROCK;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float delta) {
        DiySliderTrack.line(g, getX(), getY(), getWidth(), getHeight(), range.lower(), range.upper(), movable());
        DiySliderTrack.handle(g, DiySliderTrack.position(getX(), getWidth(), range.lower()),
                getY(), getWidth(), getHeight(), !upper && isHoveredOrFocused(), movable(), handleStyle);
        DiySliderTrack.handle(g, DiySliderTrack.position(getX(), getWidth(), range.upper()),
                getY(), getWidth(), getHeight(), upper && isHoveredOrFocused(), movable(), handleStyle);
        DiySliderTrack.cursor(g, isHovered(), movable(), dragging);
    }

    @Override
    public void onClick(double x, double y) {
        var event = new MouseButtonEvent(x, y, 0);
        if (!movable()) return;
        dragging = true;
        double position = DiySliderTrack.fraction(getX(), getWidth(), event.x());
        upper = position >= (range.lower() + range.upper()) / 2;
        update(position);
    }

    @Override
    protected void onDrag(double x, double y, double dx, double dy) {
        var event = new MouseButtonEvent(x, y, 0);
        update(DiySliderTrack.fraction(getX(), getWidth(), event.x()));
    }

    @Override
    public void onRelease(double x, double y) {
        dragging = false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) dragging = false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        var event = new KeyEvent(keyCode, scanCode, modifiers);
        if (!movable()) return false;
        if (event.isSelection()) {
            upper = !upper;
            return true;
        }
        if (event.isLeft() || event.isRight()) {
            update((upper ? range.upper() : range.lower()) + (event.isRight() ? 0.025 : -0.025));
            return true;
        }
        return false;
    }

    private void update(double value) {
        if (!movable()) return;
        Range next = upper ? new Range(range.lower(), DiyMath.clamp(value, range.lower(), 1))
                : new Range(DiyMath.clamp(value, 0, range.upper()), range.upper());
        if (!range.equals(next)) {
            range = next;
            change.accept(next);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
