# Vector math, CAD time/memory and isolated vector operators

This stage extends the independent Forge 1.7.10 backport with source-compatible
Vector3/Quat math, real CAD time/vector memory and eighteen pure vector operators.
Default common behavior coverage is **23 of 173**. CAD component coverage stays
**36 of 38** and network message coverage stays **3 of 16**. Angelica remains a
required dependency. These results do not establish a playable or complete port.

The first two tasks passed independent specification/quality review. Task 3's
implementation verification is recorded below; controller independent clean/full,
artifact checks and whole-stage review remain pending.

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

This is implementation verification. Independent controller clean/full,
artifact validation and whole-stage review remain pending.

## Remaining acceptance

The Programmer GUI, game component registration/progression/unlocks, bullets,
world/caster adapters, CAD cost/casting integration and Angelica rendering are
not accepted. No actual client, dedicated-server or multiplayer launch is
established by these isolated or native automated fixtures. Existing player
energy, damage deduction and owner synchronization coverage remains in
[energy runtime validation](energy-runtime-validation.md) and
[damage hook validation](damage-hook-validation.md).
