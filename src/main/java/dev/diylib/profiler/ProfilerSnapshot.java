package dev.diylib.profiler;

import java.util.Collections;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

public record ProfilerSnapshot(
        Map<String, ProfileSection> sections,
        long frameSamples,
        double averageFrameMillis,
        double p50FrameMillis,
        double p95FrameMillis,
        double lastFrameMillis
) {
    public ProfilerSnapshot {
        sections = Collections.unmodifiableMap(new TreeMap<>(sections));
    }

    public String asText() {
        StringJoiner text = new StringJoiner(System.lineSeparator());
        text.add(String.format(java.util.Locale.ROOT,
                "frame avg=%.2fms p50=%.2fms p95=%.2fms last=%.2fms samples=%d",
                averageFrameMillis, p50FrameMillis, p95FrameMillis, lastFrameMillis, frameSamples));
        sections.forEach((name, section) -> text.add(String.format(java.util.Locale.ROOT,
                "  %-24s calls=%d avg=%.3fms max=%.3fms last=%.3fms",
                name, section.calls(), section.averageMillis(), section.maxMillis(), section.lastMillis())));
        return text.toString();
    }
}
