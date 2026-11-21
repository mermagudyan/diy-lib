package dev.diylib.client.config;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

public final class DiyClothIntegration {
    private DiyClothIntegration() {
    }

    public static boolean isAvailable() {
        return FabricLoader.getInstance().isModLoaded("cloth-config")
                || FabricLoader.getInstance().isModLoaded("cloth_config");
    }

    public static Screen create(Screen parent) {
        if (!isAvailable()) {
            return null;
        }
        return DiyClothScreenFactory.create(parent);
    }
}
