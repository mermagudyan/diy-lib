package dev.diylib.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class DiyKeyMappings {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("diylib", "main"));

    public static final KeyMapping OPEN_MENU = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.diylib.open_ui", InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_RBRACKET, CATEGORY));

    public static final KeyMapping OPEN_DEBUG = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.diylib.open_debug", InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_L, CATEGORY));

    private DiyKeyMappings() {
    }

    public static void register() {
    }

    public static Component shortcutLabel(KeyMapping mapping) {
        return Component.translatable("key.diylib.shift_alt", mapping.getTranslatedKeyMessage());
    }
}
