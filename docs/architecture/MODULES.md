# Gradle module map

This document defines the initial project structure only. It deliberately does
not claim that legacy features have already been migrated into these modules.

## Required modules

| Module | Owns | Allowed project dependencies |
| --- | --- | --- |
| `otd-api` | Public, platform-neutral contracts and immutable data types | None |
| `otd-core` | Runtime lifecycle, module-scoped service registry and bounded execution | `otd-api` |
| `otd-config` | Configuration schemas, repositories and migrations | `otd-api` |
| `otd-dungeon` | Dungeon domain model, instance and progression concepts | `otd-api` |
| `otd-generator` | Pure generation planning and deterministic algorithms | `otd-api` |
| `otd-loot` | Loot domain model and reward calculation concepts | `otd-api` |
| `otd-ui` | GUI contracts, view models and UI flows | `otd-api` |
| `otd-platform-paper` | Paper/Purpur implementations of platform-facing services | `otd-api`, `otd-core`, `otd-config` |
| `otd-plugin` | Composition root, plugin lifecycle and distributable JAR | All required modules above |
| `otd-integrations` | Gradle aggregation only; no runtime classes | None |

## Source package boundaries

The directories below are deliberately established before feature migration.
A package may currently contain only `package-info.java`; that is a documented
extension point, not a claim that the corresponding feature is implemented.

| Module | Package areas |
| --- | --- |
| `otd-api` | `generation`, `integration`, `task`, `module`, `config`, `dungeon`, `loot`, `platform`, `ui` |
| `otd-core` | runtime root, `execution`, `integration`, `lifecycle`, `module` |
| `otd-config` | `schema`, `migration`, `repository`, `module` plus current snapshot and migration services |
| `otd-dungeon` | `model`, `instance`, `party`, `progression` |
| `otd-generator` | `random`, `registry`, `module`, `spawn` (natural generator catalog and spawn planning), `planning`, `layout`, `placement`, `structure`, `roguelike`, `battletower` |
| `otd-loot` | `table`, `entry`, `condition`, `context`, `reward` |
| `otd-ui` | `menu`, `screen`, `component`, `session`, `flow` |
| `otd-platform-paper` | `config`, `integration`, `task`, `world`, `block`, `entity`, `inventory`, `scheduler` |
| `otd-plugin` | bootstrap root, `command`, `lifecycle`, `wiring` |

Every required module publishes
`META-INF/otd/modules/<module>.properties` with its module name, role and
Java baseline. The build verifies the descriptor, module documentation,
source root, metadata and dependency graph before the plugin assembly check.

## Runtime module lifecycle

The API defines `OtdModule` and `ModuleContext`. The plugin composition root
registers implementations with `ModuleManager` in `otd-core`. The manager
validates namespaced ids and required dependencies, computes a deterministic
topological startup order, and rejects missing dependencies or cycles before
starting anything.

Modules publish shared services by contract type during initialization.
Service registrations are owned by the publishing module and are removed when
that module shuts down. Shutdown runs in reverse initialization order, so a
dependent module can still use its dependencies while releasing resources.
If initialization fails, the failing module is asked to clean up and all
previously started modules are rolled back in reverse order.

The first runtime module integrations are `otd:config`, `otd:generator` and
`otd:integrations`. The configuration module publishes the API
`ConfigurationService` contract; the generator module owns a concrete
`DefaultDungeonGeneratorRegistry` and publishes it through the API
`DungeonGeneratorRegistry` contract; the integration module owns and publishes
`IntegrationRegistrar`. `DungeonRuntime` owns only the generic module manager,
and `otd-plugin` composes the modules. The composition root injects
`PaperWorldConfigRepository` and `LegacyWorldConfigMigrations` into
`ConfigModule`, and exposes the integration SPI to Bukkit's ServicesManager.
The configuration repository is not yet used to replace the legacy startup
loader. No legacy dungeon generator implementation or GUI feature has been
moved as part of this wiring.

## Optional integration projects

Each child is an independently buildable Java library and depends on
`otd-api` as `compileOnly`. The SPI classes are supplied by the running OTD
plugin; adapters must not bundle a second copy of the API.

- `otd-integrations:mythicmobs`
- `otd-integrations:oraxen`
- `otd-integrations:craftengine`
- `otd-integrations:worldguard`
- `otd-integrations:economy`
- `otd-integrations:placeholderapi`

These are adapter scaffolds, not implemented integrations. A future adapter
may add its own optional third-party API as `compileOnly`; it must not make
that dependency visible to the core modules or the main plugin artifact.

## Dependency direction

The dependency graph is intentionally one-way:

```text
                    otd-api
          /    /     |     \      \
       core config dungeon generator loot ui
          \     \       |        /
             platform-paper
                    |
                otd-plugin

otd-api <- optional integration projects (compileOnly only)
```

The plugin is the composition root. Domain modules do not depend on the runtime
or on each other merely to make the Gradle graph look connected. When a real
cross-domain collaboration is required, introduce a contract in `otd-api`
and let the composition root wire the implementations together.

## Source layout convention

Every Java module has `src/main/java` and uses the package root
`io.github.ahia010.otd`. A module that has not received feature code yet
contains only `package-info.java` as a package marker. Every required module
also publishes a unique `META-INF/otd/modules/<module>.properties` resource;
the assembly check uses these markers to prove that even an intentionally
empty module is present in the final plugin JAR without inventing placeholder
business classes.

## Build acceptance checks

Run from the repository root:

```powershell
.\gradlew.bat clean buildAll
```

The root verification tasks enforce the exact project dependency graph,
Java-library setup, Java source roots, compile-only integration SPI boundary,
and inclusion of the required modules in the distributable plugin JAR.
