plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Compile only the historical weighted-selection helper as a test fixture.
// It is intentionally excluded from the production artifact.
sourceSets {
    test {
        java.srcDir(rootProject.file("src/main/java"))
        java.include("**/*Test.java", "otd/util/RandomCollection.java")
    }
}
