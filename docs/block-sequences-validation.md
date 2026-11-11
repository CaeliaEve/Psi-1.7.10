# Sequential block operations validation

November 11, 2026. Baseline bb563e5fc25aa1510f7986160bd068bf49b89eb5.
Implementation/artifact commit: 02f10d4885c584331be5c6c682f056dc4a56a8b7.
Later documentation commits do not change artifact identity.

Smelt Block Sequence and Till Sequence are nonpredictable TRICK/Void behaviors,
complexity/projection 1. Both require dynamic position (blue), dynamic target
(green) and constant max Number (red). Smelt metadata casts Double, rejects null
or <=0 with NON_POSITIVE_VALUE, then narrows max*20 and 96+(max-1)*64. Till accepts
Number.doubleValue(), rejects null with NULL_PARAM, <=0 with NON_POSITIVE_VALUE,
then narrows max*10 and 12+(max-1)*7. Positive fractions and NaN/infinity retain
Source evaluation/narrowing; execution uses max.intValue().

Smelt reads position, target and max before rejecting only null position. It
normalizes a target copy and uses the verified raw Vector3 DDA. Zero vectors are
permitted and no initial position radius is imposed. Each integer block corner
must be in range, otherwise execution throws while keeping previous changes.
Permission or direct BreakEvent rejection ends the whole sequence. Missing recipe
and nonblock result continue. Shared smeltBlock preserves the original single-block
world-read ordering: permission, state snapshot, event, recipe, replacement and
effect each use the original required focal-world reads. Replacement uses metadata
0/flags3 and effect2001 uses the output block ID, including identical replacements.
The helper's false return represents only permission/event denial.

Till rejects null/zero position and checks its raw radius before reading target.
It then rejects null/zero target and reads max. Per-block radius uses the center
(x+.5,y+.5,z+.5); outside blocks are skipped and later visits still execute.
Chunk/permission/native hoe failure also continues. Each visit creates a fresh
iron hoe, retains the held CAD, and delegates to native item use. The shared helper
caches focal world for chunk/permission checks and reads player world for actual
item use. Existing single Till/Overgrow validation, return values and world timing
are unchanged. Smelt Block's single behavior is also unchanged by extraction.

## Verification

One compact metadata/contract test added; the existing CAD scenario, catalog and
panel checks extended. Two existing single-block metadata methods cover helper
refactoring. No new launcher/shared fixture/build changes or broad regression suite.
Missing-ID RED: 1 failed in 14s. GREEN: all 6 methods passed together in 1m 34s,
zero failures/errors/skips. All 10 final paths match their accepted snapshots.
Independent production/catalog/resources and static test-quality reviews: C0/I0/M0;
root inspected the actual XML/log evidence after static review.

Paid native CAD checks verify missing/nonblock furnace results continue, canceled
middle BreakEvent stops but retains the first replacement, and native hoe no-op
or cancellation still allows the third till. Actual world blocks and WorldManager
2001 effects are checked. Fresh hoes have independent durability and callbacks
retain the held CAD. max1.25 bills 160/18 Psi for iron-assembly smelt/till while
visiting one block; max3 bills 320/37. Parameter-read/null/zero precedence, smelt
zero-visit/no-initial-radius behavior, partial corner-radius effects, center-radius
skip followed by an inward successful till, and unloaded-chunk preservation are
checked. Both new prediction graphs pass admission and block later motion.
Existing single-block native cases and harvesting cases run in the same CAD entry.
WorldManager proves effect dispatch; it is not a new S28 transport assertion.

All 7572 protected tracked files, one inherited untracked file and ten local Psi
Source references matched through packaging. One reobfJar passed in 12s. Archive
inspection: 191 Java8 base classes, 161 common/API/entry classes, 128 Java21 variants;
all 190 prior base classes remain and bytes outside the two changed source families
match. All 135 Source/live/JAR resources match. Four new bilingual keys per locale
preserve previous language bytes; mixin mappings, pack-format 4, multi-release
metadata and exclusion of tests are intact.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: 77A6EC4E27631980FEB76E39692FE09E1D5B4145DA218502E65F922BAAAC46C9

Coverage: **120/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
120 Programmer entries/123 choices over 25/25/25/25/23 pages. These are component
counts, not whole-port completion. Launched-game/multiplayer/Angelica acceptance,
real DedicatedServer permission rejection, cross-world/Sable behavior, modern
recipe/hoe engine equivalence and inherited M1/M2 remain open. Next planned group:
Place Block, Place In Sequence and Switch Target Slot; next-placement.md records
verified Source flow plus the modern core evidence still required before adapting
placement. Evidence: .superpowers/sdd/2026-11-11-block-sequences/.
