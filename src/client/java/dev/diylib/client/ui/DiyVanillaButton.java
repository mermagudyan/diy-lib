package dev.diylib.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.Objects;

public final class DiyVanillaButton extends Button.Plain {
    private DiyOutline normal, focus;
    private DiyOutline.Mode enchantedMode = DiyOutline.Mode.UNDERLAY;

    private DiyVanillaButton(Button bounds, OnPress press, CreateNarration narration, Tooltip tooltip) {
        super(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), bounds.getMessage(), press, narration);
        setTooltip(tooltip);
    }

    public DiyVanillaButton outlines(DiyOutline normal, DiyOutline focus) {
        this.normal = normal;
        this.focus = focus;
        return this;
    }

    public DiyVanillaButton enchantedOutline(DiyOutline.Mode mode) {
        enchantedMode = Objects.requireNonNull(mode);
        return this;
    }

    public static DiyVanillaButton create(int x, int y, int width, int height, Component label, OnPress press) {
        return (DiyVanillaButton) builder(label, press).bounds(x, y, width, height).build();
    }

    public static Button.Builder builder(Component label, OnPress press) {
        return new Button.Builder(label, press) {
            private CreateNarration narration = DEFAULT_NARRATION;
            private Tooltip tooltip;

            @Override public Button.Builder tooltip(Tooltip value) {
                tooltip = value;
                return super.tooltip(value);
            }

            @Override public Button.Builder createNarration(CreateNarration value) {
                narration = value;
                return super.createNarration(value);
            }

            @Override public DiyVanillaButton build() {
                return new DiyVanillaButton(super.build(), press, narration, tooltip);
            }
        };
    }

    @Override protected void extractContents(GuiGraphicsExtractor g) {
        int mx = g.mouseX();
        int my = g.mouseY();
        float tick = g.partialTicks();
        if (active && normal == null && focus == null) {
            super.extractContents(g);
            return;
        }
        DiyControlSkin.button(g, getX(), getY(), getWidth(), getHeight(), active, isHighlighted(),
                normal, focus, enchantedMode);
        extractDefaultLabel(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}
