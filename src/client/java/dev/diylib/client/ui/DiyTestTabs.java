package dev.diylib.client.ui;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class DiyTestTabs {
    private record Page(Component title, boolean layers) implements Tab {
        @Override public Component getTabTitle() { return title; }
        @Override public Component getTabExtraNarration() { return Component.empty(); }
        @Override public Layout getLayout() { return new FrameLayout(); }
        @Override public void visitChildren(Consumer<AbstractWidget> visitor) {}
        @Override public void doLayout(ScreenRectangle area) {}
    }

    private DiyTestTabs() {}

    static MenuTabBar create(int width, boolean layers, Consumer<AbstractWidget> add, Consumer<AbstractWidget> remove,
                             Runnable switchPage) {
        var manager = new TabManager(add, remove, tab -> {
            if (((Page) tab).layers() != layers) switchPage.run();
        }, tab -> {});
        var tabs = MenuTabBar.builder(manager, width).addTabs(
                new Page(Component.translatable("ui.diylib.lab.tab.debug"), false),
                new Page(Component.translatable("ui.diylib.lab.layers.title"), true)).build();
        tabs.arrangeElements(width);
        tabs.selectTab(layers ? 1 : 0, false);
        return tabs;
    }
}
