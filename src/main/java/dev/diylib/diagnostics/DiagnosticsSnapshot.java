package dev.diylib.diagnostics;

import dev.diylib.core.env.DiyEnvironment;
import dev.diylib.core.lifecycle.LifecyclePhase;
import dev.diylib.core.metrics.MetricsSnapshot;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

public record DiagnosticsSnapshot(
        Instant createdAt,
        DiyEnvironment environment,
        LifecyclePhase lifecyclePhase,
        Map<String, LifecyclePhase> modules,
        MetricsSnapshot metrics,
        int openScopes,
        int pendingTasks,
        long currentTick,
        long uptimeMillis,
        long usedMemoryBytes,
        long maxMemoryBytes
) {
    public DiagnosticsSnapshot {
        modules = Collections.unmodifiableMap(new TreeMap<>(modules));
    }

    public double usedMemoryMiB() {
        return usedMemoryBytes / (1024.0 * 1024.0);
    }

    public double maxMemoryMiB() {
        return maxMemoryBytes / (1024.0 * 1024.0);
    }

    public String asText() {
        StringJoiner text = new StringJoiner(System.lineSeparator());
        text.add("DIY Lib diagnostics");
        text.add("  " + environment.describe());
        text.add("  lifecycle=" + lifecyclePhase + " uptime=" + uptimeMillis + "ms");
        text.add("  modules=" + modules);
        text.add("  scopes=" + openScopes + " pendingTasks=" + pendingTasks + " tick=" + currentTick);
        text.add(String.format(java.util.Locale.ROOT,
                "  memory=%.1f/%.1f MiB", usedMemoryMiB(), maxMemoryMiB()));
        text.add(metrics.asText());
        return text.toString();
    }
}
