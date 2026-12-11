plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
