package dev.diylib.tasks;

public interface TaskHandle {
    long id();

    String name();

    TaskState state();

    long runAtTick();

    default boolean isDone() {
        return state().isTerminal();
    }

    boolean cancel();
}
