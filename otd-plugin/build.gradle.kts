plugins {
    `java-library`
}

dependencies {
    implementation(project(":otd-api"))
    implementation(project(":otd-core"))
    implementation(project(":otd-config"))
    implementation(project(":otd-dungeon"))
    implementation(project(":otd-generator"))
    implementation(project(":otd-loot"))
    implementation(project(":otd-platform-paper"))
    implementation(project(":otd-ui"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
}

tasks.processResources {
    val pluginProperties = mapOf("version" to project.version.toString())
    inputs.properties(pluginProperties)
    filesMatching("plugin.yml") {
        expand(pluginProperties)
    }
}

tasks.jar {
    archiveBaseName.set("OhTheDungeon-Redux")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    // Bundle OTD project modules; Paper API remains provided by the server.
    from({
        configurations.runtimeClasspath.get()
            .filter { it.isFile }
            .map { zipTree(it) }
    })
}
