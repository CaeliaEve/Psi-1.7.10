# Break Block and Break In Sequence validation

November 11, 2026. Baseline 222936f956b0ce482d948d3cb1d95cf60498d541.
Implementation/artifact commit: 1e2d31c3e18e7ba4495bb7e1e2de9a8cb11c41b0.
Later documentation commits do not change artifact identity.

Both are nonpredictable TRICK/Void behaviors, complexity/projection 1. Position is
required dynamic Vector3 (blue); sequence also requires dynamic target (green) and
constant max Number (red). Single potency 20/cost 50; sequence rejects null/<=0 max,
then applies ordinary Java narrowing to max*20 and 60+(max-1)*35. Positive fractions,
NaN and positive infinity preserve Source metadata behavior.

Both resolve a live nonempty explicit tool before parameters, otherwise the unique
inventory CAD, or NO_CAD. SpellContext's mutable tool is supplied lazily so replacing
it during Delay affects resumed actions. Single reads position, rejects null but
allows zero, checks raw radius then floors; its filter is explicit eligibility OR
configured tier. Sequence reads position/target/max before position-null rejection,
normalizes copied target and traverses raw-coordinate DDA. Zero target is legal and
fractional max truncates. Integer block-corner radius is checked per visit; earlier
changes survive a later OUTSIDE_RADIUS error.

DDA preserves Double.compare equality (signed zero differs, NaNs equal), equal-point
int truncation, unequal-point floor, strict Z/Y/X tie order and long-floor fractions.
The raw Vector3 overload avoids legacy Vec3's negative-zero normalization; a Vec3
adapter is also available. max 0 returns before dereferencing inputs.

Harvest checks focal-world chunk existence without loading, then original block,
metadata and hardness. Gate order is server, hardness!=-1, filter, nonair. It equips
the original tool and enables a ThreadLocal flag only during the caster-bound native
ItemInWorldManager.tryHarvestBlock call. Native events, tool refusal, durability,
drops and XP remain. Success sends an extra S28/2001 using the original block/meta.
Finally restores previous flag then held stack, an explicit exception-cleanup
improvement over Source. No extra canMineBlock is added; native manager does not
supply network digging/spawn-protection checks.

Forge common.cadHarvestLevel is loaded at preInit, default 3/range 0..255. CAD's two
harvest hooks are enabled only during spell harvesting. Native wood/stone/iron/
diamond tiers replace modern tools and higher values clamp to diamond. Recognized
tool class with insufficient level fails directly, without material fallback.
Ordinary hand-held CAD retains its base behavior. Native hoe mining tags/netherite
lack exact equivalents; legacy no-meta fallback uses metadata 0. A configured diamond
tier can admit an explicit wooden pickaxe, but the equipped wood still yields no
high-tier ore drops. Sequence has no single-block preliminary tier filter.

## Verification

Two small contract/DDA methods plus the existing paid CAD/catalog/panel checks;
no new native launcher/shared fixture or broad suite. Missing-ID RED: 1 failed/13s.
Initial GREEN could not compile because the new radius overload made an existing
null entity call ambiguous. Renamed it to isPositionInRadius; preserved old API.
That compile-failed run copied stale XML, retained but excluded from test counts.
Next run: 4 passed/1 CAD failed in 34s. Delay's test graph exceeded basic socket
bandwidth; moved it inside the same limits without changing action order. CAD-only
rerun reached the prediction check, then failed in 16s because its block branch
omitted the new IDs. Added those IDs; final CAD-only run passed 1/1 in 17s.
Five distinct methods now pass; final production and the other four methods match
the earlier accepted snapshots. All failure evidence is retained.

Native CAD verification covers NO_CAD/read priority, explicit empty/nonempty tools,
config 255 clamp/unknown class, low-tier single skip versus sequence no-loot removal,
wood admission/no-loot/durability, Forge cancellation, tool refusal/exception cleanup,
diamond item drop/XP 3/durability, actual world entities and serialized original-state
S28. Real END-tick Delay uses a replaced wood tool without another payment. Further
checks cover raw-radius failure, zero/fraction max, partial sequence mutation,
unloaded chunk preservation and valid paid client prediction barriers.
Independent final Source and quality/evidence reviews: C0/I0/M0.

All 17 paths match accepted snapshots; 7560 protected tracked files, one inherited
untracked file, ten local Psi Source references and two inherited modern math
references match. Modern Vec3/Mth files were inherited from earlier stages with
recorded hashes; they were not remotely reauthenticated in this increment.
One reobfJar passed in 10s. Archive: 190 Java8 base classes, 160 common/API/entry,
127 Java21 variants; all 185 prior base classes preserved and class bytes outside
changed source families unchanged. All 133 Source/live/JAR resources match; four
new keys per locale preserve old language bytes. Mixin mappings, pack-format 4,
multi-release metadata and exclusion of test classes remain verified.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: FE7B340C8001383963421C4481AAED6F4B45F2C4E642655DCE135A24A631DA2A

Coverage: **118/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
118 Programmer entries/121 choices over 25/25/25/25/21 pages. Counts do not measure
whole-port completion. Full launched-game/multiplayer/Angelica acceptance, actual
DedicatedServer permissions, cross-world/Sable behavior and inherited M1/M2 remain
open. Next batch: Smelt Block Sequence + Till Sequence; see next-sequences.md in
.superpowers/sdd/2026-11-11-harvesting/ (all local evidence is retained there).
