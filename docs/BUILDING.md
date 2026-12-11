# Building OTD-Redux

## Requirements

- JDK 25
- Gradle 9.9.4
- Network access to Maven Central and the PaperMC Maven repository

The project pins the Paper API build in `gradle.properties` so builds are reproducible. Update `paperApiVersion` deliberately after checking PaperMC release metadata.

## Build the new architecture

From the repository root:

```bash
gradle clean buildAll
```

Build the new bootstrap plugin jar:

```bash
gradle :otd-plugin:jar
```

The jar is written to `otd-plugin/build/libs/`.

## Gradle wrapper

The wrapper distribution is pinned in `gradle/wrapper/gradle-wrapper.properties`. On a machine with Gradle installed, generate the platform wrapper scripts and wrapper jar once:

```bash
gradle wrapper --gradle-version=9.9.4
```

Then use `./gradlew` on macOS/Linux or `gradlew.bat` on Windows.

## Legacy build during migration

The original `pom.xml`, `src/main/java` and `src/main/resources` remain unchanged. Continue using the existing Maven build for the feature-complete legacy plugin while the Gradle modules are migrated. The new Gradle bootstrap does not yet contain all legacy commands, GUI screens, generators or configuration behavior.
