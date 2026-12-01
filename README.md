# Psi for Forge 1.7.10

An independent backport of [Psi](https://github.com/VazkiiMods/Psi) (upstream Psi 110 content baseline) to Minecraft 1.7.10 (Forge 10.13.4.1614), targeting GTNHLib and Angelica.

## Current Status

- **Implementation**: 173/173 spell pieces, 38/38 CAD components, 16/16 active network messages, 12 blocks, 5 spell entities, CAD Assembler & Spell Programmer (block + Flash Ring offline mode), Psimetal tools & exosuit armor, Angelica-safe client HUD / radial socket wheel / world overlays, full `.lang` `.name` localization, block/armor textures, and sound mappings.
- **Automated Verification**: `./gradlew.bat test reobfJar` passes under strict dependency verification (**86 suites / 343 tests, 0 failures**), with 0 client symbols in common/API bytecode and 372 Java 8 base classes in `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
- **Remaining**: Live client & dedicated-server playtesting with Angelica + GTNHLib, plus optional NEI/Baubles integration. See [PORTING_PLAN.md](docs/PORTING_PLAN.md) for the full status and manual acceptance checklist.

## Build

Requires **JDK 25** for Gradle. Production artifacts are downgraded to Java 8 base bytecode via JVM Downgrader (runtime stubs supplied by GTNHLib).

```powershell
./gradlew.bat test
./gradlew.bat reobfJar
```

- Gradle `9.4.0` / GTNH conventions `2.0.27`
- Minecraft `1.7.10` / Forge `10.13.4.1614`
- Required runtime mods (both sides): **Angelica** (`>= 2.2.29`) and **GTNHLib** (`>= 0.11.52`)

If your network requires an HTTP/HTTPS proxy, pass `-Dhttp.proxyHost=... -Dhttp.proxyPort=... -Dhttps.proxyHost=... -Dhttps.proxyPort=...` on the Gradle invocation (do not commit proxy settings or local JDK paths).

## Attribution and License

Psi was created by [Vazkii](https://github.com/Vazkii/Psi). This backport targets a different platform/version and is not an official upstream release. See `NOTICE`, `LICENSE`, and upstream license records in `docs/licenses/`.
