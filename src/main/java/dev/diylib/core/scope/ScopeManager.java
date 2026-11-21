package dev.diylib.core.scope;

import dev.diylib.core.error.Guard;
import dev.diylib.core.log.DiyLog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public final class ScopeManager {
    private final DiyLog log;
    private final AtomicLong nextId = new AtomicLong();
    private final ThreadLocal<Deque<Scope>> stack = ThreadLocal.withInitial(ArrayDeque::new);
    private final CopyOnWriteArrayList<Scope> roots = new CopyOnWriteArrayList<>();

    public ScopeManager(DiyLog log) {
        this.log = log;
    }

    public Scope open(String name) {
        Scope parent = current().orElse(null);
        Scope scope = new Scope(nextId.incrementAndGet(), name, parent, this, log);
        if (parent == null) {
            roots.add(scope);
        } else if (!parent.addChild(scope)) {
            return open(name);
        }
        stack.get().push(scope);
        log.trace("Opened scope {} (#{})", scope.name(), scope.id());
        return scope;
    }

    public Optional<Scope> current() {
        var deque = stack.get();
        while (deque.peek() != null && !deque.peek().isOpen()) deque.pop();
        return Optional.ofNullable(deque.peek());
    }

    public String currentName() {
        return current().map(Scope::name).orElse("root");
    }

    public void closeCurrent() {
        Scope scope = stack.get().poll();
        if (scope != null) {
            scope.close();
        }
    }

    public void run(String name, Runnable action) {
        Guard.notNull(action, "action");
        Scope scope = open(name);
        try {
            action.run();
        } finally {
            closeAndUnwind(scope);
        }
    }

    public <T> T supply(String name, Supplier<T> action) {
        Guard.notNull(action, "action");
        Scope scope = open(name);
        try {
            return action.get();
        } finally {
            closeAndUnwind(scope);
        }
    }

    private void closeAndUnwind(Scope scope) {
        scope.close();
        Deque<Scope> deque = stack.get();
        if (deque.peek() == scope) {
            deque.poll();
        } else {
            deque.remove(scope);
        }
    }

    public void closeAll() {
        for (Scope root : new ArrayList<>(roots)) {
            try {
                root.close();
            } catch (RuntimeException error) {
                log.error("Failed to close root scope " + root.name(), error);
            }
        }
        roots.clear();
    }

    public int openScopeCount() {
        int count = 0;
        for (Scope root : roots) {
            count += countOpen(root);
        }
        return count;
    }

    private static int countOpen(Scope scope) {
        int count = scope.isOpen() ? 1 : 0;
        for (Scope child : scope.children()) {
            count += countOpen(child);
        }
        return count;
    }

    public List<Scope> roots() {
        return List.copyOf(roots);
    }

    void onScopeClosed(Scope scope) {
        roots.remove(scope);
        Deque<Scope> deque = stack.get();
        deque.remove(scope);
    }
}
