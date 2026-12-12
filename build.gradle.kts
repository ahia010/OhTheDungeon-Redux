plugins {
    base
}

group = "io.github.ahia010.otd"
version = providers.gradleProperty("otdVersion").get()

allprojects {
    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/") {
            name = "PaperMC"
        }
    }
}

subprojects {
    if (path == ":otd-integrations") {
        apply(plugin = "base")
    } else {
        plugins.withId("java") {
            extensions.configure<JavaPluginExtension> {
                toolchain.languageVersion.set(JavaLanguageVersion.of(25))
            }

            tasks.withType<JavaCompile>().configureEach {
                options.release.set(25)
                options.encoding = "UTF-8"
            }

            tasks.withType<Test>().configureEach {
                useJUnitPlatform()
            }
        }
    }
}

val verifyArchitecture = tasks.register("verifyArchitecture") {
    group = "verification"
    description = "Prevents platform and optional-plugin API imports from leaking into platform-neutral modules."

    doLast {
        val neutralModules = listOf(
            ":otd-api",
            ":otd-core",
            ":otd-config",
            ":otd-dungeon",
            ":otd-generator",
            ":otd-loot",
            ":otd-ui"
        )
        val forbiddenPrefixes = listOf(
            "org.bukkit.",
            "net.minecraft.",
            "io.papermc.",
            "io.lumine.mythic.",
            "com.sk89q.worldguard.",
            "com.sk89q.worldedit.",
            "me.clip.placeholderapi.",
            "com.willfp.eco.",
            "net.milkbowl.vault.",
            "dev.lone.itemsadder.",
            "io.th0rgal.oraxen.",
            "net.momirealms.craftengine."
        )

        val violations = mutableListOf<String>()
        neutralModules.forEach { modulePath ->
            val sourceRoot = project(modulePath).file("src/main/java")
            if (!sourceRoot.exists()) {
                return@forEach
            }

            sourceRoot.walkTopDown()
                .filter { it.isFile && it.extension == "java" }
                .forEach { sourceFile ->
                    sourceFile.useLines { lines ->
                        lines.forEachIndexed { index, rawLine ->
                            val line = rawLine.trim()
                            if (!line.startsWith("import ")) {
                                return@forEachIndexed
                            }

                            val importedType = line
                                .removePrefix("import ")
                                .removePrefix("static ")
                                .removeSuffix(";")
                            if (forbiddenPrefixes.any { prefix -> importedType.startsWith(prefix) }) {
                                val relativePath = sourceFile.relativeTo(rootDir).path.replace("\\", "/")
                                violations += "$relativePath:${index + 1}: $line"
                            }
                        }
                    }
                }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Platform-neutral module dependency violations found:\n"
                    + violations.joinToString("\n")
            )
        }
    }
}

val requiredPluginProjects = setOf(
    ":otd-api",
    ":otd-core",
    ":otd-config",
    ":otd-dungeon",
    ":otd-generator",
    ":otd-loot",
    ":otd-platform-paper",
    ":otd-generator-paper",
    ":otd-ui"
)

val integrationProjects = setOf(
    ":otd-integrations:mythicmobs",
    ":otd-integrations:oraxen",
    ":otd-integrations:craftengine",
    ":otd-integrations:worldguard",
    ":otd-integrations:economy",
    ":otd-integrations:placeholderapi"
)

// This is the complete allowed project graph, not merely a list of required edges.
// Domain modules stay independent of the runtime; only the composition root sees all modules.
val expectedProjectDependencies = mapOf(
    ":otd-core" to setOf(":otd-api"),
    ":otd-config" to setOf(":otd-api"),
    ":otd-dungeon" to setOf(":otd-api"),
    ":otd-generator" to setOf(":otd-api"),
    ":otd-loot" to setOf(":otd-api"),
    ":otd-platform-paper" to setOf(":otd-api", ":otd-config", ":otd-core"),
    ":otd-generator-paper" to setOf(":otd-generator", ":otd-platform-paper"),
    ":otd-ui" to setOf(":otd-api"),
    ":otd-plugin" to requiredPluginProjects
) + integrationProjects.associateWith { setOf(":otd-api") }

fun org.gradle.api.Project.projectDependencyPaths(configurationName: String): Set<String> {
    val projectsByName = rootProject.allprojects.groupBy { it.name }
    return configurations.getByName(configurationName)
        .allDependencies
        .filterIsInstance<org.gradle.api.artifacts.ProjectDependency>()
        .map { dependency ->
            projectsByName[dependency.name]?.singleOrNull()?.path
                ?: throw GradleException(
                    "Cannot resolve unique Gradle project path for dependency '${dependency.name}'."
                )
        }
        .toSet()
}

val verifyProjectGraph = tasks.register("verifyProjectGraph") {
    group = "verification"
    description = "Validates module presence, Java project setup, and the complete allowed project dependency graph."

    doLast {
        val expectedProjects = requiredPluginProjects + integrationProjects + setOf(
            ":otd-plugin",
            ":otd-integrations"
        )
        val missingProjects = expectedProjects.filter { findProject(it) == null }
        if (missingProjects.isNotEmpty()) {
            throw GradleException("Gradle settings are missing projects: ${missingProjects.joinToString()}")
        }

        val missingBuildFiles = expectedProjects
            .map { project(it) }
            .filter { !it.buildFile.isFile }
            .map { it.path }
        if (missingBuildFiles.isNotEmpty()) {
            throw GradleException("Gradle projects have no build script: ${missingBuildFiles.joinToString()}")
        }

        val javaProjects = expectedProjectDependencies.keys
        javaProjects.forEach { projectPath ->
            val module = project(projectPath)
            if (!module.plugins.hasPlugin("java-library")) {
                throw GradleException("Project $projectPath must apply the java-library plugin.")
            }
            val sourceRoot = module.file("src/main/java")
            if (!sourceRoot.isDirectory || sourceRoot.walkTopDown().none { it.isFile && it.extension == "java" }) {
                throw GradleException("Project $projectPath must contain a Java source root and at least one Java source file.")
            }
            if (!module.file("README.md").isFile) {
                throw GradleException("Project $projectPath must document its ownership and dependency boundary in README.md.")
            }

            if (projectPath in requiredPluginProjects + setOf(":otd-plugin")) {
                val metadataFile = module.file("src/main/resources/META-INF/otd/modules/${module.name}.properties")
                if (!metadataFile.isFile) {
                    throw GradleException("Project $projectPath is missing its module metadata resource.")
                }
                val metadata = java.util.Properties().apply {
                    metadataFile.inputStream().use { load(it) }
                }
                if (metadata.getProperty("module") != module.name ||
                    metadata.getProperty("java-version") != "25" ||
                    metadata.getProperty("metadata-version") != "1" ||
                    metadata.getProperty("role").isNullOrBlank()
                ) {
                    throw GradleException("Project $projectPath has invalid module metadata.")
                }
            }

            val actualDependencies = module.projectDependencyPaths("compileClasspath")
            val expectedDependencies = expectedProjectDependencies.getValue(projectPath)
            if (actualDependencies != expectedDependencies) {
                val missing = expectedDependencies - actualDependencies
                val unexpected = actualDependencies - expectedDependencies
                throw GradleException(
                    "Invalid project graph for $projectPath. " +
                        "Missing: ${missing.ifEmpty { setOf("<none>") }.joinToString()}; " +
                        "unexpected: ${unexpected.ifEmpty { setOf("<none>") }.joinToString()}."
                )
            }
        }

        // Integration adapters compile against OTD's SPI but must not package it:
        // the running OTD plugin is the single runtime owner of those API classes.
        integrationProjects.forEach { projectPath ->
            val module = project(projectPath)
            val compileOnlyDependencies = module.projectDependencyPaths("compileOnly")
            val runtimeDependencies = module.projectDependencyPaths("runtimeClasspath")
            if (compileOnlyDependencies != setOf(":otd-api") || runtimeDependencies.isNotEmpty()) {
                throw GradleException(
                    "Optional integration $projectPath must use otd-api as compileOnly " +
                        "and must not add project modules to runtimeClasspath."
                )
            }
        }

        val pluginRuntimeDependencies = project(":otd-plugin").projectDependencyPaths("runtimeClasspath")
        if (pluginRuntimeDependencies != requiredPluginProjects) {
            throw GradleException(
                "The plugin composition root must bundle exactly the required OTD modules. " +
                    "Actual: ${pluginRuntimeDependencies.joinToString()}."
            )
        }
    }
}

val verifyPluginAssembly = tasks.register("verifyPluginAssembly") {
    group = "verification"
    description = "Verifies the distributable plugin JAR contains its descriptor and classes from every required module."
    dependsOn(":otd-plugin:jar")

    doLast {
        val pluginJarTask = project(":otd-plugin").tasks.named("jar").get()
            as org.gradle.api.tasks.bundling.Jar
        val archive = pluginJarTask.archiveFile.get().asFile
        if (!archive.isFile) {
            throw GradleException("Expected plugin JAR was not produced: ${archive.absolutePath}")
        }

        val requiredEntries = listOf(
            "plugin.yml",
            "io/github/ahia010/otd/plugin/OtdPlugin.class",
            "io/github/ahia010/otd/api/generation/DungeonPlan.class",
            "io/github/ahia010/otd/core/DungeonRuntime.class",
            "io/github/ahia010/otd/config/ConfigService.class",
            "io/github/ahia010/otd/api/config/ConfigSnapshot.class",
            "io/github/ahia010/otd/api/config/ConfigurationService.class",
            "io/github/ahia010/otd/config/module/ConfigModule.class",
            "META-INF/otd/modules/otd-config.properties",
            "META-INF/otd/modules/otd-dungeon.properties",
            "io/github/ahia010/otd/generator/spawn/DungeonSpawnPlanner.class",
            "io/github/ahia010/otd/generator/spawn/NaturalDungeonSpawnPreference.class",
            "io/github/ahia010/otd/generator/spawn/NaturalDungeonGeneratorCatalog.class",
            "io/github/ahia010/otd/api/generation/DungeonGeneratorRegistry.class",
            "io/github/ahia010/otd/generator/registry/DefaultDungeonGeneratorRegistry.class",
            "io/github/ahia010/otd/generator/battletower/BattleTowerBiomeTag.class",
            "io/github/ahia010/otd/generator/battletower/BattleTowerType.class",
            "io/github/ahia010/otd/generator/battletower/BattleTowerTypeSelector.class",
            "io/github/ahia010/otd/generator/battletower/BattleTowerMob.class",
            "io/github/ahia010/otd/generator/battletower/BattleTowerMobSelector.class",
            "io/github/ahia010/otd/generator/roguelike/RoguelikeTheme.class",
            "io/github/ahia010/otd/generator/roguelike/RoguelikeThemeSelector.class",
            "io/github/ahia010/otd/generator/module/GeneratorModule.class",
            "META-INF/otd/modules/otd-generator.properties",
            "META-INF/otd/modules/otd-loot.properties",
            "io/github/ahia010/otd/platform/paper/task/PaperTaskDispatcher.class",
            "io/github/ahia010/otd/platform/paper/world/PaperBattleTowerExecutionService.class",
            "io/github/ahia010/otd/platform/paper/spawner/PaperDungeonSpawnerListener.class",
            "io/github/ahia010/otd/platform/paper/spawner/PaperDungeonSpawnerSettings.class",
            "io/github/ahia010/otd/platform/paper/spawner/PaperBattleTowerSpawnerLightRuleUpdater.class",
            "io/github/ahia010/otd/plugin/compatibility/PaperBattleTowerChestEventBridge.class",
            "io/github/ahia010/otd/plugin/compatibility/PaperBattleTowerGeneratedEventBridge.class",
            "io/github/ahia010/otd/platform/paper/event/PaperBattleTowerGeneratedEventPublisher.class",
            "otd/api/event/DungeonGeneratedEvent.class",
            "forge_sandbox/ChunkPos.class",
            "otd/api/event/ChestEvent.class",
            "otd/world/DungeonType.class",
            "META-INF/otd/modules/otd-generator-paper.properties",
            "META-INF/otd/modules/otd-ui.properties"
        )

        java.util.zip.ZipFile(archive).use { zip ->
            val missingEntries = requiredEntries.filter { zip.getEntry(it) == null }
            if (missingEntries.isNotEmpty()) {
                throw GradleException(
                    "Plugin JAR is missing linked module entries: ${missingEntries.joinToString()}"
                )
            }
        }
    }
}

tasks.register("buildAll") {
    group = "build"
    description = "Builds every OTD module, including optional integration modules."
    dependsOn(subprojects.filter { it.path != ":otd-integrations" }.map { "${it.path}:build" })
    dependsOn(verifyArchitecture, verifyProjectGraph, verifyPluginAssembly)
}
