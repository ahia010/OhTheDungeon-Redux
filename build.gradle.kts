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

tasks.register("buildAll") {
    group = "build"
    description = "Builds every OTD module, including optional integration modules."
    dependsOn(subprojects.filter { it.path != ":otd-integrations" }.map { "${it.path}:build" })
    dependsOn(verifyArchitecture)
}
