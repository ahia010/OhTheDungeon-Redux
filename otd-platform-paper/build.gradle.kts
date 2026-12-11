plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    implementation(project(":otd-config"))
    implementation(project(":otd-core"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
}
