plugins {
    `java-library`
}

dependencies {
    api(project(":otd-api"))
    implementation(project(":otd-config"))
    implementation(project(":otd-core"))
    // Paper 执行器直接消费生成器输出的不可变计划与领域枚举。
    implementation(project(":otd-generator"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
