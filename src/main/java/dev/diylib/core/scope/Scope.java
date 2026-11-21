package dev.diylib.core.scope;

import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Scope implements AutoCloseable {
    private final long id;
    private final String name;
    private final Scope parent;
    private final ScopeManager manager;
    private final DiyLog log;
    private final long createdAtNanos = System.nanoTime();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final CopyOnWriteArrayList<Scope> children = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Runnable> closeHooks = new CopyOnWriteArrayList<>();
    private final Map<String, Object> attributes = new ConcurrentHashMap<>();

    Scope(long id, String name, Scope parent, ScopeManager manager, DiyLog log) {
        this.id = id;
        this.name = Guard.notBlank(name, "name");
        this.parent = parent;
        this.manager = manager;
        this.log = log;
    }

    public long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Optional<Scope> parent() {
        return Optional.ofNullable(parent);
    }

    public boolean isOpen() {
        return !closed.get();
    }

    public long ageNanos() {
        return System.nanoTime() - createdAtNanos;
    }

    public List<Scope> children() {
        return List.copyOf(children);
    }

    synchronized boolean addChild(Scope child) {
        if (closed.get()) return false;
        children.add(child);
        return true;
    }

    public Map<String, Object> attributes() {
        return Collections.unmodifiableMap(attributes);
    }

    public Scope attribute(String key, Object value) {
        Guard.notBlank(key, "key");
        if (value == null) {
            attributes.remove(key);
        } else {
            attributes.put(key, value);
        }
        return this;
    }

    public Optional<Object> attribute(String key) {
        return Optional.ofNullable(attributes.get(key));
    }

    public AutoCloseable onClose(Runnable hook) {
        Guard.notNull(hook, "hook");
        if (closed.get()) {
            hook.run();
            return () -> {
            };
        }
        closeHooks.add(hook);
        // check again in case the scope closed during registration
        if (closed.get() && closeHooks.remove(hook)) {
            hook.run();
        }
        return () -> closeHooks.remove(hook);
    }

    @Override
    public void close() {
        List<Scope> ownedChildren;
        synchronized (this) {
            if (!closed.compareAndSet(false, true)) return;
            ownedChildren = List.copyOf(children);
            children.clear();
        }
        for (Scope child : ownedChildren) {
            try {
                child.close();
            } catch (RuntimeException error) {
                log.error("Failed to close child scope " + child.name(), error);
            }
        }
        for (Runnable hook : closeHooks) {
            try {
                hook.run();
            } catch (RuntimeException error) {
                log.error("Close hook failed in scope " + name, error);
            }
        }
        closeHooks.clear();
        attributes.clear();
        if (parent != null) {
            parent.children.remove(this);
        }
        manager.onScopeClosed(this);
        log.trace("Closed scope {} (#{}) after {} ms", name, id, ageNanos() / 1_000_000L);
    }

    @Override
    public String toString() {
        return "Scope{" + name + ", id=" + id + ", open=" + isOpen() + ", children=" + children.size() + "}";
    }
}
