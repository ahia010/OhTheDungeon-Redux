# Optional Oraxen adapter

Scaffold only; no Oraxen API calls are implemented yet.

- OTD contract dependency: `compileOnly(project(":otd-api"))`.
- Future Oraxen API dependency must also be `compileOnly`.
- Keep this adapter independently deployable and out of the main plugin JAR.
