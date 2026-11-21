package dev.diylib.core.lifecycle;

@FunctionalInterface
public interface LifecycleListener {
    void onPhaseChanged(String moduleId, LifecyclePhase phase);
}
