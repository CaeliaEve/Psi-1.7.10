# Build baseline

This foundation targets Minecraft 1.7.10 and Forge 10.13.4.1614. It uses Gradle
9.4.0, GTNH settings/conventions 2.0.27, and an isolated JDK 25 to build.
JVM Downgrader targets Java 8 base classes with Java 21/25 multi-release support.
The initial minimal entry needed only one base class; its JAR had no versioned
entry copies. Task 2 adds the common spell document and NBT codec classes.
Task 3 adds common grid transforms over those documents. Its strict offline
test and build passed with the locked dependencies; 23 JUnit tests ran with
zero failures, errors, or skips. The task-specific red/green and build records
are in the local task 3 report and evidence directory.
GTNHLib provides any required JVM Downgrader API stubs at runtime.

## Artifact identity

| Artifact | Coordinate / SHA-256 |
| --- | --- |
| Angelica dev | `com.github.GTNewHorizons:Angelica:2.2.29:dev` |
| Angelica dev SHA-256 | `db3ffd51feb318d2432c7e469fb9c491448e70ee756092825f67dd829c2afef0` |
| GTNHLib dev | `com.github.GTNewHorizons:GTNHLib:0.11.52:dev` |
| GTNHLib dev SHA-256 | `3ea8f8194c14b33d5dfe19686f51b91c62b5e7e46042388e2bc05425cd638b0a` |
| Gradle 9.4.0 binary distribution SHA-256 | `60ea723356d81263e8002fec0fcf9e2b0eee0c0850c7a3d7ab0a63f2ccc601f3` |
| Official Windows x64 OpenJDK 25.0.2 SHA-256 | `74784a0c07258f32d36e9224dd79187c566d831c30d47dc06888d4212087331d` |

The Angelica and GTNHLib artifacts were downloaded from
`https://nexus.gtnewhorizons.com/repository/public/` on 2026-10-06. Gradle's checksum
was obtained from its official distribution checksum URL and is recorded in the
wrapper properties. OpenJDK was downloaded from the official OpenJDK archive
and verified during isolated tool setup; it is not committed to this repository.

## Angelica API evidence

Inspection of the actual Angelica dev JAR, not just its Maven version, showed:

- Base `com/gtnewhorizons/angelica/glsm/GLStateManager.class` is present.
- Base `com/gtnewhorizons/angelica/api/tesr/package-info.class` has Java class major
  version 52 and the real Forge `@API` annotation with `owner="angelica"`,
  `provides="angelica|tesr"`, and `apiVersion="2"`.
- Base TESR provider/cache/builder/material API classes are present. These APIs
  remain reserved for the later client renderer implementation.

`gradlew.bat --version` returned Gradle 9.4.0, revision
`b631911858264c0b6e4d6603d677ff5218766cee`, launcher/daemon JDK 25.0.2+10-69,
and Windows 11 amd64. Neither global Java nor global PATH was changed.

## Validation scope

The final strict build succeeded on 2026-10-06 with 31 actionable tasks, 30
executed and one up to date, completing a previously cleaned build after the
two missing JST checksums reported by strict verification were added.
`ModContractTest` executed two tests, zero failures/errors/skips. Java/misc
Spotless and main/test Checkstyle passed. The reobfuscated runtime JAR contains
base `vazkii/psi/Psi.class` major 52 and correct expanded `mcmod.info`.
Its SHA-256 is
`aa98b4ed71c38c2a14492832083da6bd8d5b209c7bb9eec5f9f2536d6bd61f43`.

Runtime locking selects Angelica 2.2.29, GTNHLib 0.11.52 and UniMixins 0.3.1.
`gradle.lockfile` and `gradle/verification-metadata.xml` are committed. Metadata
verification remains enabled in strict mode; signatures are not configured.

ExampleMod's shared script registers Kotlin/Scala formatters although neither
source language is present. Spotless 8.3.0's unused Kotlin formatter failed
during initializer serialization before empty-source detection. Only absent
languages have formatting steps cleared; Java/misc and Checkstyle remain active.

GTNH requests LWJGL `3.4.2-20260225.192616-2` while that BOM requests
`3.4.2-SNAPSHOT`. Only `lwjgl3Classpath` normalizes the alias to the existing
timestamp. Gradle's verification writer still fails when serializing duplicate
timestamp identities. The genuine first generated metadata was preserved and
restored. The later strict clean build reported two missing JST 1.0.67 hashes.
Its resolved JAR/module hashes matched Maven Central's published SHA-256 values
and were added explicitly; the resolved POM hash was also recorded. The ordinary
strict build then verified the completed metadata successfully. Preserve the
metadata and verify exact newly resolved artifacts when updating it; the current
all-configuration writer cannot safely regenerate it.

GTNHGradle 2.0.27's `JVMDowngraderModule.configureTestTask` points test classes
and classpath at `DowngradeFiles.getOutputCollection`. In JVM Downgrader's
Gradle plugin 1.3.5, setting `inputCollection` registers outputs only for input
paths that already exist (`isDirectory` / `isFile`). On the first clean build
the test output directory did not yet exist: `compileTestJava` generated the
two classes but `test` reported `NO-SOURCE`. That run was not accepted as a
passing test or as TDD red evidence.

The build explicitly uses `compileTestJava` / `compileJava` destination directory
providers and a JDK 25 test launcher for unit tests. An inspection task confirmed
the effective native test directory, Java executable, and full real Forge
classpath; JUnit then executed both tests and produced the expected missing-entry
assertion failures. Production JAR downgrading remains active and is checked
independently. The source inspection and command logs are in the task evidence
directory.

The task's full command evidence is saved in
`.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-1-report.md`.
Dependency locks and verification metadata cover successfully resolved artifacts;
they must be refreshed intentionally if dependency versions are changed.
This baseline does not establish gameplay behavior or a full game launch test.
