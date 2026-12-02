# Psi for Forge 1.7.10

English | [简体中文](README_zh.md)

An independent backport of [Psi](https://github.com/VazkiiMods/Psi) (upstream Psi 110 / Minecraft 1.21.1 feature baseline) to **Minecraft 1.7.10** (`Forge 10.13.4.1614`), built for the GTNHLib and Angelica ecosystem.

> [!NOTE]
> This is an **unofficial community backport**, not an official release by Vazkii. Please report any 1.7.10 issues on [this repository's issue tracker](https://github.com/CaeliaEve/Psi-1.7.10/issues) — do **not** report them to `VazkiiMods/Psi`.

---

## Features

- **Complete Spell Engine**: All **173 / 173** spell pieces across 8 programmer pages (Selectors, Operators, Tricks, Constants, Connectors, Flow Control / Delay / Error Catcher, and Smite), including 174 rendered spell icons and full loopcast / delay / Eidos mechanics.
- **CAD System**: All **38 / 38** CAD components (assemblies, cores, sockets, batteries, and colorizers including contributor/rainbow/Psi dynamic colorizers), CAD Assembler GUI, and Crafting / Redstone-to-Psidust infusion recipes.
- **Spell Programmer & Flash Ring**: Block programmer with in-world 3D holographic projection, clipboard/export editing transforms, and offline Flash Ring spell programming (2x cost).
- **Psimetal Gear & Exosuit**: 4 Psimetal tools (3-slot spell socket, Psi self-repair, mining/attack casting) and Exosuit armor with sensor overlays (light, water, heat, stress) and event-driven casting.
- **Spell Entities & Visuals**: Projectile, Spell Circle, Grenade, Charge, and Mine entities; Angelica GLSM-safe Psi bar HUD, radial `C` socket wheel, vector ruler overlays, particle trails, and sound mappings.
- **Encyclopaedia & Localization**: Built-in native Encyclopaedia guide screen (without external Patchouli dependency) and `.lang` localization across 10 languages (`en_US`, `zh_CN`, `zh_TW`, `ja_JP`, `ko_KR`, `de_DE`, `fr_FR`, `pt_BR`, `ru_RU`, `vi_VN`).

---

## Installation (Players & Server Admins)

- **Minecraft / Forge**: `1.7.10` / `Forge 10.13.4.1614` (or newer compatible GTNH/LWJGL3ify setup)
- **Client `mods/` Requirements**:
  - [**GTNHLib**](https://github.com/GTNewHorizons/GTNHLib) `>= 0.11.52`
  - [**Angelica**](https://github.com/GTNewHorizons/Angelica) `>= 2.2.29` (**Not compatible with OptiFine**; Angelica is strictly required on clients for rendering)
- **Dedicated Server `mods/` Requirements**:
  - [**GTNHLib**](https://github.com/GTNewHorizons/GTNHLib) `>= 0.11.52`
  - **Do not install Angelica on Dedicated Servers** (Angelica is client-only; Psi skips requiring Angelica on servers).
- **Java Compatibility for Playing**: Compiled JARs contain Java 8 base bytecode (`class` v52) plus Java 21/25 Multi-Release classes, supported on **Java 8** (via GTNHLib runtime stubs) as well as **Java 17 / 21 / 25** (with `lwjgl3ify`).

---

## Building from Source (Developers)

Gradle toolchain builds require **JDK 25** (output artifacts are automatically downgraded to Java 8 base bytecode by JVM Downgrader).

```powershell
# Run full unit/fixture test suite and build production JAR
./gradlew.bat test reobfJar
```

Launch local development environments (uses modern Java + `lwjgl3ify` + `Hodgepodge` + `GTNHLib`):

```powershell
# Client (includes Angelica)
./gradlew.bat runClient25

# Dedicated Server (automatically excludes Angelica)
./gradlew.bat runServer25 --mcArgs="nogui"
```

- Built artifact: `build/libs/psi-1.7.10-0.1.0.jar`
- Gradle `9.4.0` / GTNH Conventions `2.0.27`
- If your network requires an HTTP/HTTPS proxy, pass `-Dhttp.proxyHost=... -Dhttp.proxyPort=... -Dhttps.proxyHost=... -Dhttps.proxyPort=...` on the command line (never commit proxy settings or local paths).

---

## Verification & Known Gaps

- **Automated Verification**: **91 test suites / 369 tests, 0 failures, 0 errors, 0 skipped** via `./gradlew.bat test reobfJar --offline`, including strict `ModContractTest` validation confirming 0 client symbols in `Psi`, `common/`, and `api/`.
- **Live Gameplay Verification**: Verified all `173 / 173` spell pieces, CAD casting particles/audio/colorizers, Programmer/Flash Ring, Psimetal equipment, and Dedicated Server boot (`runServer25`).
- **Remaining Enhancements**: Dedicated multiplayer soak testing with multiple players, plus optional 1.7.10 ecosystem integrations (NEI infusion recipes, Baubles Exosuit controller slot). See [PORTING_PLAN.md](docs/PORTING_PLAN.md) for details.

---

## Contributing & License

- See [CONTRIBUTING.md](CONTRIBUTING.md), [CHANGELOG.md](CHANGELOG.md), and [SECURITY.md](SECURITY.md).
- Original **Psi** created by [Vazkii](https://github.com/VazkiiMods/Psi). Distributed under the **Psi License** ([LICENSE](LICENSE), `Copyleft` & `Attribution` clauses apply). See [NOTICE](NOTICE) and `docs/licenses/` for full attribution and third-party notices.
