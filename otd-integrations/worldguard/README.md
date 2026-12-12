# Optional WorldGuard adapter

Scaffold only; no WorldGuard API calls are implemented yet.

- OTD contract dependency: `compileOnly(project(":otd-api"))`.
- Future WorldGuard/WorldEdit API dependencies must also be `compileOnly`.
- Keep this adapter independently deployable and out of the main plugin JAR.
