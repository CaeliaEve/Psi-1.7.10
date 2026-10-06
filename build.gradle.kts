plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

version = "1.7.10-0.1.0-foundation"

// The shared convention installs formatters for languages absent from this
// Java project; its Kotlin formatter crashes before empty-source detection.
extensions.configure<com.diffplug.gradle.spotless.SpotlessExtension> {
    if (fileTree("src") { include("**/*.kt") }.isEmpty) {
        kotlin { clearSteps() }
    }
    if (fileTree("src") { include("**/*.scala") }.isEmpty) {
        scala { clearSteps() }
    }
}

dependencyLocking {
    lockAllConfigurations()
}

// GTNH 2.0.27 requests this exact LWJGL build, while its BOM uses the
// SNAPSHOT alias. Normalize BOM requests to avoid lock-constraint conflicts
// while retaining the same already resolved artifacts.
configurations.named("lwjgl3Classpath") {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.lwjgl" && requested.version == "3.4.2-SNAPSHOT") {
            useVersion("3.4.2-20260225.192616-2")
            because("Lock the timestamped LWJGL version already selected by GTNH 2.0.27")
        }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // JVMDG 1.3.5 snapshots only existing input directories when registering
    // outputs; on the first clean build this makes the convention skip tests.
    // Use compiler output providers and the native build JDK for unit tests.
    val compiledTests = tasks.named<JavaCompile>("compileTestJava").flatMap { it.destinationDirectory }
    val compiledMain = tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory }
    testClassesDirs = files(compiledTests)
    classpath = files(compiledTests, compiledMain) + sourceSets["test"].runtimeClasspath
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
    maxParallelForks = 1
    minHeapSize = "16m"
    maxHeapSize = "128m"
    jvmArgs("-XX:+UseSerialGC")
}
