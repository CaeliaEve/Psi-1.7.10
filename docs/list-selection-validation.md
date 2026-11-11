# List-selection validation

November 11, 2026. Reviewed BASE `e80219da1d3c63b0a98918c39b3836ca6cbdf916`.
Task1 is `dbd27bb6485ced1839cb826c54aa1bac2a429954`; Task2 and the
artifact production HEAD are `6580ef11ecd0c8a843bfecbd1fc3caef7b45c203`.
Later documentation commits do not change that artifact identity.

operator_random_entity reads its wrapper and checks empty before choosing an
index with ThreadLocalRandom, returning the original entity reference. Empty
reports psi.spellerror.nulltarget; a null wrapper retains Source NPE.
operator_list_remove reads target then list before the target-null check, so a
list-read exception takes precedence. withRemoved copies an ArrayList and
uses List.remove(Object), removing only the first equals match. New wrapper,
remaining order/references and unchanged input hold even for an absent target.
Native same-ID entities distinguish first equals from identity/all removal.
Compiler, Execution, Context, CAD, shared fixtures and Panel production are unchanged.

The Programmer exposes 77 entries/80 choices over 25/25/25/5 pages, with two
original 16x16 PNGs and four original values appended per locale. Existing
language bytes remain a complete prefix. Actual input searches return
in:entity11, in:list8 and out:list5; production search logic is unchanged.
Common/CAD/message coverage is **77/173, 36/38 and 4/16**.

## Focused verification

Both tasks have a genuine missing-ID RED: exit1/12s, XML1 test/1 failure,
0 errors/skips. Each standalone spotlessApply exited0/7s. Task1's first GREEN
exited1/12s at compileLegacyForgeFixtures because the new index local collided
with an existing SpellDocument. Its source/log/exit and absence of new XML
are retained. Renaming only that local to position led to green-2 exit0/18s.
Task2's sole GREEN exited0/29s.

| Actual GREEN suite | Tests | Failures/errors/skips |
| --- | ---: | --- |
| ListSpellPiecesTest | 2 | 0/0/0 |
| LegacyListPiecesTest | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest | 8 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

These are 13 distinct methods, using the existing native loader/player/entities
and real codec/compiler chains. Task1 is four existing files +109/-0. Task2
is seven paths +84/-14, with tests +74/-14; Catalog adds one method and Panel
keeps two. No historical suite or successful unchanged test was repeated.
A hand-copied PNG hash was rejected before copying; the corrected Source hash
was used. That preparation correction is retained separately from test results.

Task and whole-increment independent reviews found **new C0/I0/M0**. Root's
two source/XML audits passed, binding all 11 paths to GREEN bytes/commits,
7450 protected tracked files and 16 Source references.

## Actual distribution

Exactly one final offline reobfJar at `6580ef1` exited0, BUILD SUCCESSFUL in10s.
Inspection accepted 155 Java8 major52 base classes, retaining all155 preceding
base names; 130 common/API/entry classes checked for client-only symbols;
99 Java21 major65 implementations; and 92 matching Source/live/JAR resources.
It also checked both full old language prefixes and four original keys per
locale, pack-format4, 11 GREEN paths and absence of tests in the distribution.

JAR SHA256:
`1FC36234F5ED1BD7CD319FB126C0CCAED044C59A574AC4D1E1D373800A49906A`

Original JAR/logs/XML/source, all failures, reviews and verification JSON remain
under `.superpowers/sdd/2026-11-11-list-selection/`.
See [review](reviews/list-selection-review.md).

Actual game, continuous server/multiplayer, GL/fonts, Angelica, registry tie
order, client/modded-pose geometry and Die prediction remain unaccepted.
Inherited environment M1 and Chinese automatic-name spacing M2 remain open.
The full Psi port remains active; vector piecewise minimum/maximum follow.
