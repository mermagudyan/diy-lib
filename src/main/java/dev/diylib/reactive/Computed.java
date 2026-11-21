package dev.diylib.reactive;

import dev.diylib.core.error.Guard;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Computed<T> {
    private final Supplier<T> supplier;
    private final AutoCloseable subscription;
    private final CopyOnWriteArrayList<Consumer<? super T>> listeners = new CopyOnWriteArrayList<>();
    private volatile T value;
    private volatile boolean dirty = true;
    private volatile boolean disposed;

    Computed(Supplier<T> supplier, Signal<?> source) {
        this.supplier = Objects.requireNonNull(supplier, "supplier");
        Guard.notNull(source, "source");
        this.subscription = source.subscribe(ignored -> invalidate());
    }

    public T get() {
        if (disposed) {
            return value;
        }
        if (dirty) {
            synchronized (this) {
                if (dirty) {
                    value = Guard.notNull(supplier.get(), "computed result");
                    dirty = false;
                }
            }
        }
        return value;
    }

    public AutoCloseable subscribe(Consumer<? super T> listener) {
        Guard.notNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void invalidate() {
        if (disposed) {
            return;
        }
        dirty = true;
        T updated = get();
        for (Consumer<? super T> listener : listeners) {
            try {
                listener.accept(updated);
            } catch (RuntimeException ignored) {
            }
        }
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        try {
            subscription.close();
        } catch (Exception ignored) {
        }
        listeners.clear();
    }

    public boolean isDisposed() {
        return disposed;
    }
}
