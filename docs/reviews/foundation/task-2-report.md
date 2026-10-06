# Task 2 report — real legacy spell NBT

Date: 2026-10-06. Branch `port/legacy-foundation`, base `5d44225`.
Scope: `PieceDocument`, `SpellDocument`, `SpellDocumentCodec`, their real
Minecraft NBT tests, and progress/attribution documentation. No grid transform
or build/dependency configuration changes were made.

## Behavior and handoff

The reader accepts `validSpell=true` with current `x/y/data` and historic
`spellPosX/spellPosY/spellData` entries. Historic `spellKey` and unknown
component IDs are not resolved or rewritten. Each piece's full NBT, unknown
root tags, entry extensions, and `modsRequired` records survive a round trip.
The writer emits current entry labels and `psiLegacyFormat=1`. If a historical
spell has no UUID, reading creates one; writing and later reads preserve it.
`validSpell=false` or absent returns null, matching the original Psi behavior.

Wrong NBT types, unsupported versions, coordinates outside 0..8, duplicates,
more than 81 entries, and malformed `params` are rejected with a field path.
Every `params` child is interpreted as a direction, must be an NBT Int from
0 through 4, and keeps its original key. Non-direction extension data belongs
beside `params` in component NBT; putting it inside `params` is rejected.
This deliberate rule gives task 3 a single transform contract.

Task 3 can create an independent document with `SpellDocument.copy()`, iterate
`get(x,y)` over `GRID_SIZE=9`, then replace or clear slots with
`put(x,y, PieceDocument)` (`null` clears). `PieceDocument.data()` returns
an independent NBT compound; after changing a direction, construct a new
`PieceDocument` and `put` it back. `get` returns an immutable piece holder
whose NBT remains private. Copies preserve the original root and entry
extensions.

These classes are new storage implementations. Their NBT labels and historical
aliases were taken from the approved Psi 110 snapshot's Spell, SpellGrid, and
SpellPiece API sources, attributed in NOTICE. No original API classes were
copied.

## Commands and actual results

All Gradle commands ran in `E:/codex/Psi-1.7.10` with process-local
`JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2` and
`JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`. No global Java or PATH
setting changed. All requests were served from already resolved Gradle inputs;
no proxy settings were required in these invocations.

1. Initial reflective `gradlew.bat test --tests *SpellDocumentCodecTest
   --console=plain`: exit 1; XML tests=1, failures=1, errors=0. The failure
   was the explicit `AssertionFailedError: SpellDocumentCodec is not
   implemented`, not a compilation error. Saved `evidence/task-2-red.log`.
2. After direct typed tests and implementation, the same directed command:
   exit 0; XML tests=9, failures=0, errors=0. Saved
   `evidence/task-2-green-initial.log`.
3. An additional test exposed Minecraft 1.7.10's `getTagList` behavior:
   asking for compounds from a list of strings silently yields an empty list.
   Directed command exit 1; XML tests=10, failures=1, errors=0, with
   `nonCompoundListElementsAreRejected` failing its expected assertion.
   Saved `evidence/task-2-list-red.log`.
4. The codec now inspects the raw list's element type. Directed command exit
   0; XML tests=10, failures=0, errors=0. Saved
   `evidence/task-2-green.log`.
5. `gradlew.bat spotlessJavaApply --console=plain`: exit 0. Saved
   `evidence/task-2-format.log`.
6. `gradlew.bat build --console=plain`: exit 0, 29 actionable tasks, 13
   executed and 16 up-to-date. Spotless Java/misc and Checkstyle main/test
   passed. JUnit XML: `ModContractTest` 2 and `SpellDocumentCodecTest` 10,
   total 12, zero failures/errors/skips. Saved `evidence/task-2-build.log`.
7. After the documentation and generated-log ignore update, the same full
   build command exited 0 again. Saved `evidence/task-2-build-final.log`.

The build used the repository's strict dependency-verification default and
existing lockfile. It did not launch a Minecraft client or dedicated server;
the task verifies storage against the actual Minecraft/Forge NBT classes.
Minecraft/Log4j wrote `logs/latest.log` during tests; `/logs/` is ignored
as generated runtime output and that log is not committed.

## Review correction 1

The first independent review found two compatibility gaps. The approved Psi
source's `Spell.writeToNBT` writes `modName` for every namespace but only
writes `modVersion` when `findMod` succeeds. The reader now requires the name
and type-checks the version only if it exists, preserving versionless records.
The review also found that a public `PieceDocument(NBTTagCompound)` could
carry malformed `key` or `params` data through `write` and produce a spell
that `read` rejects. The writer now invokes the same component validation
before adding each entry to its output list. No build or dependency settings
changed.

The two new tests were added before the fixes:

- `gradlew.bat test --tests *SpellDocumentCodecTest --console=plain` exited 1.
  XML: 12 tests, 2 failures, 0 errors. `modWithoutVersionSurvivesRoundTrip`
  failed with the previous `IllegalArgumentException`;
  `writingMalformedPublicPieceDataIsRejectedBeforeOutput` failed at its
  assertion. Saved `evidence/task-2-review-red.log`.
- The same directed command after the fix exited 0. XML: 12 tests, 0
  failures/errors/skips. Saved `evidence/task-2-review-green.log`.
- `gradlew.bat spotlessJavaApply --console=plain` exited 0. Saved
  `evidence/task-2-review-format.log`.
- `gradlew.bat build --console=plain` exited 0 in 5 seconds, with 29
  actionable tasks (7 executed, 22 up-to-date). Spotless and main/test
  Checkstyle passed. Real JUnit XML reports 2 ModContract tests and 12 codec
  tests: 14 total, 0 failures/errors/skips. Saved
  `evidence/task-2-review-build.log`.
