# Building the Gradle project

## Requirements

- JDK 25
- Git
- Internet access for the first Gradle Wrapper distribution download and dependency resolution

The repository commits the Gradle 9.9.4 Wrapper. Do not install Gradle globally
or import individual subdirectories as separate projects.

## Clone and import

Clone the branch and open the repository root, the directory containing both
`settings.gradle.kts` and `build.gradle.kts`, in IntelliJ IDEA. When prompted,
select the Gradle Wrapper as the Gradle distribution and JDK 25 as the Gradle
JVM. The IDE should import the single multi-project build described by
`settings.gradle.kts`.

On Windows PowerShell:

```powershell
java -version
.\gradlew.bat --version
.\gradlew.bat clean buildAll
```

On macOS/Linux:

```bash
java -version
chmod +x ./gradlew
./gradlew --version
./gradlew clean buildAll
```

The first Wrapper invocation downloads the pinned Gradle distribution. Later
builds use the cached distribution.

## Module graph

```text
otd-api
  ├── otd-core
  ├── otd-config
  ├── otd-generator
  ├── otd-ui
  ├── otd-dungeon ── otd-core
  ├── otd-loot ───── otd-core
  └── otd-platform-paper
         ├── otd-config
         └── otd-core

otd-plugin
  └── bundles the required project modules above into one Paper plugin JAR

otd-integrations
  ├── mythicmobs
  ├── oraxen
  ├── craftengine
  ├── worldguard
  ├── economy
  └── placeholderapi
```

The integration subprojects are optional adapter slots. Each depends only on
`otd-api`; they are built by `buildAll` but are not bundled into the core
plugin JAR unless a future deployment decision explicitly enables them.

## What each build produces

`./gradlew clean buildAll` builds the new modular architecture and runs its
unit tests. The resulting bootstrap artifact is under
`otd-plugin/build/libs/`. The root build also runs three structural checks:

- `verifyArchitecture` blocks platform/third-party API imports from neutral modules.
- `verifyProjectGraph` checks included projects and required module edges.
- `verifyPluginAssembly` opens the assembled JAR and checks the plugin
  descriptor and representative classes from the linked modules.

**Migration status:** the Gradle artifact is the new architecture foundation,
not yet a feature-complete replacement for the established OTD plugin. Most
legacy GUI, commands, configuration consumers and historical generators still
run through the root Maven project. Until those features are migrated and a
live Paper/Purpur acceptance test passes, use the root Maven build for the
current feature-complete plugin:

```powershell
mvn -B verify
```

Do not install the Gradle bootstrap JAR on a production server as a replacement
for the current Maven artifact during this migration phase.
