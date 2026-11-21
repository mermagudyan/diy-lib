package dev.diylib.core.event;

import dev.diylib.core.lifecycle.LifecyclePhase;

import java.util.Objects;

public final class ModuleStateChangedEvent extends DiyEvent {
    private final String moduleId;
    private final LifecyclePhase phase;

    public ModuleStateChangedEvent(String moduleId, LifecyclePhase phase) {
        this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
        this.phase = Objects.requireNonNull(phase, "phase");
    }

    public String moduleId() {
        return moduleId;
    }

    public LifecyclePhase phase() {
        return phase;
    }
}
