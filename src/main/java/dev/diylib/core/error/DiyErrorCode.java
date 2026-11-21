package dev.diylib.core.error;

public enum DiyErrorCode {
    UNKNOWN("unknown", "Unclassified DIY Lib failure"),
    INVALID_ARGUMENT("invalid_argument", "An argument failed validation"),
    INVALID_STATE("invalid_state", "The runtime is not in the required state"),
    NOT_FOUND("not_found", "The requested object does not exist"),
    ALREADY_REGISTERED("already_registered", "The id is already registered"),
    DEPENDENCY_MISSING("dependency_missing", "A required module or service is missing"),
    DEPENDENCY_CYCLE("dependency_cycle", "Module dependencies contain a cycle"),
    MODULE_FAILED("module_failed", "A module failed to initialize or start"),
    LIFECYCLE_FAILED("lifecycle_failed", "The lifecycle transition failed"),
    CONFIG_INVALID("config_invalid", "The configuration could not be parsed or validated"),
    IO("io", "An I/O operation failed"),
    TASK_REJECTED("task_rejected", "A task was rejected by the scheduler"),
    CANCELLED("cancelled", "The operation was cancelled"),
    CAPABILITY_MISSING("capability_missing", "A required capability is not registered"),
    UNSUPPORTED("unsupported", "The operation is not supported in this environment");

    private final String id;
    private final String description;

    DiyErrorCode(String id, String description) {
        this.id = id;
        this.description = description;
    }

    public String id() {
        return id;
    }

    public String description() {
        return description;
    }
}
