# Entity-reader validation

November 11, 2026. Reviewed implementation range:
`3733ea5f8b6b587717938d19f2ebd9956293f13d` through
`0edb675870e1af408d24d899f7969ebd8e3627dd`.
Task1 is `0a1795c6bbe9124d69388edaccbefe73b641aa3e`; Task2 and the
artifact production HEAD are `0edb675870e1af408d24d899f7969ebd8e3627dd`.
Later documentation commits do not replace the artifact identity.

The real IDs are `operator_entity_position`, `operator_entity_height` and
`operator_entity_health`, each under `psi:`. All use one required nonconstant
Entity target and complexity1. Position copies raw posX/Y/Z and adds the
native getEyeHeight only for EntityPlayer. Height declares Double while
returning native Float height; health preserves float/float and raw Float
health/maxHealth. Null targets and nonliving health targets use
`psi.spellerror.nulltarget`. No double cast, percent scaling, clamp or global
Vector3/Execution/Compiler change is introduced.

The Programmer has69 actual entries/72 choices over25/25/22 pages and original
icons. Its input type mapping now displays/searches Entity accurately. Both
locales append seven source values while retaining their complete old byte
prefixes. Common coverage is **69/173**; CAD definitions and messages remain
**36/38** and **4/16**.

## Focused verification

Each task preserves one genuine missing-ID or missing-directory assertion RED:
exit1, tests1/failures1/errors0/skipped0, in13s and18s respectively.
The two GREEN commands exit0 in24s and20s:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.EntitySpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

| Class | Actual tests | Failures/errors/skips |
| --- | ---: | --- |
| EntitySpellPiecesTest | 1 | 0/0/0 |
| LegacyEntitySpellPiecesTest | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest | 6 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

These are ten distinct methods, without a historical-suite rerun. The native
method uses one official transformed loader, one environment/preInit,
one real MP/server, one EntityItem and one business helper. It observes the
MP's yOffset0/native eyeHeight1.62F, moved live coordinates, independent
vectors, both Float heights and exact7F/20F then11F/20F health values.
Three null focal targets and nonliving health report nulltarget; one0/0
health value consumed by absolute reports the existing nan error. Finally
restores health attributes and clears native region/fixture state.

The implementation agent ended after its successful GREEN. Root preserved
and bound the actual five GREEN source bytes and outputs without rerunning.
Catalog uses real Entry parameter edits through Codec/Compiler. The existing
Panel methods retain numeric search, defaults/reset and page selection;
only the required Entity search and affected indices were added.

Task and whole-increment independent reviews found **new C0/I0/M0**.
Root checked all14 final paths/9Java against GREEN bytes and fixed commits,
the actual XML,15 Source references,7426 protected tracked files and the
inherited `.mixin.out/`. Both old language prefixes remain complete.

## Actual distribution

Root ran exactly one final offline reobfJar at `0edb675`: exit0,
BUILD SUCCESSFUL in10s. Static inspection accepted:

- 152 Java8 major52 base classes, preserving all150 preceding base names.
- 127 common/API/entry classes checked for client symbols.
- 97 Java21 major65 multi-release implementations; old names and bytes outside
  the reviewed runtime families remain protected.
- Actual compiled production families, without test/infrastructure classes.
- 84 original Source/live/JAR resource matches, including the three16x16 PNGs.
- Both complete old language prefixes, exactly seven new source values per
  locale, no duplicate keys, and packaged language bytes equal to live.
- Original pack-format4 and all14 GREEN/source/protection gates.

Actual JAR SHA256:

`AD15A698DA2D87ACF8B2957AE1394E0688A8B386A14CFE1F3684EFA9E52D5D91`

Original JAR/logs/XML/source bytes, reviews and verification JSON remain under
`.superpowers/sdd/2026-11-11-entity-readers/`.
See [review](reviews/entity-readers-review.md).

The MP fixture proves the stated local source formula, not every client,
modded-player or pose geometry. Actual game, continuous server/multiplayer,
GL/fonts, Angelica, source registry tie order and Die prediction remain open.
Inherited environment output M1 and Chinese automatic-name spacing M2 remain
open. The complete Psi port remains active; six list components follow.
