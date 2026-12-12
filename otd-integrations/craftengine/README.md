# Optional CraftEngine adapter

Scaffold only; no CraftEngine API calls are implemented yet.

- OTD contract dependency: `compileOnly(project(":otd-api"))`.
- Future CraftEngine API dependency must also be `compileOnly`.
- Keep this adapter independently deployable and out of the main plugin JAR.
