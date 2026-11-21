package dev.diylib.reactive;

import dev.diylib.core.error.Guard;

import java.util.concurrent.atomic.AtomicBoolean;

public final class Effect implements AutoCloseable {
    private final Runnable action;
    private final AutoCloseable subscription;
    private final AtomicBoolean disposed = new AtomicBoolean();

    public Effect(Runnable action) {
        this.action = Guard.notNull(action, "action");
        this.subscription = () -> {
        };
    }

    public Effect(Signal<?> signal, Runnable action) {
        this.action = Guard.notNull(action, "action");
        this.subscription = Guard.notNull(signal, "signal").subscribe(ignored -> runNow());
    }

    public Effect runNow() {
        if (!disposed.get()) {
            action.run();
        }
        return this;
    }

    @Override
    public void close() {
        if (disposed.compareAndSet(false, true)) {
            try {
                subscription.close();
            } catch (Exception ignored) {
            }
        }
    }
}
