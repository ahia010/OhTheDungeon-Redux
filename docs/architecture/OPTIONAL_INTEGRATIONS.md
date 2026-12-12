# Optional integration adapter guide

OTD optional integrations are ordinary Bukkit plugins that depend on the
public OTD API. They do not need to be shaded into the OTD plugin and must not
make the core depend on the third-party API at compile time.

## Plugin metadata

An adapter should declare OTD as a soft dependency so it can register when OTD
is present without preventing the adapter from loading on servers that do not
install OTD.

```yaml
name: OTD-MythicMobs
main: io.github.ahia010.otd.mythicmobs.MythicMobsIntegrationPlugin
version: 1.0.0
api-version: '26.1'
softdepend:
  - OTD-Redux
  - MythicMobs
```

Use the actual installed plugin name for the OTD soft dependency and keep the
third-party plugin as a soft dependency unless the adapter has no useful
standalone behavior without it.

## Registration lifecycle

An adapter looks up the service during its own enable lifecycle and registers
one provider. It unregisters the same provider id from its disable lifecycle.

```java
public final class MythicMobsIntegrationPlugin extends JavaPlugin {

    private static final String PROVIDER_ID = "otd:mythicmobs";
    private IntegrationRegistrar registrar;

    @Override
    public void onEnable() {
        RegisteredServiceProvider<IntegrationRegistrar> registration =
                getServer().getServicesManager().getRegistration(IntegrationRegistrar.class);

        if (registration == null) {
            getLogger().info("OTD is not installed; MythicMobs adapter remains inactive.");
            return;
        }

        registrar = registration.getProvider();
        registrar.register(new MythicMobsProvider());
    }

    @Override
    public void onDisable() {
        if (registrar != null) {
            registrar.unregister(PROVIDER_ID);
            registrar = null;
        }
    }
}
```

If the adapter enables after OTD's startup activation, registration activates
the provider immediately. If it registers before OTD's first-tick activation,
the provider joins the startup batch. Providers that initially report
`NOT_AVAILABLE` are retried when another server plugin becomes enabled.
Unregistering an active provider invokes its `disable()` method immediately.
It is safe to unregister an unknown id.

## Provider rules

- Keep third-party API references out of static initializers and constructors.
- Return `false` from `isAvailable` when the third-party plugin or a required
  capability is unavailable.
- Resolve/cast the optional plugin object only after the availability check.
- Make `disable()` idempotent and safe after a partially failed enable.
- Keep tasks, listeners, command hooks and caches owned by the provider so
  `disable()` can release all of them.
- Do not call Bukkit world/block/entity APIs asynchronously unless the API
  explicitly documents that operation as safe.
- Catch and report optional feature failures at the adapter boundary; do not
  throw them into OTD core code.

## Example provider

```java
public final class MythicMobsProvider implements IntegrationProvider {

    @Override
    public String id() {
        return "otd:mythicmobs";
    }

    @Override
    public boolean isAvailable(IntegrationContext context) {
        return context.plugins().isEnabled("MythicMobs");
    }

    @Override
    public void enable(IntegrationContext context) {
        Object plugin = context.plugins().findPlugin("MythicMobs")
                .orElseThrow(() -> new IllegalStateException("MythicMobs disappeared"));
        // Resolve MythicMobs API entry points here, after the availability check.
        // Register provider-owned listeners and services.
    }

    @Override
    public void disable() {
        // Unregister provider-owned listeners, cancel tasks and release caches.
    }
}
```

The example is a lifecycle template only; a concrete adapter must use the
installed MythicMobs API version and must be tested against that API.

## Failure behavior

A provider is activated independently. Missing dependencies are reported as
`NOT_AVAILABLE`; exceptions or linkage failures become `FAILED` and trigger
best-effort rollback. Other providers continue to load. Active providers are
disabled in reverse activation order when OTD shuts down.
