package dev.diylib.core.env;

import dev.diylib.api.DiyApiVersion;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.api.EnvType;

import java.nio.file.Path;
import java.util.Optional;

public final class EnvironmentDetector {
    private EnvironmentDetector() {
    }

    public static DiyEnvironment detect() {
        FabricLoader loader = FabricLoader.getInstance();
        DiyEnvironment.Platform platform = switch (loader.getEnvironmentType()) {
            case CLIENT -> DiyEnvironment.Platform.CLIENT;
            case SERVER -> DiyEnvironment.Platform.SERVER;
        };

        String minecraftVersion = modVersion("minecraft").orElse("unknown");
        String loaderVersion = modVersion("fabricloader").orElse("unknown");
        String modVersion = modVersion("diylib").orElse("development");
        Path gameDirectory = loader.getGameDir();
        Path configDirectory = loader.getConfigDir();

        return new DiyEnvironment(
                platform,
                minecraftVersion,
                loaderVersion,
                modVersion,
                DiyApiVersion.STRING,
                gameDirectory,
                configDirectory,
                loader.isDevelopmentEnvironment()
        );
    }

    private static Optional<String> modVersion(String id) {
        return FabricLoader.getInstance()
                .getModContainer(id)
                .map(ModContainer::getMetadata)
                .map(metadata -> metadata.getVersion().getFriendlyString());
    }

    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }
}
