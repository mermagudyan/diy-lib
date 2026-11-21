package dev.diylib.query;

import dev.diylib.core.error.Guard;
import dev.diylib.core.metrics.MetricsRegistry;

import java.util.Collection;
import java.util.Objects;

public final class QueryEngine {
    private final MetricsRegistry metrics;

    public QueryEngine(MetricsRegistry metrics) {
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    public <T> Query<T> from(Collection<T> source) {
        Guard.notNull(source, "source");
        return new Query<>(source, metrics);
    }

    public <T> QueryResult<T> run(Collection<T> source, java.util.function.Consumer<Query<T>> configurator) {
        Guard.notNull(configurator, "configurator");
        Query<T> query = from(source);
        configurator.accept(query);
        return query.execute();
    }

    public MetricsRegistry metrics() {
        return metrics;
    }
}
