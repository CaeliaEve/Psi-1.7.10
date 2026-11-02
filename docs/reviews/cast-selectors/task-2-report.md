# Task 2 report: native player and CAD selectors

## Status

DONE. The default isolated registry now executes seven source player/CAD selectors
through explicit `SpellCastContext` inputs. The implementation, five native Forge
fixture tests, three protective mutations, documentation, formatting and one full
test/build invocation are complete.

Workspace identity before edits was branch `port/legacy-foundation`, HEAD/Task BASE
`fe7b41fdd6cb4cfaa036eca07fa254ea2ffb24ea`, with a clean worktree. No push, merge,
release, workspace deletion or reference-source write occurred.

## Requirement mapping

| Requirement | Implementation and literal result | Test evidence |
| --- | --- | --- |
| `psi:selector_caster` | `EntityPlayer`; returns `execution.castContext().caster()` | Same native player reference, alternating players on one compiled spell, and actual `Entity` consumer graph |
| `psi:selector_focal_point` | `Entity`; returns `execution.castContext().focalPoint()` | Default player focal point and independent real `EntityItem` reference |
| `psi:selector_loopcast_index` | `Double`; exact signed `int` conversion | `0`, `7`, `-3`, `Integer.MIN_VALUE`, `Integer.MAX_VALUE`; old execute entry returns `0D` |
| `psi:selector_sneak_status` | Sneaking `0D`, otherwise `1D` | Live false/true/false changes and reversed-polarity mutation |
| `psi:selector_time` | Unique CAD `ICAD.getTime`; invalid unique selection throws `psi.spellerror.nocad` | Untagged zero/no allocation, `37`, `-41`, MAX increment wrapping to MIN, no/zero/two CAD and recovery |
| `psi:selector_caster_energy` | Current `PsiPlayerProperties.get(caster).state().availablePsi` as `Double` | `0`, `-17`, MIN and MAX, same compiled object, unchanged state/inventory |
| `psi:selector_caster_battery` | Unique CAD live `getStatValue(OVERFLOW)` as `Double`; invalid selection `0D` | Basic capacity `100` vs stored balance `13`, event override `137`, extended replacement `200`, no/zero/two CAD |
| Shared contract | `Kind.SELECTOR`, empty parameters, complexity `1`, other metadata `0` | All seven resolved, compiled and executed through the default registry; type and metadata assertions |
| Type compatibility | Caster declares `EntityPlayer`; focal declares only `Entity`; numeric selectors declare `Double` | Caster accepted by `Entity` parameter and executed; focal rejected by `EntityPlayer`; entity rejected by `Number` |
| Registry/error | `ContextSpellPieces.register(registry)` after existing registrations; `SpellRuntimeException.NO_CAD` added | Real default-registry compilation and runtime failure key |
| Legacy IDs | Existing leading-underscore canonicalization retained | `_selector_loopcast_index` compiles and executes to `7D` |
| Documentation | New validation document; README/progress/parity updated to 30/173 | Documentation states controlled-fixture limits and leaves game/Angelica acceptance open |

`ContextSpellPieces` is the requested small shared selector wrapper. Each behavior
keeps its direct lambda or method, and the wrapper only shares kind, empty parameters,
metadata and dispatch. No generic opcode interpreter, hand state, scheduling,
prediction, slot lock, permission or world mutation was added.

## Native fixture coverage

`LegacyCastSelectorScenarios` is routed only for `cast-selectors-*` by the existing
official `LegacyForgeFixtureRuntime`. Every scenario performs real preInit and uses
the fresh Forge launcher, native `EntityPlayer`/`EntityItem`, IEEP, inventory and
`ItemStack`, registered CADs, and transformed `CADStatEvent` listeners. Selectors,
inventory and CADs are not mocked; no client singleton is used.

Every behavior spell passes through:

```text
SpellDocumentCodec.write/read
  -> BasicSpellPieces.registry()
  -> SpellCompiler
  -> CompiledSpell.execute(SpellCastContext, debug)
```

The requested literal time graph is Debug at `(4,4)`, selector at `(5,4)`, target
RIGHT (`4`). With CAD root time `37`, result `(5,4)` is `37D` and output is exactly
`["37.0"]`; the source NBT snapshot remains equal after read. Reads at inventory
slot 20 succeed while `PsiAPI.canCADBeUpdated(player)` is false, proving that the
selector read does not use the hotbar update gate.

The ordinary `FixturePlayer` establishes read contracts only. This report does not
call it a SERVER tick. There is no launched client/dedicated server, multiplayer,
world spell cast, Programmer GUI or Angelica rendering acceptance.

## TDD evidence

### Excluded setup failure

Command:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-red -Mode focused -Tests '*PsiCastSelectorsTest'
```

This invocation failed in `compileTestJava` with five test-source errors: four JUnit
message-overload mistakes and a test reference to the not-yet-existing `NO_CAD`
constant. It did not run the new tests. Any XML present was stale prior output, so
this record is explicitly excluded from assertion RED. The tests were corrected to
use string messages and the required literal error key without changing production.

### Valid RED

Command:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-red-assertion -Mode focused -Tests '*PsiCastSelectorsTest'
```

Result: exit 1; 5 tests, 5 `AssertionFailedError`, 0 errors. Four actual
codec/default-registry compilations failed inside `assertDoesNotThrow` with
`psi.spellerror.unknown_piece`; the contract test failed because the real registry
returned null. These failures were caused by the missing production selectors.

### GREEN

Command:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-green -Mode focused -Tests '*PsiCastSelectorsTest'
```

Result: exit 0, `BUILD SUCCESSFUL in 1m 5s`; all 5 tests passed.

After the three mutations and byte restoration:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-post-mutation-green -Mode focused -Tests '*PsiCastSelectorsTest'
```

Result: exit 0, `BUILD SUCCESSFUL in 1m 2s`; all 5 tests passed.

## Protective mutations and exact restoration

The pre-format production SHA-256 was
`AAC4B39F952E32EF93293835D7A899C09C6475E1284206185A2A51E3B2B4421C`.

| Mutation/evidence | Mutated SHA-256 | Assertion failure | Restored SHA-256 |
| --- | --- | --- | --- |
| `task-2-mutation-sneak`: swap `0D/1D` | `A069C4158F914705241D8502161A328D0EEE45922850F02FD965681A5F7F6240` | expected `1.0`, observed `0.0` | `AAC4...B4421C` |
| `task-2-mutation-battery`: use `getStoredPsi` | `8C9B69BDAFD2280BD81A72D517E4829C60F086B31B62CE00F42E507E8F474016` | capacity expected `100.0`, observed balance `13.0` | `AAC4...B4421C` |
| `task-2-mutation-time-no-cad`: return zero | `0FFE21567EA65A1B4FA5BE97EF9317364EDF3E38D08B1A9D1A9BE5CEBE4A2341` | expected `SpellRuntimeException`, nothing thrown | `AAC4...B4421C` |

Each mutation ran independently with one selected native test and produced one
real `AssertionFailedError`. The source was restored to the exact original hash
before the next mutation and before final focused GREEN. Spotless subsequently
formatted the restored source; its final SHA-256 is
`14B518CA0D7CD2935419C5538EF3E11CB6AC80CBE24719EF6007AD46ADB7736A`.

## Formatting and complete verification

Formatting command:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-format -Mode format
```

Result: exit 0, `BUILD SUCCESSFUL in 8s`.

The implementation's single full invocation was:

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-full -Mode full
```

The runner executed:

```text
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

Result: exit 0, `BUILD SUCCESSFUL in 1m 57s`; 29 suites, 213 tests,
0 failures, 0 errors and 0 skipped. Spotless check, Checkstyle, reobfuscation,
assembly, check and build all completed. Existing JDT version and
`indentWithSpaces` deprecation messages remain inherited warnings.

Task 1's full XML contains 208 unique classname/name pairs. The Task 2 full XML
contains those same 208 with no missing or duplicate entries plus exactly the five
new `PsiCastSelectorsTest` cases. Thus the earlier 204-test stage baseline and all
four Task 1 additions are retained. Existing test assertions were not edited; the
only existing fixture test change is the requested four-line route.

## Artifact and preservation audit

- Full JAR SHA-256:
  `D5B59B13D33065D0E210435B4316BD13928EF83F05B57F38D5AFFDCBFB1F7D09`.
- JAR contains 81 base classes and 44 versioned classes. Base
  `SpellCastContext`, `ContextSpellPieces` and `ContextSpellPieces$Selector` are
  present; the new production and fixture classes inspected with `javap` report
  major version 52.
- All 36 CAD component JSON working-tree blobs were compared with their HEAD Git
  object IDs using `git hash-object`/`git rev-parse`; mismatches: 0.
- No diff exists under `src/main/resources`.
- No diff exists in `build.gradle.kts`, `settings.gradle.kts`,
  `gradle.properties`, lockfiles, dependency definitions or verification metadata.
- Heap/fork settings, native logging/Mixin hooks and launcher exclusions are
  unchanged.
- `git diff --check` reports no whitespace errors. The only messages are existing
  Windows LF-to-CRLF working-copy notices for three Markdown files.

## Files changed

Production:

- `src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java` (new)
- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`
- `src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java`

Tests:

- `src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java` (new)
- `src/test/java/vazkii/psi/common/legacy/player/PsiCastSelectorsTest.java` (new)
- `src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java` (route only)

Documentation:

- `docs/cast-selectors-validation.md` (new)
- `README.md`
- `docs/progress.md`
- `docs/parity-status.md`

## Self-review

- Completeness: all seven precise IDs, types, source values, signed boundaries,
  missing-CAD rules, metadata, type compatibility and legacy aliases are covered.
- State isolation: selectors read each execution's cast context and live owner/CAD
  state. No selector caches values or writes inventory, NBT or player attributes.
- Scope: no compiler algorithm, generic opcode layer, client singleton, world
  effect, schedule, lock, permission or later casting integration was added.
- Tests: expectations are literal and independent (`37`, `100` vs `13`, `137`,
  `200`, signed boundaries); real components are used and mutations prove the
  three high-risk branches.
- Organization: the production wrapper has one narrow responsibility; test-only
  consumers and listeners remain in fixture code.
- Preservation: old test names/counts, CAD resources and restricted configuration
  are retained.

## Notes and concerns

The dispatched path `C:/Users/Caelia/.gemini/config/skills/writing-good-tests.md`
did not exist. The TDD skill's referenced file was found and fully read at
`C:/Users/Caelia/.gemini/config/skills/test-driven-development/writing-good-tests.md`.
This was a path discrepancy only and did not block the required test rules.

No implementation correctness concerns remain. Independent task review and the
controller's separate clean/full and whole-stage audits remain subsequent gates.
