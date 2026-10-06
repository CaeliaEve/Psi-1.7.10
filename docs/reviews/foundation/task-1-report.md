# Task 1 report — IMPLEMENTED AND VERIFIED

Current result supersedes the historical blocked attempt retained below.
Date: 2026-10-06; branch `port/legacy-foundation`; base `96d849b`.
Independent task review follows this local commit; nothing was published.

## Verified scope

Gradle 9.4.0 wrapper; GTNH conventions 2.0.27; Forge 10.13.4.1614 / Minecraft
1.7.10; JVM Downgrader target 8 with GTNHLib stubs; JUnit 5.14.2; exact dev
dependencies; minimal real Forge entry and mcmod.info; dependency lock and strict
verification metadata; README/progress/baseline docs; Psi/Vazkii attribution,
plain Psi license, unchanged original PHP license source and Gradle Apache 2.0.
No gameplay, renderer or storage implementation. No fake NBT or game stubs.

## Actual environment and commands

Process-local PowerShell environment only:
`$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'` and
`$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'`.
Online invocations additionally passed `-Dhttps.proxyHost`, `-Dhttps.proxyPort`,
`-Dhttp.proxyHost`, `-Dhttp.proxyPort` from `[uri]$env:HTTPS_PROXY`, plus quoted
`-Dorg.gradle.internal.http.connectionTimeout=20000` and
`-Dorg.gradle.internal.http.socketTimeout=20000`. No global JDK/PATH/proxy changes.

`gradlew.bat --version`: exit 0, real Gradle 9.4.0, revision
`b631911858264c0b6e4d6603d677ff5218766cee`, JDK 25.0.2+10-69, Windows 11 amd64.

- Real red: `gradlew.bat test --tests vazkii.psi.ModContractTest --console=plain`
  (same proxy arguments). Exit 1, two completed tests/two failures. Both are
  explicit `AssertionFailedError: Forge Psi entry point is not implemented`;
  XML tests=2/failures=2/errors=0/skipped=0. No production entry existed yet.
  Saved `evidence/red-native-tests.log` and `evidence/red-ModContractTest.xml`.
- Implemented minimum @Mod entry + metadata only after this red evidence.
- Green: same targeted command, exit 0, `BUILD SUCCESSFUL in 4s`; XML tests=2,
  failures=0/errors=0/skipped=0. Saved green log/XML in evidence.
- Full build with `--write-locks --write-verification-metadata sha256` initially
  failed Java formatting. `spotlessApply` applied Java formatting but exposed
  the unused Kotlin formatter startup bug. Narrow absent-language steps fix
  retained Java/misc/checkstyle/test tasks. Later full checks executed, but the
  verification writer failed in finalization on duplicate LWJGL timestamp keys.
  Those exit-1 runs are not passing builds.
- Preserved the genuine first generated XML, attempted one clean regeneration,
  investigated the alias and normalized only lwjgl3Classpath's existing snapshot
  identity. Writer failure persisted; restored the genuine initial XML.
- `gradlew.bat clean build --console=plain --dependency-verification strict`
  exited 1 at applyJST on exactly two missing JST JAR/module checksums.
- Resolved JST 1.0.67 JAR SHA-256
  `8cd44c8319078349ec533048f8f223c297e77d503233bc8abc8a77fb84d39f49` and module
  `564e80d259f4b65a8b8c844dfd344a583ba39a7ecf1242dfd974ee1ace3f542e` matched
  Maven Central's official `.sha256` endpoints. Added these precise entries plus
  resolved POM hash `25033666c1de5d408a40e2d403915262030acb4eb7af4e0a4910adb33629f531`.
- Final `gradlew.bat build --console=plain --dependency-verification strict`
  exited **0**, `BUILD SUCCESSFUL in 13s`, 31 tasks/30 executed/one up to date.
  This completed the previously cleaned build, executing main/test compilation,
  checks, downgrade, reobfuscation and real JUnit. XML tests=2/failures=0/errors=0/
  skipped=0. Saved `evidence/strict-build-jst.log` and final test XML.

## API, dependency hashes and product inspection

Actual Angelica JAR `javap -v` of tesr/package-info.class shows major 52 and
real Forge @API: owner angelica, provides angelica|tesr, apiVersion 2. JAR listing
contains base com/gtnewhorizons/angelica/glsm/GLStateManager.class and TESR API types.

| Artifact | SHA-256 |
| --- | --- |
| Angelica 2.2.29 dev | `db3ffd51feb318d2432c7e469fb9c491448e70ee756092825f67dd829c2afef0` |
| GTNHLib 0.11.52 dev | `3ea8f8194c14b33d5dfe19686f51b91c62b5e7e46042388e2bc05425cd638b0a` |
| Final Psi runtime JAR | `aa98b4ed71c38c2a14492832083da6bd8d5b209c7bb9eec5f9f2536d6bd61f43` |
| Gradle 9.4.0 official distribution | `60ea723356d81263e8002fec0fcf9e2b0eee0c0850c7a3d7ab0a63f2ccc601f3` |
| Official JDK 25.0.2 archive (root verified setup) | `74784a0c07258f32d36e9224dd79187c566d831c30d47dc06888d4212087331d` |

gradle.lockfile selects Angelica 2.2.29, GTNHLib 0.11.52, UniMixins 0.3.1.
Verification metadata includes metadata hashes, no signature trust configuration.
Final archive inspection asserts sole production Psi.class base major 52,
processed modid psi/version 1.7.10-0.1.0-foundation/MC 1.7.10 and required
Angelica/GTNHLib fields. No gameplay/test/dependency classes bundled. Manifest
records JVMDG 1.3.5/Multi-Release true; this minimum entry needs no versioned copies.
git diff --check exited 0. Self-review checked scope, attribution, actual reports,
dependency identity, retained checks and client isolation.

## Known concerns and evidence

- Initial memory errors 1450/1455 were tools/environment failures, not tests.
- Java Maven requests needed existing proxy passed process-locally.
- GTNH source configureTestTask uses DowngradeFiles.outputCollection. JVMDG
  Gradle 1.3.5 registers output paths only if input dirs already exist, so first
  clean build's absent test directory caused NO-SOURCE. Native compiler output
  providers/JDK25 test launcher ensure tests actually run. Source/effective-path
  inspection is saved in JVMDowngraderModule.java, DowngradeFiles.kt/test-wiring.log.
- Shared Kotlin/Scala formatters crashed despite absent source files. Only absent
  source-language steps are cleared; no broad Spotless disable/check skip.
- Existing GTNH LWJGL timestamp and BOM snapshot alias conflict in locking;
  lwjgl3Classpath alone normalizes the alias. DependencyInsight shows the BOM
  snapshot -> same selected timestamp. No render version/API upgrade. All-config
  verification writer still produces duplicate serialized keys; preserve final
  metadata and validate exact new artifacts when updating. Ordinary strict build
  passes. Original generated XML is retained as evidence/verification-metadata-first.xml.
- Upstream Forge/formatter/Gradle deprecation notices remain. No failing source
  check or test remains.
- Isolated classloader verifies entry load/link/initialization with client types
  denied. It is not an actual dedicated-server or client launch test.

Commit handoff: the implementer exhausted its model usage allocation after
finishing the source, build and report but before committing. Root read the
strict build log and real red XML, then ran inspect-foundation.py (exit 0),
independently confirming final tests, major-52 runtime bytecode, processed mod
metadata, JAR SHA-256 and lock/verification files. Root performs the local commit
and records its exact SHA in the ledger. No remote push. Independent review
is pending; this is not a completed review or a completed backport.

## Historical blocked attempt (superseded by the verified result above)

Date: 2026-10-06. Branch at start: `port/legacy-foundation`; base: `96d849b`.

Task 1 is incomplete. No production `vazkii.psi.Psi` entry has been written, because the required test has not reached its expected assertion failure. No commit has been made. No artifacts have been published.

## Work preserved

- Copied ExampleMod `gradlew`, `gradlew.bat`, and wrapper JAR; copied Angelica wrapper properties targeting Gradle 9.4.0.
- Added settings plugin 2.0.27, Forge 10.13.4.1614 / Minecraft 1.7.10, JVM Downgrader target 8, GTNHLib stubs provider, no publishing, dependency locking configuration, and JUnit 5 test execution settings.
- Added proposed exact Angelica 2.2.29 dev and GTNHLib 0.11.52 dev dependencies. These are provisional until full API verification and successful resolution.
- Added `ModContractTest`: loads the real Forge annotation via reflection, turns an absent Psi entry into an explicit `fail("Forge Psi entry point is not implemented")`, and attempts isolated dedicated-server entry initialization with client packages denied.
- Added `.gitignore` for generated outputs and downloaded evidence JARs.

## Actual commands and results

1. `git status --short; git log -1 --oneline` in the target project: exit 0; clean at start; `96d849b docs: record approved backport design and foundation plan`.
2. Read ExampleMod build configuration and the applicable TDD / writing-good-tests / verification-before-completion skills. Read the approved design and task brief.
3. Downloaded GTNH Maven Angelica and GTNHLib metadata with `curl.exe -fL --max-time 60`: exit 0. Metadata releases were Angelica 2.2.29 and GTNHLib 0.11.52.
4. Copied wrapper and downloaded `Angelica-2.2.29-dev.jar` with native curl: exit 0.
5. Downloaded `GTNHLib-0.11.52-dev.jar`, then ran `jar.exe tf` on the Angelica JAR with process-local JDK 25 and `JAVA_TOOL_OPTIONS=-Xms16m -Xmx128m -XX:+UseSerialGC`. The command returned exec session 31615 after 10 seconds; output listed base `com/gtnewhorizons/angelica/glsm/GLStateManager.class`, base TESR API classes (`TesrMeshProvider`, `TesrMeshCache`, `TesrMeshBuilder`, `TesrMaterial`, and related classes), and multi-release versions. The combined command had not returned a final exit code when the machine resource blocker worsened.
6. Attempted `javap -constants` for Angelica API verification: tool host closed stdout. No API version 2 constant was verified.
7. Attempted process-local `gradlew.bat --version` redirected to `evidence/gradle-version.log`: the shell tool reported exit 0 in 0.0000296 seconds with empty output. This is not accepted as a successful Gradle invocation. No version output was observed.

## Red/green and build status

- Intended red command: `gradlew.bat test --tests vazkii.psi.ModContractTest`.
- Red command was not run to a test assertion. There is no TDD red evidence.
- Green command was not run; no entry implementation was written.
- `gradlew.bat build` was not run successfully.
- Java 8 base bytecode, processed mod metadata, resolved dependency graph, dependency locks, and Gradle verification metadata are unverified/incomplete.
- No generated test XML or passing build report exists as verified evidence.

## Dependency checksums

JAR SHA-256 computation was queued in the combined inspection command, but no checksum output was received. Angelica and GTNHLib checksums are therefore pending; do not claim they were verified.

Root independently downloaded official OpenJDK 25.0.2 and reported its official SHA-256 verified as `74784a0c07258f32d36e9224dd79187c566d831c30d47dc06888d4212087331d`, installed at `E:/codex/.tools/java/jdk-25.0.2`. This is root-provided tool setup evidence, not a dependency JAR checksum. Global Java/PATH was not modified.

## External blocker and next step

Windows repeatedly returned resource errors 1450 and 1455 (insufficient system resources / pagefile commit). Several PowerShell/native Java attempts closed the tool host or returned empty output. Root confirmed `codex-code-mode-host.exe` itself could not spawn due to error 1455 and directed stopping retries. This is a tooling failure, not a failing code test.

After system commit capacity recovers, inspect preserved files, confirm Gradle/JDK version with real output, verify TESR API version 2 via the actual JAR, compute SHA-256, resolve dependencies, run the red test, and only then implement the minimal Forge entry and metadata. Continue through green/build, bytecode inspection, dependency locking/verification, source-license attribution, and review before committing.
