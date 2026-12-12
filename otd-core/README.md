# otd-core

Runtime coordination that does not know about a Minecraft server implementation.

## Owns
- Runtime startup/shutdown state.
- Dependency-ordered module lifecycle manager and module-owned service registry.
- Generic module lifecycle and module-scoped service coordination.
- Bounded execution primitives.
- Optional integration lifecycle orchestration through `otd-api`.

## Rules
- Depend only on `otd-api`.
- Modules are registered by the composition root and initialized by the runtime's module manager.
- No Bukkit/Paper, platform-owned filesystem, or third-party APIs.
- Platform-specific work is requested through API contracts and implemented by platform modules.

Package root: `io.github.ahia010.otd.core`.
