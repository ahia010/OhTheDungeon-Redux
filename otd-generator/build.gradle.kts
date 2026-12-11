plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    implementation(project(":otd-core"))
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}
