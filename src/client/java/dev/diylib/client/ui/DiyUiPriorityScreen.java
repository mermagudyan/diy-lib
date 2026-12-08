package dev.diylib.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.diylib.client.DiyClientState;
import dev.diylib.theme.Theme;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

final class DiyUiPriorityScreen extends DiyScreen {
    private static final DiyUiLayers.HoverPriority CHILD_HOVER = new DiyUiLayers.HoverPriority(.7, .35, 190);
    private final PlitkiTest parent;
    private final DiyUiLayers layers = new DiyUiLayers();
    private final List<Preview> tiles = new ArrayList<>();
    private DiyUiLayers.Area workspace;
    private Preview selected;
    private MenuTabBar tabs;
    private Button blurControl;
    private Component status = label("drag");

    DiyUiPriorityScreen(PlitkiTest parent) {
        super(label("title").getString());
        this.parent = parent;
    }

    @Override
    protected void init() {
        detachTiles();
        DiyClientState.setDebug(true);
        int tileWidth = Math.max(1, Math.min(127, (width - 48) / 2));
        var nextWorkspace = new DiyUiLayers.Area(12, 40, Math.max(0, width - 24), Math.max(0, height - 81));
        boolean rebuild = !nextWorkspace.equals(workspace);
        workspace = nextWorkspace;
        if (rebuild) tiles.clear();
        int x = workspace.x() + 8, y = workspace.y() + 9;
        int tileHeight = Math.max(1, Math.min(56, workspace.height() - 20));
        if (rebuild) {
            addTile(1, Items.IRON_INGOT, x, y, tileWidth, tileHeight, 0);
            addTile(2, Items.COAL, x + tileWidth + 12, y, tileWidth, tileHeight, 0);
            addTile(3, Items.COPPER_INGOT, x + 21, y + 21, tileWidth, tileHeight, 1);
            selected = tiles.getFirst();
        }
        for (Preview tile : tiles) {
            tile.group = layers.group(DiyUiLayers.Plane.TILE, tile.priority);
            layers.add(tile.group, -10, () -> tile.area, .27, null, tile);
            layers.setBlur(DiyUiLayers.Plane.TILE, tile, () -> tile.blur);
            if (tile.number == 3) tile.addButtons();
        }
        tabs = addRenderableWidget(DiyTestTabs.create(width, true, this::addRenderableWidget, this::removeWidget, this::onClose));
        int buttonY = height - 26;
        addRenderableWidget(PlitkiTest.button(12, buttonY, 63, 20, label("down").getString(), () -> changePriority(-1)));
        addRenderableWidget(PlitkiTest.button(80, buttonY, 63, 20, label("up").getString(), () -> changePriority(1)));
        blurControl = width < 310 ? null
                : addRenderableWidget(PlitkiTest.button(148, buttonY, 80, 20, label("blur", selected.blur).getString(),
                        () -> {
                            selected.blur = (selected.blur + 2) % (DiyBlur.MAX_RADIUS + 2);
                            blurControl.setMessage(label("blur", selected.blur));
                        }));
        addRenderableWidget(PlitkiTest.button(width - 76, buttonY, 64, 20, label("back").getString(), this::onClose));
    }


    private void addTile(int number, Item item, int x, int y, int w, int h, int priority) {
        var tile = new Preview(number, item, new DiyUiLayers.Area(x, y, w, h), priority);
        tiles.add(tile);
    }

    private List<DiyTileLayout.Tile> peers(Preview tile) {
        return tiles.stream().filter(other -> other != tile)
                .map(other -> new DiyTileLayout.Tile(other.area, other.priority)).toList();
    }

    private void changePriority(int direction) {
        int next = selected.priority + direction;
        if (!DiyTileLayout.canPlace(selected.area, next, peers(selected))) {
            status = label("blocked");
            return;
        }
        selected.priority = next;
        selected.group.animatePriority(next);
        status = label("drag");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        int x = g.mouseX();
        int y = g.mouseY();
        float delta = g.partialTicks();
        extractPanoramaBackdrop(g, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int x = g.mouseX();
        int y = g.mouseY();
        float delta = g.partialTicks();
        DiyRenderer.withTheme(DiyRenderer.DARK, () -> {
            layers.draw(DiyUiLayers.Plane.TILE, g, x, y, delta);
            g.text(font, font.plainSubstrByWidth(status.getString(), Math.max(0, width - 24)),
                    12, 25, 0xFFC9C9C9);
            super.extractRenderState(g);
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return layers.click(event, doubleClick) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return layers.drag(event, dx, dy) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return layers.release(event) || super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return layers.key(event) || tabs.keyPressed(event) || super.keyPressed(event);
    }

    void closeTest() {
        parent.onClose();
    }

    @Override
    public void removed() {
        detachTiles();
        DiyClientState.setDebug(parent.previousDebug());
        super.removed();
    }

    private void detachTiles() {
        for (Preview tile : tiles) {
            if (tile.buttons != null) tile.buttons.close();
        }
        layers.clear();
    }

    private static Component label(String key, Object... values) {
        return Component.translatable("ui.diylib.lab.layers." + key, values);
    }

    private final class Preview implements DiyUiLayers.Layer {
        private final int number;
        private final Item item;
        private DiyUiLayers.Area area;
        private int priority;
        private int blur;
        private DiyUiLayers.Group group;
        private DiyWidgetGroup buttons;
        private Button firstButton, secondButton;
        private double grabX, grabY;
        private boolean resizing;

        private Preview(int number, Item item, DiyUiLayers.Area area, int priority) {
            this.number = number;
            this.item = item;
            this.area = area;
            this.priority = priority;
            blur = switch (number) {
                case 1 -> 2;
                case 3 -> 8;
                default -> 0;
            };
        }

        private void addButtons() {
            buttons = new DiyWidgetGroup(layers, group);
            firstButton = buttons.addWidget("a", 0, CHILD_HOVER,
                    PlitkiTest.button(0, 0, 38, 15, "A", () -> status = label("button", "A")));
            secondButton = buttons.addWidget("b", .25, CHILD_HOVER,
                    PlitkiTest.button(0, 0, 38, 15, "B", () -> status = label("button", "B")));
            positionButtons();
        }

        private void positionButtons() {
            if (firstButton == null) return;
            firstButton.setX(area.x() + 6);
            firstButton.setY(area.bottom() - 19);
            secondButton.setX(area.x() + 28);
            secondButton.setY(area.bottom() - 17);
            boolean fits = area.width() >= 72 && area.height() >= 45;
            firstButton.setVisible(fits);
            secondButton.setVisible(fits);
        }

        @Override
        public void draw(GuiGraphicsExtractor g, int mx, int my, float delta) {
            Theme theme = DiyRenderer.theme();
            DiyRenderer.tile(g, area.x(), area.y(), area.width(), area.height(),
                    theme.color(dev.diylib.theme.ThemeTokens.SURFACE).withAlpha(blur > 0 ? .68 : 1).argb(),
                    DiyOutline.solid(selected == this ? 0xFFAAAAAA : 0xFF666666));
            DiyMenuRows.drawLabel(g, font, label("tile", number, priority), area.x() + 6,
                    area.y() + 5, area.width() - 12, 0xFFF0F0F0);
            DiyItemIcon.draw(g, item, area.x() + 8, area.y() + (number == 3 ? 18 : 24));
            DiyMenuRows.drawLabel(g, font, Component.translatable(item.getDescriptionId()), area.x() + 29, area.y() + (number == 3 ? 20 : 26),
                    area.width() - 34, 0xFFE4E4E4);
            int color = selected == this ? 0xFFE0E0E0 : 0xFF8B8B8B;
            g.fill(area.right() - 9, area.bottom() - 3, area.right() - 2, area.bottom() - 2, color);
            g.fill(area.right() - 3, area.bottom() - 9, area.right() - 2, area.bottom() - 2, color);
        }

        @Override
        public boolean click(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
            selected = this;
            if (blurControl != null) blurControl.setMessage(label("blur", blur));
            status = label("drag");
            resizing = event.x() >= area.right() - 10 && event.y() >= area.bottom() - 10;
            grabX = event.x() - (resizing ? area.right() : area.x());
            grabY = event.y() - (resizing ? area.bottom() : area.y());
            return true;
        }

        @Override
        public boolean drag(MouseButtonEvent event, double dx, double dy) {
            int x = (int) Math.round(event.x() - grabX);
            int y = (int) Math.round(event.y() - grabY);
            var neighbors = peers(this);
            area = resizing
                    ? DiyTileLayout.resize(area, Math.max(45, x - area.x()), Math.max(30, y - area.y()),
                            workspace, priority, neighbors)
                    : DiyTileLayout.move(area, x, y, workspace, priority, neighbors);
            positionButtons();
            return true;
        }
    }
}
