package dev.diylib.client.ui;

import dev.diylib.math.DiyMath;

import dev.diylib.animation.RetargetableValue;
import dev.diylib.theme.Theme;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class DiyDropdown extends AbstractWidget {
    @FunctionalInterface
    public interface OptionIcon {
        void draw(GuiGraphics graphics, int option, int x, int y);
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
    private Tooltip tooltip;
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
    private RetargetableValue indicatorDirection;
    private int barDirection;
    private int belowHint = -1;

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
        super.setTooltip(tooltip);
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
            super.setTooltip(null);
            opening.target(1, System.nanoTime());
            focused = selected;
            revealFocus = true;
            onOpen.accept(this);
        }
    }

    @Override
    public boolean isMouseOver(double x, double y) {
        return super.isMouseOver(x, y) && (popupViewport == null || popupViewport.get().contains(x, y));
    }

    @Override
    public void onClick(double x, double y) {
        var event = new MouseButtonEvent(x, y, 0);
        if (isMouseOver(event.x(), event.y())) toggle();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        var event = new KeyEvent(keyCode, scanCode, modifiers);
        if (open && event.isEscape()) {
            close();
            return true;
        }
        if (!active || !visible || blocked()) {
            if (open) close();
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
            focused = DiyMath.clamp(next, 0, options.size() - 1);
            revealFocus = true;
            return true;
        }
        return super.keyPressed(event.key(), event.scanCode(), event.modifiers());
    }

    private void pick(int index) {
        selected = index;
        close();
        onPick.accept(index);
    }

    private DiyUiLayers.Area anchorBounds() {
        return new DiyUiLayers.Area(getX(), getY(), Math.max(0, getWidth()), Math.max(0, getHeight()));
    }

    private DiyUiLayers.Area visibleAnchor() {
        var anchor = anchorBounds();
        return popupViewport == null ? anchor : anchor.intersection(popupViewport.get());
    }

    private DiyUiLayers.Area layoutPopup(int availableBelow) {
        var anchor = anchorBounds();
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
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        double progress = openingProgress();
        if (!open && progress == 0) {
            int below = popupViewport != null ? Integer.MAX_VALUE
                    : belowHint >= 0 ? Math.min(belowHint, graphics.guiHeight() - (getY() + getHeight()))
                    : graphics.guiHeight() - (getY() + getHeight());
            layoutPopup(below);
        }
        var anchor = visibleAnchor();
        isHovered &= anchor.contains(mouseX, mouseY);
        clipAnchor(graphics, anchor, false, progress);
    }

    private boolean blocked() {
        if (popupViewport == null) return false;
        var anchor = visibleAnchor();
        return anchor.width() == 0 || anchor.height() == 0
                || !options.isEmpty() && layoutPopup(Integer.MAX_VALUE).height() == 0;
    }

    private void clipAnchor(GuiGraphics graphics, DiyUiLayers.Area anchor, boolean joined, double progress) {
        if (popupViewport == null) drawAnchor(graphics, joined, progress);
        else DiyUiLayers.clip(graphics, anchor, () -> drawAnchor(graphics, joined, progress));
    }

    private int border(Theme theme) {
        return theme.color(open || isHoveredOrFocused() || openingProgress() > 0
                ? ThemeTokens.BORDER_STRONG : ThemeTokens.BORDER).argb();
    }

    private void drawAnchor(GuiGraphics graphics, boolean joined, double progress) {
        Theme theme = theme();
        int x = getX(), y = getY(), right = x + getWidth(), bottom = y + getHeight();
        boolean highlighted = open || isHoveredOrFocused() || progress > 0;
        graphics.fill(x, y, right, bottom,
                theme.color(highlighted ? ThemeTokens.SURFACE_HOVER : ThemeTokens.SURFACE_ALT).argb());
        if (!joined) {
            if (active) drawOutline(graphics, anchorBounds(), border(theme));
            else DiyControlSkin.enchanted(graphics, x, y, getWidth(), getHeight());
        }
        int foreground = theme.color(active && !options.isEmpty() ? ThemeTokens.TEXT : ThemeTokens.TEXT_MUTED).argb();
        int baseline = y + (getHeight() - font.lineHeight) / 2;
        DiyMenuRows.drawLabel(graphics, font, label(summary()), x + 6, baseline, getWidth() - 23, foreground);
        if (getWidth() >= 16) {
            long now = System.nanoTime();
            int direction = above ? -1 : 1;
            if (indicatorDirection == null) {
                indicatorDirection = new RetargetableValue(direction, OPEN_NANOS);
                barDirection = direction;
            }
            if (progress == 0) barDirection = direction;
            indicatorDirection.target(direction, now);
            DiyChevron.vertical(graphics, right - 9, y + getHeight() / 2,
                    indicatorDirection.value(now), progress, barDirection, foreground);
        }
    }

    public void drawPopup(GuiGraphics graphics, int mouseX, int mouseY, int availableBelow, float alpha) {
        belowHint = Math.max(0, availableBelow);
        if (isPopupVisible()) {
            DiyUiLayers.drawLayer(graphics, () -> drawInLayer(graphics, mouseX, mouseY, availableBelow, alpha));
        }
    }

    void drawInLayer(GuiGraphics graphics, int mouseX, int mouseY, int availableBelow, float alpha) {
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
        var anchor = visibleAnchor();
        clipAnchor(graphics, anchor, true, progress);

        int top = Math.min(anchor.y(), mask.y());
        int bottom = Math.max(anchor.bottom(), mask.bottom());
        var frame = new DiyUiLayers.Area(anchor.x(), top, anchor.width(), bottom - top);
        drawOutline(graphics, frame, border(theme));
        int edge = above ? top : bottom - 1;
        int leading = theme.color(ThemeTokens.BORDER_STRONG).mix(theme.color(ThemeTokens.TEXT),
                .36 * (1 - progress)).argb();
        if (outline == null && frame.width() > 2) graphics.fill(frame.x() + 1, edge, frame.right() - 1, edge + 1, leading);
    }

    private void drawOutline(GuiGraphics graphics, DiyUiLayers.Area area, int fallback) {
        if (outline != null) outline.draw(graphics, area.x(), area.y(), area.width(), area.height());
        else graphics.renderOutline(area.x(), area.y(), area.width(), area.height(), fallback);
    }

    private void drawOption(GuiGraphics graphics, int index, int x, int y, int width, int color) {
        if (optionIcons != null && width >= 22) {
            optionIcons.draw(graphics, index, x, y + Math.max(0, (popupRowHeight - 16) / 2));
            x += 20;
            width -= 20;
        }
        DiyMenuRows.drawLabel(graphics, font, label(options.get(index)), x,
                y + Math.max(0, (popupRowHeight - font.lineHeight) / 2), width, color);
    }

    @Override
    public void setTooltip(Tooltip tooltip) {
        this.tooltip = tooltip;
        super.setTooltip(open ? null : tooltip);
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
