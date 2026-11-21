package dev.diylib.api;

import dev.diylib.animation.AnimationManager;
import dev.diylib.cache.CacheManager;
import dev.diylib.config.ConfigManager;
import dev.diylib.core.DiyRuntime;
import dev.diylib.core.capability.CapabilityRegistry;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.event.EventBus;
import dev.diylib.core.lifecycle.LifecycleManager;
import dev.diylib.core.log.DiyLog;
import dev.diylib.core.metrics.MetricsRegistry;
import dev.diylib.core.scope.ScopeManager;
import dev.diylib.core.service.ServiceRegistry;
import dev.diylib.profiler.Profiler;
import dev.diylib.query.QueryEngine;
import dev.diylib.tasks.TaskScheduler;
import dev.diylib.theme.ThemeManager;

public record DiyContext(DiyRuntime runtime) {
    public DiyEnvironment environment() {
        return runtime.environment();
    }

    public DiyLog log() {
        return runtime.log();
    }

    public EventBus events() {
        return runtime.events();
    }

    public ServiceRegistry services() {
        return runtime.services();
    }

    public CapabilityRegistry capabilities() {
        return runtime.capabilities();
    }

    public ScopeManager scopes() {
        return runtime.scopes();
    }

    public ConfigManager config() {
        return runtime.config();
    }

    public TaskScheduler tasks() {
        return runtime.tasks();
    }

    public CacheManager caches() {
        return runtime.caches();
    }

    public MetricsRegistry metrics() {
        return runtime.metrics();
    }

    public Profiler profiler() {
        return runtime.profiler();
    }

    public ThemeManager themes() {
        return runtime.themes();
    }

    public AnimationManager animations() {
        return runtime.animations();
    }

    public QueryEngine queries() {
        return runtime.queries();
    }

    public LifecycleManager lifecycle() {
        return runtime.lifecycle();
    }
}
