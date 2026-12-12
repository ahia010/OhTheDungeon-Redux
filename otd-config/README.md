# otd-config

Configuration model, validation, versioning and migration logic.

## Owns
- Immutable configuration snapshots and schema definitions.
- Migration registration and execution.
- Repository contracts and in-memory implementations for tests.
- `ConfigModule`, which publishes the API `ConfigurationService` contract into the runtime module service registry.

## Rules
- Depend only on `otd-api`.
- Construct the repository and migration registry in the composition root and inject them into `ConfigModule`.
- Keep storage-format and server lifecycle concerns outside the domain model.
- Paper/YAML persistence adapters belong in `otd-platform-paper`.

Package root: `io.github.ahia010.otd.config`; runtime adapter: `io.github.ahia010.otd.config.module`.
