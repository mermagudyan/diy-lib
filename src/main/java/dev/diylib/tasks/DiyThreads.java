package dev.diylib.tasks;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public final class DiyThreads {
    private DiyThreads() {}

    public static ThreadFactory daemonFactory(String prefix, int priority) {
        var index = new AtomicInteger();
        return task -> daemon(task, prefix + index.getAndIncrement(), priority);
    }

    public static Thread daemon(Runnable task, String name, int priority) {
        var thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.setPriority(priority);
        return thread;
    }
}
