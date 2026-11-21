package dev.diylib.core.event;

import dev.diylib.core.env.DiyEnvironment;

import java.util.Objects;

public final class RuntimeStoppingEvent extends DiyEvent {
    private final DiyEnvironment environment;

    public RuntimeStoppingEvent(DiyEnvironment environment) {
        this.environment = Objects.requireNonNull(environment, "environment");
    }

    public DiyEnvironment environment() {
        return environment;
    }
}
