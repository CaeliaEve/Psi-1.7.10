# Mass Exodus and Ignite validation

November 11, 2026. Baseline 3879ecc284ab25aa62a4fe1a00262d62fa04d478.
Implementation/artifact commit: 1791d575f60fa5b4e56e9380d5c3b423cd462a4f.
Later documentation commits do not change artifact identity.

Mass Exodus preserves typed/constant parameters and signed speed. Potency is
`int(abs(speed) * 100)` and cost is `int(max(1, abs(speed) * 100))`; NaN narrows
to zero. There is no Add Motion discount or client prediction opt-in. It
copies the target position per entity, subtracts raw coordinates, then calls the
existing nonpredicted motion helper. Source read order, duplicate entries, partial
success and empty-list behavior are retained; position itself has no radius gate.

Ignite preserves positive-integer time validation and ordinary int multiplication
before metadata accumulation (40 potency/65 cost per unit). Runtime reads target,
then time.intValue, then verifies entity immunity and invokes native setFire.
It does not add radius or LivingEntity checks and does not predict on clients.
The approved route A adapter deliberately uses 1.7.10 integer seconds*20, highest
Fire Protection adjustment and extend-only fire state. Modern float conversion
and LivingEntity BURNING_TIME adjustment differ at large-value/attribute boundaries;
this is not an assertion of engine-level bit-exactness. Native entities retain
burning, damage, persistence and vanilla fire-flag synchronization.

## Verification

One focused contract/metadata method added. Existing CAD success, catalog/default
and two panel methods were extended; no new native entry/shared fixture or build/
dependency changes, full regression suite, damage-hook/Mixin startup or game launch.
RED failed on the missing ID in 13s. Initial GREEN stopped at test-fixture compilation
in 15s because a local Entity import was missing: zero tests executed; copied old RED
XML is not counted. The import was added and the composite prediction-barrier spells
were equipped with real CAD components meeting their limits. GREEN-2 passed 4/5 in 27s.
The remaining CAD graph used Entity Position(caster), which includes eye height,
while expecting pure horizontal movement. Replacing that test input with explicit
(1,64,0) fixed the mismatch; only CAD reran, passing 1/1 in 17s. Production was unchanged
through these test corrections. Five distinct methods now have passing evidence.

Native CAD checks cover actual iron-CAD payment (Exodus 142 and Ignite 92), world-END
single application, positive/negative speed, independent target directions, input
vector preservation, duplicates/partial failure, out-of-range position acceptance,
empty lists, extended fire duration, 80-block target, immunity and null rejection,
Fire Protection IV 40→16 ticks and the native DataWatcher burning flag. Real client
CAD casts confirm both nonpredictable tricks stop a later Add Motion sentinel;
the temporarily upgraded CAD NBT is restored. Client entities use a controlled
logical side, not a launched rendered client or live multiplayer session.

Independent design, Source semantics and implementation/evidence reviews: C0/I0/M0.
All 11 final paths match retained snapshots, all 7537 protected tracked files, the
inherited untracked Mixin export and 7 Source references stayed unchanged through
packaging. The sole reobfJar passed in 10s. Actual inspection accepted 180 Java8 base
classes, 150 common/API/entry classes and 119 Java21 variants; all 176 previous runtime
base classes remain and bytes outside changed source families match. 125 Source/live/
JAR resources match, including both new PNGs. Four Source keys per locale preserve
prior language bytes. Pack-format 4, MR metadata and existing Mixin mappings remain
intact; no test facilities are packaged.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: EAFB4C875C83D31AB41B4A438C81E3EF98F4324E8042DE4747120C99AE45B8BA

Coverage: **110/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
110 Programmer entries/113 choices over 25/25/25/25/13 pages. These are component
counts, not an overall completion percentage. Full game/multiplayer/Angelica,
complete projectile entities, Sable/Eidos and inherited M1/M2 remain open.
Evidence: .superpowers/sdd/2026-11-11-exodus-ignite/.
