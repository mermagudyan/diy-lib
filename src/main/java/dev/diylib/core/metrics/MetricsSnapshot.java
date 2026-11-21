package dev.diylib.core.metrics;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;

public record MetricsSnapshot(
        Instant timestamp,
        Map<String, Long> counters,
        Map<String, Double> gauges,
        Map<String, TimerSample> timers
) {
    public MetricsSnapshot {
        Objects.requireNonNull(timestamp, "timestamp");
        counters = Collections.unmodifiableMap(new TreeMap<>(counters));
        gauges = Collections.unmodifiableMap(new TreeMap<>(gauges));
        timers = Collections.unmodifiableMap(new TreeMap<>(timers));
    }

    public int size() {
        return counters.size() + gauges.size() + timers.size();
    }

    public String asText() {
        StringJoiner text = new StringJoiner(System.lineSeparator());
        text.add("metrics at " + timestamp);
        counters.forEach((name, value) -> text.add("  counter " + name + " = " + value));
        gauges.forEach((name, value) -> text.add("  gauge   " + name + " = "
                + String.format(java.util.Locale.ROOT, "%.3f", value)));
        timers.forEach((name, value) -> text.add("  timer   " + name + " = "
                + String.format(java.util.Locale.ROOT,
                "count=%d avg=%.3fms max=%.3fms last=%.3fms",
                value.count(), value.averageMillis(), value.maxMillis(), value.lastMillis())));
        return text.toString();
    }
}
