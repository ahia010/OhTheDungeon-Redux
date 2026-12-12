# Optional PlaceholderAPI adapter

Scaffold only; no PlaceholderAPI expansion is implemented yet.

- OTD contract dependency: `compileOnly(project(":otd-api"))`.
- Future PlaceholderAPI dependency must also be `compileOnly`.
- Keep this adapter independently deployable and out of the main plugin JAR.
