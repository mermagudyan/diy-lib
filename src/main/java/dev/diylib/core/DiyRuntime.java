package dev.diylib.core;

import dev.diylib.animation.AnimationManager;
import dev.diylib.api.DiyContext;
import dev.diylib.cache.CacheManager;
import dev.diylib.config.ConfigManager;
import dev.diylib.core.capability.CapabilityRegistry;
import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.event.EventBus;
import dev.diylib.core.event.RuntimeReadyEvent;
import dev.diylib.core.event.RuntimeStoppingEvent;
import dev.diylib.core.lifecycle.LifecycleManager;
import dev.diylib.core.log.DiyLog;
import dev.diylib.core.metrics.MetricsRegistry;
import dev.diylib.core.scope.ScopeManager;
import dev.diylib.core.service.ServiceRegistry;
import dev.diylib.module.CoreModule;
import dev.diylib.module.DiagnosticsModule;
import dev.diylib.profiler.Profiler;
import dev.diylib.query.QueryEngine;
import dev.diylib.tasks.TaskScheduler;
import dev.diylib.theme.ThemeManager;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DiyRuntime {
    private final DiyEnvironment environment;
    private final DiyLog log;
    private final EventBus events;
    private final ServiceRegistry services;
    private final CapabilityRegistry capabilities;
    private final ScopeManager scopes;
    private final MetricsRegistry metrics;
    private final ConfigManager config;
    private final TaskScheduler tasks;
    private final CacheManager caches;
    private final Profiler profiler;
    private final ThemeManager themes;
    private final AnimationManager animations;
    private final QueryEngine queries;
    private final DiyContext context;
    private final LifecycleManager lifecycle;
    private final AtomicBoolean booted = new AtomicBoolean();
    private final AtomicBoolean stopping = new AtomicBoolean();
    private final long createdAtNanos = System.nanoTime();
    private volatile long startedAtNanos;

    private DiyRuntime(DiyEnvironment environment) {
        this.environment = Objects.requireNonNull(environment, "environment");
        this.log = DiyLog.root();
        this.events = new EventBus(log);
        this.services = new ServiceRegistry(log);
        this.capabilities = new CapabilityRegistry(log);
        this.scopes = new ScopeManager(log);
        this.metrics = new MetricsRegistry();
        this.config = new ConfigManager(environment, log);
        this.tasks = new TaskScheduler(log, metrics);
        this.caches = new CacheManager(log);
        this.profiler = new Profiler();
        this.themes = new ThemeManager();
        this.animations = new AnimationManager();
        this.queries = new QueryEngine(metrics);
        this.context = new DiyContext(this);
        this.lifecycle = new LifecycleManager(context, log);
        metrics.gauge("runtime.uptime_ms", this::uptimeMillis);
        metrics.gauge("runtime.scopes", this::openScopes);
        metrics.gauge("runtime.services", services::size);
        metrics.gauge("runtime.capabilities", capabilities::size);
        metrics.gauge("runtime.caches", caches::size);
    }

    public static DiyRuntime create(DiyEnvironment environment) {
        return new DiyRuntime(environment);
    }

    public void boot() {
        if (!booted.compareAndSet(false, true)) {
            return;
        }
        try {
            lifecycle.register(new CoreModule());
            lifecycle.register(new DiagnosticsModule());
            lifecycle.initialize();
            lifecycle.start();
            startedAtNanos = System.nanoTime();
            events.post(new RuntimeReadyEvent(environment));
            log.info("{} ready in {} ms", environment.describe(), uptimeMillis());
        } catch (RuntimeException error) {
            log.error("DIY Lib failed to boot", error);
            try {
                lifecycle.stop();
            } catch (RuntimeException stopError) {
                error.addSuppressed(stopError);
                log.error("Cleanup after failed boot also failed", stopError);
            }
            if (stopping.compareAndSet(false, true)) {
                try {
                    releaseResources();
                } catch (RuntimeException cleanupError) {
                    error.addSuppressed(cleanupError);
                    log.error("Resource release after failed boot also failed", cleanupError);
                }
            }
            throw error;
        }
    }

    public void tick() {
        if (!lifecycle.isRunning()) {
            return;
        }
        tasks.tick();
    }

    public void shutdown() {
        if (!stopping.compareAndSet(false, true)) {
            return;
        }
        events.post(new RuntimeStoppingEvent(environment));
        try {
            lifecycle.stop();
        } catch (DiyException error) {
            log.error("Lifecycle shutdown reported errors", error);
        } finally {
            try {
                // save settings even if a module fails to stop
                config.saveAll();
            } catch (RuntimeException error) {
                log.error("Could not save configs during shutdown", error);
            }
            releaseResources();
            log.info("DIY Lib stopped after {} ms", uptimeMillis());
        }
    }

    private void releaseResources() {
        tasks.shutdown();
        animations.clear();
        scopes.closeAll();
        caches.invalidateAll();
        events.clear();
        services.clear();
        capabilities.clear();
    }

    public long uptimeMillis() {
        long started = startedAtNanos;
        return started == 0L ? (System.nanoTime() - createdAtNanos) / 1_000_000L
                : (System.nanoTime() - started) / 1_000_000L;
    }

    private int openScopes() {
        return scopes.openScopeCount();
    }

    public DiyEnvironment environment() {
        return environment;
    }

    public DiyLog log() {
        return log;
    }

    public EventBus events() {
        return events;
    }

    public ServiceRegistry services() {
        return services;
    }

    public CapabilityRegistry capabilities() {
        return capabilities;
    }

    public ScopeManager scopes() {
        return scopes;
    }

    public MetricsRegistry metrics() {
        return metrics;
    }

    public ConfigManager config() {
        return config;
    }

    public TaskScheduler tasks() {
        return tasks;
    }

    public CacheManager caches() {
        return caches;
    }

    public Profiler profiler() {
        return profiler;
    }

    public ThemeManager themes() {
        return themes;
    }

    public AnimationManager animations() {
        return animations;
    }

    public QueryEngine queries() {
        return queries;
    }

    public DiyContext context() {
        return context;
    }

    public LifecycleManager lifecycle() {
        return lifecycle;
    }

    public boolean isRunning() {
        return lifecycle.isRunning();
    }
}
