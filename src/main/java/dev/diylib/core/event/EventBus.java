package dev.diylib.core.event;

import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class EventBus {
    private final DiyLog log;
    private final Map<Class<?>, CopyOnWriteArrayList<Entry<?>>> listeners = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public EventBus(DiyLog log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public <E> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
        return subscribe(type, 0, listener);
    }

    public <E> Subscription subscribe(Class<E> type, int priority, Consumer<? super E> listener) {
        Guard.notNull(type, "type");
        Guard.notNull(listener, "listener");
        Entry<E> entry = new Entry<>(type, priority, sequence.incrementAndGet(), listener);
        listeners.computeIfAbsent(type, ignored -> new CopyOnWriteArrayList<>()).add(entry);
        return entry;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <E> E post(E event) {
        Guard.notNull(event, "event");
        Set<Class<?>> visited = new HashSet<>();
        dispatch(event, event.getClass(), visited);
        for (Class<?> iface : allInterfaces(event.getClass(), new HashSet<>())) {
            dispatch(event, iface, visited);
        }
        return event;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private <E> void dispatch(E event, Class<?> type, Set<Class<?>> visited) {
        if (!visited.add(type)) {
            return;
        }
        CopyOnWriteArrayList<Entry<?>> entries = listeners.get(type);
        if (entries == null || entries.isEmpty()) {
            return;
        }
        List<Entry<?>> snapshot = new ArrayList<>(entries);
        snapshot.sort(Comparator
                .comparingInt((Entry<?> entry) -> entry.priority).reversed()
                .thenComparingLong(entry -> entry.sequence));
        for (Entry entry : snapshot) {
            if (!entry.active) {
                continue;
            }
            try {
                ((Consumer) entry.listener).accept(event);
            } catch (RuntimeException error) {
                log.error("Listener for " + type.getSimpleName() + " failed", error);
            }
        }
    }

    private static Set<Class<?>> allInterfaces(Class<?> type, Set<Class<?>> visited) {
        if (type == null) {
            return visited;
        }
        for (Class<?> iface : type.getInterfaces()) {
            if (visited.add(iface)) {
                allInterfaces(iface, visited);
            }
        }
        allInterfaces(type.getSuperclass(), visited);
        return visited;
    }

    public int subscriberCount() {
        int total = 0;
        for (CopyOnWriteArrayList<Entry<?>> entries : listeners.values()) {
            total += entries.size();
        }
        return total;
    }

    public void clear() {
        for (CopyOnWriteArrayList<Entry<?>> entries : listeners.values()) {
            for (Entry<?> entry : entries) {
                entry.active = false;
            }
        }
        listeners.clear();
    }

    private final class Entry<E> implements Subscription {
        private final Class<E> type;
        private final int priority;
        private final long sequence;
        private final Consumer<? super E> listener;
        private volatile boolean active = true;

        private Entry(Class<E> type, int priority, long sequence, Consumer<? super E> listener) {
            this.type = type;
            this.priority = priority;
            this.sequence = sequence;
            this.listener = listener;
        }

        @Override
        public boolean active() {
            return active;
        }

        @Override
        public void close() {
            if (!active) {
                return;
            }
            active = false;
            CopyOnWriteArrayList<Entry<?>> entries = listeners.get(type);
            if (entries != null) {
                entries.remove(this);
                if (entries.isEmpty()) {
                    listeners.remove(type, entries);
                }
            }
        }
    }
}
