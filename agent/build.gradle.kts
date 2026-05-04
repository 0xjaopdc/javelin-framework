plugins {
    application
    alias(libs.plugins.shadow)
    alias(libs.plugins.jacoco)
}

dependencies {
    implementation(libs.jackson.databind)
    implementation(libs.jackson.jsr310)

    // 🔄 UPGRADE: Structured logging with Logback
    implementation(libs.logback.classic)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)

    // 🧪 TESTING: Comprehensive test framework
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.wiremock)
}

application {
    mainClass.set("lab.javelin.agent.Main")
}

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    archiveBaseName.set("javelin-agent")
    archiveClassifier.set("")
    archiveVersion.set("")
    manifest {
        attributes["Main-Class"] = "lab.javelin.agent.Main"
    }
    mergeServiceFiles()
}