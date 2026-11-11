# Nearby Smeltables and Smelt Item validation

November 11, 2026. Baseline 14b1a7a7ff329886d05ea9cf6806694776a8ef5c.
Implementation/artifact commit: 1642860f372d6fb653d830090175ba1315519f4c.
Later documentation commits do not change artifact identity.

The selector preserves existing Nearby parameters, default position/radius and
query/filter order. Its added predicate is EntityItem plus a nonempty smelting
result; it adds no alive or immunity check. Both pieces share native FurnaceRecipes
lookup. Route A uses the global registry, native item/metadata or recipe-32767
wildcard matching, ignored input NBT and first-match iteration. It does not reorder
exact and wildcard recipes. Null, item-null and nonpositive input/result counts
are empty under the legacy adapter; malformed modern stack parity is not claimed.

Smelt Item requires an Entity target, complexity/projection 1, potency 80 and
cost 240. Null/nonitem/dead targets report NULL_TARGET; no extra immunity/radius
check or client prediction. No recipe is a no-op without focal access. Success
consumes one from the original input, updates its DataWatcher, deletes it when
empty, then constructs a native item at the target's current coordinates using
focal world and result.copy(). The focal world is read again for native spawning.
The full recipe count, metadata and deep NBT survive; no XP, fuel, forced spawning,
input-motion copying or added pickup delay. Native spawn cancellation keeps the
already-consumed input. Native global recipes and entity defaults are the approved
legacy platform replacement, not a modern recipe-manager implementation.

## Verification

One focused contract method was added to the existing entity-trick test class.
Existing CAD success, catalog/default and two panel methods were extended. There
is no new native launcher, shared fixture, dependency/build change or broad suite.
The missing-ID RED failed one method in 13s. Initial GREEN stopped at compileJava
in 12s because generic legacy Entity lacks getEntityWorld; zero tests executed and
stale copied RED XML is excluded. New generic entity accesses were corrected to
worldObj while preserving ordered evaluation. GREEN-2 passed 4/5 methods in 29s;
CAD stopped because a local event listener was inaccessible to Forge's generated
handler. Moving that listener to a public static nested class in the same scenario
fixed the setup. Only CAD reran, passing 1/1 in 18s. Five distinct methods now have
passing evidence. Production was unchanged between GREEN-2 and GREEN-3.

The native CAD graph NearbySmeltables -> ListIndex(0) -> SmeltItem pays 342 Psi
with the actual iron CAD and consumes twice through deletion. Checks cover output
count/metadata/deep-NBT ownership, native initial age/pickup/motion, DataWatcher
notification before spawn, exact/wildcard metadata and ignored input NBT, empty
input/output filtering, no-recipe no-op without focal access, wrong/dead/null
errors, and a far immune item's canceled spawn without refund. Client casting
leaves a valid smeltable input unchanged and stops a later motion sentinel.
These are native fixture and controlled logical-client checks, not game or live
multiplayer acceptance. Temporary recipes, entities and listeners are cleaned up.

Independent design, Source/production and quality/evidence reviews found C0/I0/M0.
All 11 final paths match GREEN-3; the other 10 paths also match GREEN-2. All 7543
protected tracked files, one inherited untracked file and seven Source references
remained unchanged through packaging. The sole reobfJar passed in 11s. Actual
inspection confirmed 181 Java8 base classes, 151 common/API/entry classes and 120
Java21 variants; all 180 preceding runtime base classes remain. Bytes outside the
three changed production families match the prior JAR. All 127 Source/live/JAR
resources match, including the new icons. Four appended Source keys per locale
preserve previous bytes. Existing Mixin mappings, pack-format 4 and multi-release
metadata remain intact; no test facilities are packaged.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: FEA9C6DE212464455417D2A17C5C66963C2710C6D14998DEAA651E287860F08B

Coverage: **112/173 common behaviors, 36/38 CAD definitions, 6/16 messages**;
112 Programmer entries/115 choices over 25/25/25/25/15 pages. These component
counts are not an overall completion percentage. The complete port, launched-game/
multiplayer/Angelica acceptance, projectile entities, Sable/Eidos and inherited
M1/M2 remain open. Next increment: Overgrow/Till native item-use adaptation.
Evidence: .superpowers/sdd/2026-11-11-smelting/.
