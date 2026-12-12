plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    implementation(project(":otd-config"))
    implementation(project(":otd-core"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
