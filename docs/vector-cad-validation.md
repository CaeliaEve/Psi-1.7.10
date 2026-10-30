# Vector math, CAD time/memory and isolated vector operators

This stage extends the independent Forge 1.7.10 backport with source-compatible
Vector3/Quat math, real CAD time/vector memory and eighteen pure vector operators.
Default common behavior coverage is **23 of 173**. CAD component coverage stays
**36 of 38** and network message coverage stays **3 of 16**. Angelica remains a
required dependency. These results do not establish a playable or complete port.

All three tasks passed independent specification/quality review. Whole-stage
review found one Important test-coverage gap; its test-only repair passed
targeted independent re-review. A fresh controller clean/full and artifact audit
then passed at `109276b055ab7e28bc7436290215bc4a45076f70`.
The original text evidence is archived in
[the review records](reviews/vector-cad/manifest.json); unique binary evidence
remains in the local stage workspace.

## Math and CAD scope

Vector3 preserves mutable fields, copy/set behavior, source arithmetic and dot
rounding clamp, zero normalization/projection, radian quaternion rotation and
five-significant-digit HALF_UP formatting. The 1.7.10 adapters use real Entity/
Vec3 coordinates, ChunkCoordinates with floor conversion, and ForgeDirection
offsets. Modern Codec/StreamCodec APIs have no implementation on this platform.
The source's signed-zero/NaN equals/hash boundary remains: do not use vectors as
hash keys. The public zero instance is mutable.

CAD data stores root `time`, existing `storedPsi`, and `storedVectorN` x/y/z
doubles on actual ItemStacks. Reads and unchanged time/battery writes do not
allocate NBT. Memory returns independent values and preserves unrelated tags.
Capacity comes from the real stat event; -1 maps to 255, and out-of-bounds access
raises `psi.spellerror.memoryoutofbounds`. Actual compressed NBT round trips,
stack copies and mutable input/output isolation are tested.

The native FML END player tick increments the permitted unique CAD before the
energy tick, on server and client. PRE, ambiguous CAD selection and disallowed
inventory/container combinations leave time unchanged. The Forge 1.7.10 armor
slots are not treated as a modern offhand. There is no additional clock packet.

Task 1's full offline build executed 191 tests; Task 2's full offline build
executed 193 tests, both with zero failures/errors/skips. Those figures are their
historical task evidence, not this stage's final acceptance. Local task reports
and raw evidence live in `.superpowers/sdd/2026-10-28-psi-legacy-vector-cad/`.

## Vector operator verification

All eighteen source operators retain exact source parameter names, optional
flags and evaluation types; each contributes complexity 1 and no other stat.
The mapping and implemented behavior are in [parity status](parity-status.md).
The compiler and execution context architecture is unchanged.

Real Number/constructor graphs pass through SpellDocumentCodec, the default
registry, SpellCompiler and CompiledSpell. The construct/Debug fixture emits
`Vector[2, -3, 6]` with complexity 1 and bandwidth 3. Literal results cover sum/
subtraction with and without the optional third vector, scalar arithmetic,
ordered cross/dot products, normalization, negation, magnitude/extraction,
projection, radians with a non-unit axis, absolute values, signs and the planar
coordinate cycle `(z,x,y)`.

Every declared parameter is checked through real compiler type/required/empty
input errors. Tests also cover metadata, aliases, repeated execution and mutable
input/result isolation. Both signed zero divisors raise
`psi.spellerror.dividebyzero`. Nonfinite Numbers are rejected at parameter
consumption; vector coordinates can become infinity or NaN through finite
arithmetic, and only downstream numeric consumption raises
`psi.spellerror.nan`. There is no new global finite-vector check.

Initial assertion RED: 11 tests, 11 failures, zero errors/skips, because the
default registry lacked these real behaviors. The first focused GREEN executed
all 11 new tests with zero failures/errors/skips.

Six separately executed mutations each failed a corresponding assertion:
removing default registration, mutating the first input instead of copying it,
reversing the cross product, treating angles as degrees, dropping the third
vector, and removing the zero-divisor guard. Each run recorded one test failure
and zero errors; all mutations were restored before formatting and the full run.
Six earlier mutation runner invocations failed Gradle task selection because
PowerShell passed an argument array as one string; they had no test XML and are
excluded from behavior evidence.

After `spotlessApply`, the implementation's single full invocation was:

```text
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

It exited 0 (`BUILD SUCCESSFUL in 1m 40s`) and produced **27 suites / 204 tests /
0 failures / 0 errors / 0 skipped**. Comparing all test names to Task 2's actual
193-test XML found no missing names; only the eleven new vector tests were
added. Existing test sources and assertions are unchanged. The full run includes
Spotless, Checkstyle, assembly and reobfuscation. Its unique local evidence is
`evidence/task-3/full-test-build-20261030-173112-360/` under the stage workspace,
including the dispatch BASE, complete command/environment/output, current XML
and all four changed source snapshots. Both new production classes downgrade
to major 52. Build/platform/locks/strict verification and heap/fork settings
are unchanged. Existing JDT version and Spotless indentation deprecation
warnings remain.

## Independent controller verification

On October 30, 2026, the controller first ran separate clean/full invocations at
`caccade75dab0fda83d7b891601215c5480e0b0b`: clean exited 0 in 14 seconds and full
exited 0 in 2 minutes 53 seconds, with 204 passing tests. Those original records
remain under `evidence/controller/clean/` and `full/`. The whole-stage review
subsequently found that the ordinary fixture player produced CLIENT tick events
even with `world.isRemote=false`: Forge determines this event's side using
`instanceof EntityPlayerMP`. That first passing run did not prove SERVER clock
coverage and was not accepted as the final stage verification.

The only repair commit, `109276b055ab7e28bc7436290215bc4a45076f70`, changes
`LegacyCADMemoryScenarios.java`. It uses the real MP fixture and existing native
owner transport, and observes the actual FML event side, phase and delivery
counts. Assertions cover SERVER PRE leaving time unchanged, END adding exactly
one before regeneration, a cancelled regeneration retaining the increment,
native owner packets and the retained CLIENT tick path. Listener and transport
resources are cleaned up in finally blocks. The two existing JUnit names and
test count are retained; production code is unchanged.

The repair's initial RED ran 2 tests with 1 assertion failure, reporting expected
SERVER but actual CLIENT. The MP fixture GREEN passed both tests. A SERVER-only
clock-skip mutation produced a real assertion failure (expected time 1, actual
0), while still executing energy regeneration. Original production bytes were
restored before formatting and the final focused GREEN passed both tests.
The [whole-stage review](reviews/vector-cad/whole-stage-review.md) and
[targeted re-review](reviews/vector-cad/whole-stage-rereview.md) record the
Important finding and its resolution. No new Critical or Important findings
remain. The two nonblocking Minor output-maintenance observations below remain
deferred.

After re-review, the controller ran two new offline invocations at
`109276b055ab7e28bc7436290215bc4a45076f70`:

```text
./gradlew.bat spotlessApply clean --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

The clean exited 0 in 11 seconds. Before the second invocation, actual main
classes, release8 native fixtures, downgraded main classes and `build/libs`
were all absent. The full invocation exited 0 in 2 minutes 23 seconds.
Its current XML contains **27 suites / 204 tests / 0 failures / 0 errors /
0 skipped**. All 174 stage-baseline tests and all additions from each task's
successful full run remain by classname/name/count. Both runs preserve all
nineteen stage-modified source snapshots; their bytes and Git blobs match
the verified implementation.

The actual runtime JAR contains **78 Psi base classes, all major 52**.
The 76 common/API/entry/loading/mixin classes contain no direct client,
LWJGL or Angelica GLStateManager references. Forty-one native fixture classes
are also major 52. All 36 CAD JSON files match their source, checkout,
Git HEAD and JAR bytes; all 55 tracked reference-file hashes remain intact.
Build/platform/dependency locks, strict verification and test heap/fork
settings remain unchanged.

Both native damage-hook suites passed in separate processes, one using
early-first and the other manifest-first config registration. Each XML records
exactly one production damage Mixin application. The actual JAR manifest,
required PREINIT config and refmap still point to the accepted loading path
and damage/absorption SRG targets. Existing owner-network/nested-overload
assertions remain, alongside the new native CAD and vector-adapter scenarios.
This establishes controlled native-fixture regression coverage only.

Runtime JAR: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
SHA-256: `1bf8e7a0955cda783b83e727a837554b9ff46cce772321e9c32264b6d0d67fba`.
The separately retained full-run JAR has the same bytes.

Final raw evidence lives under the stage workspace's
`evidence/controller/review-fix-clean/` and `review-fix-full/`, with
`final-artifact-review-fix.json`, `native-artifact-review-fix.json` and
`final-run-identity-review-fix.json`. It includes the original command/environment,
exit/output, fresh XML, all nineteen source snapshots per invocation, retained
runtime JAR and complete Gradle problems report. Repair RED/GREEN/mutation records
live under `evidence/whole-stage-fix/`. The earlier pre-fix controller evidence,
original task assertion REDs, valid mutations and excluded setup/runner failures
are retained.

Original text records are archived byte-for-byte under
`docs/reviews/vector-cad/`, with SHA-256 entries in its manifest; actual staged
and committed Git blobs are checked against those entries. Unique binaries
remain locally with path, size and hash records in the manifest. The final
generated EntityPlayer class was moved with byte verification into
`evidence/controller/review-fix-generated/` (60,430 bytes; SHA-256
`9c248118fd4ff90e29faaf1d7127222a172ff3f6bcc118437b5d23cd45479ada`).
The workspace and all earlier evidence remain intact.

Output is not warning-free. The two deferred Minor findings are inherited
Spotless/JDT and patched-Minecraft maintenance notices, and the native fixture's
Mixin tweak-constructor heuristic ERROR. Intentional network-negative logs also
remain visible; the truncated-packet DecoderException is expected by assertThrows.
Native FML streams and logging hooks were retained; no heap increase or
assertion weakening was used to obtain this result.

## Remaining acceptance

The Programmer GUI, game component registration/progression/unlocks, bullets,
world/caster adapters, CAD cost/casting integration and Angelica rendering are
not accepted. No actual client, dedicated-server or multiplayer launch is
established by these isolated or native automated fixtures. Existing player
energy, damage deduction and owner synchronization coverage remains in
[energy runtime validation](energy-runtime-validation.md) and
[damage hook validation](damage-hook-validation.md).
