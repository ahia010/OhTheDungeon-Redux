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

## Next migration slice

The next implementation step is a YAML-backed ConfigRepository adapter with a
read/validate/write/atomic-promote workflow. It must preserve the existing
flat dotted-key YAML representation, sanitize world filenames without
collisions, and keep legacy backups until validation succeeds. The old
WorldConfig.update() remains authoritative until fixture parity is proven
for versions 0 through 14 and for empty-world configurations.