# Spell items and CAD magazine validation

This increment adds ordinary spell bullets, spell drives and persistent CAD
bullet sockets. It retains the Psi 110 target: isolated spell behavior coverage
remains **30/173**, CAD component definitions **36/38** and messages **3/16**.

## Implemented behavior

`psi:spell_bullet` stacks to 16 and provides a stack-bound `ISpellAcceptor`;
`psi:spell_drive` stacks to one and remains a storage item, rather than CAD
ammunition. Both use the existing document codec under root key `spell`,
including spell names, rarity, static icons and sneaking clear.
Clear feedback follows the logical side: the server plays `compile_error`,
while the client swings the held item.

Spell encoding completes before modifying NBT or reducing a bullet stack.
Programming a stack splits one encoded bullet into the real player inventory,
or the native Forge drop path when full. Invalid documents preserve the original
stack. Documents, returned values and copied stacks retain independent data.

`ISocketable.socketable(cad)` supplies a stack-bound `LegacyCADMagazine`.
Capacity is read from the live CAD stat/event chain; `-1` and values above 12
map to 12. Slots use independent native `bulletN` compounds, and `selectedSlot`
retains its original integer value. Shrinking capacity hides saved bullets
without deleting them. Input stacks and stored compounds are explicitly copied
around native ItemStack serialization, which otherwise shares their tags.
Admission validation remains separate from the low-level storage setter.

## Focused evidence

Six new native Forge scenarios reuse the existing launcher, player, inventory,
ItemStack, NBT and compiler fixtures:

- Item storage, atomic failed writes and independent document/stack copies.
- Programming one bullet through real insertion and full-inventory drop paths.
- Sneaking clear while preserving other item data.
- A CAD native compressed-NBT reload followed by selected-spell compilation and
  execution, producing the literal result `4.0`.
- Live socket capacity, Forge stat overrides and retained hidden slots.
- Original selection values, native slot tags, ammunition admission and single
  slot clearing.

The item task's initial RED produced three missing-registration assertion
failures. Its focused GREEN passed all three scenarios. The magazine task's
initial RED instead escaped through `IllegalArgumentException`; the original
report incorrectly called it an assertion failure. That description was
corrected, and the initial evidence remains preserved as a process deviation.
The subsequent focused GREEN passed all six scenarios.

After review, one existing CAD recognition assertion was moved before lookup.
Temporarily restoring missing recognition produced one `AssertionFailedError`;
restoring the production file byte-for-byte made that same scenario pass.
This supplement demonstrates the assertion's sensitivity; it does not change
the chronology or failure type of the initial RED. No scenario, runner or
regression framework was added for this correction.

Design cross-checking also found that clear feedback lacked the client swing
and played sound on both sides. The existing clear scenario was extended with a
native sound-event listener and the real world's controlled `isRemote` flag.
Before the correction it failed with `AssertionFailedError` for the missing
swing; after the shared helper was corrected, the same single scenario passed
for both item types. This verifies the logical-side branch, not a launched
Minecraft client.

## Controller acceptance

At production commit `5e2f528` on November 5, 2026, the controller ran
`test --rerun build --offline --no-daemon --max-workers=1` with JDK 25 and the
existing memory/fork settings. The test phase executed **31 suites / 219 tests /
0 failures / 0 errors / 0 skipped**. Every XML timestamp is fresh for that
invocation. All 29 preceding suites retain their original counts, covering
213 existing tests; the only modified preceding test source is the fixture
runtime's new scenario routing.

That invocation exited 1 after tests and assembly: `checkstyleMain` could not
resolve the locked `org.slf4j:slf4j-simple:2.0.18` from the offline cache. Its
version and checksums were already in the unchanged lock/verification files.
A temporary proxy-backed online invocation of `checkstyleMain checkstyleTest`
refilled the cache and passed in 38 seconds. The controller then ran
`build --offline --no-daemon --max-workers=1`, which exited 0 in 8 seconds.
The test task was up to date, retaining the complete 219-test execution without
repeating it. No dependency, repository, lock or verification setting changed.

The actual runtime JAR and its retained local copy have SHA-256
`1F3823EE60764AE9F700B9F993E7F7FB4C80FD14EE20DBF624686293278CEB35`.
All **89 base classes** and **52 native fixture classes** are major version 52.
The new item/adapter classes, both language files and the sound definition are
present. Both PNGs and the OGG match the working tree and the previously
verified source hashes. All 36 CAD JSON files match the JAR and remain unchanged
from the stage baseline. Build files, locks, strict verification, memory/fork
settings and native loading/damage hooks have no diff. The existing
`ModContractTest` passed its common/API client-symbol and entry-loading checks.

Both tasks and their directed corrections passed independent review. The
whole-stage review accepted `5c2d15c..90af8ff` on November 5, 2026 with no
unresolved Critical/Important findings; see the
[archived review record](reviews/spell-items-magazine-review.md).
One inherited build-maintenance Minor remains deferred: the JDT `4.19.0` to
`4.19` recommendation and `indentWithSpaces` deprecation. Repeated
`JAVA_TOOL_OPTIONS` lines, Netty's direct-buffer information and the build-script
update notice are recorded output, not additional correctness findings.
Review required no additional tests or full-suite rerun. Final bookkeeping
retains the existing branch and workspace.

Task and controller records are retained locally under
`.superpowers/sdd/2026-11-02-psi-legacy-spell-items-magazine/`.
The controller records are `controller-full.log`, `controller-tests.json`,
`controller-cache-refill.log`, `controller-offline-build.log` and
`controller-artifact.json`. The initial failed build and RED records are
preserved alongside the successful continuation.

## Remaining integration

CAD right-click casting, costs, CAD programming cooldown, Programmer
upload/download, recipes, special bullets, active textures and extended
tooltips remain subsequent work. A fixture executing a spell retrieved from
CAD storage does not establish an in-game editing/casting loop, client or
dedicated-server launch, multiplayer behavior, or Angelica rendering.
