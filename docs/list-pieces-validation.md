# List-component validation

November 11, 2026. Reviewed implementation range:
`07fb81876c42f0b5585efec1132b2cf4b691753e` through
`842173c7bd2796ec3fe900b27e1467f50df2dad7`.
Task1 is `fa9eba7e82c14750ffbde0a4a1415d8b5b5eeb1b`; Task2 and the
artifact production HEAD are `842173c7bd2796ec3fe900b27e1467f50df2dad7`.
Later documentation commits do not replace that artifact identity.

The six IDs are operator_list_add, union, intersection, exclusion, size and
index, each with the full operator_list_ prefix under psi:. EntityListWrapper
copies its container, filters nulls and sorts stably by native entity ID while
preserving duplicate entries and original references. Union keeps the right
reference for equal IDs; addition keeps an existing reference. Intersection
and exclusion preserve left duplicates and order. Each operation returns a
new wrapper without mutating input containers; iterator remains mutable.

Add reads target before its optional list and only catches that list's
SpellRuntimeException. Index declares list before number but reads number
first, uses intValue and reports psi.spellerror.out_of_bounds. Size declares
Double and returns raw Integer. NULL_TARGET reuses psi.spellerror.nulltarget.
Compiler, Execution, Context, Vector3, CAD and shared fixtures are unchanged.

The Programmer has 75 entries and 78 choices over 25/25/25/3 pages. The six
source PNGs and 17 new values per locale are present. Wrapper types feed
actual input search and parameter tooltips; existing search logic is unchanged.
Common coverage is **75/173**; CAD definitions and messages remain **36/38**
and **4/16**.

## Focused verification

Each task preserves one genuine missing-registration/directory assertion RED:
exit 1, tests 1/failures 1/errors 0/skipped 0, each in 12s. After a standalone
spotlessApply (exit 0, 7s each), the two GREEN commands exit 0 in 23s and 22s:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ListSpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyListPiecesTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

| Class | Actual tests | Failures/errors/skips |
| --- | ---: | --- |
| ListSpellPiecesTest | 2 | 0/0/0 |
| LegacyListPiecesTest | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest | 7 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

These are twelve distinct methods. Native observations use one existing
transformed loader, real MP/server and three item entities, with same-ID
references and duplicates. Codec/compiler graphs cover real singleton input,
union/intersection/exclusion, size/index and exact error boundaries. No
historical suite or unchanged successful test was repeated.

Task and whole-increment independent reviews found **new C0/I0/M0**. Root
bound all 19 paths/11 Java files to GREEN source bytes and fixed commits,
checked actual XML and retained all 7436 protected files, 22 Source references
and inherited untracked evidence. Task2 adds 143 test lines, below its 150-line
limit; Panel keeps its two methods. Catalog 7/Panel 2 are actual XML counts.

## Actual distribution

Root ran exactly one final offline reobfJar at `842173c`: exit 0,
BUILD SUCCESSFUL in 10s. Inspection accepted:

- 155 Java8 major52 base classes, preserving all 152 preceding base names.
- 130 common/API/entry classes checked for client-only symbols.
- 99 Java21 major65 variants, retaining old names and unchanged bytes outside
  the reviewed production families.
- Real compiled wrapper and list family, without test/infrastructure classes.
- 90 Source/live/JAR resource matches, including six original 16x16 PNGs.
- Both complete old language prefixes, exactly 17 new original values per
  locale, no duplicate keys and packaged language bytes equal to live.
- Original pack-format4 and all 19 GREEN-source gates.

Actual JAR SHA256:

`ABF7F6594046C195607A73F1955FFD5FEB7987D58C593A34604F0E2933912CD4`

Original JAR/logs/XML/source bytes, reviews and verification JSON remain under
`.superpowers/sdd/2026-11-11-list-pieces/`.
See [review](reviews/list-pieces-review.md).

Actual game, continuous server/multiplayer, GL/fonts, Angelica, source registry
tie order, all client/modded-pose geometry and Die prediction remain open.
Inherited environment output M1 and Chinese automatic-name spacing M2 remain
open. The full Psi port remains active; random entity and list removal follow.
