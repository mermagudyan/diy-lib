package dev.diylib.client.ui;

import dev.diylib.client.DiyClientPlatform;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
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
        public Layout getLayout() { return new FrameLayout(); }
        @Override public void visitChildren(Consumer<AbstractWidget> visitor) {}
        @Override public void doLayout(ScreenRectangle area) {}
    }

    private DiyTestTabs() {}

    static TabNavigationBar create(int width, boolean layers, Consumer<AbstractWidget> add, Consumer<AbstractWidget> remove,
                             Runnable switchPage) {
        var manager = new TabManager(add, remove) {
            @Override
            public void setCurrentTab(Tab tab, boolean playSound) {
                if (tab instanceof Page page && page.layers() != layers) {
                    switchPage.run();
                } else {
                    super.setCurrentTab(tab, playSound);
                }
            }
        };
        var tabs = DiyClientPlatform.navigation(manager, width,
                new Page(Component.translatable("ui.diylib.lab.tab.debug"), false),
                new Page(Component.translatable("ui.diylib.lab.layers.title"), true));
        tabs.selectTab(layers ? 1 : 0, false);
        return tabs;
    }
}
