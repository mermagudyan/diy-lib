package dev.diylib.core.cancel;

import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CancellationToken {
    private static final CancellationToken NONE = new CancellationToken(false);
    private static final AutoCloseable NO_SUBSCRIPTION = () -> {};

    private final boolean cancellable;
    private final List<Callback> callbacks = new ArrayList<>();
    private volatile boolean cancelled;

    private CancellationToken(boolean cancellable) {
        this.cancellable = cancellable;
    }

    public static CancellationToken create() {
        return new CancellationToken(true);
    }

    public static CancellationToken none() {
        return NONE;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void throwIfCancelled() {
        if (isCancelled()) throw new DiyException(DiyErrorCode.CANCELLED, "Operation was cancelled");
    }

    public AutoCloseable onCancel(Runnable callback) {
        Objects.requireNonNull(callback, "callback");
        if (!cancellable) return NO_SUBSCRIPTION;
        synchronized (callbacks) {
            if (!cancelled) {
                var entry = new Callback(callback);
                callbacks.add(entry);
                return () -> {
                    synchronized (callbacks) {
                        callbacks.remove(entry);
                    }
                };
            }
        }
        callback.run();
        return NO_SUBSCRIPTION;
    }

    public boolean cancel() {
        if (!cancellable) return false;
        List<Callback> pending;
        synchronized (callbacks) {
            if (cancelled) return false;
            cancelled = true;
            pending = List.copyOf(callbacks);
            callbacks.clear();
        }
        for (Callback entry : pending) {
            try {
                entry.action.run();
            } catch (RuntimeException ignored) {
            }
        }
        return true;
    }

    public CancellationToken child() {
        var child = create();
        onCancel(child::cancel);
        return child;
    }

    private static final class Callback {
        private final Runnable action;

        private Callback(Runnable action) {
            this.action = action;
        }
    }
}
