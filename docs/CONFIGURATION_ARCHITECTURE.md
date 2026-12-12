# Configuration architecture

## Current migration boundary

The legacy otd.config.WorldConfig remains the compatibility model while
features are migrated. It is not yet safe to replace it: GUI screens and
historical generators still read and mutate its public fields.

The new otd-config module now provides:

- ConfigSnapshot: a deeply immutable, platform-neutral configuration value.
- ConfigMigration and ConfigMigrationRegistry: explicit one-version-at-a-time
  forward migrations.
- ConfigRepository: the persistence boundary.
- ConfigService: loads a snapshot, applies all required migrations, and only
  then writes the upgraded snapshot back.
- InMemoryConfigRepository: a thread-safe reference implementation for tests
  and non-persistent tooling.

## Paper YAML adapter

The Paper platform module now contains PaperYamlConfigRepository. It maps
`otd:global` to `global.yml` and `otd:world:<world-name>` to a
collision-resistant filename under `worlds/`. It reads the previous sanitized
world filename as a compatibility fallback, but writes new snapshots to the
hashed filename. The schema marker is stored separately as
`_otd_schema_version`. Legacy `global.yml` files use their existing
`version` field as the schema version. Legacy `worlds/*.yml` files do not
carry a version of their own: they inherit the schema version from
`global.yml`. A world file with an explicit new schema marker uses that
marker. Tests cover all three cases and snapshot round-tripping.

Writes are staged in a temporary file, parsed again for validation, then
promoted with an atomic move when the filesystem supports it. New per-world
files carry `_otd_world_name` metadata so their logical names survive the
hashed filename.

## Composite legacy WorldConfig repository

The Paper platform module also contains `PaperWorldConfigRepository` for the
historical `otd:world-config` document. It reads `global.yml` and all
per-world files into one snapshot, with global settings at the root and world
settings under `dict`. The schema version comes from the global marker or
legacy `version` field; if only world files exist, the adapter uses the
legacy model's default version 14. Legacy per-world files do not carry their
own schema version.

New writes use immutable generations below `worlds/.otd-versions/<generation>/`.
Each world file records its logical name. The global file contains
`_otd_world_names` and a `_otd_world_files` list whose entries contain the
world name and its versioned relative path. Names are stored as list values,
not YAML map keys, so world names containing dots remain intact.

The adapter stages and parses every generated document first, promotes the
new immutable world files, then atomically replaces `global.yml` last. That
global file is the commit pointer: a process interruption before the switch
leaves the prior generation active. Existing `global.yml` is copied into a
unique `old/world-config-<id>/` backup before replacement. Legacy top-level
world files and old generations are retained; the active manifest prevents
stale files from resurrecting removed worlds. There is not yet a retention or
garbage-collection policy for old generations.

Both Paper repositories are intentionally not wired into legacy startup. The
composite adapter covers YAML only; migration from SQLite and JSON still has
to be bridged while preserving the loader's source precedence.

## Safety guarantees

1. A failed migration never overwrites the stored snapshot.
2. Downgrades and missing migration steps fail explicitly.
3. Migration inputs and resulting snapshots are immutable.
4. A current-version snapshot is not rewritten unnecessarily.
5. The repository contract is independent of Bukkit, Paper, Purpur, YAML and
   any optional integration.

## Legacy data sources

The current loader precedence is preserved during the transition:

1. Existing YAML (global.yml and worlds/*.yml).
2. Legacy SQLite (config.db) if YAML is absent.
3. Legacy JSON (world_config.json) if SQLite did not yield a configuration.
4. A new default configuration if no source can be migrated.

Do not archive or delete a legacy source until the migrated destination has
been written and validated. YAML global metadata carries the schema version;
individual world files contain per-world settings.

## Legacy migration transcription

The `otd-config` module now contains `LegacyWorldConfigMigrations`, a pure
Java transcription of the old `WorldConfig.update()` sequence from version
0 through 14. Its input is one composite `otd:world-config` snapshot:
global fields at the root and all per-world values under `dict`. The helper
applies legacy Java field defaults before migration, then reproduces the
post-update plot-world creation and dungeon-count clamp.

Parameterized tests cover each source version 0–14, reset-versus-preserve
semantics for important nested fields, version 11 with an empty world map,
current-schema normalization, and refusal to downgrade future versions.
These are source-derived characterization tests, not yet a differential run
against the legacy Bukkit updater.

## Remaining migration gates

The composite YAML adapter now exists and has repository tests for legacy
layout loading, schema inheritance, hashed logical names, dotted world names,
immutable-generation round-tripping, retained legacy sources, removed-world
manifests and missing-file failure. The migration is still not wired into
legacy startup.

The remaining work before a startup cutover is:
1. Add golden YAML fixtures for versions 0–14 and execute the old Bukkit
   `WorldConfig.update()` alongside the new pure-data migrator on equivalent
   inputs. The current inline parameterized snapshots are source-derived
   characterization tests, not a direct differential parity harness.
2. Bridge the legacy SQLite and JSON sources in their existing precedence,
   keeping each original source until the selected destination is read back
   and verified.
3. Add failure-injection and restart-recovery tests for the repository's
   generation switch, including backup recovery and a policy for pruning old
   generations.
4. Wire the new composite repository into startup only after those tests pass;
   keep the legacy model available during the transition.