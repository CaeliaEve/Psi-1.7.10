# Explicit cast inputs and player/CAD selectors

This stage adds immutable per-execution caster, focal-point and loopcast inputs,
then ports seven source selectors to the isolated common compiler. Default behavior
coverage is now **30 of 173**. CAD component coverage remains **36 of 38** and
network message coverage remains **3 of 16**.

`CompiledSpell.execute(SpellCastContext, Consumer<String>)` allocates a fresh
execution state for every invocation. The retained `execute(Consumer<String>)`
entry uses the empty context, including loopcast index zero. Selectors read the
invocation's actual player/entity references and current player/CAD state; they do
not cache a player, use a client singleton, deduct energy or write player/CAD data.

| Stable ID | Result type | Isolated behavior |
| --- | --- | --- |
| `psi:selector_caster` | `EntityPlayer` | Current invocation caster reference |
| `psi:selector_focal_point` | `Entity` | Current invocation focal-point reference |
| `psi:selector_loopcast_index` | `Double` | Signed `int` loopcast index converted to double |
| `psi:selector_sneak_status` | `Double` | Sneaking `0`, otherwise `1` |
| `psi:selector_time` | `Double` | Unique CAD root time; missing/zero/ambiguous CAD raises `psi.spellerror.nocad` |
| `psi:selector_caster_energy` | `Double` | Current `availablePsi`, preserving signed `int` values |
| `psi:selector_caster_battery` | `Double` | Unique CAD live `OVERFLOW` stat; invalid selection gives zero |

All seven are parameterless selectors with complexity 1 and zero potency, cost
and projection. Caster declares `EntityPlayer`, focal point declares `Entity`, and
the numeric selectors declare `Double`. Historic leading-underscore IDs retain
the existing registry normalization.

## Native fixture coverage

Five controlled fixtures use the official Forge launcher, real `EntityPlayer`,
`EntityItem`, IEEP storage, preInit CAD registration, native inventory stacks and
the transformed `CADStatEvent` chain. Every spell passes through
`SpellDocumentCodec.write/read`, `BasicSpellPieces.registry()`, `SpellCompiler`
and `CompiledSpell.execute(cast, debug)`.

The fixtures cover default and independent focal points; alternating players on
one compiled spell; loop indices `0`, `7`, `-3`, `Integer.MIN_VALUE` and
`Integer.MAX_VALUE`; live sneaking changes; current signed player energy; and
absence of selector-side state writes. CAD cases include an untagged CAD time of
zero without NBT allocation, time `37`, negative time, signed overflow from
`Integer.MAX_VALUE`, basic-battery capacity `100` with stored balance `13`, a live
event override to `137`, and replacement with extended capacity `200`. Reads use
the unique whole inventory CAD even when the existing hotbar update gate is false.
Missing, zero-count and two-CAD inventories give the source time error and battery
zero; the same compiled time spell succeeds after the inventory becomes valid.

Compiler fixtures verify the seven result types, empty parameters, selector kind,
metadata and actual execution. An `EntityPlayer` selector is accepted by an
`Entity` parameter, while an `Entity`-declared focal selector is rejected by an
`EntityPlayer` parameter and entity output is rejected by a numeric parameter.

The ordinary `FixturePlayer` scenarios establish selector read contracts. They do
not claim a native SERVER tick. The fixtures are controlled classloader tests,
not a launched client, dedicated server, multiplayer session, world spell cast or
Angelica rendering acceptance.

## TDD and verification

The first runner invocation failed during test compilation and is excluded from
behavior RED. The valid RED contains five tests, five assertion failures and zero
errors: four actual default-registry compilations failed with
`psi.spellerror.unknown_piece`, and the registry contract returned no selector.
After the minimal implementation, all five focused tests passed.

Three separately run mutations each produced one real assertion failure: reversed
sneaking values (`1` expected, `0` observed), stored balance substituted for
OVERFLOW capacity (`100` expected, `13` observed), and the missing time-CAD error
removed (the expected exception was absent). After every run the production file
was restored byte-for-byte to SHA-256
`AAC4B39F952E32EF93293835D7A899C09C6475E1284206185A2A51E3B2B4421C`.
The restored focused suite then passed all five tests.

After `spotlessApply`, the task's single full invocation ran
`test --rerun build --offline --no-daemon --max-workers=1`. It exited 0 with
`BUILD SUCCESSFUL in 1m 57s`: **29 suites / 213 tests / 0 failures / 0 errors /
0 skipped**. A classname/name multiset comparison against Task 1's 208-test full
XML found no missing or duplicated tests and exactly the five new selector tests.
The built JAR contains 81 base classes; `SpellCastContext`,
`ContextSpellPieces` and its selector wrapper are major version 52. The new native
scenario class is also major 52. All 36 CAD JSON blobs still match their current
Git object IDs. Build configuration, dependency locks, strict verification,
heap/fork settings and native hooks have no diff.

The task report and raw unique runner records are under
`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/`. The report records the
format/full build result, retained-test comparison and artifact inspection.

## Independent controller acceptance

Both tasks passed separate specification and quality review without
Critical/Important findings. Each review recorded the inherited JDT/Spotless
maintenance warnings; the first also recorded repeated JVM environment lines.
These output observations remain visible for whole-stage review.

On October 31, 2026, at production commit `0ead755`, the controller separately
ran `spotlessApply clean` and `test --rerun build`, using the recorded offline,
single-worker environment. Clean passed in 14 seconds. The main classes, native
fixture classes, downgraded classes and library output directories were confirmed
absent before the full invocation. The full build passed in 2 minutes 40 seconds:
**29 suites / 213 tests / 0 failures / 0 errors / 0 skipped**.

Independent audits verified the original 204 test names/counts, all four Task 1
tests and five Task 2 tests. The 42 unchanged prior test sources retain their
original bytes; the existing fixture runtime only adds the requested route.
All 11 changed source snapshots match the checkout and committed source blobs.
The CAD and network source trees are unchanged by this stage.

The actual and retained runtime JARs are byte-identical, with SHA-256
`d5b59b13d33065d0e210435b4316bd13928ef83f05b57f38d5affdcbfb1f7d09`,
also matching the task build. All 81 base classes are major 52; 79 common classes
have no direct client/LWJGL/Angelica GL-state symbols. All 44 native fixture
classes are major 52. Six native regression suites passed, and both damage-hook
loading orders applied exactly one damage Mixin. The actual JAR manifest,
Mixin configuration and generated refmap were checked.

All 36 CAD resources match the original reference, working tree, HEAD and JAR
bytes. All 64 reference hashes and six protected build/lock/verification files
are preserved. The detailed records are `evidence/controller/final-artifact.json`
and `native-artifact-audit.json` in the stage workspace.

The whole-stage independent review accepted the input/selector integration and
nested execution isolation, with no Critical/Important findings. The two inherited
output-maintenance observations remain nonblocking. Original text records are
preserved in `docs/reviews/cast-selectors`; their manifest records SHA-256 values
and the binary evidence retained in the local workspace. Archive acceptance
requires verification of the actual index and HEAD blobs.
