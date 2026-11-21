package dev.diylib.api;

import java.util.Set;

public interface DiyModule {
    String id();

    default Set<String> dependencies() {
        return Set.of();
    }

    default void init(DiyContext context) throws Exception {
    }

    default void start(DiyContext context) throws Exception {
    }

    default void stop(DiyContext context) throws Exception {
    }
}
