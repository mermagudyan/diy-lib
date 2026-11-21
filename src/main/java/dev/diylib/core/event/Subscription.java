package dev.diylib.core.event;

public interface Subscription extends AutoCloseable {
    boolean active();

    @Override
    void close();
}
