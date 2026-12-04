package dev.diylib.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.diylib.client.DiyClientState;
import dev.diylib.client.DiyClientPlatform;
import net.minecraft.client.Minecraft;
import dev.diylib.theme.ThemeTokens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import dev.diylib.client.input.KeyEvent;
import dev.diylib.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public final class PlitkiTest extends DiyScreen {
    private static final int PAGE_SIZE = 3;
    private static final List<String> BIOMES = List.of(
            "plains", "forest", "taiga", "desert", "swamp", "jungle", "badlands", "ocean"
    );
    private static final List<ResourceLocation> BIOME_ICONS = List.of(
            "item/wheat_seeds", "block/oak_sapling", "block/spruce_sapling", "block/cactus_side",
            "block/lily_pad", "block/jungle_sapling", "item/brick", "item/cod"
    ).stream().map(name -> new ResourceLocation("minecraft", "textures/" + name + ".png")).toList();

    private final Screen parent;
    private final boolean previousDebug;
    private final DiyUiLayers layers = new DiyUiLayers();
    private final List<Sample> samples = new ArrayList<>();
    private final List<DiyDropdown> dropdowns = new ArrayList<>();
    private final List<ContextTile> contextTiles = new ArrayList<>();
    private DiyContextMenu context;
    private DiyModal modal;
    private int page;
    private TabNavigationBar tabs;
    private DiyUiPriorityScreen priority;

    private PlitkiTest(Screen parent) {
        super(text("debug.title"));
        this.parent = parent;
        previousDebug = DiyClientState.debug();
        for (Kind kind : List.of(Kind.DROPDOWN, Kind.CONTEXT, Kind.MODAL)) {
            samples.add(new Sample(kind));
        }
    }

    public static void toggleDebug(Minecraft client) {
        Screen current = DiyClientPlatform.screen(client);
        if (current instanceof DiyUiPriorityScreen priority) {
            priority.closeTest();
        } else if (current instanceof PlitkiTest debugScreen) {
            debugScreen.onClose();
        } else {
            client.setScreen(new PlitkiTest(current));
        }
    }

    @Override
    protected void init() {
        DiyClientState.setDebug(true);
        layers.clear();
        dropdowns.clear();
        contextTiles.clear();
        context = null;
        modal = null;
        addContextLayer();
        addModalLayer();

        int w = Math.min(250, Math.max(1, width - 24));
        int x = (width - w) / 2;
        int y = Math.max(34, (height - 198) / 2);
        int end = Math.min(samples.size(), (page + 1) * PAGE_SIZE);
        for (int i = page * PAGE_SIZE; i < end; i++) {
            addSample(samples.get(i), new DiyUiLayers.Area(x, y, w, 50));
            y += 53;
        }
        addToolbar(x, w);
        tabs = addRenderableWidget(DiyTestTabs.create(width, false, this::addRenderableWidget, this::removeWidget,
                () -> {
                    if (priority == null) priority = new DiyUiPriorityScreen(this);
                    minecraft.setScreen(priority);
                }));
    }

    private void addSample(Sample sample, DiyUiLayers.Area tile) {
        addTile(tile, () -> sample.description);
        int x = tile.x() + 12;
        int y = tile.y() + 23;
        int buttonWidth = Math.max(1, tile.width() - 24);
        switch (sample.kind) {
            case DROPDOWN -> addDropdown(sample, x, y, buttonWidth);
            case CONTEXT -> addContext(sample, tile, x, y, buttonWidth);
            case MODAL -> addModal(sample, x, y, buttonWidth);
            case BUTTON -> addRenderableWidget(button(x, y, buttonWidth, 20, text("debug.button"),
                    () -> sample.description = label("debug.button.done")));
            case SLIDER -> addRenderableWidget(new DiySlider(x, y + 4, buttonWidth, 18, text("debug.slider"),
                    0, 1, sample.level, value -> sample.level = value));
            case STEPPED -> addRenderableWidget(new DiySlider(x, y + 4, buttonWidth, 18, text("debug.stepped"),
                    0, 64, sample.steps, value -> sample.steps = (int) value)
                    .stepped().display(value -> Component.literal(Integer.toString((int) value))));
            case RANGE -> addRenderableWidget(new DiyRangeSlider(x, y + 4, buttonWidth, 18,
                    label("debug.range"), sample.range, value -> {
                        sample.range = value;
                        sample.description = label("debug.range.value", Math.round(value.lower() * 100),
                                Math.round(value.upper() * 100));
                    }));
            case TOGGLE -> addRenderableWidget(new DiyToggle(x, y, 18, 18, label("debug.toggle"), sample.checked,
                    value -> {
                        sample.checked = value;
                        sample.description = label("debug.toggle.state",
                                Component.translatable(value ? "options.on" : "options.off"));
                    }));
            case TILE -> addStack(x, y, buttonWidth);
        }
    }

    private void addToolbar(int x, int w) {
        int y = height - 29;
        int actionWidth = Math.max(20, (w - 52) / 2);
        addRenderableWidget(button(x, y, actionWidth, 20, text("debug.add"), () -> openPicker(x, y)));
        var remove = button(x + actionWidth + 4, y, actionWidth, 20, text("debug.remove"), () -> {
            samples.remove(samples.size() - 1);
            page = Math.min(page, Math.max(0, samples.size() - 1) / PAGE_SIZE);
            rebuildWidgets();
        });
        remove.active = !samples.isEmpty();
        addRenderableWidget(remove);
        addPageButton(x + w - 44, y, -1);
        addPageButton(x + w - 20, y, 1);
    }

    private void addPageButton(int x, int y, int step) {
        int next = page + step;
        var button = button(x, y, 20, 20, step < 0 ? "‹" : "›", () -> {
            page = next;
            rebuildWidgets();
        });
        button.active = next >= 0 && next * PAGE_SIZE < samples.size();
        addRenderableWidget(button);
    }

    private void openPicker(int x, int y) {
        closeDropdowns(null);
        var entries = Arrays.stream(Kind.values()).map(kind -> new DiyContextMenu.Entry(label(kind.title), () -> {
            samples.add(new Sample(kind));
            page = (samples.size() - 1) / PAGE_SIZE;
            rebuildWidgets();
        })).toList();
        int rowHeight = font.lineHeight + 7;
        context = new DiyContextMenu(font, width, height, x, y + entries.size() * rowHeight, entries);
    }

    private void addStack(int x, int y, int width) {
        List<Item> items = List.of(Items.WHEAT_SEEDS, Items.OAK_SAPLING, Items.SPRUCE_SAPLING, Items.CACTUS);
        for (int index = 0; index < items.size(); index++) {
            Item item = items.get(index);
            int number = index + 1;
            int offset = index * 4;
            var card = new DiyUiLayers.Area(x, y - 2 + offset, Math.max(0, width), 16);
            layers.add(DiyUiLayers.Plane.TILE, number, (g, mx, my, delta) -> DiyUiLayers.clip(g, card, () -> {
                DiyRenderer.tile(g, card.x(), card.y(), card.width(), card.height(), color(ThemeTokens.SURFACE), DiyOutline.solid(color(ThemeTokens.BORDER)));
                if (item.builtInRegistryHolder().isBound()) {
                    g.renderFakeItem(new ItemStack(item), card.x() + 2, card.y());
                } else {
                    LegacyGui.blit(g, BIOME_ICONS.get(number - 1),
                            card.x() + 2, card.y(), 0, 0, 16, 16, 16, 16);
                }
                DiyMenuRows.drawLabel(g, font, Component.literal(Integer.toString(number)),
                        card.x() + 21, card.y() + 2, card.width() - 23, color(ThemeTokens.TEXT));
            }));
        }
    }

    private void addTile(DiyUiLayers.Area tile, Supplier<Component> label) {
        layers.add(DiyUiLayers.Plane.TILE, (graphics, mx, my, delta) -> DiyUiLayers.clip(graphics, tile, () -> {
            DiyRenderer.tile(graphics, tile.x(), tile.y(), tile.width(), tile.height(),
                    color(ThemeTokens.SURFACE), DiyOutline.solid(color(ThemeTokens.BORDER)));
            DiyMenuRows.drawLabel(graphics, font, label.get(), tile.x() + 12, tile.y() + 7,
                    tile.width() - 24, color(ThemeTokens.TEXT));
        }));
    }

    static Button button(int x, int y, int width, int height, String title, Runnable action) {
        return DiyVanillaButton.builder(Component.literal(title), button -> action.run()).bounds(x, y, width, height).build();
    }

    private static Component label(String key, Object... arguments) {
        return Component.translatable("ui.diylib.lab." + key, arguments);
    }

    private static String text(String key) {
        return label(key).getString();
    }

    private void addDropdown(Sample sample, int x, int y, int buttonWidth) {
        List<String> options = BIOMES.stream().map(key -> text("option." + key)).toList();
        DiyDropdown dropdown = addRenderableWidget(new DiyDropdown(x, y, buttonWidth, "", options, sample.selected,
                font, index -> {
                    sample.selected = index;
                    sample.description = label("dropdown.selected", options.get(index));
                }, opened -> {
                    context = null;
                    closeDropdowns(opened);
                    setFocused(opened);
                }));
        dropdown.popupViewport(() -> new DiyUiLayers.Area(0, 30, width, Math.max(0, height - 60)));
        dropdowns.add(dropdown.optionIcons((graphics, index, iconX, iconY) ->
                LegacyGui.blit(graphics, BIOME_ICONS.get(index),
                        iconX, iconY, 0, 0, 16, 16, 16, 16)));
        layers.add(DiyUiLayers.Plane.POPUP, new DiyUiLayers.Layer() {
            @Override
            public boolean visible() { return dropdown.isPopupVisible(); }

            @Override
            public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                dropdown.drawInLayer(graphics, mouseX, mouseY, availableBelow(), 1);
            }

            @Override
            public boolean click(MouseButtonEvent event, boolean doubleClick) {
                if (dropdown.popupHit(event.x(), event.y(), availableBelow())) {
                    if (event.button() == org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                        dropdown.handlePopupClick(event.x(), event.y(), availableBelow());
                    }
                    return true;
                }
                if (!dropdown.isMouseOver(event.x(), event.y())) {
                    dropdown.close();
                }
                return false;
            }

            @Override
            public boolean drag(MouseButtonEvent event, double dx, double dy) {
                if (!dropdown.isPopupDrag()) return false;
                dropdown.dragPopupTo(event.y(), availableBelow());
                return true;
            }

            @Override
            public boolean release(MouseButtonEvent event) {
                if (!dropdown.isPopupDrag()) return false;
                dropdown.endPopupDrag();
                return true;
            }

            @Override
            public boolean scroll(double x, double y, double amount) {
                if (!dropdown.popupHit(x, y, availableBelow())) return false;
                dropdown.scrollPopup(amount, availableBelow());
                return true;
            }

            @Override
            public boolean key(KeyEvent event) { return dropdown.isOpen() && dropdown.keyPressed(event.key(), event.scanCode(), event.modifiers()); }

            private int availableBelow() { return height - (dropdown.getY() + dropdown.getHeight()) - 6; }
        });
    }

    private void closeDropdowns(DiyDropdown except) {
        for (DiyDropdown dropdown : dropdowns) {
            if (dropdown != except) {
                dropdown.close();
            }
        }
    }

    private void addContext(Sample sample, DiyUiLayers.Area tile, int x, int y, int buttonWidth) {
        var button = button(x, y, buttonWidth, 20, text("context"),
                () -> openContext(sample, x, y + 20));
        contextTiles.add(new ContextTile(tile, addRenderableWidget(button), sample));
    }

    private void addContextLayer() {
        layers.add(DiyUiLayers.Plane.POPUP, new DiyUiLayers.Layer() {
            @Override
            public boolean visible() { return context != null; }

            @Override
            public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                context.drawInLayer(graphics, mouseX, mouseY);
            }

            @Override
            public boolean click(MouseButtonEvent event, boolean doubleClick) {
                if (context.click(event)) return true;
                context = null;
                return false;
            }

            @Override
            public boolean drag(MouseButtonEvent event, double dx, double dy) { return context.drag(event.y()); }

            @Override
            public boolean release(MouseButtonEvent event) { return context.release(); }

            @Override
            public boolean scroll(double x, double y, double amount) { return context.scroll(x, y, amount); }

            @Override
            public boolean key(KeyEvent event) {
                if (event.isEscape()) {
                    context = null;
                    return true;
                }
                return context.key(event);
            }
        });
    }

    private void openContext(Sample sample, double mouseX, double mouseY) {
        closeDropdowns(null);
        context = new DiyContextMenu(font, width, height, mouseX, mouseY, List.of(
                new DiyContextMenu.Entry(label("context.action"), () -> {
                    sample.description = label("context.done");
                    context = null;
                })));
    }

    private void addModal(Sample sample, int x, int y, int buttonWidth) {
        addRenderableWidget(button(x, y, buttonWidth, 20, text("modal"), () -> {
            closeDropdowns(null);
            context = null;
            modal = new DiyModal(font, label("modal"), label("modal.prompt"), () -> true, () -> modal = null,
                    button(0, 0, 1, 20, text("modal.confirm"), () -> {
                        sample.description = label("modal.done");
                        modal = null;
                    }));
            modal.bounds(width, height);
        }));
    }

    private void addModalLayer() {
        layers.add(DiyUiLayers.Plane.MODAL, new DiyUiLayers.Layer() {
            @Override
            public boolean visible() { return modal != null; }

            @Override
            public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
                modal.drawInLayer(graphics, mouseX, mouseY, delta);
            }

            @Override
            public boolean click(MouseButtonEvent event, boolean doubleClick) {
                return modal.click(event, doubleClick);
            }

            @Override
            public boolean key(KeyEvent event) { return modal.key(event); }
        });
    }

    @Override
    protected dev.diylib.theme.Theme theme() {
        return DiyRenderer.DARK;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        extractPanoramaBackdrop(graphics, delta);
    }

    @Override
    protected void drawForeground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        DiyRenderer.withTheme(theme(), () -> drawDebug(graphics, mouseX, mouseY, delta));
    }

    private void drawDebug(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        layers.draw(DiyUiLayers.Plane.TILE, graphics, mouseX, mouseY, delta);
        drawWidgets(graphics, modal == null ? mouseX : -1, modal == null ? mouseY : -1, delta);
        layers.draw(DiyUiLayers.Plane.POPUP, graphics, mouseX, mouseY, delta);
        layers.draw(DiyUiLayers.Plane.MODAL, graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        var event = new MouseButtonEvent(x, y, button);
        boolean doubleClick = false;
        if (layers.click(event, doubleClick)) {
            return true;
        }
        if (event.button() == org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            for (ContextTile tile : contextTiles) {
                if (tile.area().contains(event.x(), event.y())) {
                    openContext(tile.sample(), event.x(), event.y());
                    return true;
                }
            }
        }
        return super.mouseClicked(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        var event = new MouseButtonEvent(x, y, button);
        return layers.release(event) || super.mouseReleased(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        var event = new MouseButtonEvent(x, y, button);
        return layers.drag(event, dx, dy) || super.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        return layers.scroll(x, y, vertical) || super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        var event = new KeyEvent(keyCode, scanCode, modifiers);
        if (layers.key(event)) {
            return true;
        }
        if (tabs.keyPressed(event.key(), event.scanCode(), event.modifiers())) return true;
        if (DiyContextMenu.keyboardShortcut(event) && !contextTiles.isEmpty()) {
            var available = contextTiles.stream().filter(tile -> tile.button() == getFocused()).findFirst();
            ContextTile tile = available.orElse(contextTiles.get(0));
            openContext(tile.sample(), tile.button().getX(), (tile.button().getY() + tile.button().getHeight()));
            return true;
        }
        return super.keyPressed(event.key(), event.scanCode(), event.modifiers());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    boolean previousDebug() { return previousDebug; }

    @Override
    public void removed() {
        DiyClientState.setDebug(previousDebug);
        super.removed();
    }

    private enum Kind {
        DROPDOWN("dropdown", "dropdown.sample"),
        CONTEXT("context", "context.sample"),
        MODAL("modal", "modal.sample"),
        BUTTON("debug.button", "debug.button.sample"),
        SLIDER("debug.slider", "debug.slider.sample"),
        STEPPED("debug.stepped", "debug.slider.sample"),
        RANGE("debug.range", "debug.range.sample"),
        TOGGLE("debug.toggle", "debug.toggle"),
        TILE("debug.tile", "debug.tile.sample");

        private final String title;
        private final String description;

        Kind(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    private static final class Sample {
        private final Kind kind;
        private Component description;
        private int selected = -1;
        private double level = 0.5;
        private int steps = 24;
        private boolean checked;
        private DiyRangeSlider.Range range = new DiyRangeSlider.Range(.25, .75);

        private Sample(Kind kind) {
            this.kind = kind;
            description = label(kind.description);
        }
    }

    private record ContextTile(DiyUiLayers.Area area, Button button, Sample sample) {}
}
