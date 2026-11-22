package dev.diylib;

import dev.diylib.core.DiyRuntime;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.env.EnvironmentDetector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public final class DiyLib implements ModInitializer {
    @Override
    public void onInitialize() {
        DiyEnvironment environment = EnvironmentDetector.detect();
        DiyRuntime runtime = DiyRuntime.create(environment);
        Diy.install(runtime);
        runtime.boot();
        shareSynchronBondage(runtime);

        if (environment.platform() == DiyEnvironment.Platform.SERVER) {
            ServerTickEvents.END_SERVER_TICK.register(server -> runtime.tick());
            ServerLifecycleEvents.SERVER_STOPPING.register(server -> runtime.shutdown());
        }
    }

    private static void shareSynchronBondage(DiyRuntime runtime) {
        var synchron = runtime.tasks().synchronBondage();
        Map<String, BiFunction<String, Supplier<?>, CompletableFuture<?>>> executors =
                Map.of("cpu", synchron::cpu, "io", synchron::io);
        try {
            FabricLoader.getInstance().getObjectShare().putIfAbsent("diylib:synchron_bondage/v1", executors);
        } catch (RuntimeException error) {
            runtime.log().warn("A listener failed while publishing the Synchron bondage bridge", error);
        }
    }
}
