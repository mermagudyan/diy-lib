package dev.diylib.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class DiyKeyMappings {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("diylib", "main"));

    public static final KeyMapping OPEN_MENU = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.diylib.open_ui", InputConstants.Type.KEYSYM,
                    InputConstants.KEY_RBRACKET, CATEGORY));

    public static final KeyMapping OPEN_DEBUG = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.diylib.open_debug", InputConstants.Type.KEYSYM,
                    InputConstants.KEY_L, CATEGORY));

    private DiyKeyMappings() {
    }

    public static void register() {
    }

    public static Component shortcutLabel(KeyMapping mapping) {
        return Component.translatable("key.diylib.shift_alt", mapping.getTranslatedKeyMessage());
    }
}
