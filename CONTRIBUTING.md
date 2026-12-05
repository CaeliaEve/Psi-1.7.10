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

## Source and Test Layout

Production packages live under `src/main/java/vazkii/psi`. The shared gameplay code is grouped by domain:

| Package | What belongs here |
| --- | --- |
| `common.cad` | CAD component registry, stored data, magazines, and spell acceptance |
| `common.core.handler` | Shared handlers and helpers, including config and color utilities |
| `common.core.loading` | Early Forge Mixin loading (`PsiEarlyMixinLoader`) |
| `common.player` | Player state, Psi energy, regeneration, damage handling, and lifecycle |
| `common.programmer` | Shared spell programmer logic, including the edit queue |
| `common.spell` | Spell documents and codecs, grid transforms, compilation, casting, and infusion |

Recipe registration lives in `common.item.base.ModRecipes`. Client-only code lives in `vazkii.psi.client`.

Put JUnit tests under `src/test/java/vazkii/psi` in the package for the behavior they cover (for example, `common.network` for packet tests or `client` for visual tests). Tests that need a Forge runtime call into `vazkii.psi.fixture`:

- `fixture.launcher` starts the Forge test environment from JUnit on JDK 25.
- `fixture.runtime` contains shared Forge bootstrap and test helpers.
- `fixture.scenarios` contains the scenario code that runs inside the Forge fixture.

Gradle's `test` task runs `compileForgeFixtures` automatically. That task compiles `fixture.runtime` and `fixture.scenarios` to Java 8 bytecode in `build/classes/java/forgeFixtures` for Forge's ASM transformer. To run one domain's tests:

```powershell
.\gradlew.bat test --tests "vazkii.psi.common.spell.*" --offline --console=plain
```

## License & Attribution

All contributions must comply with the **Psi License** ([LICENSE](LICENSE)), including its Copyleft, Attribution, Non-Monetary, and API clauses. Do **not** submit bugs or PRs specific to this 1.7.10 backport to the upstream `VazkiiMods/Psi` repository.
