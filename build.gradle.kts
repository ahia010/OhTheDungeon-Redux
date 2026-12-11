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

tasks.register("buildAll") {
    group = "build"
    description = "Builds every OTD module, including optional integration modules."
    dependsOn(subprojects.filter { it.path != ":otd-integrations" }.map { "${it.path}:build" })
}
