package dev.diylib.profiler;

import dev.diylib.core.error.Guard;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public final class Profiler {
    private static final int FRAME_HISTORY = 240;

    private final Map<String, Section> sections = new ConcurrentHashMap<>();
    private final long[] frameNanos = new long[FRAME_HISTORY];
    private final AtomicLong frameCount = new AtomicLong();
    private int frameIndex;
    private volatile boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ProfileScope start(String name) {
        if (!enabled) {
            return ProfileScope.DISABLED;
        }
        Section section = sections.computeIfAbsent(Guard.notBlank(name, "name"), Section::new);
        return new ProfileScope(section, System.nanoTime());
    }

    public void recordFrame(long nanos) {
        if (nanos <= 0L) {
            return;
        }
        synchronized (frameNanos) {
            frameNanos[frameIndex] = nanos;
            frameIndex = (frameIndex + 1) % FRAME_HISTORY;
            frameCount.incrementAndGet();
        }
    }

    public ProfilerSnapshot snapshot() {
        Map<String, ProfileSection> values = new LinkedHashMap<>();
        sections.forEach((name, section) -> values.put(name, section.snapshot()));

        long samples;
        double average;
        double last;
        double p50;
        double p95;
        synchronized (frameNanos) {
            samples = Math.min(frameCount.get(), FRAME_HISTORY);
            if (samples == 0) {
                return new ProfilerSnapshot(values, 0, 0.0, 0.0, 0.0, 0.0);
            }
            long[] copy = new long[(int) samples];
            long total = 0L;
            int start = frameCount.get() < FRAME_HISTORY ? 0 : frameIndex;
            for (int i = 0; i < samples; i++) {
                long value = frameNanos[(start + i) % FRAME_HISTORY];
                copy[i] = value;
                total += value;
            }
            Arrays.sort(copy);
            average = total / (double) samples / 1_000_000.0;
            last = frameNanos[(frameIndex - 1 + FRAME_HISTORY) % FRAME_HISTORY] / 1_000_000.0;
            p50 = percentile(copy, 0.50) / 1_000_000.0;
            p95 = percentile(copy, 0.95) / 1_000_000.0;
        }
        return new ProfilerSnapshot(values, samples, average, p50, p95, last);
    }

    private static long percentile(long[] sorted, double percentile) {
        if (sorted.length == 0) {
            return 0L;
        }
        int index = (int) Math.ceil(percentile * sorted.length) - 1;
        return sorted[Math.max(0, Math.min(sorted.length - 1, index))];
    }

    public void reset() {
        sections.clear();
        synchronized (frameNanos) {
            Arrays.fill(frameNanos, 0L);
            frameIndex = 0;
            frameCount.set(0);
        }
    }

    private final class Section {
        private final String name;
        private final LongAdder calls = new LongAdder();
        private final LongAdder totalNanos = new LongAdder();
        private final AtomicLong maxNanos = new AtomicLong();
        private final AtomicLong lastNanos = new AtomicLong();

        private Section(String name) {
            this.name = name;
        }

        private void record(long nanos) {
            calls.increment();
            totalNanos.add(nanos);
            lastNanos.set(nanos);
            maxNanos.accumulateAndGet(nanos, Math::max);
        }

        private ProfileSection snapshot() {
            return new ProfileSection(calls.sum(), totalNanos.sum(), maxNanos.get(), lastNanos.get());
        }
    }

    public static final class ProfileScope implements AutoCloseable {
        private static final ProfileScope DISABLED = new ProfileScope(null, 0L);

        private final Section section;
        private final long started;
        private final AtomicBoolean closed = new AtomicBoolean();

        private ProfileScope(Section section, long started) {
            this.section = section;
            this.started = started;
        }

        @Override
        public void close() {
            if (section != null && closed.compareAndSet(false, true)) {
                section.record(System.nanoTime() - started);
            }
        }
    }
}
