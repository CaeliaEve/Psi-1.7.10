# Entity Motion validation

November 11, 2026. Reviewed BASE `8802a106a3a81c81091c211fd41006c50cb1c238`.
Task1 is `3e7d953a6098cdd75e1ee7f31f0e4212064fe67a`; Task2 and the artifact
production HEAD are `8119e1f65afe57ad10fbd010d5d46e22b00afc68`. Later docs
commits do not change that artifact identity.

operator_entity_motion reads its target once and returns an independent Vector3.
Target players own two raw-position START samples. Motion scales the difference
from the penultimate sample by1/0.3, accepting only magnitude<10; equal10,
greater values or NaN comparisons fall back to copied/scaled native velocity.
Death clears history before retaining one current sample. Dimension events and
sampling-dimension changes clear it. Same-owner attach preserves history;
ordinary copyFrom and transfer Clone rebinding clear it. No history enters NBT
or network state. END cooldown/CAD/energy ordering is unchanged. Two samples
cover current Motion reads; full Eidos rewind remains a separate increment.

The Programmer exposes80 entries/83 choices over25/25/25/8 pages, one original
16x16 PNG and two original values appended per locale. Old language bytes remain
complete prefixes. Under identity translation, Motion is global21; page-first
entries are connector, gamma_function, sum and saved_vector. The final page is
saved_vector, sneak_status, time, debug, delay, die, evaluate, save_vector;
the five actions occupy indices3..7. Actual locale sorting remains open.
Common/CAD/message coverage is **80/173, 36/38 and 4/16**.

## Focused verification

Task1 RED exited1/13s with a missing real Motion-ID assertion. Standalone
formatting exited0/6s; its only GREEN exited0/21s. Task2 RED exited1/11s with a
missing Catalog-ID assertion. Standalone formatting exited0/7s; its only GREEN
exited0/20s. Original logs, run records, XML and source bytes are retained.

| Actual successful suite | Tests | Failures/errors/skips |
| --- | ---: | --- |
| EntitySpellPiecesTest, one new precise method | 1 | 0/0/0 |
| LegacyEntitySpellPiecesTest, existing native reader method | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest, new resource and affected total methods | 2 | 0/0/0 |
| ProgrammerPiecePanelTest, two affected methods | 2 | 0/0/0 |

These are **6 distinct methods**, with no successful unchanged scenario repeated.
The native method uses the existing server/world, one independent target player
and actual FML START/END and dimension events. It checks live item motion,
0/1 samples, rolling history, threshold/NaN fallback, death, dimension, attach,
NBT/Clone and result isolation, preserving original cleanup and END energy25.
No fixture, loader, native @Test, scene dispatcher or class-level helper was added.
Task1 changes five paths +198/-1. Task2 changes six paths +56/-10 and one PNG;
the whole batch is11 paths, +254/-11 plus that PNG.

Independent task and whole-increment reviews found **new C0/I0/M0**. Initial
tool-review I1 was corrected by limiting native edits to imports and the actual
existing business-method body; independent follow-up accepted C0/I0/M0.
Root's two source/XML audits bound11 GREEN files to fixed commits and preserved
7461 protected tracked files and14 Source references.

## Actual distribution

Exactly one final offline reobfJar at `8119e1f` exited0, BUILD SUCCESSFUL in10s.
Inspection accepted155 Java8 major52 base classes, all155 preceding runtime
names,130 common/API/entry classes checked for client symbols,99 Java21 variants
and95 matching Source/live/JAR resources. It checked both old language prefixes,
two source keys each, pack-format4, all11 GREEN paths and absence of test
families/infrastructure from the distribution. The inspector ran no tests.

JAR SHA256:
`DBCA0E871F9AEACF465257CB734CFBEBE9C7E83F1E6EF12CCB0399044A20E2D5`

Original JAR/logs/XML/source, failures, reviews and verification JSON remain in
`.superpowers/sdd/2026-11-11-entity-motion/`.
See [review](reviews/entity-motion-review.md).

Full Eidos, actual game, continuous server/multiplayer, GL/fonts, Angelica,
registry tie order, client/modded-pose geometry and Die prediction remain
unaccepted. Inherited environment M1 and Chinese automatic-name spacing M2
remain open. The full Psi port remains active; Closest To Point follows.
