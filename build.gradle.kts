plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

version = "1.7.10-0.1.0"

// The shared convention may install formatters for languages absent from this
// Java project when Spotless is enabled.
extensions.findByType<com.diffplug.gradle.spotless.SpotlessExtension>()?.apply {
    if (fileTree("src") { include("**/*.kt") }.isEmpty) {
        kotlin { clearSteps() }
    }
    if (fileTree("src") { include("**/*.scala") }.isEmpty) {
        scala { clearSteps() }
    }
}

// Angelica is client-only and must not be loaded into dedicated server dev runs.
tasks.withType<com.gtnewhorizons.retrofuturagradle.minecraft.RunMinecraftTask>().configureEach {
    if (side == com.gtnewhorizons.retrofuturagradle.util.Distribution.DEDICATED_SERVER) {
        doFirst {
            classpath = classpath.filter { !it.name.contains("Angelica", ignoreCase = true) }
        }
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

// Forge's ASM5 transformer must read Java8 fixture listeners and a fresh Java8 event.
val compileForgeFixtures = tasks.register<JavaCompile>("compileForgeFixtures") {
    dependsOn(tasks.named("compileJava"))
    source(fileTree("src/test/java") {
        include("vazkii/psi/fixture/runtime/**/*.java")
        include("vazkii/psi/fixture/scenarios/**/*.java")
        // Keep compiling the legacy scenarios and nested runtimes until they move.
        include("**/Legacy*.java")
        exclude("vazkii/psi/fixture/launcher/**")
    })
    classpath = sourceSets["test"].compileClasspath + files(tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory })
    destinationDirectory.set(layout.buildDirectory.dir("classes/java/forgeFixtures"))
    options.release.set(8)
    options.compilerArgs.add("-Xlint:-options")
}

tasks.withType<Test>().configureEach {
    dependsOn(tasks.named("downgradeMainClasses"), compileForgeFixtures)
    systemProperty("psi.fixture.main", layout.buildDirectory.dir("tmp/downgradeMainClasses/main").get().asFile.absolutePath)
    systemProperty("psi.fixture.classes", compileForgeFixtures.get().destinationDirectory.get().asFile.absolutePath)
    // The actual fixture classes use MCP names; keep the production SRG refmap and remap it for PREINIT.
    systemProperty("psi.fixture.srgToMcp",
        tasks.named<com.gtnewhorizons.retrofuturagradle.mcp.GenSrgMappingsTask>("generateForgeSrgMappings")
            .get().srgToMcp.get().asFile.absolutePath)
    // Plain test forks don't run the LWJGL3ify EnumHelper patch.
    systemProperty("psi.test.allowVanillaMaterials", "true")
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
    // Each fresh Forge bootstrap installs process-wide FML print streams and
    // Log4j shutdown hooks that retain its LaunchClassLoader until JVM exit.
    // Bound that lifetime to one test class without weakening tests or increasing heap.
    forkEvery = 1
    minHeapSize = "16m"
    maxHeapSize = "128m"
    jvmArgs("-XX:+UseSerialGC")
}
