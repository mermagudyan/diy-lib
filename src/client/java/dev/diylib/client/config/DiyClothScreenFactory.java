package dev.diylib.client.config;

import dev.diylib.Diy;
import dev.diylib.client.DiyClientState;
import dev.diylib.config.ConfigDocument;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class DiyClothScreenFactory {
    private DiyClothScreenFactory() {
    }

    static Screen create(Screen parent) {
        ConfigDocument document = Diy.config().get("diylib");
        var edit = document.beginEdit().validate("ui.scale", value -> value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isNumber() && value.getAsDouble() >= 0.5 && value.getAsDouble() <= 2,
                "Interface scale must be between 0.5 and 2");
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("DIY Lib Settings"))
                .setSavingRunnable(() -> {
                    edit.apply();
                    DiyClientState.load();
                });
        ConfigEntryBuilder entries = builder.entryBuilder();

        ConfigCategory ui = builder.getOrCreateCategory(Component.literal("Interface"));
        ui.addEntry(entries.startBooleanToggle(Component.literal("Debug details"),
                        document.getBoolean("ui.debug", false))
                .setDefaultValue(false)
                .setSaveConsumer(value -> edit.setBoolean("ui.debug", value))
                .build());
        ui.addEntry(entries.startDoubleField(Component.literal("Interface scale"),
                        document.getDouble("ui.scale", 1.0))
                .setDefaultValue(1.0)
                .setMin(0.5)
                .setMax(2.0)
                .setTooltip(Component.literal("Reserved for data-driven layouts. 1.0 is the default."))
                .setSaveConsumer(value -> edit.setDouble("ui.scale", value))
                .build());
        return builder.build();
    }
}
