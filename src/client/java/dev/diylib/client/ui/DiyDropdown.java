package dev.diylib.client.ui;

import dev.diylib.animation.RetargetableValue;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class DiyDropdown extends AbstractWidget {
    @FunctionalInterface
    public interface OptionIcon {
        void draw(GuiGraphicsExtractor graphics, int option, int x, int y);
    }

    private static final long OPEN_NANOS = 250_000_000;
    private static final int ROW_HEIGHT = 20;
    private static final int MAX_ROWS = 6;

    private final Font font;
    private final Consumer<Integer> onPick;
    private final Consumer<DiyDropdown> onOpen;
    private final DiyMenuRows rows = new DiyMenuRows();
    private List<String> options;
    private OptionIcon optionIcons;
    private DiyOutline outline;
    private Theme palette;
    private Supplier<DiyUiLayers.Area> popupViewport;
    private Supplier<List<DiyUiLayers.Area>> protectedAreas = List::of;
    private int popupRows = MAX_ROWS;
    private int popupRowHeight = ROW_HEIGHT;
    private final RetargetableValue opening = new RetargetableValue(0, OPEN_NANOS);
    private int selected;
    private int focused = -1;
    private boolean open;
    private boolean bold;
    private boolean revealFocus;
    private boolean above;

    public DiyDropdown(int x, int y, int width, String title, List<String> options, int selected,
                       Font font, Consumer<Integer> onPick, Consumer<DiyDropdown> onOpen) {
        super(x, y, width, ROW_HEIGHT, Component.literal(title));
        this.font = font;
        this.onPick = onPick;
        this.onOpen = onOpen;
        setOptions(options);
        this.selected = selected >= 0 && selected < this.options.size() ? selected : -1;
    }

    public void boldLabels() {
        bold = true;
    }

    public DiyDropdown outline(DiyOutline style) {
        outline = java.util.Objects.requireNonNull(style);
        return this;
    }

    public DiyDropdown palette(Theme theme) {
        palette = java.util.Objects.requireNonNull(theme);
        return this;
    }

    public DiyDropdown workshopPalette() {
        return palette(DiyRenderer.DARK);
    }

    private Theme theme() {
        return palette == null ? DiyRenderer.theme() : palette;
    }

    public DiyDropdown popupSize(int maximumRows, int rowHeight) {
        if (maximumRows < 1 || rowHeight < 1) throw new IllegalArgumentException("Popup size must be positive");
        popupRows = maximumRows;
        popupRowHeight = rowHeight;
        return this;
    }

    public DiyDropdown popupViewport(Supplier<DiyUiLayers.Area> viewport) {
        popupViewport = java.util.Objects.requireNonNull(viewport);
        return this;
    }

    public DiyDropdown protectedAreas(Supplier<List<DiyUiLayers.Area>> areas) {
        protectedAreas = java.util.Objects.requireNonNull(areas);
        return this;
    }

    public DiyDropdown optionIcons(OptionIcon icons) {
        optionIcons = icons;
        return this;
    }

    public void setOptions(List<String> values) {
        options = List.copyOf(values);
        selected = -1;
        focused = -1;
        revealFocus = false;
        rows.reset();
    }

    public int selectedIndex() {
        return selected;
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        open = false;
        focused = -1;
        revealFocus = false;
        opening.target(0, System.nanoTime());
        rows.release();
    }

    public static boolean preferAbove(int desired, int above, int below) {
        return below < desired && (above >= desired || above > below);
    }

    private void toggle() {
        if (open) {
            close();
        } else {
            if (blocked()) return;
            open = true;
            opening.target(1, System.nanoTime());
            focused = selected;
            revealFocus = true;
            onOpen.accept(this);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        toggle();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (open && event.isEscape()) {
            close();
            return true;
        }
        if (!active || !visible) {
            return false;
        }
        if (event.isSelection()) {
            if (open) {
                if (!options.isEmpty()) {
                    pick(focused >= 0 ? focused : 0);
                }
            } else {
                toggle();
            }
            return true;
        }
        if (open && !options.isEmpty() && (event.isUp() || event.isDown())) {
            int next = focused + (event.isDown() ? 1 : -1);
            focused = Math.clamp(next, 0, options.size() - 1);
            revealFocus = true;
            return true;
        }
        return super.keyPressed(event);
    }

    private void pick(int index) {
        selected = index;
        close();
        onPick.accept(index);
    }

    private DiyUiLayers.Area layoutPopup(int availableBelow) {
        var anchor = new DiyUiLayers.Area(getX(), getY(), Math.max(0, getWidth()), Math.max(0, getHeight()));
        var region = popupViewport == null
                ? new DiyUiLayers.Area(anchor.x(), Math.min(6, anchor.y()), anchor.width(),
                        anchor.bottom() - Math.min(6, anchor.y()))
                : popupViewport.get();
        int allowedBottom = (int) Math.min(Integer.MAX_VALUE, (long) anchor.bottom() + Math.max(0, availableBelow));
        int bottom = popupViewport == null ? allowedBottom : Math.min(allowedBottom, region.bottom());
        var viewport = new DiyUiLayers.Area(region.x(), region.y(), region.width(), Math.max(0, bottom - region.y()));
        var bounds = DiyPopupLayout.fit(anchor, viewport, protectedAreas.get(), popupRowHeight,
                options.size(), popupRows);
        above = bounds.y() < getY();
        int height = bounds.height();
        rows.bounds(bounds.x(), bounds.y(), bounds.width(), height, popupRowHeight, options.size());
        if (revealFocus && height > 0) {
            rows.reveal(focused);
            revealFocus = false;
        }
        return bounds;
    }

    private double openingProgress() {
        return opening.value(System.nanoTime());
    }

    public boolean isPopupVisible() {
        return visible && !options.isEmpty() && (open || openingProgress() > 0);
    }

    private DiyUiLayers.Area reveal(DiyUiLayers.Area bounds, double progress) {
        return DiyUiLayers.verticalReveal(bounds, above, progress);
    }

    public boolean popupHit(double x, double y, int availableBelow) {
        return open && reveal(layoutPopup(availableBelow), openingProgress()).contains(x, y);
    }

    public boolean thumbHit(double x, double y, int availableBelow) {
        return popupHit(x, y, availableBelow) && rows.scrollbarHit(x, y);
    }

    public void beginPopupDrag(double y, int availableBelow) {
        layoutPopup(availableBelow);
        if (open) {
            rows.beginDrag(y);
        }
    }

    public void dragPopupTo(double y, int availableBelow) {
        layoutPopup(availableBelow);
        rows.drag(y);
    }

    public boolean isPopupDrag() {
        return rows.dragging();
    }

    public void endPopupDrag() {
        rows.release();
    }

    public void scrollPopup(double amount, int availableBelow) {
        layoutPopup(availableBelow);
        rows.scroll(amount);
    }

    public boolean handlePopupClick(double x, double y, int availableBelow) {
        if (!popupHit(x, y, availableBelow)) {
            return false;
        }
        if (rows.scrollbarHit(x, y)) {
            rows.beginDrag(y);
        } else {
            int option = rows.rowAt(x, y);
            if (option >= 0) {
                pick(option);
            }
        }
        return true;
    }

    private Component label(String text) {
        var component = Component.literal(text);
        return bold ? component.withStyle(ChatFormatting.BOLD) : component;
    }

    private String summary() {
        String title = getMessage().getString();
        String value = selected < 0 ? "…" : options.get(selected);
        return title.isEmpty() ? value : title + ": " + value;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawAnchor(graphics, false, openingProgress());
    }

    private boolean blocked() {
        return popupViewport != null && !options.isEmpty() && layoutPopup(Integer.MAX_VALUE).height() == 0;
    }

    private int border(Theme theme) {
        return theme.color(open || isHoveredOrFocused() || openingProgress() > 0
                ? ThemeTokens.BORDER_STRONG : ThemeTokens.BORDER).argb();
    }

    private void drawAnchor(GuiGraphicsExtractor graphics, boolean joined, double progress) {
        Theme theme = theme();
        int x = getX(), y = getY(), right = getRight(), bottom = getBottom();
        boolean highlighted = open || isHoveredOrFocused() || progress > 0;
        graphics.fill(x, y, right, bottom,
                theme.color(highlighted ? ThemeTokens.SURFACE_HOVER : ThemeTokens.SURFACE_ALT).argb());
        if (!joined) {
            if (active) drawOutline(graphics, y, getHeight(), border(theme));
            else DiyControlSkin.enchanted(graphics, x, y, getWidth(), getHeight());
        }
        int foreground = theme.color(active && !options.isEmpty() ? ThemeTokens.TEXT : ThemeTokens.TEXT_MUTED).argb();
        int baseline = y + (getHeight() - font.lineHeight) / 2;
        DiyMenuRows.drawLabel(graphics, font, label(summary()), x + 6, baseline, getWidth() - 23, foreground);
        if (getWidth() >= 16) {
            drawIndicator(graphics, right - 9, y + getHeight() / 2, progress, foreground);
        }
    }

    private static void drawIndicator(GuiGraphicsExtractor graphics, int x, int y, double progress, int color) {
        for (int row = 0; row < 4; row++) {
            int offset = (int) Math.round((3 - row) * (1 - progress) + 2 * progress);
            int top = y - 2 + row;
            graphics.fill(x - offset, top, x - offset + 1, top + 1, color);
            if (offset > 0) graphics.fill(x + offset, top, x + offset + 1, top + 1, color);
        }
    }

    public void drawPopup(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int availableBelow, float alpha) {
        if (isPopupVisible()) {
            graphics.nextStratum();
            drawInLayer(graphics, mouseX, mouseY, availableBelow, alpha);
        }
    }

    void drawInLayer(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int availableBelow, float alpha) {
        if (!isPopupVisible()) return;
        var bounds = layoutPopup(availableBelow);
        double progress = openingProgress();
        // keep rows in place and animate the clip that reveals them
        var mask = reveal(bounds, progress);
        if (mask.height() == 0) return;

        boolean mouseInside = open && mask.contains(mouseX, mouseY);
        Theme theme = theme();
        DiyUiLayers.clip(graphics, mask, () -> DiyRenderer.withTheme(theme, () -> rows.draw(graphics,
                mouseInside ? mouseX : -1, mouseInside ? mouseY : -1, selected, focused,
                this::drawOption, index -> true, alpha, mask)));
        drawAnchor(graphics, true, progress);

        int top = Math.min(getY(), mask.y());
        int bottom = Math.max(getBottom(), mask.y() + mask.height());
        int outline = border(theme);
        drawOutline(graphics, top, bottom - top, outline);
        int edge = above ? top : bottom - 1;
        int leading = theme.color(ThemeTokens.BORDER_STRONG).mix(theme.color(ThemeTokens.TEXT),
                .36 * (1 - progress)).argb();
        if (this.outline == null) graphics.fill(getX() + 1, edge, getRight() - 1, edge + 1, leading);
    }

    private void drawOutline(GuiGraphicsExtractor graphics, int top, int height, int fallback) {
        if (outline != null) outline.draw(graphics, getX(), top, getWidth(), height);
        else graphics.outline(getX(), top, getWidth(), height, fallback);
    }

    private void drawOption(GuiGraphicsExtractor graphics, int index, int x, int y, int width, int color) {
        if (optionIcons != null && width >= 22) {
            optionIcons.draw(graphics, index, x, y + Math.max(0, (popupRowHeight - 16) / 2));
            x += 20;
            width -= 20;
        }
        DiyMenuRows.drawLabel(graphics, font, label(options.get(index)), x,
                y + Math.max(0, (popupRowHeight - font.lineHeight) / 2), width, color);
    }

    @Override
    protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!open) {
            super.extractTooltipForNextRenderPass(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(Component.literal(summary()));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}
