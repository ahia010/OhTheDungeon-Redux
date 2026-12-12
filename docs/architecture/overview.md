# OTD-Redux architecture

## Target baseline

- Minecraft: 26.3
- Server API: Paper 26.3; Purpur compatibility is provided through the Paper API surface
- Java toolchain and bytecode target: JDK 25
- Build: Gradle multi-project, Kotlin DSL
- Legacy build: Maven is retained during migration

## Module responsibilities

| Module | Responsibility |
| --- | --- |
| `otd-api` | Stable, platform-neutral contracts, integration SPI and immutable generation data |
| `otd-core` | Runtime lifecycle, registries, integration lifecycle and bounded execution primitives; no Bukkit or third-party plugin imports |
| `otd-config` | Versioned config schemas, validation and migrations |
| `otd-dungeon` | Dungeon domain state, instances, parties and progression |
| `otd-generator` | Deterministic planning algorithms and migrated legacy generators |
| `otd-loot` | Platform-neutral loot tables and reward calculations |
| `otd-platform-paper` | Paper/Purpur world, scheduler, entity, block and plugin lookup adapters |
| `otd-ui` | GUI model and UI flows; existing GUI is retained until migrated |
| `otd-plugin` | Plugin composition root and distributable bootstrap |
| `otd-integrations/*` | Optional integration providers, each isolated from core |

## Optional integration SPI

- OTD exposes `IntegrationRegistrar` using Bukkit's ServicesManager.
- Independent adapter plugins can register an `IntegrationProvider` during their
  own enable lifecycle; the OTD bootstrap activates providers one tick later so
  optional adapters have time to register.
- Providers must check their dependency with `PluginLookup` before resolving
  third-party API classes.
- Provider activation failures are isolated; other integrations and the dungeon
  core continue loading.
- Providers are disabled in reverse priority/activation order during shutdown.
- The core and public SPI contain no imports from MythicMobs, Oraxen,
  CraftEngine, WorldGuard, economy or placeholder plugins.

## Dependency rules

1. Core and generator modules must not import Bukkit, Paper, NMS or third-party plugin APIs.
2. World/chunk/block/entity reads and writes must go through the platform boundary.
3. Generation planning must produce immutable data and must not mutate a Minecraft world.
4. Optional integrations must be detected and loaded independently. Their absence must not prevent the core plugin from starting.
5. Plugin-owned tasks and listeners must have an explicit lifecycle owner and be cancelled/released on disable.
6. GUI behavior is retained during migration; UI implementation must depend on OTD contracts rather than plugin entry-point globals.
7. Configuration migrations must be explicit, versioned and safe to run more than once.
8. World mutation work must use a bounded queue with an explicit per-tick execution budget. Queue saturation must reject or defer work visibly rather than grow memory without limit.
9. Gradle `buildAll` runs `verifyArchitecture` to prevent platform and optional-plugin imports from entering platform-neutral modules.

## Migration strategy

The old Maven project and the original `src/` tree are intentionally untouched in the foundation branch. The new Gradle modules establish the destination architecture. Legacy algorithms, GUI behavior, commands and configuration will move in small, testable slices. Do not delete legacy classes merely because their destination module now exists.

The Gradle `:otd-plugin:jar` task currently packages the new bootstrap and OTD modules. It is a foundation artifact, not yet a feature-complete replacement for the existing Maven-built plugin. Do not deploy it as a replacement until the migration acceptance checks pass.
