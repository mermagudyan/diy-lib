package dev.diylib.core.metrics;

public interface Metric {
    String name();

    String type();

    String value();

    default String display() {
        return name() + " (" + type() + ") = " + value();
    }
}
