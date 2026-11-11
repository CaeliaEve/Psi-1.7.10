# Explode and Smelt Block validation

November 11, 2026. Baseline dd8ecbc1893feaff9b5872ae8363ad375b2ab88f.
Implementation/artifact commit: 37c1092d8ed568bd8b211f9f3324ab4dca772661.
Later documentation commits do not change artifact identity.

Both are nonpredictable TRICK/Void behaviors, complexity/projection 1. Position is
required dynamic Vector3 (blue); Explode additionally requires constant Number
power (red). Smelt Block potency 20/cost 80 are fixed. Explode rejects metadata
power null or <=0, applies max(0.5,power) for billing only, and casts power*70 and
power*210 to int in potency/cost order. NaN and positive infinity retain Source
Java narrowing; no extra finite guard or checked multiplication is introduced.

Runtime reads position then power.doubleValue before the Explode position check.
Both reject null but allow original zero, check squared raw radius <=1024 before
flooring and use the existing ordinary-coordinate route A adapter. Fractional
negative positions floor; NaN/infinite distances fail. Explode inspects block/meta
in focal world; only vanilla still/flowing water/lava at metadata 0 suppress block
destruction. It re-reads focal world and calls newExplosion with the focal entity,
raw double coordinates, raw float power, fire=false and the derived damage flag.
No additional permission/chunk/immunity gate or prediction is inserted.

Smelt Block uses focal-world canMineBlock, original block/meta snapshot, then a
new ItemStack(block) whose input metadata is zero. Direct Forge BreakEvent uses
the caster and original state, before recipe lookup even when no recipe exists.
Cancellation returns immediately. Each subsequent recipe/replacement/effect call
re-reads focal world. A nonempty furnace result whose item maps to a nonair block
is placed with metadata 0/flags 3; effect 2001 uses the output block ID even when
setBlock returns false. Output count, metadata and NBT do not propagate. No
ForgeHooks.onBlockBreakEvent, explicit harvest/drop/XP or extra chunk/placement
gate is added; native replacement callbacks remain.

## Verification

One focused contract/metadata test was added; existing CAD success, catalog and
panel methods were extended. No new native launcher/shared fixture, build/dependency
changes or broad suite. Missing-ID RED failed one method in 13s. First GREEN passed
4/4 in 37s. Diff review then found an overly broad test-text replacement in the
unrun entity-search expectation; its original jump_boost entry was restored.
The two panel methods passed in 13s. Five distinct methods passed overall, no failed
GREEN, errors or skipped tests; production did not change after the first GREEN.
Final independent Source/production and quality/evidence reviews: C0/I0/M0.

Existing native CAD checks verify iron-assembly payment 150 for power 0.25 (billed
as 0.5), and 114 for Smelt Block, including canceled/no-op calls. Start captures
raw fractional coordinates/power, fire=false and liquid flags across the four
vanilla liquid blocks at metadata 0/1. Cancellation suppresses Detonate and S27.
Two uncanceled native calls use a deliberately controlled Detonate block/entity
list, verifying entity damage in both liquid/nonliquid branches, preserved liquid
versus destroyed wool, and serialized S27 coordinates/raw power/block-list clearing.
These checks do not establish native explosion target selection or every loot rule.

Smelt checks cover canceled valid recipe, no recipe, nonblock result, metadata 7
input with a metadata 0 recipe installed by BreakEvent, count 3/metadata 14/NBT output,
and already-identical block state. The latter still invokes effect 2001. WorldManager
captures the native effect ID/coordinates/output block ID; S28 transport is not
claimed. Recipe result contents and held CAD/NBT stay intact. Null/zero, parameter
order, power-read precedence and out-of-radius/nonfinite positions are checked.
Both new tricks stop the existing client prediction prefix before later Add Motion.

Native global furnace matching and explosion events/damage/drops/gamerules replace
modern recipe services and TNT interaction under route A. There is no proof here
of real DedicatedServer permission denial, modern world-border equivalence,
Sable/SpatialHelper transforms, live cross-world sessions, game/multiplayer or
Angelica rendering acceptance.

All 10 implementation/test/resource paths match accepted snapshots; all 7558
protected tracked files, one inherited untracked file and seven local Source
references matched through packaging. Single reobfJar passed in 11s. Actual archive
inspection confirms 185 Java8 base classes, 155 common/API/entry classes and 124
Java21 variants. All 183 preceding runtime base classes remain; bytes outside the
two changed production families match the prior artifact. All 131 Source/live/JAR
resources match. Four new Source keys per locale preserve prior language bytes.
Mixin mappings, pack-format 4 and multi-release metadata remain; no packaged tests.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: ECBD0ECA7B615E7EF8E1D6B3C369FF0EE30E9D6A7CAD08B833002A9D0B4EE4BB

Coverage: **116/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
116 Programmer entries/119 choices over 25/25/25/25/19 pages. Component counts do
not measure whole-port completion. Full port, launched-game/Angelica acceptance,
projectile entities, Sable/Eidos and inherited M1/M2 remain open.
Next complete implementation batch: Break Block + Break In Sequence; detailed
read-only research is retained in the stage's next-break-block.md.
Evidence: .superpowers/sdd/2026-11-11-explode-smelt-block/.
