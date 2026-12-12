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

## IntelliJ IDEA import validation

Open the repository root folder: the folder containing `settings.gradle.kts`,
`build.gradle.kts` and `gradlew.bat`. Import that root as one Gradle project
and use the committed Wrapper with JDK 25.

Do not use **Link Gradle Project** on `otd-ui/build.gradle.kts` or another
child module. The child is already included by the root `settings.gradle.kts`.
Linking it again creates a second, partial Gradle project and can lead the IDE
to request model tasks in the wrong project context.

After import, verify the project list and one child task from the repository
root:

```powershell
.\gradlew.bat projects
.\gradlew.bat :otd-ui:tasks --all
.\gradlew.bat :otd-ui:build
```

The same pattern works for every included module, for example
`.\gradlew.bat :otd-dungeon:build` or
`.\gradlew.bat :otd-integrations:mythicmobs:build`.
The full acceptance command remains `.\gradlew.bat clean buildAll`.

## Module graph

See [architecture/MODULES.md](architecture/MODULES.md) for the authoritative
module responsibilities, exact allowed dependency edges, optional integration
boundary, and source layout convention.

The composition root `otd-plugin` packages the required OTD modules into one
Paper plugin JAR. Optional integration projects are separate Java libraries;
they compile against `otd-api` but do not bundle it or enter the main plugin
runtime classpath.

## What each build produces

`./gradlew clean buildAll` builds every Java module and runs unit tests. The
resulting bootstrap artifact is under `otd-plugin/build/libs/`. The root build
also runs structural checks:

- `verifyArchitecture` blocks platform/third-party API imports from neutral modules.
- `verifyProjectGraph` enforces the exact project graph, Java module setup,
  source roots, and compile-only integration SPI boundary.
- `verifyPluginAssembly` opens the assembled JAR and checks the plugin
  descriptor, representative implementation classes, and module metadata
markers for every required module.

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
