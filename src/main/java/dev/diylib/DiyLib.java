package dev.diylib;

import dev.diylib.core.DiyRuntime;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.env.EnvironmentDetector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class DiyLib implements ModInitializer {
    @Override
    public void onInitialize() {
        DiyEnvironment environment = EnvironmentDetector.detect();
        DiyRuntime runtime = DiyRuntime.create(environment);
        Diy.install(runtime);
        runtime.boot();

        if (environment.platform() == DiyEnvironment.Platform.SERVER) {
            ServerTickEvents.END_SERVER_TICK.register(server -> runtime.tick());
            ServerLifecycleEvents.SERVER_STOPPING.register(server -> runtime.shutdown());
        }
    }
}
