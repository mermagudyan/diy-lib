package dev.diylib.diagnostics;

import dev.diylib.api.DiyContext;
import dev.diylib.core.DiyRuntime;

import java.time.Instant;
import java.util.Objects;

public final class DiagnosticsService {
    private final DiyContext context;

    public DiagnosticsService(DiyContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    public DiagnosticsSnapshot snapshot() {
        DiyRuntime runtime = context.runtime();
        Runtime jvm = Runtime.getRuntime();
        long used = jvm.totalMemory() - jvm.freeMemory();
        return new DiagnosticsSnapshot(
                Instant.now(),
                context.environment(),
                context.lifecycle().phase(),
                context.lifecycle().modulePhases(),
                context.metrics().snapshot(),
                context.scopes().openScopeCount(),
                context.tasks().pendingCount(),
                context.tasks().currentTick(),
                runtime.uptimeMillis(),
                used,
                jvm.maxMemory()
        );
    }

    public String report() {
        return snapshot().asText();
    }

    public DiyContext context() {
        return context;
    }
}
