# Closest To Point validation

November 11, 2026. Formal BASE `c2824c7e357b25ba007d46fb469434fc9150a12a`.
Task1 is `d3b4fb42f938f5d2286cb16b23e21b8e57e556e8`; Task2 and actual artifact
production HEAD are `cccd142c82c9fdcec4b0e4c69a28a2f06e946bcb`. Later docs commits
do not change the artifact identity.

The real operator declares position:Vector3 then target:EntityListWrapper,
required/nonconstant/OFF, and contributes complexity1. Execution reads target
then position once each and propagates the original read exception. Null wrapper
still reads position before iteration NPE. Empty input raises nulltarget without
reading context or coordinates. Every candidate accesses focalPoint.world before
reading query/entity raw coordinates. Route A uses dx*dx+dy*dy+dz*dz;
Double.MAX_VALUE and strict less-than retain the first tie and original entity
reference. No eye-height, alive, caster or dimension filtering is added. NaN,
infinity, finite overflow and exactly MAX_VALUE cannot win; another finite
candidate still can. Inputs are unchanged. Full Sable sublevel geometry remains
open.

The Programmer exposes81 entries/84 choices over25/25/25/9 pages. One original
16x16 PNG and three exact Source values per locale were added; the old language
bytes remain complete prefixes. Identity-translation page starts are connector,
floor, subtract and loopcast_index; ClosestPoint is global16. The final page is
loopcast_index, saved_vector, sneak_status, time, debug, delay, die, evaluate,
save_vector, with actions at4..8. Actual locale sorting remains open.
Common/CAD/message coverage is **81/173, 36/38 and 4/16**.

## Focused verification

Task1 RED exited1/13s on the missing real ID; standalone formatting exited0/7s
and its sole GREEN exited0/19s. Task2 RED exited1/12s on the missing Catalog ID;
standalone formatting exited0/6s and its sole GREEN exited0/17s. Original logs,
commands, four environments, timings, XML and source bytes are retained.

| Actual successful suite | Tests | Failures/errors/skips |
| --- | ---: | --- |
| ListSpellPiecesTest, closestPointKeepsSourceContractAndReadOrder | 1 | 0/0/0 |
| LegacyEntitySpellPiecesTest, original native reader method | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest, new resource and affected total methods | 2 | 0/0/0 |
| ProgrammerPiecePanelTest, two affected methods | 2 | 0/0/0 |

These are **6 distinct methods**. The existing native server/world, MP/item and
codec/compiler graph check raw coordinates rather than eye-height, live movement,
two nonzero query points, tie references and unchanged inputs. Local execution
inputs check world-before-coordinate ordering on every iteration, original
exception identity, null/empty handling, bad candidates in both orders, finite
entities with bad positions, overflow and an independently asserted exact
MAX_VALUE construction. The original cleanup restores modified coordinates.
No new fixture, server/world, loader, native @Test or class-level helper was added.
Task1 is3 paths +221/-0; Task2 is6 paths +73/-14 and1 PNG. Total9 paths,
text+294/-14, plus that original PNG, all within the formal budgets.

Independent design/tool/task/whole reviews found **new C0/I0/M0**. Root preserved
and read the complete original reports. Source/XML audits bound9 GREEN files
to the actual two-commit chain and preserved7468 protected tracked files,
11 Source references and inherited untracked bytes.

## Actual distribution

Exactly one offline reobfJar at `cccd142` exited0, BUILD SUCCESSFUL in9s.
Actual inspection accepted155 Java8 major52 base classes, all155 preceding
runtime names,130 common/API/entry classes checked for client symbols,
99 Java21 variants and96 matching Source/live/JAR resources. It checked
pack-format4, both old language prefixes, three unique Source keys per locale,
all9 GREEN paths and absence of tests/infrastructure from the distribution.
The inspector ran no tests.

JAR SHA256:
`4723E252FF1787BF7F57B7E24F0BA68B44768B9AB5242499C29D3C6AC18B54A9`

Original JAR/logs/XML/source, failed attempts, reports and artifact JSON remain
in `.superpowers/sdd/2026-11-11-closest-point/`.
See [review](reviews/closest-point-review.md).

Full Sable, full Eidos, actual game, continuous server/multiplayer, GL/fonts,
Angelica, registry tie order, client/modded-pose geometry and Die prediction
remain unaccepted. Inherited environment M1 and Chinese automatic-name spacing
M2 remain open. Full Psi parity stays active; six Nearby selectors follow.
