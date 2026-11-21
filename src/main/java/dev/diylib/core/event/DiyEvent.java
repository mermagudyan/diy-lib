package dev.diylib.core.event;

import java.time.Instant;

public abstract class DiyEvent {
    private final Instant timestamp = Instant.now();

    public Instant timestamp() {
        return timestamp;
    }

    public String name() {
        return getClass().getSimpleName();
    }
}
