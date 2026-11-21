package dev.diylib.core.lifecycle;

public enum LifecyclePhase {
    NEW,
    INITIALIZING,
    INITIALIZED,
    STARTING,
    RUNNING,
    STOPPING,
    STOPPED,
    FAILED;

    public boolean isRunning() {
        return this == RUNNING;
    }

    public boolean isTerminal() {
        return this == STOPPED || this == FAILED;
    }
}
