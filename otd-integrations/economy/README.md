# Optional economy adapter

Scaffold only; no economy provider calls are implemented yet.

- OTD contract dependency: `compileOnly(project(":otd-api"))`.
- Future Vault or economy-provider APIs must be `compileOnly`.
- Keep this adapter independently deployable and out of the main plugin JAR.
