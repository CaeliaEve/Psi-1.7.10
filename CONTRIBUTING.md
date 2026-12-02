# Contributing to Psi for Forge 1.7.10

Thank you for helping improve **Psi for Forge 1.7.10**! Please note that this project is an **independent Minecraft 1.7.10 backport** and is not affiliated with upstream `VazkiiMods/Psi`.

## Prerequisites

- **JDK 25** (required by the Gradle build & toolchain; production JARs target Java 8 bytecode with Java 21/25 Multi-Release support via JVM Downgrader + GTNHLib runtime stubs).
- Git configured for LF/CRLF handling (`.gitattributes` and `.editorconfig` are provided).

## Local Build & Verification

Run tests and build the reobfuscated production JAR:

```powershell
./gradlew.bat test reobfJar
```

Launch local dev environments with JDK 25 (`lwjgl3ify` + `Hodgepodge` + `GTNHLib`):

```powershell
# Client (includes Angelica)
./gradlew.bat runClient25

# Dedicated Server (excludes client-only Angelica)
./gradlew.bat runServer25 --mcArgs="nogui"
```

> **Note on `Spotless` & `--offline` builds:**
> - Spotless is disabled in `gradle.properties` (`disableSpotless = true`) because Spotless `8.3.0` on JDK 25 fails task serialization in `gtnhconvention 2.0.27`.
> - If you run offline (`--offline`), Checkstyle artifacts may not be cached; prefer `./gradlew.bat test reobfJar --offline`. On online checkouts and CI, `./gradlew checkstyleMain checkstyleTest test reobfJar` validates style as well.

## Architecture & Code Rules

1. **Strict Client/Server Isolation**:
   - `vazkii.psi.Psi`, `vazkii.psi.api.*`, and `vazkii.psi.common.*` must **never** reference `net.minecraft.client.*`, `org.lwjgl.*`, or `com.gtnewhorizons.angelica.*`.
   - `ModContractTest` inspects compiled Java 8 bytecode to fail the build on any leaked client symbol.
   - Always route client behavior through `CommonProxy` / `ClientProxy`.
2. **Code Style**:
   - 4-space indentation, UTF-8, LF line endings (`.editorconfig`).
   - Avoid non-static wildcard imports (`import pkg.*;`); static wildcard imports in tests are permitted.
3. **Tests**:
   - Bug fixes and new spell/gameplay behavior must include JUnit 5 tests (`src/test/java`) covering regression cases.
   - Do not weaken assertions, add `@Disabled` tests, or commit local `run/` test worlds or proxy settings.

## License & Attribution

All contributions must comply with the **Psi License** ([LICENSE](LICENSE)), including its Copyleft, Attribution, Non-Monetary, and API clauses. Do **not** submit bugs or PRs specific to this 1.7.10 backport to the upstream `VazkiiMods/Psi` repository.
