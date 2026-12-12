# otd-plugin

The composition root and distributable Paper plugin bootstrap.

## Owns
- Plugin descriptor and entry point.
- Construction and lifecycle wiring for required modules.
- Runtime ownership and shutdown order.
- Packaging of required OTD project modules into one plugin JAR.

## Rules
- It may depend on all required OTD modules; lower-level modules must not depend on this module.
- Keep feature behavior in its owning module, not in the plugin entry point.
- Paper API is supplied by the server and remains `compileOnly`.
- Optional integrations are separate artifacts and are not bundled into the main JAR.

Package root: `io.github.ahia010.otd.plugin`.
