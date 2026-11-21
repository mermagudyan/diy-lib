package dev.diylib.core.log;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

public final class DiyLog {
    private static final String ROOT_NAME = "DIY Lib";

    private final Logger logger;
    private final String scope;

    private DiyLog(Logger logger, String scope) {
        this.logger = logger;
        this.scope = scope;
    }

    public static DiyLog root() {
        return new DiyLog(LoggerFactory.getLogger(ROOT_NAME), "core");
    }

    public static DiyLog of(Class<?> owner) {
        Objects.requireNonNull(owner, "owner");
        return new DiyLog(LoggerFactory.getLogger(ROOT_NAME + "/" + owner.getSimpleName()), owner.getSimpleName());
    }

    public static DiyLog of(String scope) {
        Objects.requireNonNull(scope, "scope");
        return new DiyLog(LoggerFactory.getLogger(ROOT_NAME + "/" + scope), scope);
    }

    public DiyLog child(String childScope) {
        Objects.requireNonNull(childScope, "childScope");
        return new DiyLog(logger, scope + "/" + childScope);
    }

    public String scope() {
        return scope;
    }

    public void info(String message, Object... args) {
        logger.info("[" + scope + "] " + message, args);
    }

    public void warn(String message, Object... args) {
        logger.warn("[" + scope + "] " + message, args);
    }

    public void warn(String message, Throwable error) {
        logger.warn("[" + scope + "] " + message, error);
    }

    public void error(String message, Object... args) {
        logger.error("[" + scope + "] " + message, args);
    }

    public void error(String message, Throwable error) {
        logger.error("[" + scope + "] " + message, error);
    }

    public void debug(String message, Object... args) {
        logger.debug("[" + scope + "] " + message, args);
    }

    public void trace(String message, Object... args) {
        logger.trace("[" + scope + "] " + message, args);
    }

    public boolean isDebug() {
        return logger.isDebugEnabled();
    }

    public boolean isTrace() {
        return logger.isTraceEnabled();
    }
}
