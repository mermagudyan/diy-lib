package dev.diylib;

import dev.diylib.animation.AnimationManager;
import dev.diylib.api.DiyApiVersion;
import dev.diylib.api.DiyContext;
import dev.diylib.cache.CacheManager;
import dev.diylib.config.ConfigManager;
import dev.diylib.core.DiyRuntime;
import dev.diylib.core.capability.CapabilityRegistry;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.event.EventBus;
import dev.diylib.core.log.DiyLog;
import dev.diylib.core.metrics.MetricsRegistry;
import dev.diylib.core.scope.ScopeManager;
import dev.diylib.core.service.ServiceRegistry;
import dev.diylib.profiler.Profiler;
import dev.diylib.query.QueryEngine;
import dev.diylib.tasks.SynchronBondage;
import dev.diylib.tasks.TaskScheduler;
import dev.diylib.theme.ThemeManager;

import java.util.Objects;

public final class Diy {
    private static volatile DiyRuntime runtime;

    private Diy() {
    }

    public static void install(DiyRuntime newRuntime) {
        Objects.requireNonNull(newRuntime, "runtime");
        synchronized (Diy.class) {
            if (runtime != null && runtime != newRuntime) {
                throw new DiyException(DiyErrorCode.ALREADY_REGISTERED, "DIY Lib runtime is already installed");
            }
            runtime = newRuntime;
        }
    }

    public static boolean isInstalled() {
        return runtime != null;
    }

    public static boolean isRunning() {
        DiyRuntime current = runtime;
        return current != null && current.isRunning();
    }

    public static DiyRuntime runtime() {
        DiyRuntime current = runtime;
        if (current == null) {
            throw new DiyException(DiyErrorCode.INVALID_STATE, "DIY Lib is not initialized yet");
        }
        return current;
    }

    public static DiyContext context() {
        return runtime().context();
    }

    public static DiyEnvironment environment() {
        return runtime().environment();
    }

    public static DiyLog log() {
        return runtime().log();
    }

    public static EventBus events() {
        return runtime().events();
    }

    public static ServiceRegistry services() {
        return runtime().services();
    }

    public static CapabilityRegistry capabilities() {
        return runtime().capabilities();
    }

    public static ScopeManager scopes() {
        return runtime().scopes();
    }

    public static MetricsRegistry metrics() {
        return runtime().metrics();
    }

    public static ConfigManager config() {
        return runtime().config();
    }

    public static TaskScheduler tasks() {
        return runtime().tasks();
    }

    public static SynchronBondage synchronBondage() {
        return tasks().synchronBondage();
    }

    public static CacheManager caches() {
        return runtime().caches();
    }

    public static Profiler profiler() {
        return runtime().profiler();
    }

    public static ThemeManager themes() {
        return runtime().themes();
    }

    public static AnimationManager animations() {
        return runtime().animations();
    }

    public static QueryEngine queries() {
        return runtime().queries();
    }

    public static String apiVersion() {
        return DiyApiVersion.STRING;
    }
}
