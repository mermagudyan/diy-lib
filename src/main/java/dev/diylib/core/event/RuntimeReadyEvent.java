package dev.diylib.core.event;

import dev.diylib.core.env.DiyEnvironment;

import java.util.Objects;

public final class RuntimeReadyEvent extends DiyEvent {
    private final DiyEnvironment environment;

    public RuntimeReadyEvent(DiyEnvironment environment) {
        this.environment = Objects.requireNonNull(environment, "environment");
    }

    public DiyEnvironment environment() {
        return environment;
    }
}
