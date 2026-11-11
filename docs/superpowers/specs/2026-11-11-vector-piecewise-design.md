# Vector piecewise minimum / maximum design (formal)

2026-11-11. Formalized after actual list-selection closure 040a78cb25d8548e8f9cc5a4126d6097d729b7e1. Root executes this bounded increment. Full Psi110 backport, route A, legacy integrations and mandatory Angelica remain approved. No new user confirmation is needed.

Use the existing VectorSpellPieces family. Both real IDs operator_vector_piecewise_minimum / operator_vector_piecewise_maximum are OPERATOR, return Vector3, complexity1, and declare vector1 then vector2, required/nonconstant, GREEN 0x3ED22A, IN/default OFF. Read both inputs before dereferencing, then use the actual Vector3.zero singleton and assign x/y/z with Math.min/max. Preserve Source NPE, NaN, signed zero and infinity. Shared output aliases all earlier results and mutates global zero; LegacyCADData's unset-slot zero.copy() consequently observes it. This is an explicit parity choice, not an independent-vector guarantee. Do not change Vector3, CAD, Compiler, Execution or previous vector behavior.

Alternatives considered: allocating fresh results would remove shared state but change Source behavior; a generic binary helper adds an unnecessary abstraction for two short Source blocks. Keep the two direct registrations (18 lines) and shared singleton semantics.

Task1 only existing VectorSpellPieces.java and VectorSpellPiecesTest.java. Add exactly two focused methods, at most100 formatted test lines, no new class-level helper/native fixture/CASES row. Method1 metadata/params and real codec/compiler graph (compile only); method2 finite min->max, shared zero/old result update and independent inputs retained, one local Execution pair for NaN/-0/+Inf vs7/+0/-Inf under both operators, vector1-null case records vector1->vector2 reads before the first-coordinate NPE. Restore the zero value saved at method entry in finally. Do not run the old eighteen-case matrix or CAD/history tests.

Task2 only Catalog + two lang + two original PNG + existing CatalogTest/PanelTest. Catalog two add lines using GREEN/GREEN, no Panel production change. Append four original values per locale preserving old byte prefix. One new Catalog method at most60 lines and Panel existing methods at most20 added lines; total added<=80/deleted<=15. No new helper. Expected after closed selection77/80 plus two ->79entries/82choices, pages25/25/25/7. identity-translation ordering: maximum global63, minimum64; debug/delay/die/evaluate/save global77..81, page3 indices2..6, page3 first selector_sneak_status. Actual locale order remains a game acceptance concern.

Preserve all real RED/GREEN/failed evidence, original production artifact HEAD, previous outputs, build/cache/native hooks and .mixin.out. Root is sole production/Gradle/HEAD/index executor. Read-only candidate authors cannot review their own changes. Each task gets independent specification/quality review; final single package/bytecode/resources review follows both. Game/continuous server/multiplayer/GL/fonts/Angelica and inherited M1/M2 remain open.

## Preimplementation handoff (historical, 2026-11-11)

Preceding artifact production HEAD remains 6580ef11ecd0c8a843bfecbd1fc3caef7b45c203, SHA256 1FC36234F5ED1BD7CD319FB126C0CCAED044C59A574AC4D1E1D373800A49906A, 155base52/130commonAPIentry/99MR65/92resources. Actual preceding Catalog8/Panel2 XML are all zero failure/error/skip. Four corresponding GREEN byte snapshots have been retained and bound to that original HEAD; Panel production was transitively protected from the earlier GREEN snapshot, not invented as part of Task2 sourceRoot. Current catalog77/choices80/pages25/25/25/5 and both missing IDs have been verified. New formal BASE is the actual two-doc commit, captured exactly once after commit. Tools independent review I2/M1 have been fixed and accepted C0/I0/M0; no future mode/test/package has yet run. Plan-review wording Minor was corrected before promotion.

## Actual closure (2026-11-11)

BASE 908ba6f7811e30c863d34b81f6775e4f280a0bbb; Task1 48fc9e06cfc0bfea8fce76587c41150753a4eeff;
Task2/artifact production HEAD f42373983f48190da25812b16df03178f3269e6d.
Both tasks and whole-increment independent reviews accepted new C0/I0/M0.
Successful XML covers13 distinct methods; Task2's first GREEN failure and its
Catalog-only relocation repair are preserved. Actual sole reobfJar exited0/10s;
artifact inspection accepted155base52/130commonAPIentry/99MR65/94resources,
7458 protected tracked files and8 Source references. JAR SHA256
42604B95B4BFB578C3C97EBF79479D8EBC99128F5F28F099FB2B5716579689BA.
Common79/173, Catalog79/82choices/pages25/25/25/7. See the validation/review docs
for evidence and still-open game/GL/Angelica/M1/M2 boundaries. Full port active.
