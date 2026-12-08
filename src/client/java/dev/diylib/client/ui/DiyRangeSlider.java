package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
    protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        int mx = g.mouseX();
        int my = g.mouseY();
        float delta = g.partialTicks();
        DiySliderTrack.line(g, getX(), getY(), getWidth(), getHeight(), range.lower(), range.upper(), movable());
        DiySliderTrack.handle(g, DiySliderTrack.position(getX(), getWidth(), range.lower()),
                getY(), getWidth(), getHeight(), !upper && isHighlighted(), movable(), handleStyle);
        DiySliderTrack.handle(g, DiySliderTrack.position(getX(), getWidth(), range.upper()),
                getY(), getWidth(), getHeight(), upper && isHighlighted(), movable(), handleStyle);
        DiySliderTrack.cursor(g, isHovered(), movable(), dragging);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (!movable()) return;
        dragging = true;
        double position = DiySliderTrack.fraction(getX(), getWidth(), event.x());
        upper = position >= (range.lower() + range.upper()) / 2;
        update(position);
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        update(DiySliderTrack.fraction(getX(), getWidth(), event.x()));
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
        Range next = upper ? new Range(range.lower(), Math.clamp(value, range.lower(), 1))
                : new Range(Math.clamp(value, 0, range.upper()), range.upper());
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
