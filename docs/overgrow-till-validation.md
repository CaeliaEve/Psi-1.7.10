# Overgrow and Till validation

November 11, 2026. Baseline 24016fa1d801f182e913b5ca2479946f54c1c37f.
Design e5dc126 and world-context confirmation 034477c.
Implementation/artifact commit: b21fe6c116512232f4b2513267b4bfff68cc5107.
Later documentation commits do not change artifact identity.

Both behaviors are TRICK/Void, required blue Vector3 position, complexity/projection
1 and no prediction opt-in. Overgrow adds potency 100 then cost 200. Till adds cost
10 then potency 10. Runtime preserves null/original-zero rejection before context
access, raw double radius before floor, and the subsequent focal-world gate. It
uses the existing native coordinate adapter in place of SpatialHelper transforms;
NaN/Infinity fail the distance comparison. Negative fractions floor, and nonzero
fractional vectors may validly floor to block origin.

The focal world is read for radius evaluation and again after flooring for chunk
existence and native canMineBlock. Missing chunk/permission returns a no-op without
using a tool. No extra height or caster-world chunk gate is inserted. Complete
native Items.dye.onItemUse (fresh count-1/meta-15 stack) or Items.iron_hoe.onItemUse
(fresh hoe) uses UP face, zero native hit offsets and caster world. Actual held
CAD remains equipped throughout native permission/event/item handling; only the
temporary stack is consumed or damaged. Native Boolean replaces InteractionResult
while the existing Void executor ignores the return value.

The focal/caster world distinction is verified from fixed 1.21.1 reference commit
bd62095599478fca526cd24e0392b3948a5964fc: ItemUsageContext's player constructor
captures player.getWorld() and player.getStackInHand(hand), then stores that world.
SharedConstants and MinecraftVersion independently identify 1.21.1. Fabric's
versioned mappings and the Mojang-name table join ItemUsageContext/UseOnContext
through cyf/class_1838. The retained mirror is Yarn-named and its five-argument
constructor is public rather than mapped protected; it is not claimed as an
unmodified official source distribution. Three source snapshots, exact URLs and
hashes are retained under the increment's modern-reference directory.

## Verification

One focused contract/metadata test was added. Existing CAD success, catalog/default
and one panel method were extended; no new native launcher, shared fixture, build/
dependency change or broad suite. The missing-ID RED failed one method in 14s.
The targeted GREEN passed all four methods in 28s, with no failures/errors/skips.
No repeats were needed. Independent Source/design and quality/evidence reviews
both found C0/I0/M0.

Native paid CAD checks cover negative-fraction grass conversion and planted wheat
from stage 6 to 7, actual iron-CAD deductions of 14/285 Psi, canceled and ALLOW
UseHoeEvent/BonemealEvent paths, unchanged held CAD/NBT/damage, and only temporary
hoe durability. Canceled/ALLOW calls retain normal payment. Runtime checks cover
null/original zero, raw radius 32.01 before floor, nonfinite vectors and a nonzero
vector reaching block origin. An unloaded focal chunk remains absent with unchanged
loaded count and no tool event while CAD still pays. Existing admitted client
barriers stop before each new trick and before a later Add Motion sentinel.

The native server fixture's MinecraftServer base does not actually reject spawn
protection; this does not prove DedicatedServer protection denial. Likewise native
allowEdit=false is not a denial test because these items canEditBlocks. No modern
world-border, Sable transform, live cross-world session, launched-game, multiplayer
or Angelica rendering acceptance is claimed. Native bone meal/hoe supported blocks,
growth, effects and permission events remain explicit route A engine adapters.

All 11 final implementation/test/resource paths match GREEN snapshots. All 7551
protected tracked files, one inherited untracked file, nine local Source references
and three retained modern reference hashes matched through packaging. The sole
reobfJar passed in 10s. Actual inspection confirmed 183 Java8 base classes, 153
common/API/entry classes and 122 Java21 variants; all 181 preceding runtime base
classes remain and class bytes outside the three changed families match the prior
artifact. All 129 Source/live/JAR resources match. Four new Source keys per locale
preserve old language bytes. Mixin mappings, pack-format 4 and multi-release
metadata are unchanged, with no packaged tests.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: 411B79ABB29680DFC05ADC8CF60651A9AD5256C82BC6EC87B2412737B88506EA

Coverage: **114/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
114 Programmer entries/117 choices over 25/25/25/25/17 pages. These are component
counts, not overall completion. The full port, game/multiplayer/Angelica acceptance,
projectile entities, Sable/Eidos and inherited M1/M2 remain open.
Evidence: .superpowers/sdd/2026-11-11-overgrow-till/.
