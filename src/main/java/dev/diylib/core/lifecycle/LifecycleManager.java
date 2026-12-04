package dev.diylib.core.lifecycle;

import dev.diylib.api.DiyContext;
import dev.diylib.api.DiyModule;
import dev.diylib.core.error.DiyErrorCode;
import dev.diylib.core.error.DiyException;
import dev.diylib.core.error.Guard;
import dev.diylib.core.event.ModuleStateChangedEvent;
import dev.diylib.core.event.Subscription;
import dev.diylib.core.log.DiyLog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

public final class LifecycleManager {
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_.-]+");

    private final DiyContext context;
    private final DiyLog log;
    private final Map<String, DiyModule> modules = new LinkedHashMap<>();
    private final Map<String, LifecyclePhase> modulePhases = new LinkedHashMap<>();
    private final CopyOnWriteArrayList<LifecycleListener> listeners = new CopyOnWriteArrayList<>();
    private LifecyclePhase phase = LifecyclePhase.NEW;
    private List<DiyModule> ordered = List.of();

    public LifecycleManager(DiyContext context, DiyLog log) {
        this.context = Objects.requireNonNull(context, "context");
        this.log = Objects.requireNonNull(log, "log");
    }

    public synchronized void register(DiyModule module) {
        Guard.notNull(module, "module");
        Guard.state(phase == LifecyclePhase.NEW, "Modules can only be registered before initialize()");
        String id = Guard.notBlank(module.id(), "module id");
        Guard.argument(ID_PATTERN.matcher(id).matches(),
                "Module id must match [a-z0-9_.-]+: " + id);
        if (modules.containsKey(id)) {
            throw new DiyException(DiyErrorCode.ALREADY_REGISTERED, "Module already registered: " + id);
        }
        modules.put(id, module);
        modulePhases.put(id, LifecyclePhase.NEW);
        ordered = List.of();
        log.debug("Registered module {}", id);
    }

    public synchronized void initialize() {
        Guard.state(phase == LifecyclePhase.NEW, "Runtime already initialized (" + phase + ")");
        ordered = resolveOrder();
        phase = LifecyclePhase.INITIALIZING;
        log.info("Initializing {} module(s): {}", ordered.size(), moduleIds(ordered));

        List<DiyModule> initialized = new ArrayList<>();
        for (DiyModule module : ordered) {
            setModulePhase(module.id(), LifecyclePhase.INITIALIZING);
            try {
                initialized.add(module);
                module.init(context);
                setModulePhase(module.id(), LifecyclePhase.INITIALIZED);
            } catch (Exception | LinkageError error) {
                setModulePhase(module.id(), LifecyclePhase.FAILED);
                phase = LifecyclePhase.FAILED;
                log.error("Module '" + module.id() + "' failed to initialize", error);
                var failure = new DiyException(DiyErrorCode.MODULE_FAILED,
                        "Module '" + module.id() + "' failed to initialize", error);
                rollback(initialized, failure);
                throw failure;
            }
        }
        phase = LifecyclePhase.INITIALIZED;
        log.info("All modules initialized");
    }

    public synchronized void start() {
        Guard.state(phase == LifecyclePhase.INITIALIZED, "Runtime is not initialized (" + phase + ")");
        phase = LifecyclePhase.STARTING;
        log.info("Starting modules");
        for (DiyModule module : ordered) {
            setModulePhase(module.id(), LifecyclePhase.STARTING);
            try {
                module.start(context);
                setModulePhase(module.id(), LifecyclePhase.RUNNING);
            } catch (Exception | LinkageError error) {
                setModulePhase(module.id(), LifecyclePhase.FAILED);
                phase = LifecyclePhase.FAILED;
                log.error("Module '" + module.id() + "' failed to start", error);
                var failure = new DiyException(DiyErrorCode.MODULE_FAILED,
                        "Module '" + module.id() + "' failed to start", error);
                rollback(ordered, failure);
                throw failure;
            }
        }
        phase = LifecyclePhase.RUNNING;
        log.info("Runtime is running");
    }

    public synchronized void stop() {
        if (phase == LifecyclePhase.STOPPED || phase == LifecyclePhase.NEW) {
            return;
        }
        phase = LifecyclePhase.STOPPING;
        List<String> failures = new ArrayList<>();
        List<DiyModule> reverse = new ArrayList<>(ordered);
        Collections.reverse(reverse);
        if (reverse.isEmpty()) {
            reverse = new ArrayList<>(modules.values());
            Collections.reverse(reverse);
        }
        for (DiyModule module : reverse) {
            LifecyclePhase modulePhase = modulePhases.getOrDefault(module.id(), LifecyclePhase.NEW);
            if (modulePhase != LifecyclePhase.RUNNING && modulePhase != LifecyclePhase.INITIALIZED) {
                continue;
            }
            try {
                stopModule(module);
            } catch (Exception | LinkageError error) {
                failures.add(module.id());
                log.error("Module '" + module.id() + "' failed to stop", error);
            }
        }
        phase = LifecyclePhase.STOPPED;
        if (!failures.isEmpty()) {
            throw new DiyException(DiyErrorCode.LIFECYCLE_FAILED,
                    "Some modules failed to stop: " + String.join(", ", failures));
        }
        log.info("Runtime stopped");
    }

    private void rollback(List<DiyModule> initialized, DiyException failure) {
        for (int i = initialized.size() - 1; i >= 0; i--) {
            DiyModule module = initialized.get(i);
            try {
                stopModule(module);
            } catch (Exception | LinkageError error) {
                failure.addSuppressed(error);
                log.error("Rollback failed for module '" + module.id() + "'", error);
            }
        }
    }

    private void stopModule(DiyModule module) throws Exception {
        setModulePhase(module.id(), LifecyclePhase.STOPPING);
        try {
            module.stop(context);
            setModulePhase(module.id(), LifecyclePhase.STOPPED);
        } catch (Exception | LinkageError error) {
            setModulePhase(module.id(), LifecyclePhase.FAILED);
            throw error;
        }
    }

    private List<DiyModule> resolveOrder() {
        Map<String, VisitState> states = new LinkedHashMap<>();
        List<DiyModule> result = new ArrayList<>(modules.size());
        for (DiyModule module : modules.values()) {
            visit(module, states, result, new ArrayDeque<>());
        }
        return List.copyOf(result);
    }

    private void visit(DiyModule module, Map<String, VisitState> states,
                       List<DiyModule> result, Deque<String> path) {
        VisitState state = states.getOrDefault(module.id(), VisitState.UNVISITED);
        if (state == VisitState.VISITED) {
            return;
        }
        if (state == VisitState.VISITING) {
            path.addLast(module.id());
            throw new DiyException(DiyErrorCode.DEPENDENCY_CYCLE,
                    "Module dependency cycle: " + String.join(" -> ", path));
        }
        states.put(module.id(), VisitState.VISITING);
        path.addLast(module.id());
        for (String dependency : module.dependencies()) {
            DiyModule target = modules.get(dependency);
            if (target == null) {
                throw new DiyException(DiyErrorCode.DEPENDENCY_MISSING,
                        "Module '" + module.id() + "' depends on missing module '" + dependency + "'");
            }
            visit(target, states, result, path);
        }
        path.removeLast();
        states.put(module.id(), VisitState.VISITED);
        result.add(module);
    }

    private void setModulePhase(String moduleId, LifecyclePhase newPhase) {
        modulePhases.put(moduleId, newPhase);
        for (LifecycleListener listener : listeners) {
            try {
                listener.onPhaseChanged(moduleId, newPhase);
            } catch (RuntimeException error) {
                log.error("Lifecycle listener failed", error);
            }
        }
        context.events().post(new ModuleStateChangedEvent(moduleId, newPhase));
    }

    public synchronized LifecyclePhase phase() {
        return phase;
    }

    public synchronized LifecyclePhase modulePhase(String moduleId) {
        return modulePhases.getOrDefault(moduleId, LifecyclePhase.NEW);
    }

    public synchronized Map<String, LifecyclePhase> modulePhases() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(modulePhases));
    }

    public synchronized List<String> moduleIds() {
        return ordered.isEmpty() ? List.copyOf(modules.keySet()) : moduleIds(ordered);
    }

    public synchronized List<DiyModule> modulesInOrder() {
        return ordered.isEmpty() ? List.copyOf(modules.values()) : ordered;
    }

    public synchronized boolean isRunning() {
        return phase == LifecyclePhase.RUNNING;
    }

    public Subscription onPhaseChanged(LifecycleListener listener) {
        Guard.notNull(listener, "listener");
        listeners.add(listener);
        return new Subscription() {
            private volatile boolean active = true;

            @Override
            public boolean active() {
                return active;
            }

            @Override
            public void close() {
                if (active) {
                    active = false;
                    listeners.remove(listener);
                }
            }
        };
    }

    private static List<String> moduleIds(List<DiyModule> modules) {
        Set<String> ids = new LinkedHashSet<>();
        for (DiyModule module : modules) {
            ids.add(module.id());
        }
        return List.copyOf(ids);
    }

    private enum VisitState {
        UNVISITED,
        VISITING,
        VISITED
    }
}
