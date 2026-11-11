# Blink validation

November 11, 2026. Baseline ccc1b7d9df07c1add556cc362c1d3c62d2cd3240.
Implementation/artifact commit: fd2ea18a8c118bb6353c1cd3e82409244a35119e.
Later documentation commits do not change artifact identity.

Blink and Mass Blink share the exact Source float body-yaw helper, current entity/
radius validation, equality-based vertical clamping, identity-based prediction
eligibility and immediate setPosition. Groups retain order, duplicate targets and
earlier effects when a later target fails; repeated targets are checked at their
updated position. Zero distance is not skipped. No destination safety, S08
acknowledgement, velocity/fall reset, anti-fly mutation, server-END batching or custom
tracker packet is added. MP sends the owner delta immediately. The exact client-
eligible / else-if-MP branch is preserved; observers use ordinary vanilla tracking.

The independent Blink inbox copies incoming three-double/boolean payloads (no entity
ID), isolates pending queues by connection and drains on client START. Same-tick
predictions combine; only predicted reconciliation expires ticks strictly older
than current-100 and consumes the first bucket. Nonpredicted packets do not consume
predictions. The local player receives the corrected relative offset without velocity
changes. The ledger remains independent from additive motion and follows Source
retention, without cast IDs or rejected-cast rollback.

## Verification

One focused metadata/registration method added; existing CAD success, registered
codec/handler, Programmer edit, catalog and panel methods extended. RED failed on
the actual missing ID in 13s. Initial GREEN: 7/8 passed in 35s. The new metadata test
incorrectly supplied dynamic selector_time to the constant-only distance parameter;
the compiler correctly rejected it. The correction keeps that rejection assertion
and checks null static metadata using a direct Evaluation, matching the prior motion
case. Only this method reran, passing in 13s. Production was unchanged by the correction.
There are 8 distinct passing methods across these runs, not one all-green full suite.
No shared fixture/build/dependency changes, new native entry or broad regression run.

Checks include single/mass native CAD payment and immediate MP owner offsets,
zero-cost/no-cooldown behavior, bounding-box movement, body versus head yaw, signed
noncaster vertical movement, equals versus identity, duplicates/partial failures,
radius rechecks, controlled client CAD prediction, first-caster-only group prediction,
lazy distance reads, zero prediction recording and focal-point eligibility. The
registered native codec/handler covers network-thread isolation, snapshot ownership,
same-tick aggregation, independent motion/Blink ledgers, age 100, null-player waiting,
disconnect and stale connection rejection. Panel checks cover 108 entries/111 choices.

Independent frozen specification/semantic and implementation-quality reviews found
C0/I0/M0. All 18 final paths match retained snapshots, all 7522 protected tracked files,
the inherited untracked Mixin export and 8 Source references stayed unchanged through
packaging. This batch did not run damage-hook/Mixin startup scenarios.

The sole reobfJar passed in 10s. Actual inspection accepted 176 Java8 base classes,
146 common/API/entry classes and 115 Java21 variants; all 170 preceding runtime base
classes remain and bytes outside changed source families match. All 123 Source/live/
JAR resources match, including two original PNGs. Five appended keys per locale
preserve prior language bytes. Pack-format 4/MR metadata and prior Mixin accessor
mapping remain intact; no test facilities are packaged.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: CCB7DEEF3E7FC5C028359A57F2B19833304F901F7B6AD0F543973F476D346B50

Current coverage: **108/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
108 Programmer entries/111 choices, pages 25/25/25/25/11. These are component counts,
not overall full-mod completion. Full rendered client, game/multiplayer/Angelica
acceptance, complete projectile entities, Sable/Eidos and inherited M1/M2 remain open.
Client fixtures use controlled logical-side entities and explicit inbox drains.
Evidence: .superpowers/sdd/2026-11-11-blink/.
