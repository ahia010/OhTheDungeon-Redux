# otd-config

Configuration model, validation, versioning and migration logic.

## Owns
- Immutable configuration snapshots and schema definitions.
- Migration registration and execution.
- Repository contracts and in-memory implementations for tests.

## Rules
- Depend only on `otd-api`.
- Keep storage-format and server lifecycle concerns outside the domain model.
- Paper/YAML persistence adapters belong in `otd-platform-paper`.

Package root: `io.github.ahia010.otd.config`.
