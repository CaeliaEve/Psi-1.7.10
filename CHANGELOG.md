# Changelog

All notable changes to **Psi for Forge 1.7.10** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Changed
- Organized shared gameplay code into CAD, core, player, programmer, and spell packages, and consolidated recipe registration in `ModRecipes`.
- Moved JUnit suites into their domain packages and grouped Forge fixture launchers, runtime helpers, and scenarios under `vazkii.psi.fixture`. Gradle now builds the Java 8 fixture classes with `compileForgeFixtures`.

## [1.7.10-0.1.0] - 2026-12-02

### Added
- Complete Minecraft 1.7.10 (Forge `10.13.4.1614`) backport baseline inspired by Psi 110:
  - All 173 spell pieces across 8 programmer pages, Delay / Error Catcher / Smite / Eidos Changelog support, and 174 spell icons.
  - All 38 CAD components, CAD Assembler GUI, Spell Programmer (block & offline Flash Ring with 2x cost), and complete crafting / redstone-to-psidust infusion recipes.
  - Player Psi energy & regeneration, overflow damage Mixin, loopcasting state sync, and Eidos anchor/reversal handling.
  - Psimetal tools (3-slot spell socket, Psi self-repair, mining/attack casting) and Exosuit armor (armor layers, low-light / jump / cast-count sensors).
  - 5 spell entities (`EntitySpellProjectile`, `EntitySpellCircle`, `EntitySpellGrenade`, `EntitySpellCharge`, `EntitySpellMine`), Angelica GLSM-safe HUD / radial socket wheel / world overlays, native Encyclopaedia guide screen, 10 `.lang` localization files, block/item/armor textures, and full `sounds.json` sound mappings.
  - 16 active network messages with server main-thread packet queueing and spamless action/chat feedback.
- Forge `@API(owner = "psi", provides = "PsiAPI", apiVersion = "1")` declaration on `vazkii.psi.api`.
- GitHub community templates, `CONTRIBUTING.md`, `SECURITY.md`, bilingual documentation (`README.md` / `README_zh.md`), and GitHub Actions CI workflow.

### Changed
- Decoupled Dedicated Server startup from client-only `Angelica`: servers now only require `GTNHLib >= 0.11.52`, while clients enforce `Angelica >= 2.2.29` cleanly during `preInit`.
- Added connect/read timeouts (`5000 ms`) to `ContributorSpellCircleHandler` HTTP loading with safe offline fallback.
- Disabled Spotless tasks under GTNH conventions `2.0.27` / Spotless `8.3.0` on JDK 25 to keep standard Gradle checks stable.

### Fixed
- Particle colorizer resolution, grenade fuse audio, cast burst/loopcast audio, and Flash Ring client prediction.
- `psi:operator_focused_entity` raycast vector copying so vanilla `rayTraceBlocks` mutation no longer breaks target selection or stone occlusion.
- `psi:trick_break_loop` client prediction and server/client loopcast stop synchronization without breaking `psi:trick_die` loop persistence.
- `psi:trick_collapse_block` and `psi:trick_collapse_block_sequence` falling-block tick initialization (`field_145812_b = 1`) and torch drop handling.
- Dedicated server dev launch (`runServer25`) classpath filtering so `Angelica` is excluded from server dev launches.
