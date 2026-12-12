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
    ":otd-ui"
)

val expectedProjectDependencies = mapOf(
    ":otd-core" to setOf(":otd-api"),
    ":otd-config" to setOf(":otd-api"),
    ":otd-dungeon" to setOf(":otd-api", ":otd-core"),
    ":otd-generator" to setOf(":otd-api"),
    ":otd-loot" to setOf(":otd-api", ":otd-core"),
    ":otd-platform-paper" to setOf(":otd-api", ":otd-config", ":otd-core"),
    ":otd-ui" to setOf(":otd-api"),
    ":otd-plugin" to requiredPluginProjects
)

val verifyProjectGraph = tasks.register("verifyProjectGraph") {
    group = "verification"
    description = "Checks that every included module exists and the plugin runtime is linked to its required modules."

    doLast {
        val expectedProjects = requiredPluginProjects + setOf(
            ":otd-plugin",
            ":otd-integrations",
            ":otd-integrations:mythicmobs",
            ":otd-integrations:oraxen",
            ":otd-integrations:craftengine",
            ":otd-integrations:worldguard",
            ":otd-integrations:economy",
            ":otd-integrations:placeholderapi"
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

        expectedProjectDependencies.forEach { (projectPath, expectedDependencies) ->
            val module = project(projectPath)
            val compileDependencies = module.configurations
                .getByName("compileClasspath")
                .allDependencies
                .filterIsInstance<org.gradle.api.artifacts.ProjectDependency>()
                .map { it.dependencyProject.path }
                .toSet()
            val missingDependencies = expectedDependencies - compileDependencies
            if (missingDependencies.isNotEmpty()) {
                throw GradleException(
                    "Project $projectPath is not linked to: ${missingDependencies.joinToString()}"
                )
            }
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
            "io/github/ahia010/otd/generator/spawn/DungeonSpawnPlanner.class",
            "io/github/ahia010/otd/platform/paper/task/PaperTaskDispatcher.class"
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
