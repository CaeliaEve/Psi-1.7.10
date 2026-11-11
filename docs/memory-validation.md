# CAD vector-memory validation

November 11, 2026. Reviewed implementation range:
`ac4b6538a7b9debdc6906752dc7a4f675d70f620` through
`62fc1e8fb00a803580e298eb2ac2e703aa49835e`.
Task1 is `f8c2698`; Task2 is `62fc1e8`.

The two real source IDs are `psi:selector_saved_vector` and
`psi:trick_save_vector`. Both use the existing unique inventory CAD and
ICAD/NBT storage. Reader checks the cast's lock before CAD lookup; writer
reads its parameters, skips locked slots, writes to the actual CAD and locks
only after success. Locks belong to each execution session and survive Delay.
New casts sharing the same compiled spell/input receive fresh locks.
Complexity is1 per component; potency is slot number×6/8 respectively.

The Programmer exposes both real behaviors with original PNG bytes and six
source language values per locale. Actual coverage is **66/173 common
behaviors**, 66 entries/69 choices over 25/25/19 pages. CAD definitions and
messages remain36/38 and4/16.

## Focused verification

Each task preserved a genuine missing-ID or missing-directory assertion RED:
exit1, one test/one failure/zero errors/skips. Final GREEN evidence:

| Class | Tests | Failures/errors/skips |
| --- | ---: | --- |
| MemorySpellPiecesTest | 2 | 0/0/0 |
| LegacyMemorySpellPiecesTest | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest | 5 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

The two exact GREEN commands exited0 in25s and20s:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.MemorySpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyMemorySpellPiecesTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

The native test uses one bootstrap/player/server and a real13-cell paid
CAD/bullet graph: bandwidth5, complexity6, potency23, cost/projection0.
It asserts payment1000→875, events1/1, exact deduction payload, original
bullet/spell preservation and CAD storedVector0=(1,0,0).
After removing the only CAD, START is silent; END skips the locked second
write, then the independent reader reports lockedmemory exactly once.
Same compiled/input new casts store2A then3A. Mutating actual reader and
writer-input vectors leaves stored2A unchanged; native ItemStack NBT reload
preserves3A. Last valid slot returns zero; missing/multiple/unique CAD
priority and a failed bounds write leaving its slot unlocked are asserted.

Ordinary tests use actual codec/compiler and begin/resume sessions.
Catalog tests connect actual entries for compile-only checks; Panel updates
preserve existing numeric search, fresh defaults/reset and selection duties.
No new fixture or historical matrix was added. Successful unchanged code and
historical suites were not rerun.

Task and whole-increment reviews found no new C/I/M issues; inherited
environment M1 remains. Root independently bound all14 final paths/10Java
to GREEN bytes and fixed commits, actual XML,13 source references,
7416 protected tracked files and inherited `.mixin.out/`.
The original Task2 RED command/environment transcript remains intact;
a separate file extracts its exact executed command for the audit schema.

## Actual distribution

Root ran exactly one final offline reobfJar at `62fc1e8`; exit0,
BUILD SUCCESSFUL in10s. Inspection accepted:

- 150 Java8 major52 base classes, preserving all146 preceding base names.
- 125 common/API/entry classes checked for client symbols.
- 95 separate Java21 major65 multi-release implementations, preserving old
  names and exact bytes outside reviewed source families.
- Actual compiled production families, with no test/infrastructure classes.
- 81 original source/live/JAR resource hashes, including both memory PNGs.
- Both complete old language byte prefixes; exactly6 new source values per
  locale, no duplicate keys, packaged language bytes equal to live.
- Original pack-format4 bytes, all14 reviewed GREEN hashes and protection gates.

Actual JAR SHA256:

`7D1F85D5A0CD6CE96AD0EF5B5BC684EE4A58FC72E030C183157CAAB0FE81EBC3`

Artifact, original logs/XML/source bytes, task reviews and verification JSON
remain under `.superpowers/sdd/2026-11-11-memory/`.
See [review](reviews/memory-review.md).

Actual game, persistent server/multiplayer, GL/fonts and Angelica acceptance,
source registry tie order and Die prediction remain open. Inherited build
output and Chinese automatic-name spacing observations remain open.
The complete Psi port remains active.
