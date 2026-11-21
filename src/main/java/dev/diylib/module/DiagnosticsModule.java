package dev.diylib.module;

import dev.diylib.api.DiyContext;
import dev.diylib.api.DiyModule;
import dev.diylib.core.capability.CapabilityKey;
import dev.diylib.diagnostics.DiagnosticsService;

import java.util.Set;

public final class DiagnosticsModule implements DiyModule {
    public static final CapabilityKey<DiagnosticsService> CAPABILITY =
            CapabilityKey.of("diylib", "diagnostics", DiagnosticsService.class);

    private DiagnosticsService service;

    @Override
    public String id() {
        return "diagnostics";
    }

    @Override
    public Set<String> dependencies() {
        return Set.of("core");
    }

    @Override
    public void start(DiyContext context) {
        service = new DiagnosticsService(context);
        context.services().register(DiagnosticsService.class, service);
        context.capabilities().register(CAPABILITY, service);
        context.metrics().gauge("diagnostics.open_scopes", () -> context.scopes().openScopeCount());
        context.metrics().gauge("diagnostics.pending_tasks", () -> context.tasks().pendingCount());
        context.metrics().gauge("diagnostics.modules", () -> context.lifecycle().moduleIds().size());
    }

    @Override
    public void stop(DiyContext context) {
        context.capabilities().revoke(CAPABILITY);
        context.services().unregister(DiagnosticsService.class);
        service = null;
    }

    public DiagnosticsService service() {
        return service;
    }
}
