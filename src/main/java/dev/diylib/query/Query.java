package dev.diylib.query;

import dev.diylib.core.error.Guard;
import dev.diylib.core.metrics.MetricsRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public final class Query<T> {
    private final Collection<T> source;
    private final MetricsRegistry metrics;
    private final List<FilterStep<T>> filters = new ArrayList<>();
    private Comparator<? super T> comparator;
    private int limit = Integer.MAX_VALUE;
    private int offset;
    private String name = "query";

    Query(Collection<T> source, MetricsRegistry metrics) {
        this.source = Objects.requireNonNull(source, "source");
        this.metrics = metrics;
    }

    public Query<T> named(String name) {
        this.name = Guard.notBlank(name, "name");
        return this;
    }

    public Query<T> where(Predicate<? super T> predicate) {
        return where("filter", predicate);
    }

    public Query<T> where(String description, Predicate<? super T> predicate) {
        Guard.notNull(predicate, "predicate");
        filters.add(new FilterStep<>(Guard.notBlank(description, "description"), predicate));
        return this;
    }

    public Query<T> orderBy(Comparator<? super T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator");
        return this;
    }

    public Query<T> limit(int limit) {
        Guard.argument(limit >= 0, "limit must be >= 0");
        this.limit = limit;
        return this;
    }

    public Query<T> offset(int offset) {
        Guard.argument(offset >= 0, "offset must be >= 0");
        this.offset = offset;
        return this;
    }

    public QueryPlan plan() {
        List<String> steps = new ArrayList<>();
        for (FilterStep<T> filter : filters) {
            steps.add("where " + filter.description);
        }
        if (comparator != null) {
            steps.add("sort");
        }
        if (offset > 0) {
            steps.add("skip " + offset);
        }
        if (limit != Integer.MAX_VALUE) {
            steps.add("limit " + limit);
        }
        return new QueryPlan(name, steps, source.size());
    }

    public QueryResult<T> execute() {
        long started = System.nanoTime();
        List<T> matched = new ArrayList<>();
        int scanned = 0;
        for (T value : source) {
            scanned++;
            if (matches(value)) {
                matched.add(value);
            }
        }
        if (comparator != null) {
            matched.sort(comparator);
        }
        int from = Math.min(offset, matched.size());
        int to = limit == Integer.MAX_VALUE ? matched.size() : Math.min(matched.size(), from + limit);
        List<T> page = new ArrayList<>(matched.subList(from, to));
        long duration = System.nanoTime() - started;
        if (metrics != null) {
            metrics.counter("query.executed").increment();
            metrics.timer("query.duration").record(duration);
        }
        return new QueryResult<>(page, scanned, matched.size(), duration, plan());
    }

    public long count() {
        long count = 0L;
        for (T value : source) {
            if (matches(value)) {
                count++;
            }
        }
        return count;
    }

    private boolean matches(T value) {
        for (FilterStep<T> filter : filters) {
            try {
                if (!filter.predicate.test(value)) {
                    return false;
                }
            } catch (RuntimeException error) {
                return false;
            }
        }
        return true;
    }

    private record FilterStep<T>(String description, Predicate<? super T> predicate) {
    }
}
