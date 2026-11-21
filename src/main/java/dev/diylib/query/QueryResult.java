package dev.diylib.query;

import java.util.List;

public record QueryResult<T>(
        List<T> items,
        int scanned,
        int matched,
        long durationNanos,
        QueryPlan plan
) {
    public QueryResult {
        items = List.copyOf(items);
    }

    public double durationMillis() {
        return durationNanos / 1_000_000.0;
    }

    public String summary() {
        return "scanned=" + scanned + " matched=" + matched + " returned=" + items.size()
                + " in " + String.format(java.util.Locale.ROOT, "%.3fms", durationMillis());
    }
}
