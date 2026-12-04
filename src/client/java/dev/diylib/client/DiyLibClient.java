package dev.diylib.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.diylib.Diy;
import dev.diylib.client.ui.DiyHomeScreen;
import dev.diylib.client.ui.PlitkiTest;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class DiyLibClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DiyClientState.load();
        DiyThemeResources.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!Diy.isInstalled() || !Diy.isRunning()) {
                return;
            }
            Diy.runtime().tick();
            Diy.animations().tick(client.getDeltaFrameTime() / 20.0);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            dev.diylib.client.ui.LegacyCursor.close();
            dev.diylib.client.ui.DiyBlur.reset();
            if (Diy.isInstalled()) {
                Diy.runtime().shutdown();
            }
        });

        if (Boolean.getBoolean("diylib.debug")) registerDebugUi();
    }

    private static void registerDebugUi() {
        var shortcuts = List.of(new Shortcut(DiyKeyMappings.OPEN_MENU, DiyLibClient::openConsole),
                new Shortcut(DiyKeyMappings.OPEN_DEBUG, PlitkiTest::toggleDebug));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!Diy.isRunning()) return;
            for (Shortcut shortcut : shortcuts) shortcut.tick(client);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof KeyBindsScreen) {
                return;
            }
            ScreenKeyboardEvents.allowKeyPress(screen).register((current, key, scan, modifiers) ->
                    !modifiersDown(client) || allowShortcut(client, shortcuts, mapping -> mapping.matches(key, scan)));
            ScreenMouseEvents.allowMouseClick(screen).register((current, mouseX, mouseY, button) ->
                    !modifiersDown(client) || allowShortcut(client, shortcuts, mapping -> mapping.matchesMouse(button)));
        });

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> Diy.log().info("Open the DIY console with Shift + Alt + {}",
                DiyKeyMappings.OPEN_MENU.getTranslatedKeyMessage().getString()));
    }

    private static boolean allowShortcut(Minecraft client, List<Shortcut> shortcuts, Predicate<KeyMapping> matches) {
        for (Shortcut shortcut : shortcuts) {
            if (matches.test(shortcut.mapping)) {
                shortcut.press(client);
                return false;
            }
        }
        return true;
    }

    private static boolean modifiersDown(Minecraft client) {
        return (InputConstants.isKeyDown(client.getWindow().getWindow(), InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(client.getWindow().getWindow(), InputConstants.KEY_RSHIFT))
                && (InputConstants.isKeyDown(client.getWindow().getWindow(), InputConstants.KEY_LALT)
                || InputConstants.isKeyDown(client.getWindow().getWindow(), InputConstants.KEY_RALT));
    }

    private static void openConsole(Minecraft client) {
        if (DiyHomeScreen.OPEN) {
            client.setScreen(null);
            return;
        }
        client.setScreen(new DiyHomeScreen());
    }

    private static final class Shortcut {
        private final KeyMapping mapping;
        private final Consumer<Minecraft> action;
        private boolean held;

        private Shortcut(KeyMapping mapping, Consumer<Minecraft> action) {
            this.mapping = mapping;
            this.action = action;
        }

        private void press(Minecraft client) {
            if (held) return;
            held = true;
            action.accept(client);
        }

        private void tick(Minecraft client) {
            var key = KeyBindingHelper.getBoundKeyOf(mapping);
            boolean buttonDown = !mapping.isUnbound() && (key.getType() == InputConstants.Type.KEYSYM
                    ? InputConstants.isKeyDown(client.getWindow().getWindow(), key.getValue()) : mapping.isDown());
            if (client.isWindowActive() && buttonDown && modifiersDown(client)
                    && !(DiyClientPlatform.screen(client) instanceof KeyBindsScreen)) {
                press(client);
            } else {
                held = false;
            }
            while (mapping.consumeClick()) {
            }
        }
    }
}
