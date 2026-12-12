package io.github.ahia010.otd.api.module;

/** Reports an initialization or shutdown failure for a specific OTD module. */
public final class ModuleLifecycleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String moduleId;

    public ModuleLifecycleException(String moduleId, String message, Throwable cause) {
        super(message, cause);
        if (moduleId == null || moduleId.isBlank()) {
            throw new IllegalArgumentException("moduleId must not be blank");
        }
        this.moduleId = moduleId;
    }

    public String moduleId() {
        return moduleId;
    }
}
