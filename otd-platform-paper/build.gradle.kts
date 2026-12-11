plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
}
