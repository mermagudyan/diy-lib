package dev.diylib.core.metrics;

import dev.diylib.core.error.Guard;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;

public final class MetricsRegistry {
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final Map<String, Gauge> gauges = new ConcurrentHashMap<>();
    private final Map<String, Timer> timers = new ConcurrentHashMap<>();

    public Counter counter(String name) {
        String id = Guard.notBlank(name, "name");
        return counters.computeIfAbsent(id, Counter::new);
    }

    public Gauge gauge(String name, DoubleSupplier supplier) {
        String id = Guard.notBlank(name, "name");
        Gauge existing = gauges.get(id);
        if (existing != null) {
            existing.setSupplier(supplier);
            return existing;
        }
        Gauge created = new Gauge(id, supplier);
        Gauge raced = gauges.putIfAbsent(id, created);
        return raced == null ? created : raced;
    }

    public Timer timer(String name) {
        String id = Guard.notBlank(name, "name");
        return timers.computeIfAbsent(id, Timer::new);
    }

    public Optional<Counter> counterIfPresent(String name) {
        return Optional.ofNullable(counters.get(name));
    }

    public Optional<Gauge> gaugeIfPresent(String name) {
        return Optional.ofNullable(gauges.get(name));
    }

    public Optional<Timer> timerIfPresent(String name) {
        return Optional.ofNullable(timers.get(name));
    }

    public List<Metric> metrics() {
        List<Metric> all = new ArrayList<>(counters.size() + gauges.size() + timers.size());
        all.addAll(counters.values());
        all.addAll(gauges.values());
        all.addAll(timers.values());
        all.sort(Comparator.comparing(Metric::name));
        return Collections.unmodifiableList(all);
    }

    public MetricsSnapshot snapshot() {
        Map<String, Long> counterValues = new LinkedHashMap<>();
        counters.forEach((name, counter) -> counterValues.put(name, counter.get()));

        Map<String, Double> gaugeValues = new LinkedHashMap<>();
        gauges.forEach((name, gauge) -> gaugeValues.put(name, gauge.get()));

        Map<String, TimerSample> timerValues = new LinkedHashMap<>();
        timers.forEach((name, timer) -> timerValues.put(name, timer.sample()));

        return new MetricsSnapshot(Instant.now(), counterValues, gaugeValues, timerValues);
    }

    public void reset() {
        counters.values().forEach(Counter::reset);
        timers.clear();
    }

    public int size() {
        return counters.size() + gauges.size() + timers.size();
    }
}
