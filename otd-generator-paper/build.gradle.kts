plugins {
    `java-library`
}

dependencies {
    // 组合平台执行能力与纯 Java 生成计划；通用 Paper 模块不反向依赖具体生成器。
    implementation(project(":otd-generator"))
    implementation(project(":otd-platform-paper"))
    compileOnly("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation("io.papermc.paper:paper-api:${rootProject.property("paperApiVersion")}")
    testImplementation(platform("org.junit:junit-bom:${rootProject.property("junitVersion")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
