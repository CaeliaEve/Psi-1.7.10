# Task 1 implementation report

Status: DONE. Task base `1219566e1a359ec47dc8ec678d6d3e53c6ca96df`; final HEAD `cee402519d29bd2143dfc0c2258f0a345ef4c551` on `port/legacy-foundation`.

## Changes

- Added fixed component/stat enums, legacy `ICADComponent`, immutable `CADComponentDefinition`, independent Gson-backed `CADComponentRegistry`, and ItemStack/registry-ID-based `CADComponentLookup`.
- Registry loading consumes an explicit 36-path builtin manifest. Type/stat names match lowercase serialized names exactly; cross-type stats, malformed colors, missing dye color, non-integer/out-of-int values are rejected. Signed int values including -1 are accepted. Missing stats read as zero, dye colors force opaque alpha, optional assembly model strings are preserved.
- Constructors snapshot stats into an unmodifiable EnumMap. `replaceAll` validates every ID/definition into a private snapshot before its volatile map publication, leaving the old table intact on failure. There is no externally supplied mutable definition subtype: definitions are final and validate their contents on construction.
- Added 36 real single-stack `ItemCADComponent` objects registered by production `Psi.preInit` through idempotent `ModCADComponents.register()`, with explicit GameRegistry domain `psi`. Definitions take precedence over the Java component interface; only absent definitions permit interface fallback.
- Copied all 36 source JSON files byte-for-byte. Added resource-specific `.gitattributes` `-text` after detecting checkout conversion under core.autocrlf=true; this preserves exact bytes on future Windows checkouts.
- Reused the existing Forge runtime/bootstrap for the `cad-components-` route; active DummyModContainer now has modId `psi`. Existing owner/lifecycle scenarios continue to run. The launcher replaces the broad `vazkii.psi.` transformer exclusion with its existing non-event package prefixes and specific CAD definition/enum/interface class prefixes. `api.cad` is not excluded as a package, so a future CADStatEvent remains eligible for official transformation. No Java8-priority fixture classpath/bridge was introduced in task 1.
- Added five independent registry tests plus one outer real-Forge scenario. All 36 expected type/stat/color/model records are literal inputs derived from archived source data, not values calculated by the production parser. The scenario calls actual preInit and checks stable IDs, every item stack limit, identity/NBT roundtrip, no read-created NBT, null/zero/negative-count stacks, ordinary items, generic items made components by definition, actual addon fallback 77 and definition override 14, and idempotence.

## TDD and actual verification

Required skills read: `C:/Users/Caelia/.gemini/config/skills/test-driven-development/SKILL.md`, its `writing-good-tests.md`, and `verification-before-completion/SKILL.md`.

Environment for all Gradle commands:

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
```

Actual commands (working directory `E:/codex/Psi-1.7.10`):

```powershell
./gradlew.bat test --tests '*CADComponentRegistryTest' --tests '*PsiCADComponentsTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
python .superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task-1-inspect.py
git diff --check
git diff --cached --check
```

- Missing RED: before production classes existed, pure test reflected CADComponentRegistry and real Forge route reflected ModCADComponents; both throw explicit AssertionError caused by ClassNotFoundException. **2 tests, 2 failures, exit 1**, `task-1-red-missing.log` / `.exit`; missing-stage XML preserved directly under evidence as the two TEST-*CAD*.xml files. The actual Forge bootstrap succeeded; this is feature absence, not launch failure.
- Minimal API skeletons then permitted typed behavior tests. Initial behavior RED had one null-return NPE in the signed decode test; it was corrected to assertNotNull before dereference. Initial output retained in `task-1-red-behavior.log`, `.exit`, `task-1-red-behavior-xml/` and is not the claimed assertion-only RED.
- Final behavior RED: **6 tests, 6 assertion failures, exit 1**, retained in `task-1-red-assertions.log`, `.exit`, `task-1-red-assertions-xml/`. Causes are missing builtin definitions, absent immutable values, lack of decoder/constructor validation, absent replacement behavior, and missing production preInit registration. No compilation or fixture startup failure.
- Targeted GREEN after actual implementation: **6 tests, 0 failures/errors/skips, exit 0**, `task-1-green.log`, `.exit`, `task-1-green-xml/`.
- Initial spotlessApply succeeded. The first full run executed passing tests but failed Checkstyle because six ordinary wildcard imports violated AvoidStarImport; recorded in `task-1-full-build.log`, `.exit`, and `task-1-full-first-xml/`. Imports were replaced with named imports in production and tests. No checks were disabled.
- Repeated spotlessApply passed: `task-1-format-final.log`, `.exit` (0). Full test/build then passed: `task-1-full-build-final.log`, `.exit` (0).
- Final HEAD after the resource byte-preservation fix was explicitly recorded in `task-1-final-head.txt`; **test --rerun build succeeded at that HEAD, 151 tests, 0 failures, 0 errors, 0 skips, exit 0**. Evidence: `task-1-final-head-build.log`, `.exit`, all final test XML in `task-1-full-final-xml/`. Last output `BUILD SUCCESSFUL in 12s`, 29 actionable tasks, 1 executed and 28 up-to-date; tests were explicitly rerun. Spotless/Checkstyle included in build and passed.
- Real checkout test used `git checkout-index --prefix=<evidence/task-1-checkout-red-or-green/> -- <36 resource paths>`. RED under original attributes produced **36/36 byte mismatches**; GREEN with resource `-text` produced **0/36 mismatches**, with git checkout exit 0 both times. Results: `task-1-checkout-red.json` and `task-1-checkout-green.json`. Complete checked-out files retained in corresponding directories. This tests checkout behavior, not presence of an attribute line.
- Final independent script `task-1-inspect.py` exited 0; stdout in `task-1-inspect.log`, result in `task-1-artifact-source-check.json`, `.exit` (0). It checks 36 source/copied/committed blob/runtime/dev/source-JAR JSON byte matches, all packaged source Java bytes, static manifest count, base class versions, common class direct client references, and actual XML counts.
- `git diff --check` and cached diff checks produced no findings. Final git status is clean. Dependency locks, verification metadata, build.gradle.kts, public progress/parity, and plan checkboxes are unchanged.

## Artifact evidence

36 JSON resource SHA-256 values individually match the original source files, committed blobs and all three delivery JARs. Runtime and dev JAR each contain **44 base classes, all major 52**; this is Java8 bytecode-output evidence. Their common class constant pools contain no direct `net/minecraft/client/` references. This does not prove runtime/linkage compatibility through an actual Java8 game launch. Full hashes are in JSON evidence.

- `psi-1.7.10-0.1.0-foundation.jar`: 121030 bytes; SHA-256 `06df0f49d8bbafccd9e590b1b273afb5db18ed9d18373962e773fb34de86dae6`.
- `psi-1.7.10-0.1.0-foundation-dev.jar`: 118517 bytes; SHA-256 `020c6299b531bfe7e52038b1c42895ff260f274725989b7500c3e6c513bf6b41`.
- `psi-1.7.10-0.1.0-foundation-sources.jar`: 38334 bytes; SHA-256 `9374e5a783a1d6a78d5eeb1e76874fa84c0a0f82fb1f12b39e812394840a2428`.

## Self-review and risks

Reviewed the task brief, production constructors/decoder/replaceAll/lookup/registration, the fixture changes and literal expectations before final delivery. Likely mutations—incorrect static values, dropping model/color, accepting unknown/cross-type stats, accepting decimals/overflow, sharing maps, publishing an early partial replacement, preferring addon stats over registered data, dropping registration, changing item domain, creating NBT on reads, or treating zero-count stacks as nonempty—are caught by the new tests. Existing player/lifecycle/full tests protect the bootstrap change. The line-ending issue was found during self-review, reproduced, corrected and independently rechecked against committed blobs.

There are no known unresolved task-1 defects. Deliberate scope limitations: JSON validation is the explicit legacy adapter, not an assertion of equivalence to every modern Codec invalid input; external files/reload/sync are not implemented; Rainbow/Psi dynamic colorizers remain unregistered and final 38-item scope remains outstanding; actual CAD storage/stat events/battery belong to later tasks. The Forge fixture uses native JDK25 ordinary classes; no CADStatEvent test/Java8 production event-transform acceptance is claimed here. No client, dedicated server, multiplayer, Angelica rendering, assembly GUI, casting or other deferred gameplay session ran. Component behavior parity remains 5/173 and was not edited.

Known inherited Gradle output warnings (indentWithSpaces deprecation and Eclipse JDT version recommendation) remain; there are no failed tests, formatting violations or Checkstyle errors in final commands.

## Commits

- `89d5de382a7247b4a6ab36b62c4f2a45585591df` — `feat: backport static CAD definitions and component items` (51 files, implementation/tests/resources).
- `cee402519d29bd2143dfc0c2258f0a345ef4c551` — `fix: preserve original CAD resource bytes on checkout` (resource-specific .gitattributes only).

This local workspace report and evidence remain outside public progress/plan bookkeeping for controller review.
