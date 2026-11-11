# Vector piecewise validation

November 11, 2026. Reviewed BASE `908ba6f7811e30c863d34b81f6775e4f280a0bbb`.
Task1 is `48fc9e06cfc0bfea8fce76587c41150753a4eeff`; Task2 and the artifact
production HEAD are `f42373983f48190da25812b16df03178f3269e6d`. Later docs
commits do not change that artifact identity.

operator_vector_piecewise_minimum and operator_vector_piecewise_maximum read
vector1 then vector2 before dereferencing. They assign Math.min/max coordinates
to the actual mutable Vector3.zero and return that singleton. Later calls update
earlier results. Both inputs stay unchanged when independent of that singleton.
NaN, raw signed zero, infinity and null NPE are preserved; null vector1 still
allows the vector2 read before failure. The global value can affect CAD unset-slot
zero.copy(). This is the explicit Source shared-state contract; Vector3, CAD,
Compiler, Execution and native implementations are unchanged.

The Programmer exposes 79 entries/82 choices over 25/25/25/7 pages, with two
original 16x16 PNGs and four original values appended per locale. Old language
bytes remain complete prefixes. Under identity translation, maximum/minimum
are global63/64; final-page debug/delay/die/evaluate/save are indices2..6 and
selector_sneak_status is the first entry. Actual locale sorting remains open.
Common/CAD/message coverage is **79/173, 36/38 and 4/16**.

## Focused verification

Task1 RED exited1/12s with one missing minimum-ID failure. Standalone formatting
exited0/7s, then the sole GREEN exited0/20s. Task2 RED exited1/12s with the
missing Catalog ID; standalone formatting exited0/6s. Task2's first GREEN
exited1/18s: Catalog9/1/0/0 and Panel2/0/0/0. Inserting the new entries in the
old vector block shifted the old numeric subList(30,57). Moving only those two
Catalog lines to the tail left that assertion intact; green-2 exited0/16s.
Both attempts, original source bytes, logs, run records and XML are retained.

| Actual successful suite | Tests | Failures/errors/skips |
| --- | ---: | --- |
| VectorSpellPiecesTest, two precise new methods | 2 | 0/0/0 |
| ProgrammerPieceCatalogTest | 9 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

These are **13 distinct methods**; repeated methods in failed attempts are not
counted again. Task1 changes two existing files +118/-0, including tests+100/-0.
Task2 changes seven paths +75/-8, including tests+65/-8. The batch is nine paths,
+193/-8 plus two PNGs. No old vector matrix, CAD suite or unchanged successful
scenario was rerun. The shared zero is restored to its entering value in finally.

Task and whole-increment independent reviews found **new C0/I0/M0**. Initial
tool-review I2/M1 findings were fixed and independently accepted C0/I0/M0.
The narrow green-N evidence support retains command, cwd, environment, time,
exit, log, XML and source binding. Root's two source/XML audits passed, binding
all nine paths to successful GREEN bytes/commits, 7458 protected tracked files
and eight Source references.

## Actual distribution

Exactly one final offline reobfJar at `f423739` exited0, BUILD SUCCESSFUL in10s.
Inspection accepted 155 Java8 major52 base classes, all155 preceding runtime
names, 130 common/API/entry classes checked for client symbols, 99 Java21
major65 implementations and 94 matching Source/live/JAR resources. It checked
both old language prefixes and four source keys each, pack-format4, all nine
GREEN paths and absence of tests in the distribution. The inspector ran no tests.

JAR SHA256:
`42604B95B4BFB578C3C97EBF79479D8EBC99128F5F28F099FB2B5716579689BA`

Original JAR/logs/XML/source, failures, reviews and verification JSON remain in
`.superpowers/sdd/2026-11-11-vector-piecewise/`.
See [review](reviews/vector-piecewise-review.md).

Actual game, continuous server/multiplayer, GL/fonts, Angelica, registry tie
order, client/modded-pose geometry and Die prediction remain unaccepted.
Inherited environment M1 and Chinese automatic-name spacing M2 remain open.
The full Psi port remains active; Entity Motion follows.
