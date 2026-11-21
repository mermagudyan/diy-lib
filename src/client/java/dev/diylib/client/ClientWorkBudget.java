package dev.diylib.client;

public final class ClientWorkBudget {
    private final long startedAt = System.nanoTime();
    private final long budgetNanos;
    private final int taskLimit;
    private int tasks;

    public ClientWorkBudget(long budgetNanos, int taskLimit) {
        if (budgetNanos < 0 || taskLimit < 1) throw new IllegalArgumentException("Invalid frame budget");
        this.budgetNanos = budgetNanos;
        this.taskLimit = taskLimit;
    }

    public boolean claim() {
        if (tasks == taskLimit || tasks > 0 && System.nanoTime() - startedAt >= budgetNanos) return false;
        tasks++;
        return true;
    }
}
