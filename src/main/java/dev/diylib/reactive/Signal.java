package dev.diylib.reactive;

import dev.diylib.core.error.Guard;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public final class Signal<T> {
    private final CopyOnWriteArrayList<Consumer<? super T>> listeners = new CopyOnWriteArrayList<>();
    private volatile T value;

    public Signal(T initialValue) {
        this.value = Guard.notNull(initialValue, "initialValue");
    }

    public static <T> Signal<T> of(T value) {
        return new Signal<>(value);
    }

    public T get() {
        return value;
    }

    public T peek() {
        return value;
    }

    public void set(T newValue) {
        Guard.notNull(newValue, "newValue");
        T previous = value;
        if (Objects.equals(previous, newValue)) {
            return;
        }
        value = newValue;
        for (Consumer<? super T> listener : listeners) {
            try {
                listener.accept(newValue);
            } catch (RuntimeException ignored) {
            }
        }
    }

    public void update(UnaryOperator<T> updater) {
        Guard.notNull(updater, "updater");
        synchronized (this) {
            T updated = Guard.notNull(updater.apply(value), "updater result");
            set(updated);
        }
    }

    public AutoCloseable subscribe(Consumer<? super T> listener) {
        Guard.notNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public <R> Computed<R> map(Function<? super T, ? extends R> mapper) {
        Guard.notNull(mapper, "mapper");
        return new Computed<>(() -> mapper.apply(value), this);
    }

    public int listenerCount() {
        return listeners.size();
    }

    @Override
    public String toString() {
        return "Signal{" + value + "}";
    }
}
