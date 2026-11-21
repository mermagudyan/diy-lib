package dev.diylib.core.env;

import java.nio.file.Path;
import java.util.Objects;

public record DiyEnvironment(
        Platform platform,
        String minecraftVersion,
        String loaderVersion,
        String modVersion,
        String apiVersion,
        Path gameDirectory,
        Path configDirectory,
        boolean development
) {
    public DiyEnvironment {
        Objects.requireNonNull(platform, "platform");
        Objects.requireNonNull(minecraftVersion, "minecraftVersion");
        Objects.requireNonNull(loaderVersion, "loaderVersion");
        Objects.requireNonNull(modVersion, "modVersion");
        Objects.requireNonNull(apiVersion, "apiVersion");
        Objects.requireNonNull(gameDirectory, "gameDirectory");
        Objects.requireNonNull(configDirectory, "configDirectory");
    }

    public enum Platform {
        CLIENT,
        SERVER,
        UNKNOWN;

        public boolean isClient() {
            return this == CLIENT;
        }

        public boolean isDedicatedServer() {
            return this == SERVER;
        }
    }

    public Path dataDirectory() {
        return configDirectory.resolve("diylib");
    }

    public String describe() {
        return "DIY Lib " + apiVersion
                + " | Minecraft " + minecraftVersion
                + " | loader " + loaderVersion
                + " | " + platform.name().toLowerCase()
                + (development ? " | development" : "");
    }
}
