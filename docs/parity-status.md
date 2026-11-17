# Psi 1.7.10 behavior parity status

The live working tree currently registers **173/173** source spell behaviors and
has **38/38** physical CAD components. All **16/16** source-inventory network
messages are now registered, with legacy codec and client/server state bridges.
The final three behavior registrations now have legacy implementations. The latest
JDK 25 compile and focused catalog, auxiliary-network, and base-registry tests
pass. Launched-game, Angelica rendering, multiplayer, and dedicated server
acceptance remain open.

The legacy backport supports real NBT documents, isolated compilation/execution,
173 source-derived common component behaviors, registered CAD component/stat/battery/
time/vector-memory storage, persistent CAD bullet sockets and two spell-storage
items, native energy application and three Forge client synchronization messages.
Ordinary bullets now execute through server-authoritative CAD right-click casting
with an explicitly opted-in client prediction prefix.
The registered Programmer stores spell/owner data, programs bullets/CADs and
imports/exports drives. A fourth message applies edits at SERVER END after
current connection, target identity and permission checks. A fifth message carries
additive motion with client prediction reconciliation. A sixth message reconciles
relative Blink offsets with an independent prediction ledger.
These capabilities have automated fixture/artifact verification; launched-game
editing/casting and Angelica rendering remain unaccepted.

## Dynamic colorizers and contributor palettes

Rainbow/Psi dynamic colorizers and contributor palettes are now registered, bringing
physical CAD component coverage to **38/38**, with the original **36 static definitions**
unchanged. All nineteen colorizer items use Source craft attribution and native item
layers; CAD DYE reconstruction injects root contributor data without changing ID-only
slot storage. The existing native CAD registration method passed in 32s after its
expected missing-item RED. Two independent reviews passed. The final package at
97e67c0 passed in 10s after restoring original locale newline bytes; archive inspection
found 215 Java8 base classes, 180 common/API/entry classes, 141 Java21 variants and
155 Source/live/JAR resource matches. Spell/message coverage stays **129/173 and 6/16**.
See [colorizer validation](colorizers-validation.md). Recipes/material acquisition,
actual client rendering and full game/multiplayer acceptance remain open.

## Conjured blocks, lights and particles

Conjure Block, Conjure Light and Conjure Block Sequence now create a native shared
block with collision/light modes, scheduled expiry and synchronized colorizer data.
Original Sparkle/Wisp particles use an Angelica GLSM path with restored draw state.
Coverage at that checkpoint was **129/173 common behaviors, 36/38 CAD components, 6/16 messages**;
Programmer has 129 entries/132 choices over 25/25/25/25/25/7 pages. Four distinct
focused methods passed after one test-interface correction and a reproduced tile
NBT snapshot-alias fix; only the failed CAD method was rerun after test execution.
Production 9576010 was packaged once in 11s: 209 Java8 base classes, 175
common/API/entry classes, 138 Java21 variants and 148 original resource matches.
See [validation](conjure-validation.md). Actual client/GL/Angelica visuals,
multiplayer and full-content acceptance remain open.

A single block identity carries SOLID/LIGHT metadata. Repeated casts do not change
mode, color or the first scheduled removal. Native tile NBT/S35 snapshots retain
full colorizer data with independent mutable tags. Source spell parameter order,
fractional sequence billing, per-block radius checks and skip/continue rules are
preserved. No extra direct placement event is introduced. Static color definitions
precede ICADColorizer fallback; the later colorizer stage supplies both dynamic items.

Particles use native display ticks, shared-edge suppression, Source sizes/lifetimes,
world/fullbright light and additive blending. Their lit-particle batches use current
interpolated camera position and restore GLSM/lightmap/client texture state. These
paths have source/API and compile verification only; actual frame output is not
verified. Modern waterlogging/beacon tint have no native 1.7.10 equivalent.

## Inventory slots and counting

Change Slot, Item Presence and Item Count now share the live cast target-slot
state, including Change Slot followed by Delay and native placement. Coverage at that checkpoint was
**126/173 common behaviors, 36/38 CAD components, 6/16 messages**; Programmer has
126 entries/129 choices over 25/25/25/25/25/4 pages. Four focused methods passed
in 40s. After review found a missing Change Slot ID in the existing prediction
barrier loop, only the affected CAD method was rerun: 1/1 passed in 21s.
Production 19a41ea was packaged once in 11s: 199 Java8 base classes, 169
common/API/entry classes, 136 Java21 variants and 141 original resource matches.
See [validation](inventory-slots-validation.md). Full game/multiplayer/Angelica
acceptance and the complete port remain open.

Change Slot preserves shift mode while setting custom target selection. Presence
reads its optional explicit slot before resolving the cast target and applies
Source integer conversion, absolute-value and main-inventory modulus. Count uses
the selected main-inventory stack as template and sums item identity only, ignoring
metadata/NBT and armor. It declares Double but returns Integer, including integer
overflow, as in Source. Native null/zero/negative stacks count as modern empty.
Logical offhand 40 wraps for Presence; Count preserves the direct-index error.
Bare 1.7.10 offhand replacement remains a separate compatibility task.

## Placement and target slots

Place Block, Place In Sequence and Switch Target Slot now use native placement
callbacks and per-cast target-slot state, including real Delay continuation.
Coverage at that checkpoint was **123/173 common behaviors, 36/38 CAD components, 6/16 messages**;
Programmer has 123 entries/126 choices over 25/25/25/25/25/1 pages. Five distinct
focused methods ultimately passed; only failing methods were rerun. Production
5a9e887 was packaged once in 10s: 194 Java8 base classes, 164 common/API/entry
classes, 131 Java21 variants and 138 original resource matches. See
[validation](placement-validation.md). Full game/multiplayer/Angelica acceptance
and the complete port remain open.

The slot owner persists through delayed execution; separate default casts have
independent state. Switch retains the custom-slot flag. Original negative remainder
and relative-slot arithmetic are preserved; logical offhand 40 is empty on bare
1.7.10, never armor slot 36. PlaceEvent is posted before inventory reads, including
solid/air targets; air bypasses cancellation, replaceable blocks obey it. Inventory
copy and successful-use debit use reverse full-stack matching. Native placement
retains held CAD identity, callbacks and global-zero hit coordinates. Temporary
player pose supplies direction and is restored even when callbacks throw.
This is a native engine bridge: its permission rules, boolean return semantics,
support fallback and synchronous callback-visible pose are explicit boundaries.

## Smelt Block Sequence and Till Sequence

Smelt Block Sequence and Till Sequence now share the verified native single-block
operations while preserving their different stop/skip and radius rules. Coverage
at that checkpoint was **120/173 common behaviors, 36/38 CAD components, 6/16 messages**; Programmer
has 120 entries/123 choices over 25/25/25/25/23 pages with original icons and text.
Six focused methods passed together in 1m 34s; independent production and test
reviews found C0/I0/M0. A single reobfJar at 02f10d4 passed in 12s. Actual archive
inspection confirmed 191 Java8 base classes, 161 common/API/entry classes, 128
Java21 variants and 135 matched Source/live/JAR resources.
See [validation](block-sequences-validation.md). Full game/multiplayer/Angelica
acceptance and the complete port remain open.

Smelt reads position/target/max before its null-position check and allows zero
vectors. It checks integer block corners, throws on range failure and stops after
permission or direct BreakEvent rejection. Missing recipes and nonblock results
continue; earlier changes persist. Till checks nonzero position and raw radius
before target/max, rejects zero targets, checks block centers and skips failures.
Both use the existing DDA. Per-block smelting retains fresh focal-world reads;
tilling retains focal-world prechecks and caster-world native item use. No new
client prediction, permission or modern engine equivalence is implied.

## Break Block and Break In Sequence

Break Block and Break In Sequence now execute through the native harvesting manager,
with CAD harvest tiers, explicit tools and original Forge events/drops/XP/durability.
Delay resumes observe tool replacement. At that checkpoint coverage was **118/173 common behaviors,
36/38 CAD components, 6/16 messages**; Programmer has 118 entries/121 choices over
25/25/25/25/21 pages, with original icons and bilingual text. Five distinct focused
methods passed after one API compile correction and two CAD test-graph corrections;
only the affected CAD method was rerun. Independent reviews found C0/I0/M0.
One reobfJar at 1e2d31c passed in 10s; archive inspection confirmed 190 Java8 base
classes, 160 common/API/entry classes, 127 Java21 variants and 133 matching resources.
See [validation](harvesting-validation.md). Full game/multiplayer/Angelica acceptance
and the complete port remain open.

Single-block filtering permits either the explicit tool or configured CAD tier;
actual native drops still depend on the temporarily equipped tool. Sequence skips
that preliminary filter, uses Source DDA and block-corner radius, and retains earlier
changes on a later range error. The temporary harvest flag and held stack restore
in finally, including mod callback exceptions. This strengthens Source cleanup.
Native wood/stone/iron/diamond tiers replace modern tiers; higher config values clamp
to diamond. Old hoe mining tags/netherite have no exact equivalent; the old no-meta
CAD fallback uses metadata zero. The manager is caster-bound while prechecks use
focal world, and it does not add network-dig spawn-protection checks.

## Explode and Smelt Block

Explode and Smelt Block now execute through paid CAD casting. Explode preserves
raw runtime power, default-liquid block-damage suppression and native Forge
Start/Detonate handling. Smelt Block posts a direct BreakEvent before furnace
lookup and replaces the output block with native metadata zero and effect 2001.
At that checkpoint coverage was **116/173 common behaviors, 36/38 CAD components, 6/16 messages**;
Programmer has 116 entries/119 choices over 25/25/25/25/19 pages, original icons
and bilingual text. Five distinct targeted methods passed: first 4/4 in 37s, then
Panel 2/2 in 13s after restoring one unrelated test expectation. Final independent
reviews found C0/I0/M0. One reobfJar at 37c1092 passed in 11s; actual inspection
confirmed 185 Java8 base classes, 155 common/API/entry classes, 124 Java21 variants
and 131 matching Source/live/JAR resources. See [validation](explode-smelt-block-validation.md).
Full game/multiplayer/Angelica acceptance and the complete port remain open.

Both pieces allow zero vectors, preserve null/raw-radius checks before flooring,
and stop client prediction. Explode reads position then power before checking
position; metadata rejects only null/<=0, bills at least 0.5, and uses ordinary
Java int narrowing for potency/cost. Runtime passes raw power and coordinates
to native newExplosion. Only vanilla water/flowing_water/lava/flowing_lava with
metadata 0 suppress block damage; native entity effects still run. Native 1.7
explosion drops/gamerules are the route A boundary for modern TNT interaction.

Smelt Block checks focal-world canMineBlock, captures original block/meta, creates
an input stack with metadata 0 and posts direct Forge BreakEvent even without a
recipe. Cancellation stops processing; otherwise it re-reads focal world for
recipe, replacement and effect. Output count, metadata and NBT are ignored;
setBlock uses metadata 0/flags 3 and 2001 uses the output block ID even if replacement
returns false. No extra chunk, harvest or placement gate, explicit drops or XP
are added. Native replacement callbacks remain. WorldManager effect dispatch is
verified; S28 transport, real DedicatedServer permission denial, cross-world/Sable
behavior and launched-game acceptance are not established by this fixture.

## Overgrow and Till

Overgrow and Till now invoke native bone meal and iron-hoe item use through the
paid CAD path, preserving Forge cancellation/ALLOW and the actual held CAD.
Original position validation precedes flooring and the focal-world chunk/permission
gate; the player-bound tool operation uses caster world. At that checkpoint coverage was **114/173
common behaviors, 36/38 CAD components, 6/16 messages**; Programmer has 114 entries/
117 choices over 25/25/25/25/17 pages, with original icons and bilingual text.
Four targeted methods passed together in 28s; independent reviews found C0/I0/M0.
The single reobfJar at b21fe6c passed in 10s. Actual inspection confirmed 183 Java8
base classes, 153 common/API/entry classes, 122 Java21 variants and 129 matching
Source/live/JAR resources. See [validation](overgrow-till-validation.md).
Full game/multiplayer/Angelica acceptance and the complete port remain open.

Both pieces reject null/original-zero vectors, test the raw double radius, then
floor to block coordinates. A nonzero fractional vector may reach block origin;
negative fractions floor downward and nonfinite distances fail. The focal gate
checks chunk existence without loading or adding a height guard, then native
canMineBlock. The complete native onItemUse call supplies canPlayerEdit, item
behavior and Forge events, with fresh temporary tools and no hand swap.

The caster-world operation was verified against a fixed 1.21.1 ItemUsageContext
constructor reference with matching class mappings; the Yarn-named mirror's
constructor access widening is recorded. Native supported blocks, protection,
growth and item effects are route A engine adapters. Tests do not establish real
DedicatedServer spawn-protection rejection, modern world-border equivalence or
Sable/SpatialHelper transformations. Neither trick opts into prediction.

## Nearby Smeltables and Smelt Item

Nearby Smeltables and Smelt Item now use the native furnace recipe table and the
existing authoritative CAD path. The selector reuses Nearby queries; the trick
consumes one input, updates/deletes its entity, then spawns a copied recipe result.
A rejected native spawn keeps the consumed input. At that checkpoint coverage was **112/173 common
behaviors, 36/38 CAD components, 6/16 messages**; Programmer has 112 entries/115
choices over 25/25/25/25/15 pages, with original icons and bilingual text.
Five distinct targeted methods passed and independent reviews found C0/I0/M0.
The single reobfJar at 1642860 passed in 11s; actual inspection confirmed 181 Java8
base classes, 151 common/API/entry classes, 120 Java21 variants and 127 matching
Source/live/JAR resources. See [validation](smelting-validation.md).
The full port and launched-game/multiplayer/Angelica acceptance remain open.

The route A adapter uses global FurnaceRecipes rather than per-world data packs.
It retains native item/metadata matching, recipe wildcard 32767 and first-match
iteration; input NBT does not participate. Null, item-null and nonpositive-count
input/results are treated as empty under the legacy stack convention, without a
claim about malformed modern stacks. The shared recipe result is copied only
when spawning. The trick has no extra radius or immunity gate and no client
prediction; missing recipes return without input mutation or focal access.

## Mass Exodus and Ignite

Mass Exodus and Ignite now execute through the existing authoritative CAD path.
Exodus applies per-entity attraction/repulsion through the motion handler; Ignite
uses native legacy burning and Fire Protection. Both stop the client prediction
prefix. At that checkpoint coverage was **110/173 common behaviors, 36/38 CAD components, 6/16 messages**;
Programmer has 110 entries/113 choices over 25/25/25/25/13 pages.
Five distinct targeted methods passed after local test-setup corrections, and
independent reviews found C0/I0/M0. The single reobfJar at 1791d57 passed in 10s;
actual inspection accepted 180 Java8 base classes, 150 common/API/entry classes,
119 Java21 variants and 125 Source/live/JAR resources.
See [validation](exodus-ignite-validation.md). Full game/multiplayer/Angelica
acceptance and the complete port remain open.

Exodus reads target list, position and speed, then copies position for each raw
entity coordinate subtraction. It preserves order, duplicates and queued effects
before a later failure. Only entity radius is checked, not the given position;
the existing public motion helper supplies normalization, fall handling and the
nonpredicted server-END path. Empty lists read inputs without dereferencing position.
Ignite reads target then integer time before immunity validation; it has no extra
radius or LivingEntity gate. Its compile-time positive-integer check and ordinary
integer multiplication for 40/65 metadata factors match Source.

The approved route A maps ignition to native 1.7.10 setFire: integer seconds-to-ticks,
highest Fire Protection equipment adjustment and only extending existing burning.
Modern float tick conversion and BURNING_TIME attributes are engine differences;
large-number and attribute boundaries are not claimed bit-exact. Native vanilla
burn state, damage, persistence and fire-flag tracking remain in charge.

## Blink and Mass Blink

Blink and Mass Blink now execute immediate relative movement through CAD casting,
with Source body-yaw direction, vertical rules and a separate prediction ledger.
At that checkpoint coverage was **108/173 common behaviors, 36/38 CAD components and 6/16 messages**;
Programmer exposes 108 entries/111 choices over 25/25/25/25/11 pages.
Eight distinct targeted methods passed: initial 7/8, then one metadata-test setup
correction and a passing one-method rerun. Independent reviews found C0/I0/M0.
The single reobfJar at fd2ea18 passed in 10s; actual inspection accepted
176 Java8 base classes, 146 common/API/entry classes, 115 Java21 variants and
123 Source/live/JAR resource matches. No shared fixture/build/dependency changes,
new native entry or full regression suite. See [validation](blink-validation.md).
Full game/client/multiplayer/Angelica acceptance and the complete port remain open.

Both are TRICK/Void, with required entity/list and constant distance parameters.
Metadata preserves signed/fractional/zero/nonfinite narrowing and has no minimum
cost. Execution verifies the current entity/range, then uses body yaw/pitch float
lookup arithmetic and setPosition. Vertical clamping uses entity equality, while
prediction eligibility uses caster/focal identity. Groups retain order, duplicates
and earlier effects after failure, and recheck updated positions. Zero still sets
position and records/sends its offset. There is no destination collision check,
velocity/fall reset, anti-fly change, END batching or custom tracker packet.

MessageBlink carries three doubles and a boolean without entity ID. The client
inbox applies a relative delta to the local player on START after same-tick bucket
aggregation and FIFO subtraction; predicted reconciliation alone expires buckets
strictly older than 100 ticks. Connection events isolate pending packets, while
Source's ledger retention behavior remains. Client fixtures use controlled logical
side and explicit drains; no rendered-client or live multiplayer claim follows.

## Add Motion and Mass Add Motion

Both tricks preserve signed speed, Source metadata arithmetic and the single-motion
first-use discount, entity immunity/range and fall-distance handling. Motion is
batched globally until server world-END. Native non-player entities receive the
summed velocity; player owners receive predicted/unpredicted buckets separately,
while observers receive the total. Vanilla velocityChanged takes priority.
The new NetHandlerPlayServer accessor reduces the legacy flight counter by 160
twice per applied player update; both existing Mixin registration orders pass.

Client CAD use follows admission/payment/events and executes only a safe prefix.
Die and Save Vector opt in, catchers retain fallback results, and other tricks
stop prediction. The connection-scoped motion inbox copies on the network thread
and drains on client START; a tick-bucket FIFO subtracts earlier prediction before
applying the authoritative delta. It follows Source's existing ledger behavior.

The two original PNGs, parameter colors and six Source values per locale are
included. At that checkpoint counts were **106/173 behaviors, 36/38 CAD definitions, 5/16 messages**;
Programmer has 106 entries/109 choices over 25/25/25/25/9 pages. Eleven distinct
methods passed across initial 8/10, two local test setup corrections and the
additional manifest-first check. Independent reviews found C0/I0/M0.
The single reobfJar at 320c763 passed in 10s: 170 Java8 classes, 142 common/API/entry
classes, 110 Java21 variants and 121 Source/live/JAR resource matches.
See [validation](add-motion-validation.md). No actual game/multiplayer/Angelica
acceptance is claimed; full render initialization remains open.

## All thirteen potion tricks

Speed, Haste, Strength, Jump Boost, Water Breathing, Fire Resistance, Invisibility,
Regeneration, Resistance, Night Vision, Wither, Slowness and Weakness now share a
real TRICK implementation. Typed constant parameters, source metadata evaluation,
integer arithmetic and runtime narrowing are preserved. Native PotionEffect
application supplies merging, attributes and MP synchronization.

The new entity check reproduces modern portal eligibility before custom immunity:
Throwable is allowed; FishingHook, Dragon and Wither are rejected; ordinary
entities must be alive, unmounted and, for Living entities, awake. The old-platform
adapter uses a psi:spell_immune IEEP ahead of an entity-interface fallback.
This precedence is an explicit compatibility choice. Range checking preserves
caster/focal identity exceptions and the approved legacy 32-block geometry.

Every effect passed the existing real CAD/MP/channel path: source metadata,
actual iron-CAD payment, effect duration/amplifier, S1D addition and removal packet.
Eight distinct methods passed: initial six, then two metadata methods after fixing
premature null unboxing. Independent specification/quality/semantic reviews found
C0/I0/M0. One reobfJar at d18ec33 passed in 11s; actual inspection accepted
160 Java8 base classes, 135 common/API/entry classes, 103 Java21 variants and
119 Source/live/JAR resource matches. The catalog has 104 entries/107 choices
over 25/25/25/25/7 pages; thirteen PNGs and 27 values per locale were added.
At that checkpoint, behavior/CAD/message counts were **104/173, 36/38 and 4/16**.
See [validation](potion-tricks-validation.md). Actual launched-game/Angelica
acceptance, the complete projectile hierarchy and Sable/Eidos remain open.

## Entity Look and Entity Axial Look

Both operators read one required Entity target and return an independent Vector3.
Look uses raw motion for the six legacy projectile/falling-block families;
Axial Look always uses the view vector. Living entities use head yaw, except an
unmounted local client player uses body yaw. The existing proxy boundary keeps
client classes out of common code. Source float table arithmetic, axis order,
strict comparison, signed zero and NORTH fallback are preserved.
Programmer has both original PNGs and four appended Source values per locale.

Six distinct affected methods passed; a transposed expected icon hash was corrected
after the initial five passes, then only the failed resource method was rerun.
Independent specification, quality and semantic reviews found C0/I0/M0.
The sole reobfJar at e3b2219 passed in 10s. Actual inspection accepted 157 Java8
base classes, 132 common/API/entry classes, 101 Java21 variants and 106 matching
Source resources. Twelve final source snapshots match the package.
At that checkpoint, behavior/CAD/message counts were **91/173, 36/38 and 4/16**;
the catalog has 91 entries/94 choices, pages 25/25/25/19.
See [validation](entity-look-validation.md). Full Psi projectile entities,
Sable/Eidos and game/Angelica acceptance remain open.

## Closest To Line

psi:operator_closest_to_line selects an original entity nearest a finite
segment using the approved legacy Euclidean adapter. It retains endpoint/read
validation, empty-list null, exact-point fallback, double normalization and
distance, endpoint clipping, IEEE behavior and first-reference ties.
Programmer includes three typed/color inputs, the original PNG and five Source
values per locale. Catalog coverage is 89 entries/92 choices over 25/25/25/17
pages. Seven focused methods and independent C0/I0/M0 review passed.
The single reobfJar at 93859ae passed in 11s; actual inspection accepted
157 Java8 base classes, 132 common/API/entry classes, 101 Java21 variants
and 104 matching Source resources.
At that checkpoint, behavior/CAD/message counts were **89/173, 36/38 and 4/16**.
See [validation](closest-line-validation.md). Full Sable geometry and launched
game/Angelica acceptance remain open.

## Nearby Rideables

`psi:selector_nearby_vehicles` selects EntityMinecartEmpty, EntityBoat,
currently saddled EntityHorse and EntityPig. The six other native minecart
types are excluded; no tame, passenger or alive condition is added. Shared
Nearby parameters, metadata, geometry, filtering and errors remain unchanged.
The same behavior observes both saddle installation and removal.

The increment at `99aa014` passed six affected existing methods and independent
C0/I0/M0 review. Programmer coverage is88 entries/91 choices, pages25/25/25/16,
out:list12 and action indices11..15. One original PNG and two Source values
per locale were added. One reobfJar passed in10s; inspection accepted157 Java8
base classes,132 common/API/entry classes,101 Java21 variants and103 matching
Source/live/JAR resources. At that checkpoint behavior/CAD/message counts were
**88/173, 36/38 and 4/16**. See [validation](nearby-vehicles-validation.md).
Game/server/multiplayer/GL/fonts/Angelica and complete Sable/Eidos remain open.

## Nearby items, living entities, players, falling blocks, animals and enemies

All six SELECTOR behaviors return EntityListWrapper and contribute complexity 1.
Optional position:Vector3 precedes optional constant radius:Number, both OFF.
Metadata defaults radius to 64 and rejects only values <= 0. Execution eagerly
copies the focal raw position, then reads position and radius once each; null or
SpellRuntimeException uses the default. Query positions outside 32, including
NaN distance, fail before the caster-world lookup. The real World/Chunk AABB
query caps only its box at 64, applies classification and caster/focal identity
exclusion, compares L1 against the original radius, then checks the candidate
against fresh focal coordinates within 32. No alive filter is added.

Animals are Animal/WaterMob excluding IMob; enemies include IMob Slime and
living includes players. EntityListWrapper preserves original references and
ID ordering. Route A uses legacy coordinates; complete Sable geometry remains
open. Rideables is implemented in the subsequent increment above; Projectiles remains open.

Task1 `2499485` and Task2/production HEAD `ba245e3` passed six distinct focused
methods. Independent task/whole reviews found new C0/I0/M0. One offline
reobfJar passed in 10s; actual inspection accepted 157 Java8 base classes,
132 common/API/entry classes, 101 Java21 variants and 102 Source/live/JAR
resource matches, preserving 7473 protected tracked files and 21 Source references.
The Programmer has 87 entries/90 choices over 25/25/25/15 pages; six original
PNGs and fourteen Source values per locale were added with old byte prefixes intact.
At that checkpoint, behavior/CAD/message counts were **87/173, 36/38 and 4/16**.
See [validation](nearby-six-validation.md) and [review](reviews/nearby-six-review.md).
Game, continuous server/multiplayer, GL/fonts and Angelica remain unaccepted.

## Closest To Point

The real operator declares required nonconstant position:Vector3 then
target:EntityListWrapper, while execution reads target then position once each.
It returns the original entity with the smallest raw-coordinate squared distance,
using Double.MAX_VALUE and strict less-than; ties retain the first wrapper entry.
Each candidate keeps Source's world access before coordinates. Empty/no-winning
lists raise nulltarget; null inputs retain their Source error timing. NaN,
infinity, finite overflow and distance exactly MAX_VALUE never win, without
rejecting other finite candidates. No eye-height, alive, caster or dimension
filter is added. Ordinary legacy Euclidean distance implements route A; complete
Sable sublevel geometry is still open.

At `d3b4fb4` and `cccd142`, six distinct focused methods passed. Independent task
and whole-increment reviews found no new findings. The sole reobfJar passed in
9s: 155 Java8 base classes, 130 common/API/entry classes, 99 Java21 variants and
96 Source/live/JAR matches. All 7468 protected tracked files and 11 Source
references stayed unchanged. The Programmer has 81 entries/84 choices over
25/25/25/9 pages, one new original PNG and three appended Source values per locale.
At that checkpoint, behavior/CAD/message counts were **81/173, 36/38 and 4/16**.
See [validation](closest-point-validation.md) and [review](reviews/closest-point-review.md).
The subsequent Nearby increment is described above; game, continuous server/multiplayer, GL/fonts
and Angelica remain unaccepted.

## Entity Motion

The real operator reads its required Entity target once and returns a new Vector3.
For a player with two START samples, it scales the difference from the penultimate
raw position by 1/0.3 and uses it only when magnitude is strictly below10. Equal10,
larger values and NaN comparisons use a copied/scaled native velocity instead.
Each target has its own history. Death clears then keeps one current sample;
dimension events and changed sample dimensions reset it. Same-owner attach
preserves history; ordinary and transfer Clone clear it. NBT/network contain no
history. This implements Motion's two-sample needs; full Eidos rewind is open.

At `3e7d953` and `8119e1f`, six distinct focused methods passed, including the
existing native reader scenario extended in place. No new fixture, loader,
server or world was added. Independent task and whole-increment reviews found
no new findings. The sole reobfJar passed in10s:155 Java8 base classes,
130 common/API/entry classes,99 Java21 variants and95 Source/live/JAR matches.
All7461 protected tracked files and14 Source references stayed unchanged.
The Programmer has80 entries/83 choices over25/25/25/8 pages, one original PNG
and two appended source values per locale. At that checkpoint, behavior/CAD/message counts
were **80/173, 36/38 and 4/16**. See [validation](entity-motion-validation.md) and
[review](reviews/entity-motion-review.md). The subsequent Closest To Point increment is described above; game,
continuous server/multiplayer, GL/fonts and Angelica remain unaccepted.

## Vector piecewise minimum and maximum

Both real operators take two required nonconstant Vector3 inputs and contribute
complexity1. They read both inputs before dereferencing, modify the actual shared
Vector3.zero x/y/z with Math.min/max and return that same object. Earlier results
change on later calls; NaN, raw signed zero, infinity and null NPE remain Source
behavior. The CAD unset-slot zero.copy() can consequently observe this global
value. These two operators are explicit exceptions to the independent results
of the original eighteen vector operators below.

At `48fc9e0` and `f423739`, thirteen distinct focused methods passed. Task2's first
GREEN exposed a shifted old numeric range; moving only the new Catalog lines to
the end preserved that assertion, then green-2 passed. Independent task and
whole-increment reviews found no new findings. The sole reobfJar passed in 10s:
155 Java8 base classes, 130 common/API/entry classes, 99 Java21 variants and 94
Source/live/JAR resource matches. All 7458 protected tracked files and eight
Source references stayed unchanged. The Programmer has 79 entries/82 choices
over 25/25/25/7 pages; each locale appends four source values and the two PNGs
match Source. At that checkpoint, behavior/CAD/message counts were
**79/173, 36/38 and 4/16**.
See [validation](vector-piecewise-validation.md) and
[review](reviews/vector-piecewise-review.md). The subsequent Entity Motion
increment is described above; game,
continuous server/multiplayer, GL/fonts and Angelica remain unaccepted.

## List selection and removal

Random Entity returns an original entity reference, raises nulltarget for an
empty wrapper before using ThreadLocalRandom, and preserves null-wrapper NPE.
Remove From List reads target then list before its null-target check. Its new
wrapper copies the container and removes only the first equals match, preserving
remaining references/order and the input, including when the target is absent.

At `dbd27bb` and `6580ef1`, thirteen distinct focused methods passed. Task1's
first GREEN had a duplicate local-name compile failure; the retained green-2
passed in 18s. Task2 passed in 29s. Independent task and increment reviews found
no new findings. The sole final reobfJar passed in 10s: 155 Java8 base classes,
130 common/API/entry classes, 99 Java21 variants and 92 Source/live/JAR resource
matches. All 7450 protected files and 16 Source references stayed unchanged.
The Programmer has 77 entries/80 choices over 25/25/25/5 pages, two original
PNGs and four appended original values per locale. Actual list/entity input
search and result types are verified. At that checkpoint, behavior/CAD/message counts were
**77/173, 36/38 and 4/16**.
See [validation](list-selection-validation.md) and
[review](reviews/list-selection-review.md). The subsequent vector-piecewise
increment is described above; game, persistent server/multiplayer, GL/fonts
and Angelica remain open.

## Six list components

Add, union, intersection, exclusion, size and indexed access now execute through
the real wrapper and compiler. Source copying, stable ID ordering, duplicates
and entity reference choices are preserved. Add retains its local optional-list
fallback; index reads number before list and truncates with intValue. Size
keeps raw Integer output under its declared Double type. Exact nulltarget and
out_of_bounds boundaries remain source compatible.

At `fa9eba7` and `842173c`, twelve distinct focused methods passed. Independent
task and whole-increment reviews found no new findings. The sole final reobfJar
passed in 10s: 155 Java8 base classes, 130 common/API/entry classes, 99 Java21
variants and 90 matching source/live/JAR resources. All 7436 protected files
and 22 Source references stayed unchanged. The Programmer has 75 entries and
78 choices over 25/25/25/3 pages; both locales append 17 source values and the
six original PNGs are packaged. Wrapper input types feed search and tooltips.
At that checkpoint, behavior/CAD/message counts were **75/173, 36/38 and 4/16**.
See [validation](list-pieces-validation.md) and
[review](reviews/list-pieces-review.md). The subsequent list-selection increment
is described above;
game, persistent server/multiplayer, GL/fonts and Angelica remain unaccepted.

## Entity position, height and health

The three real reader IDs use a required nonconstant Entity target and
complexity1. Position returns an independent raw-coordinate vector, adding
native eye height only for EntityPlayer. Height declares Double but returns
the native Float; health likewise returns the Float health/maxHealth ratio.
Null targets and nonliving health targets report nulltarget. A real MP/server
and EntityItem verify live updates, independent vectors and the existing
Number-consumption nan boundary, without adding geometry normalization.

At `0a1795c` and `0edb675`, ten distinct focused methods passed. Independent
reviews found no new findings. The sole final reobfJar passed in10s and
contains 152 Java8 base classes, 127 inspected common/API/entry classes,
97 Java21 variants and 84 source/live/JAR resource matches. All7426 protected
tracked files stayed unchanged through inspection. The Programmer has69
entries/72 choices over25/25/22 pages, original PNGs, seven added source
values per locale and the correct Entity input type/search.
At that checkpoint, behavior/CAD/message counts were **69/173, 36/38 and 4/16**.
See [validation](entity-readers-validation.md) and
[review](reviews/entity-readers-review.md). All client/modded-pose geometry,
game, persistent server/multiplayer, GL/fonts and Angelica acceptance remain
open. The later six list components are described above.

## CAD vector-memory components

`psi:selector_saved_vector` reads the real unique inventory CAD.
`psi:trick_save_vector` writes through the original ICAD/NBT path, then locks
the slot for that cast. Both preserve source parameters and metadata.
Locks survive Delay, repeated writes to a locked slot skip after parameter
reads, and locked reads fail before CAD lookup. A fresh cast gets new locks.
The Programmer exposes the actual entries, original PNGs and six additional
source text values per locale.

At `f8c2698` and `62fc1e8`, ten distinct focused methods passed with no
failures/errors/skips. A real paid cast asserts energy1000→875 and events1/1,
then END lockedmemory after removing its CAD. Same compiled/input new casts
store 2A/3A, preserve read/write copies and native NBT, and failed bounds writes
leave their slot unlocked. Independent reviews found no new code findings.
One final reobfJar at `62fc1e8` passed in 10s: 150 Java8 base classes,
125 inspected common/API/entry classes, 95 Java21 variants and 81 matching
resources. All 7416 protected tracked files stayed unchanged through inspection.
The catalog has 66 entries/69 choices over 25/25/19 pages.
At that checkpoint, behavior/CAD/message counts were **66/173, 36/38 and 4/16**.
See [validation](memory-validation.md) and [review](reviews/memory-review.md).
The later entity readers are described above; actual game/GL/Angelica acceptance
remains open.

## Error Catcher

The compiler preselects handlers in source order, then validates only reachable
winners' fallbacks, dynamic types and handled-target dependency loops.
Recovery applies only to the current action's SpellRuntimeException and copies
the same session's raw fallback result; Void targets do not read a replacement.
Unchecked exceptions and downstream nonfinite consumption retain their errors.
Real registered END events preserve the original handler and result storage
even after direct reassignment of the public compiled-spell field.

At `cefb56e` and `5863fe0`, nine distinct focused methods passed with no
failures/errors/skips. Independent task and whole-increment reviews had no
new findings. One final reobfJar at `5863fe0` passed in 10s. The actual JAR has
146 Java8 base classes, 121 inspected common/API/entry classes, 91 Java21
multi-release implementations and 79 matching source/live/JAR resources.
All 7408 protected tracked files stayed unchanged. A mistaken multi-release
byte-freeze in the inspector was corrected and the same artifact accepted.
The catalog has 64 entries/67 choices over 25/25/17 pages, with original
Error Catcher PNG and three added source values per locale.
At that checkpoint, behavior/CAD/message counts were **64/173, 36/38 and 4/16**.
See [validation](error-catch-validation.md) and
[review](reviews/error-catch-review.md). CAD memory components are described
above; actual game/GL/Angelica acceptance remains open.

## Execution controls and integer random

Error Suppressor contributes only the suppression flag: runtime failures still
terminate the session. Die reads a real double and stops strictly inside
(-1,1); endpoints continue. Evaluate does not read its parameter because the
compiler has already executed its dependency. Random reads max before min,
uses source int truncation/wrap and catches only the minimum parameter read
for its default-zero behavior.

The four real Programmer entries use original PNGs and ten added source values
per locale. Connectors/cross and the suppressor use their source special sorting
strings; other entries translate their names during comparison. Target stable
insertion is retained; source runtime registry/event tie order is unverified.
The catalog has 63 entries/66 choices over 25/25/16 pages.

At `50e0a86` and `054e143`, four classes' eight distinct focused methods passed
with no failures/errors/skips. Native paid CAD casts resume through registered
END events, stop after the preceding debug marker, and suppress errors without
continuing or repaying. Independent task and whole-increment reviews found no
new findings. One final reobfJar at `054e143` passed in 10s; actual inspection
confirmed 142 Java8 base classes, 117 common/API/entry classes, 78 matching
resources and 294 unchanged protected files.
See [validation](execution-control-validation.md) and
[review](reviews/execution-control-review.md).
At the execution-control checkpoint, behavior/CAD/message counts were
**63/173, 36/38 and 4/16**.
Die client prediction was still open at that checkpoint and is implemented in
the additive-motion increment above; actual game/GL/Angelica acceptance remains open.

## Wrapper and delayed continuation

Pure compile-time values now provide Wrapper/Delay bounds without running
spell actions. Wrapper retains distinct compile/runtime reads; Delay uses its
actual runtime int duration. Independent cast sessions preserve completed
results and remaining actions across real FML server END events. Continuation
retains the original graph and error policy without repeating casting payment
or events; terminal/cancelled work does not restart.

At `bf965fa`, `2dbeabe` and `7be5530`, eight distinct focused methods passed.
Independent task and complete-increment reviews found no new findings.
The controller's single final reobfJar passed with 138 Java8 base classes,
113 inspected common/API/entry classes and 74 matching source/live/JAR
resources. Both locales preserve old bytes and append seven source values;
283 protected files and 16 final GREEN Java hashes match. The catalog has
59 entries/62 choices over 25/25/12 pages.
See [validation](wrapper-delay-validation.md) and
[review](reviews/wrapper-delay-review.md). Actual game/GL/Angelica acceptance
and inherited observations remain open. At the Wrapper/Delay checkpoint,
behavior/CAD/message counts were **59/173, 36/38 and 4/16**.

## Numeric spell components

Twenty-four scalar/trigonometric operators and Pi/E/Tau execute through the
actual NBT compiler/runtime. Source divisor/root/log/Gamma edge cases and
deferred nonfinite consumption are retained. At this checkpoint the Programmer exposed all 57
behaviors with original icons and text; four connector presets produce
60 choices over three pages. Number search and tooltip classification now
recognize Number parameters.

At `380af2a`/`8c77b96`, six distinct focused tests passed, including four new
tests and two updated existing tests. Independent task and complete-increment
reviews found no Critical/Important issues. The single final reobfJar passed;
131 base classes are Java8, all 72 resource hashes match source/live/JAR,
both locales preserve old bytes and append 61 source values, and all 259
protected files remain unchanged. See [numeric validation](number-spell-pieces-validation.md)
and [review](reviews/number-spell-pieces-review.md).
The subsequent increment above supplies compile-time evaluation, Wrapper and
actual Delay continuation.
Game/GL/Angelica acceptance and inherited observations remain open.
At the numeric checkpoint, behavior/CAD/message counts were **57/173, 36/38 and 4/16**.

## Programmer projection

The native TESR reads enabled tiles' authoritative spell copies and reuses the
shared Angelica renderer. Four source facings, normal/magipsi animation, panel
and text transforms, world/fullbright lighting and independent native/Angelica
brightness restoration are implemented. Client time follows source tick/render
events. Real tile bounds use the current font, translated label and spell name.

At `30fec14`, one new native bounds test passed after its original RED; the
controller verified the source/XML evidence and one final reobfJar. The JAR has
127 Java8 base classes; all 45 existing model/image resource hashes match.
Independent task and whole-increment reviews have no Critical/Important issues.
Actual GL/backend/animation/font/reload/frustum acceptance remains open, as do
the inherited build notices and Chinese automatic-name spacing Minor.
See [projection validation](programmer-tesr-validation.md) and
[review](reviews/programmer-tesr-review.md). At that checkpoint, counts were
**30/173, 36/38 and 4/16**.

## Programmer world and item models

Locked GTNHLib consumes the six-part/28-face source model and eight
facing/enabled variants. Seven textures and two animation mcmeta files retain
source bytes; independent item defaults select the inactive model.
The local root pack metadata satisfies the fixed JAR blockstate format gate.

At `9ef8464`, production compilation and final reobfJar passed. All thirteen
source/live/JAR resource hashes match; 125 base classes remain Java8.
Independent task and whole-increment reviews passed with no findings.
No new tests or actual model/animation/reload/backend observations are claimed.
The later projection increment supplies TESR source; actual world/item and
projection visuals remain open.
See [model validation](programmer-block-model-validation.md) and
[review](reviews/programmer-block-model-review.md).

## Programmer screen and shared renderer

Ordinary client activation opens a real guarded GuiScreen through the proxy.
The accepted session/editor remain responsible for identity checks, independent
history and validated replacements; actual sends check current identity again.
The screen supplies focused text/number input, editing/transforms, NBT
import/export, compiler/CAD feedback, help and the real 33-choice search panel.
Grid and previews consume the same Angelica renderer and source-backed layout.
All 32 migrated PNGs retain source bytes; each locale has 155 required keys.

At `c9ea0f5` and `75a6215`, the two new focused data scenarios each passed.
Final reobfJar passed with 125 Java8 base classes. Independent task and complete
increment reviews passed without Critical/Important findings. The actual client
launch failed at downloadAssetManifest's onlyIf predicate before a game window;
its inner cause was not shown. GUI/GL, fonts/scale/clipboard and multiplayer
remain unaccepted; Chinese automatic Trick naming has a documented source
spacing mismatch. Model and projection source are covered above; tutorial,
sharing and actual model/projection visual acceptance remain open.
See [screen validation](programmer-screen-validation.md) and
[review](reviews/programmer-screen-review.md).

## Programmer client sessions and catalog

Complete S35 parsing publishes immutable runtime provenance; disk loading and
tile cleanup cannot provide editing authority. A session binds to the current
connection/world/player/tile identity, keeps its independent draft when owner
permissions change, and becomes permanently invalid after identity loss.
Each edit and independent message construction rechecks current conditions.
At this checkpoint the catalog resolved 30 actual behaviors and supplemented
their real ordered parameters with source display metadata. Four connector
presets yielded 33 later panel choices; coverage was **30/173, 36/38 and 4/16**.

At `966ab61`, seven focused tests passed. At `0abec5e`, three focused tests and
runtime packaging passed, with two editor tests overlapping. The actual JAR
contains 114 Java8 base classes. Only three top-level tests were added; the
preceding 235-test acceptance was retained. This increment provides no screen,
message sending, PNG migration or GL acceptance.
Both task reviews and the whole increment review through `ec69229` passed without
Critical/Important findings; see [the review record](reviews/programmer-client-data-review.md).
See [client-data validation](programmer-client-data-validation.md).

## Independent Programmer drafts

Renaming and piece edits preserve document extensions. The local draft validates
complete NBT before replacement, returns independent snapshots, and supports
25 undo steps and redo without changing UUIDs. Source numeric input rules are
implemented independently of Minecraft or GL. Two new behavior tests exercise
actual NBT, transforms and compiler output.

At `e861a41`, **24 focused tests** and runtime packaging passed; the JAR contains
106 Java8 base classes. Independent task and increment integration review passed
without Critical/Important findings. The prior 235-test server run remains its
own checkpoint; it was not repeated here. At that checkpoint the core had no
screen or client session integration. The subsequent client-data increment above
adds the session. Coverage at the draft-core checkpoint was **30/173, 36/38 and 4/16**.
See [editor validation](programmer-editor-validation.md).

## Programmer server

Native metadata preserves four facings and the enabled bit; comparator output
is 2 for compilable spells, 1 for nonempty uncompiled spells and 0 for empty.
Persistence and S35 snapshots preserve independent documents and the owner lock.
Only snapshots carry the live tile UUID; disk reload/replacement gets a new
instance identity. Loaded-target, world, life, distance and owner checks protect
writes.

Real ItemInWorldManager paths reach ordinary and sneaking bullet/CAD programming
and drive import/export. Compilation precedes a fresh spell UUID and the real
void acceptor; normal return means delegation completed. CAD programming retains
other sockets and its existing ten-tick cooldown. Source sounds and translated
owner rejection are preserved.

SERVER discriminator 3 validates independent document payloads; its handler
only queues. END checks the current connection/player, dimension, bounds,
loaded tile, live UUID and permissions before changing state. Failed decoding
clears old payloads; server stop clears pending edits.

The November 11, 2026 controller build at `7968d49` passed **235 tests / 38
suites**, retaining all previous 228 tests. The JAR has 104 Java8 base classes;
all 64 native fixture classes are also Java8. All three task reviews and the November 11,
2026 overall stage review passed without Critical/Important findings. The
message-count documentation Minor is corrected; two inherited environment Minor
findings remain deferred. See the [review record](reviews/programmer-server-review.md).
Coverage at the Programmer server checkpoint was **30/173, 36/38 and 4/16**.
At that checkpoint GUI/model/TESR, watcher broadcast and launched client/server
acceptance were open. The later screen increment supplies the GUI source;
actual game and multiplayer acceptance remain open.
See [Programmer server validation](programmer-server-validation.md).

## CAD casting and programming

Spell metadata retains raw integer stats and separate double multipliers.
Reads truncate, while CAD admission rounds up and compares complexity, potency,
projection and bandwidth; `-1` CAD limits are unlimited. Costs follow source
efficiency/container branches and then subtract reservoir.

The server validates the unique inventory CAD and selected spell, compiles it,
checks metadata and posts cancellable `PreSpellCastEvent`. Event replacements
of spell/context and cost/cooldown/sound are read before payment. The accepted
energy runtime pays before ordinary-bullet execution and `SpellCastEvent`;
known runtime errors retain payment, with suppression controlling chat feedback.
Cancellation and rejected casts do not pay or execute. FakePlayer/name guards,
owner synchronization, source shooting audio and red translated feedback are
implemented.

A stack-bound CAD spell acceptor delegates programming to the selected bullet
copy and commits that slot only after encoding succeeds. It requires sneaking
at the future Programmer boundary and remains a noncontainer with no own spell.
Successful writes start ten transient ticks that block right-click casting;
only server END ticks decrement them. The cooldown is neither persisted nor
cloned.

The controller's November 5, 2026 offline test/build at `a1fc423` passed
**228 tests / 35 suites**, retaining the original 219 tests. All three task
reviews passed. Stage-wide review's missing readable non-finite feedback was
fixed at `674bfd5`; three focused tests, runtime packaging and directed review
passed on November 11, 2026, with no unresolved Critical/Important issue.
The actual artifact has 95 Java8 base classes and 60 Java8 native fixture classes.
At the CAD casting checkpoint, this stage added no spell behavior, CAD definition
or custom network message: coverage was **30/173, 36/38 and 3/16**. See
[CAD casting validation](cad-casting-validation.md).

## Spell items and CAD magazines

`psi:spell_bullet` and `psi:spell_drive` use the existing spell document codec
under native stack key `spell`. Writes encode before changing inventory state.
Ordinary bullets split one programmed item into inventory or the native Forge
drop path; drives remain storage items and cannot be admitted as CAD bullets.
Both items implement spell naming, rarity, static icons and sneaking clear.

`ISocketable.socketable(cad)` reads live socket stats and persists twelve
independent `bulletN` compounds plus the unnormalized `selectedSlot` integer.
Inputs and outputs are copied explicitly because native ItemStack NBT methods
share tags. Smaller socket components hide excess slots while retaining their
saved bullets. Admission checks are separate from the low-level storage setter.
The native round-trip fixture reloads a CAD, retrieves its selected spell and
executes it through the existing compiler with literal output `4.0`.

Programmer upload/download is described above; special bullets and active
bullet textures remain integration work. CAD casting, costs and cooldown are described
above. Current common component coverage
is **129/173**, physical CAD components **38/38** (36 static definitions), messages **6/16**.
See [spell item/magazine validation](spell-items-magazine-validation.md).

## Isolated spell components

| Stable component ID | Isolated common behavior | Game/client integration still absent |
| --- | --- | --- |
| `psi:constant_number` | Reads `constantValue`; empty/missing, over five characters or failed parsing returns Double zero; parses other values with `Double.parseDouble`. Nonfinite Numbers fail at parameter consumption. | Launched-game number input and rendering acceptance |
| `psi:operator_sum` | Required Number inputs 1/2, optional input 3 defaults to zero; returns Double; contributes complexity 1. | Progression/unlock and launched-game acceptance |
| `psi:trick_debug` | Required Any target, optional Number label; uses `String.valueOf(target)`, source int-range label condition and `[label] target`; injected debug sink and native casting chat; no metadata contribution. | AQUA/reset label styles and launched-game acceptance |
| `psi:connector` | Required Any target (`psi.spellparam.target`, historic `_target`); redirects lookup to that side; no metadata contribution or execution action. | Progression/unlock and launched-game connector rendering |
| `psi:cross_connector` | Required distinct from1/to1/from2/to2 sides; an incoming lookup opposite to to1 follows from1, opposite to to2 follows from2, otherwise OFF; contributes complexity 1 once when reached; no execution action. | Progression/unlock and launched-game channel rendering |

`BasicSpellPieces.registry()` creates a fresh registry containing these five
behaviors, the eighteen original vector operators below and two piecewise
vector operators above, seven context selectors and the
27 numeric behaviors, Wrapper/Delay and the four execution-control behaviors
described above, plus Error Catcher, two CAD-memory components and three
entity readers, Entity Motion, six list components, random entity/list removal
and Closest To Point/Line, Entity Look/Axial Look, eight Nearby selectors,
all thirteen potion tricks, Add Motion/Mass Add Motion, Blink/Mass Blink,
Mass Exodus, Ignite, Smelt Item, Overgrow, Till, Explode, Smelt Block, Break Block,
Break In Sequence, Smelt Block Sequence, Till Sequence, Place Block, Place In Sequence,
Switch Target Slot, Change Slot, Item Presence, Item Count, Conjure Block, Conjure Light
and Conjure Block Sequence (129 of 173).
Historic underscore aliases follow existing registry normalization.
Other component IDs remain unknown to compilation; the document codec continues to
preserve their data without supplying placeholder behavior.

The seven parameterless context selectors each contribute complexity 1 and no
other metadata. `selector_caster` returns the invocation `EntityPlayer`;
`selector_focal_point` returns its declared `Entity`; `selector_loopcast_index`
returns the signed index as `Double`; and `selector_sneak_status` returns `0` when
sneaking and `1` otherwise. `selector_time` reads the unique CAD time and raises
`psi.spellerror.nocad` for no unique CAD. `selector_caster_energy` reads current
IEEP `availablePsi`. `selector_caster_battery` reads the unique CAD's live
`OVERFLOW` stat and returns zero without one. They read explicit per-invocation
inputs and live native state without caching or mutation. See
[cast selector validation](cast-selectors-validation.md).

The controller's October 31, 2026 clean/full build at `0ead755` executed all
213 tests successfully. Artifact audits retain all 204 previous tests, 36 CAD
resources and 64 reference hashes; all 81 base runtime classes and 44 native
fixture classes are Java8. Whole-stage review passed with no Critical/Important
findings. Original evidence and hash manifests are in `docs/reviews/cast-selectors`;
the validation document records the precise environment and remaining boundaries.

The original eighteen operators below are isolated common behaviors, with kind OPERATOR and
complexity 1. Vector results use `Vector3`; magnitude, coordinate extraction and
dot product return `Double`. Names below abbreviate `psi.spellparam.` and IDs
abbreviate `psi:operator_`. Every parameter accepts nonconstant expressions;
only the parameters marked optional can be OFF.

| ID suffix | Parameters and types | Implemented result |
| --- | --- | --- |
| `vector_construct` | optional x/y/z: Number | Fresh vector; OFF coordinates default to zero |
| `vector_sum` | vector1/vector2: Vector3; optional vector3: Vector3 | Sum including enabled third vector |
| `vector_subtract` | vector1/vector2: Vector3; optional vector3: Vector3 | Ordered subtraction including enabled third vector |
| `vector_multiply` | vector1: Vector3; number2: Number | Scalar multiplication |
| `vector_divide` | vector1: Vector3; number2: Number | Reciprocal multiplication; both signed zeros raise `psi.spellerror.dividebyzero` |
| `vector_cross_product` | vector1/vector2: Vector3 | Ordered cross product |
| `vector_normalize` | target: Vector3 | Normalization; zero stays zero |
| `vector_negate` | target: Vector3 | Coordinate negation |
| `vector_magnitude` | target: Vector3 | Magnitude |
| `vector_extract_x` / `vector_extract_y` / `vector_extract_z` | target: Vector3 | Requested coordinate |
| `vector_project` | vector1/vector2: Vector3 | Projection onto vector2; zero axis gives zero |
| `vector_dot_product` | vector1/vector2: Vector3 | Source dot product, including its narrow rounding clamp |
| `vector_rotate` | vector/axis: Vector3; angle: Number | Radians with a normalized independent axis |
| `vector_absolute` | vector: Vector3 | Absolute coordinates |
| `vector_extract_sign` | target: Vector3 | Coordinate signs |
| `planar_normal_vector` | vector1: Vector3 | Coordinate cycle `(z,x,y)` |

The real codec/compiler/execution tests use Number and constructor inputs,
including Debug output `Vector[2, -3, 6]`. They cover all declared parameter
types, required OFF errors, enabled empty inputs, optional defaults, metadata,
legacy aliases, repeated execution and independent result/input objects.
These behaviors can run through ordinary-bullet casting. The screen source is
implemented; unlock rules and launched-game acceptance remain open.
All three tasks passed independent review. Whole-stage review's SERVER tick
coverage gap was repaired with a real EntityPlayerMP and explicit native event
side/phase assertions; targeted re-review accepted the repair. The final repeated
clean/full at `109276b` executed 204 tests in 27 suites without failures/errors/
skips. There are no open Critical/Important findings; two nonblocking output
maintenance Minor findings remain deferred. Text evidence is archived with
verified Git blobs and unique binaries retained locally. See
[vector/CAD validation](vector-cad-validation.md) for artifact checks, the original
failed coverage evidence and the limits of automated fixture acceptance.

The original eighteen operators copy or allocate their mutable vector results;
the two piecewise operators above instead return the shared Vector3.zero.
There is no global
finite-vector validation: finite arithmetic can produce vector infinity or NaN,
and a finite coordinate can still be extracted from such a vector. Nonfinite
Number results fail with `psi.spellerror.nan` when consumed downstream.
Vector string formatting retains the source's nonfinite `NumberFormatException`.
`Vector3.zero` remains mutable; source signed-zero/NaN equality and hash behavior
is preserved, so vectors must not be used as hash keys.

The real codec-round-tripped fixture uses Debug (4,4), Sum (5,4), and Number values
1.5 at (5,3), 2.5 at (6,4). It produces `4.0`, complexity 1, bandwidth 3, potency,
cost and projection 0. Tests also cover the enabled third sum input, missing/invalid/
overlong constants, NaN and overflow infinity (`1e309`), five-character limits,
negative zero, decimal and out-of-int-range labels, required inputs, repeated
execution, independent result/stop state and compiler document copies.

Redirect lookup validates all parameters of every reached connector before remapping,
including unused cross channels. A required OFF side reports `psi.spellerror.unsetparam`
at the connector; enabled lookup ending at an empty/outside cell or a cross channel
without a matching output reports `psi.spellerror.nullparam` at the consumer. Duplicate
enabled cross sides report `psi.spellerror.samesideparams` at the connector. Redirection
visits are tracked by both cell and incoming direction, so a legitimate second channel
on the same walk is accepted, but a repeated pair reports `psi.spellerror.loop` without
coordinates, matching source grid errors. Cross complexity counts once across repeated
walks, parameters and entries. Executable dependencies retain the existing HashSet
traversal and shared Action move rules; only the final resolved component is executed.
Codec-round-tripped connector tests cover four directions, both cross channels in four
orientations, literal outputs, direct/double lookup, real Sum inputs, parameter aliases,
empty targets, loops, validation precedence, evaluation types and metadata deduplication.

## Isolated player energy

PlayerPsiState preserves original player NBT defaults, anchors and unknown
extensions, with deep copies and the source custom-data initialization distinction.
PsiRegeneration matches source allocation, configurable rate/order/limits,
overflow healing and cooldown modifier sequencing. PsiEnergyDeduction returns
immutable payment/overflow results and mutates player energy/cooldown/overflow;
the test battery changes a real numeric balance. The source damage formula and
infinite-CAD/shatter branches are implemented. Each task passed independent review;
the overall energy review and final regression re-review passed. The final full
offline build executed 135 tests with zero failures/errors/skips. Validation is recorded in
[energy validation](energy-validation.md).

Real IExtendedEntityProperties storage, mutable customData, watched 5000/25
attributes and preInit construction/Clone registration now pass independent task
and overall review. Actual engine death copies (both keepInventory settings) and
shared dimension transfer/rebinding are covered by real Forge fixtures. The final
build ran 145 tests with no failures/errors/skips; see
[player binding validation](player-binding-validation.md).

Real CAD ItemStacks now have identity slots, legacy component reads, source battery
behavior and a real Forge stat/default-creative/addon event chain. All 36 static
definitions/component items are registered and original resource bytes are retained.
Both tasks and the overall CAD review passed; the final build from absent production
outputs ran 154 tests with zero failures/errors/skips and 50 Java8 runtime base classes.
See [CAD validation](cad-validation.md) for actual evidence and TDD process boundaries.
At that earlier CAD checkpoint Rainbow/Psi were unregistered; both are now implemented
as described above, bringing physical components to38 while retaining36 static definitions.
Special bullet behaviors remain integration gates; CAD costs and casting are
described above. Ordinary
bullet storage and CAD sockets are described above. Time and vector memory now
have real ItemStack/NBT and ordered native tick fixture coverage; see
[vector/CAD validation](vector-cad-validation.md).
No game, client, dedicated-server, multiplayer or rendering verification follows
from these isolated calculations. Current common component coverage is 129 of 173.

## Player energy runtime and synchronization

Unique CAD selection scans the complete native inventory and returns the actual
stack only when unambiguous. A real cancellable Forge regeneration event applies
source ordering to player energy/cooldown and CAD batteries. Native overload
damage occurs after payment and before marking overflow, synchronization and
server snapshot saving; listener changes are read live.

Three client messages on channel psi implement full state, deduction and
overflow; the server Programmer edit message above brings total coverage to
4 of 16. Actual registered codecs/handlers, native owner
channels and real FML lifecycle/tick events are tested. Client network handlers
snapshot into a connection FIFO; START ticks apply it, first-login data waits for
the player, and stale handlers cannot erase new-connection messages. Source
energy interpolation and 20-tick deduction animation state are nonpersistent.

All three task reviews and the overall review passed without Critical/Important
findings. The clean full build ran 172 tests in 20 suites with no failures/errors/
skips, retaining all prior cases. All69 base classes are Java8; 36 resources retain
their source byte hashes. See [energy runtime validation](energy-runtime-validation.md).
The precise post-reduction/pre-absorption incoming-damage hook is installed and
covered through transformed native player methods, both config registration
orders, real armor/hurt events, native owner packets and nested overload.
See [damage hook validation](damage-hook-validation.md); launched-game acceptance remains open.
Actual client singleton ticking, game/server launch, reconnect/multiplayer and
Angelica rendering still require launched-game acceptance.

## Remaining acceptance

The final acceptance scope remains all **173 components and all current content**.
The 129 common behaviors do not establish a complete port. The remaining 44
components, world mutation adapters, other prediction-enabled tricks, extended error handlers,
outer loop casting, entity/list behaviors, permissions and live config/unlock adapters
remain open. Real Delay continuation is implemented as described above.
There has been no client or dedicated-server launch verification for this chain.

The compiler currently hashes raw document NBT with coordinates, while source
`SpellPiece.hashCode()` is `Objects.hash(x, y, toNBT())`, using coordinates and
canonical NBT only, with no class factor. Source `SpellPiece.equals()` separately
requires the same class, coordinates and canonical NBT. Both use HashSet dependency
traversal. Full-content acceptance must verify sibling action ordering and observable
execution when aliases/extension tags cause raw and canonical hashes to differ,
using all real component behaviors. The independent sibling dependency tests prove
that both siblings precede the consumer; complete permutation parity is deferred.

Programmer/server packet adapters pass untrusted NBT through the real
`SpellDocumentCodec` structural and direction validation before compilation, while
preserving unknown component data and root/entry extensions. Publicly constructed
`PieceDocument` instances do not imply Codec validation. See
[compiler validation](compiler-validation.md) for the evidence and remaining gates.
