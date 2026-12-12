package io.github.ahia010.otd.api.module;

import java.util.Optional;

/**
 * Runtime capabilities visible to one module during its lifecycle.
 *
 * <p>Services are shared by contract type. A module owns the services it
 * publishes; the module manager removes those registrations when that module
 * is shut down or initialization fails. Services may be published only while
 * the owning module is being initialized.</p>
 */
public interface ModuleContext {

    /** The namespaced id of the module receiving this context. */
    String moduleId();

    /** Looks up a service published by an initialized or initializing module. */
    <T> Optional<T> service(Class<T> serviceType);

    /** Publishes a service owned by this module during initialization. */
    <T> void registerService(Class<T> serviceType, T service);

    /** Returns whether the named module has completed initialization. */
    boolean isModuleActive(String moduleId);
}
