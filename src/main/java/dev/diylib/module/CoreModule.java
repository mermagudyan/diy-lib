package dev.diylib.module;

import com.google.gson.JsonObject;
import dev.diylib.api.DiyContext;
import dev.diylib.api.DiyModule;
import dev.diylib.core.DiyRuntime;
import dev.diylib.core.capability.CapabilityKey;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.event.EventBus;

public final class CoreModule implements DiyModule {
    public static final CapabilityKey<DiyRuntime> RUNTIME_CAPABILITY =
            CapabilityKey.of("diylib", "runtime", DiyRuntime.class);

    @Override
    public String id() {
        return "core";
    }

    @Override
    public void start(DiyContext context) {
        context.services().register(DiyRuntime.class, context.runtime());
        context.services().register(DiyEnvironment.class, context.environment());
        context.services().register(EventBus.class, context.events());
        context.capabilities().register(RUNTIME_CAPABILITY, context.runtime());

        context.config().register("diylib", defaultConfig());
        context.log().info("Core module started for {}", context.environment().platform());
    }

    @Override
    public void stop(DiyContext context) {
        context.config().saveAll();
    }

    private static JsonObject defaultConfig() {
        JsonObject root = new JsonObject();
        JsonObject ui = new JsonObject();
        ui.addProperty("theme", "diylib:dark");
        ui.addProperty("scale", 1.0);
        ui.addProperty("debug", false);
        root.add("ui", ui);
        JsonObject query = new JsonObject();
        query.addProperty("demo.limit", 8);
        root.add("query", query);
        return root;
    }
}
