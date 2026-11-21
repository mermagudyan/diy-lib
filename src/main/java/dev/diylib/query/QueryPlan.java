package dev.diylib.query;

import java.util.List;

public record QueryPlan(String name, List<String> steps, int sourceSize) {
    public QueryPlan {
        steps = List.copyOf(steps);
    }

    public String explain() {
        StringBuilder text = new StringBuilder("Query[").append(name).append("] source=").append(sourceSize);
        for (String step : steps) {
            text.append(System.lineSeparator()).append("  -> ").append(step);
        }
        return text.toString();
    }
}
