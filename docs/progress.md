# Backport progress

## Current working tree update (2026-11-12)

The active working tree now contains **173/173** registered source spell behaviors
(100%): raycast operators, movable/collapsing block tricks, cast-context selectors,
nearby selectors, elemental tricks, block-property operators, performance/time
selectors, legacy sound/control tricks, CAD socket tricks, and spell-circle
conjuration. CAD physical coverage is **38/38**; the network layer has **16/16**
messages, and the legacy block/entity inventory is registered. The latest JDK 25
`compileJava compileTestJava` build passed after the final increment, and focused
catalog, auxiliary-network, and base-registry tests passed as well. Full game
launch, Angelica rendering, multiplayer, remaining resources/recipes, and
block/entity acceptance remain open.

The full approved target remains the Psi 110 content baseline in
`approved-design.md` and `source-inventory.json`.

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

Place Block, Place In Sequence and Switch Target Slot now use native placement
callbacks and per-cast target-slot state, including real Delay continuation.
Coverage at that checkpoint was **123/173 common behaviors, 36/38 CAD components, 6/16 messages**;
Programmer has 123 entries/126 choices over 25/25/25/25/25/1 pages. Five distinct
focused methods ultimately passed; only failing methods were rerun. Production
5a9e887 was packaged once in 10s: 194 Java8 base classes, 164 common/API/entry
classes, 131 Java21 variants and 138 original resource matches. See
[validation](placement-validation.md). Full game/multiplayer/Angelica acceptance
and the complete port remain open.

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

Add Motion and Mass Add Motion now include actual CAD client prediction and
server-authoritative motion synchronization. At that checkpoint coverage was **106/173 common behaviors,
36/38 CAD components and 5/16 messages**; Programmer exposes 106 entries/109 choices
across 25/25/25/25/9 pages. The safe prediction prefix preserves Die, Save Vector and
catcher behavior and stops before unsupported tricks. Server world-END batching,
owner/observer packets, velocity priority and the native flight-counter accessor
passed both existing Mixin startup orders.
Eleven distinct targeted methods passed: initial 8/10, the two failed local fixture
setups corrected and rerun, then manifest-first passed. No full regression suite,
new native entry, shared fixture or build/dependency change. Independent reviews
found C0/I0/M0. One reobfJar at 320c763 passed in 10s; actual inspection accepted
170 Java8 classes, 142 common/API/entry classes, 110 Java21 variants and 121 matching
Source resources. See [validation](add-motion-validation.md).
Full game/client/render initialization and Angelica acceptance remain open.

The complete thirteen-effect potion group brought common behavior coverage to
**104/173** and Programmer coverage to 104 entries/107 choices over five pages
(25/25/25/25/7). Shared execution preserves source arithmetic, immunity,
range and native effect merging. Each effect passed real CAD payment,
native effect state and S1D synchronization/removal checks.
Eight affected methods passed across the initial six passes and a two-method
metadata fix rerun; independent reviews found C0/I0/M0.
One reobfJar at d18ec33 passed in 11s. Actual inspection accepted 160 Java8
base classes, 135 common/API/entry classes, 103 Java21 variants and 119 matching
Source resources. No new fixture, loader, bootstrap or native test entry.
See [validation](potion-tricks-validation.md). Additive motion was the next
increment; game/Angelica acceptance and full-mod parity remained open.

Entity Look and Entity Axial Look brought actual common behavior coverage to
**91/173**, with 91 Programmer entries/94 choices over 25/25/25/19 pages.
Both preserve modern direction semantics through the existing client/server
proxies; six native projectile/falling-block families retain raw motion.
One focused resource test was added, with existing contract/native/panel methods
extended in place. All six affected methods passed across the initial run and
one resource-only correction rerun; independent reviews found C0/I0/M0.
The sole reobfJar at e3b2219 passed in 10s. Actual inspection accepted 157 Java8
base classes, 132 common/API/entry classes, 101 Java21 variants and 106 matching
Source resources. No shared fixture, build or dependency changes.
See [validation](entity-look-validation.md). Full Psi projectile entities and
launched-game/Angelica acceptance remain open.

Closest To Line brought actual common behavior coverage to **89/173**,
with 89 Programmer entries/92 choices over 25/25/25/17 pages. It preserves
finite-segment clipping, nonzero endpoint validation, exact-point fallback,
short-vector normalization and first-reference ties. Seven affected methods
passed in 35s; independent specification/quality review found C0/I0/M0.
The sole reobfJar at 93859ae passed in 11s; actual inspection accepted
157 Java8 base classes, 132 common/API/entry classes, 101 Java21 variants
and 104 matching Source resources. Two focused test methods were added;
the existing native fixture was reused.
See [validation](closest-line-validation.md). Entity Look/Axial Look are recorded above;
launched-game and Angelica acceptance remain open.

Nearby Rideables brought actual common behavior coverage to **88/173**, with
88 Programmer entries/91 choices over 25/25/25/16 pages. Ordinary minecarts,
boats and currently saddled horses/pigs use the existing Nearby query.
Other minecart types are excluded; saddle changes take effect immediately.
Six affected existing methods passed in 23s; independent review found C0/I0/M0.
The sole reobfJar at `99aa014` passed in 10s. Actual inspection accepted
157 Java8 base classes,132 common/API/entry classes,101 Java21 variants and
103 Source/live/JAR matches. No new test method or fixture was added.
See [validation](nearby-vehicles-validation.md). The line increment is recorded above;
Projectiles awaits the real Psi projectile hierarchy. Game/GL/Angelica remain open.

The six Nearby selectors brought actual common behavior coverage to **87/173**,
with 87 Programmer entries/90 choices over 25/25/25/15 pages. Items, living
entities, players, falling blocks, animals and enemies share source optional
parameters, live raw-coordinate checks and the real legacy World/Chunk query.
Radius defaults to 64; only the AABB is capped at 64, while L1 filtering uses
the original radius and candidates remain within 32 of the focal point.
Six distinct focused methods passed; independent task/whole reviews found
no new findings. The sole reobfJar at `ba245e3` passed in 10s; inspection
accepted 157 Java8 base classes, 132 common/API/entry classes, 101 Java21
variants and 102 matching Source resources. All 7473 protected tracked files
and 21 Source references stayed unchanged through inspection.
See [validation](nearby-six-validation.md) and [review](reviews/nearby-six-review.md).
The subsequent Rideables increment is described above; Projectiles needs the real Psi projectile hierarchy.
Actual game/GL/Angelica acceptance and inherited observations remain open.

The Closest To Point increment brought actual common behavior coverage to **81/173**,
with 81 Programmer entries/84 choices over 25/25/25/9 pages. The operator reads
list then position, returns an original entity reference and preserves strict
less-than selection, first ties, raw coordinates and invalid-distance handling.
Route A uses ordinary legacy Euclidean distance; complete Sable sublevel geometry
remains open. Six distinct focused methods passed and independent task/overall
reviews found no new findings. The sole reobfJar at `cccd142` passed in 9s;
inspection accepted 155 Java8 base classes, 130 common/API/entry classes,
99 Java21 variants and 96 matching Source resources. All 7468 protected tracked
files and 11 Source references stayed unchanged through inspection.
See [validation](closest-point-validation.md) and [review](reviews/closest-point-review.md).
The subsequent Nearby increment is described above; game/GL/Angelica
acceptance and inherited observations remain open.

The Entity Motion increment brings actual common behavior coverage to **80/173**,
with 80 Programmer entries/83 choices over 25/25/25/8 pages. Each target player
owns two nonpersistent START position samples; Motion uses the penultimate
sample only below the source magnitude threshold and otherwise copies native
velocity. Death, dimension changes and both Clone paths clear history while
same-owner attach preserves it. Full Eidos rewind remains separate work.
Six distinct focused methods passed; independent task and whole-increment
reviews found no new findings. The sole reobfJar at `8119e1f` passed in 10s;
inspection accepted 155 Java8 base classes, 130 common/API/entry classes,
99 Java21 variants and 95 matching source resources. All 7461 protected tracked
files and 14 Source references stayed unchanged through inspection.
See [validation](entity-motion-validation.md) and [review](reviews/entity-motion-review.md).
The subsequent Closest To Point increment is described above; actual
game/GL/Angelica acceptance and inherited observations remain open.

The vector-piecewise increment brings actual common behavior coverage to **79/173**,
with 79 Programmer entries/82 choices over 25/25/25/7 pages. Minimum and maximum
read both inputs before using Math.min/max on the shared Vector3.zero object;
subsequent calls update earlier result references, matching Source. Thirteen
distinct focused methods passed. Task2's first GREEN failed because insertion
shifted an existing numeric range; moving only the two Catalog lines to the
end preserved the old assertion and green-2 passed. Both attempts are retained.
Independent task and whole-increment reviews found no new findings. The sole
reobfJar at `f423739` passed in 10s; inspection accepted 155 Java8 base classes,
130 common/API/entry classes, 99 Java21 variants and 94 matching source resources.
All 7458 protected tracked files and eight Source references stayed unchanged.
See [validation](vector-piecewise-validation.md) and
[review](reviews/vector-piecewise-review.md). The subsequent Entity Motion
increment is described above; actual
game/GL/Angelica acceptance and inherited observations remain open.

The list-selection increment brings actual common behavior coverage to **77/173**,
with 77 Programmer entries/80 choices over 25/25/25/5 pages. Random Entity
returns an original reference and rejects empty lists before drawing an index.
Remove From List reads both inputs before checking its target and copies the
container, removing only its first equal entity. Thirteen distinct focused
methods passed; independent task and whole-increment reviews found no new
findings. The sole reobfJar at `6580ef1` passed in 10s; inspection accepted
155 Java8 base classes, 130 common/API/entry classes, 99 Java21 variants and
92 matching source resources. All 7450 protected files and 16 Source references
stayed unchanged through inspection. The first Task1 GREEN compile failure
and the successful green-2 evidence are both preserved.
See [validation](list-selection-validation.md) and
[review](reviews/list-selection-review.md). The subsequent vector-piecewise
increment is described above; actual game/GL/Angelica acceptance and inherited
observations remain open.

The six list components bring actual common behavior coverage to **75/173**,
with 75 Programmer entries/78 choices over 25/25/25/3 pages. The new wrapper
preserves source copying, duplicate entries, ID ordering and reference choices;
add, union, intersection, exclusion, size and indexed access use real compiler
execution. List type display drives actual search and parameter tooltips.
Twelve distinct focused methods passed. Independent task and whole-increment
reviews found no new findings. The sole reobfJar at `842173c` passed in 10s;
inspection accepted 155 Java8 base classes, 130 common/API/entry classes,
99 Java21 variants and 90 matching source resources. All 7436 protected files
and 22 Source references stayed unchanged through artifact inspection.
See [validation](list-pieces-validation.md) and
[review](reviews/list-pieces-review.md). The subsequent list-selection increment
is described above;
actual game/GL/Angelica acceptance and inherited observations remain open.

The three entity readers bring actual common behavior coverage to **69/173**,
with 69 Programmer entries/72 choices over 25/25/22 pages. Position copies raw
coordinates and adds native eye height only for players; height and health
preserve the source's raw Float results. Ten distinct focused methods passed,
including a real server player and item entity. Independent task and increment
reviews found no new findings. The sole final reobfJar at `0edb675` passed in
10s; inspection accepted 152 Java8 base classes, 127 common/API/entry classes,
97 Java21 variants and 84 matching source resources. All 7426 protected tracked
files and inherited evidence stayed unchanged through artifact inspection.
See [validation](entity-readers-validation.md) and
[review](reviews/entity-readers-review.md). Six list components follow;
actual game/GL/Angelica acceptance and inherited observations remain open.

The CAD vector-memory increment brings actual common behavior coverage to
**66/173**, with 66 Programmer entries/69 choices over 25/25/19 pages.
Saved Vector reads the real inventory CAD; Save Vector locks a slot only after
a successful write. The lock belongs to the cast, survives Delay and is fresh
for the next cast. A real paid cast preserves its lock after removing the CAD;
the repeated write skips and an independent reader reports lockedmemory.
New casts, vector-copy isolation, native NBT reload and failed writes leaving
the slot unlocked passed focused verification.
Ten distinct methods passed; task and whole-increment reviews found no new
findings, retaining the inherited environment M1.
The sole final reobfJar at `62fc1e8` passed in 10s. Inspection accepted 150
Java8 base classes, 125 common/API/entry classes, 95 Java21 variants and
81 matching source/live/JAR resources. All 7416 protected tracked files and
inherited untracked evidence stayed unchanged through the artifact check.
See [validation](memory-validation.md) and [review](reviews/memory-review.md).
Entity readers are delivered by the later increment above; game/GL/Angelica acceptance
and inherited observations remain open.

The Error Catcher increment brings actual common behavior coverage to
**64/173**, with 64 Programmer entries/67 choices and original icons/text.
Compilation selects the reachable handler, checks fallback types and prevents
handled-target dependency loops. Runtime recovery copies the same session's
raw fallback only for the currently failing action; delayed paid casts retain
their original owner and handler without another payment.
Nine distinct focused methods passed. Independent task and whole-increment
reviews found no new findings. The single final reobfJar at `5863fe0` passed
in 10s; actual inspection confirmed 146 Java8 base classes, 121 common/API/entry
classes and 79 matching source resources. All 7408 protected tracked files
and inherited untracked evidence stayed unchanged.
The first artifact inspection incorrectly froze this mod's changed Java21
multi-release implementations. A narrow inspector correction passed against
the same JAR, retaining old names and exact bytes outside reviewed families;
no rebuild or unchanged successful tests were repeated.
See [validation](error-catch-validation.md) and
[review](reviews/error-catch-review.md). The later CAD memory increment is
described above.
Actual game/GL/Angelica acceptance and inherited observations remain open.

The execution-control increment brings actual common behavior coverage to
**63/173**, with 63 Programmer entries/66 choices and original icons/text.
Error Suppressor hides runtime error chat while terminating failed sessions;
Die stops only inside (-1,1); Evaluate leaves dependency evaluation to the
compiler; Random retains source integer bounds and local minimum fallback.
The Programmer uses source sorting names for connectors and the suppressor.
Eight distinct focused methods passed, and task/complete-increment reviews
found no new Critical/Important/Minor findings. The single final reobfJar at
`054e143` passed in 10s. Static inspection confirmed 142 Java8 base classes,
117 inspected common/API/entry classes, 78 matching resources and 294 unchanged
protected files. Both locales preserve all old bytes and add ten source values.
Two small test-only review fixes were verified with the original affected
classes; no historical suite was expanded or repeated on unchanged code.
See [validation](execution-control-validation.md) and
[review](reviews/execution-control-review.md). The later Error Catcher
increment is described above. Die prediction was later implemented with additive
motion; actual game/GL/Angelica acceptance and inherited build/name observations remain open.

The preceding Wrapper/Delay increment brought actual behavior coverage to **59/173**,
with 59 Programmer entries/62 choices and original icons/text. Compile-local
constant evaluation supplies Wrapper and Delay metadata; real FML server END
events resume independent cast sessions with saved results and one payment.
Eight distinct focused methods passed; task and complete-increment reviews
found no new Critical/Important/Minor findings. One final reobfJar at `7be5530`
passed in 10s. Actual artifact inspection confirmed 138 Java8 base classes,
74 matching resources, both language additions and 283 protected files.
Original failed attempts and their test corrections are retained. See
[validation](wrapper-delay-validation.md) and
[review](reviews/wrapper-delay-review.md). The execution-control increment above
adds Error Suppressor, Die, Evaluate, Random and source sorting names.
Actual game/GL/Angelica acceptance and inherited observations remain open.

The numeric increment adds 24 source scalar/trigonometric operators and
Pi/E/Tau, bringing that checkpoint's actual behavior coverage to **57/173**. Its Programmer
catalog had 57 entries/60 choices with original icons and bilingual text;
Number input search and tooltips use the true parameter type. Six distinct
focused tests passed (four new, two directly affected existing tests).
Both task reviews and the complete increment review passed without
Critical/Important findings. The single final reobfJar at `8c77b96` passed;
131 base classes are Java8, all 72 source/live/JAR resources match, both
61-key language increments preserve old bytes, and 259 protected files remain
unchanged. See [numeric validation](number-spell-pieces-validation.md) and
[review](reviews/number-spell-pieces-review.md). The subsequent increment above
adds compile-time evaluation, Wrapper and delayed continuation. Game/Angelica
acceptance and inherited build/name observations remain open.

The Programmer projection increment binds a native TESR to the authoritative
enabled tile document and shared Angelica renderer. Source facings, normal/
magipsi transforms, animation, panel/text lighting and independent brightness
restoration are implemented. Live font bounds cover long names and labels.
At `30fec14`, the single new native bounds scenario passed after a genuine RED.
Both independent reviews passed without Critical/Important findings. The final
reobfJar passed; 127 base classes remain Java8, 45 protected resources match
source/live/JAR and all 260 protected files remain unchanged.
No older suites or game launch were repeated. Actual GL/backend observations,
build-output notices and the Chinese automatic-name spacing Minor remain open.
See [projection validation](programmer-tesr-validation.md) and
[review](reviews/programmer-tesr-review.md). The subsequent numeric increment
above supplies the 27 behaviors and their real Programmer catalog entries.

The Programmer block now uses locked GTNHLib model/property consumers:
six source parts/28 faces, eight facing/enabled variants and original animated
textures. Independent item defaults select the inactive model. Root pack
metadata closes the fixed library's JAR blockstate format requirement.
At `9ef8464`, focused production compilation and final packaging passed;
13 source/live/JAR resource hashes match and all 125 base classes remain Java8.
Independent task and whole-increment reviews passed with no findings.
No new tests or game launch were run; visual/animation/reload/backend acceptance
remains open. See [model validation](programmer-block-model-validation.md) and
[review](reviews/programmer-block-model-review.md). The projection source is
implemented by the later increment above; its visuals remain unaccepted.

The Programmer screen increment now opens a real guarded GuiScreen on ordinary
client activation, consumes the accepted editor/session and implements actual
editing, source search/paging, NBT import/export, compiler/CAD feedback and help.
Its grid and previews share one Angelica renderer and source-backed layout.
All 32 migrated PNGs match source bytes, with 155 required language keys per
locale. The two new focused tests passed independently; final packaging at
`75a6215` passed and contains 125 Java8 base classes. Both task reviews and the
whole-increment review passed without Critical/Important findings.
The real client attempt failed before a game window at downloadAssetManifest's
onlyIf predicate; the inner cause was not shown. Six GUI/GL observation groups
remain unaccepted. A source-inherited Chinese automatic-name spacing mismatch
remains a Minor. See [screen validation](programmer-screen-validation.md) and
[review](reviews/programmer-screen-review.md). The later model increment above
supplies the block model source; the later projection increment supplies TESR.

The Programmer client-data increment adds complete-packet snapshot provenance,
an independent identity-checked client session, and a catalog derived from the
30 actual spell behaviors. Ownership changes preserve the draft and history;
identity loss prevents further edits. Four connector presets remain one behavior.
At `966ab61`, seven focused tests passed; at `0abec5e`, three focused tests and
runtime packaging passed. The editor tests overlap, giving eight distinct tests;
only three top-level tests were added. The JAR has 114 Java8 base classes.
Both task reviews and the complete increment review through `ec69229` passed
without Critical/Important findings; two nonblocking observations remain in the
[review record](reviews/programmer-client-data-review.md).
The preceding 235-test server acceptance was not repeated. Screen activation,
message sending, resources and shared drawing are covered by the later
screen increment above.
See [client-data validation](programmer-client-data-validation.md).

The independent Programmer draft core now preserves root/entry/piece extensions
through renaming and data edits, validates replacements atomically, and keeps
25 undo steps plus redo. Repeated values do not consume history; source number
keystroke and Backspace rules are preserved.
At `e861a41`, 24 focused tests passed (two new editor tests, 12 codec and ten
transform tests); runtime packaging succeeded with 106 Java8 base classes.
Independent specification, quality and increment integration review accepted
the change with no Critical/Important findings. Existing build-log notices
remain recorded. This did not repeat the preceding 235-test server acceptance.
See [editor validation](programmer-editor-validation.md).

The preceding Programmer server increment adds the registered block/tile,
independent spell and owner persistence, comparator/facing state, native S35
snapshots, bullet/CAD programming and drive import/export. A validated SERVER
edit message queues immutable requests and applies them only at SERVER END,
rechecking the current connection/player, loaded tile, runtime identity,
distance and owner.

At production commit `7968d49`, the controller's single offline
`test --rerun build` exited 0 on November 11, 2026: **235 tests / 38 suites /
zero failures/errors/skips**. All 228 preceding tests remain; this stage adds
seven focused tests. The distributed JAR has 104 Java8 base classes; all 64
native fixture classes are also Java8. Source resource hashes, ten source
references, protected build/hooks and previous tests were checked. All three
task reviews and the November 11, 2026 overall stage review passed without
Critical/Important findings. The current message-count documentation Minor is
corrected; inherited toolchain notices and Netty buffer-fallback INFO remain
nonblocking environment Minor findings. See the
[review record](reviews/programmer-server-review.md) and
[Programmer server validation](programmer-server-validation.md).

Current coverage is **129/173 common spell behaviors, 38/38 physical CAD components, 6/16 messages**.
Entity Look/Axial Look and all thirteen potion tricks are implemented; Projectiles awaits the real Psi projectile hierarchy.
Recipes, special bullets, prediction for remaining tricks, particles and launched-game acceptance
remain open.

The preceding CAD casting increment connects ordinary bullets to the real
server right-click path. Source metadata multipliers and CAD admission checks,
efficiency/reservoir costs, cancellable Pre and noncancellable Post events,
native energy payment, Debug delivery and suppressed runtime-error feedback are
implemented. CAD programming writes only the selected bullet and starts a
transient ten-tick cooldown; real SERVER END ticks release it. Serialization
and Forge Clone do not carry this cooldown.

At production commit `a1fc423`, the controller's single offline
`test --rerun build` completed with exit 0 on November 5, 2026:
**228 tests in 35 suites, zero failures/errors/skips**. All 219 preceding tests
remain; this increment adds nine focused behavior tests. The runtime JAR has
95 Java8 base classes and the native fixtures have 60 Java8 classes.
Source audio, ten source-reference hashes, unchanged protected build/hooks
and previous test sources were checked. All three task reviews passed with
no Critical/Important findings. Stage-wide review found a missing readable
non-finite runtime error; `674bfd5` fixes both languages and the currently
reachable missing-CAD text. On November 11, 2026, three focused native tests,
separate runtime packaging and the directed review passed; the original full
run was retained. No unresolved Critical/Important issue remains in this stage.
See [CAD casting validation](cad-casting-validation.md).

The preceding storage increment registers ordinary spell bullets and spell drives,
adds atomic spell programming through real player inventory/drop paths, and
persists CAD bullet sockets and selection. Six focused native scenarios cover
item/stack isolation, clearing, live socket limits, hidden-slot retention and
actual compilation/execution after CAD NBT reload. This adds storage and
integration capability; the isolated spell behavior count at that checkpoint
was **30/173**.
See [spell item/magazine validation](spell-items-magazine-validation.md).
At that checkpoint, CAD casting, costs, Programmer interaction and launched-game
acceptance were still open; the new CAD increment above addresses the first two.

At production commit `5e2f528`, the controller executed 219 tests in 31 suites
with zero failures/errors/skips, retaining all 213 preceding tests. The initial
full invocation stopped after tests because a locked Checkstyle dependency was
missing from the offline cache; after cache refill, the offline build passed
without repeating tests. The JAR contains 89 Java8 base classes, and all 52
native fixture classes are Java8. Both task reviews and the clear-feedback and
RED-reporting corrections passed directed review. Whole-stage review accepted
`5c2d15c..90af8ff` on November 5, 2026 with no unresolved Critical/Important
findings and one deferred inherited build-maintenance Minor. See the
[review record](reviews/spell-items-magazine-review.md). Stage bookkeeping is
complete; the existing branch and workspace are retained.

The earlier selector checkpoint adds immutable caster/focal/loop inputs and
seven real player/CAD selectors to the source Vector3/Quat math, CAD time/vector
memory and eighteen vector operators already in the default registry: **30 of
173 isolated behaviors**. The selector task uses the real Forge fixture, player
IEEP, unique inventory CAD and native CAD stat event chain; see
[cast selector validation](cast-selectors-validation.md). These controlled reads
alone do not establish launched-game casting or Angelica rendering.

Both cast-input/selector tasks passed independent specification and quality
review without Critical/Important findings. The controller's separate clean/full
verification at `0ead755` on October 31, 2026 passed in 14 seconds and 2 minutes
40 seconds, with 213 tests in 29 suites and zero failures/errors/skips. All 204
preceding tests are retained. The actual JAR has 81 Java8 base classes and
79 common classes without direct client references; all 44 native fixture
classes are Java8. Resource/reference/source identity and native loading audits
passed. Whole-stage review accepted the input/selector integration with no
Critical/Important findings; two inherited output-maintenance observations
remain nonblocking. Original text evidence is preserved with hash manifests in
`docs/reviews/cast-selectors`; unique binaries remain in the local workspace.

The preceding verified checkpoint contained **23 of 173 isolated behaviors**.
All three vector/CAD tasks passed independent specification/quality review.
Whole-stage review identified a SERVER tick coverage gap in the test fixture;
the test-only repair uses a real EntityPlayerMP and passed targeted re-review,
including a failing SERVER-only clock mutation. No Critical/Important findings
remain; two nonblocking output-maintenance Minor findings are deferred.
The controller repeated separate clean/full invocations at `109276b`: clean
passed in 11 seconds and full passed in 2 minutes 23 seconds, executing 204 tests
in 27 suites with zero failures/errors/skips and retaining all 174 stage-baseline
tests. All 78 runtime base classes and 41 native fixture classes are Java8;
36 CAD resource bytes and 55 reference hashes are preserved. Original text
evidence is archived with verified Git blobs in `docs/reviews/vector-cad`;
unique binaries remain locally. See
[vector/CAD validation](vector-cad-validation.md).
This count does not establish in-game editing, unlocks or world casting.

The preceding accepted checkpoint adds precise native player damage deduction after
mitigation and before absorption, with real owner synchronization and overload
ordering. Independent clean/full verification executed 174 tests in 22 suites
with zero failures/errors/skips, retaining all 172 preceding tests. All 72 base
runtime classes are Java8. Task and whole-stage reviews passed without
Critical/Important findings; two nonblocking output-quality observations remain.
See [damage hook validation](damage-hook-validation.md) for evidence and limits.
The preceding checkpoints remain in
[energy runtime validation](energy-runtime-validation.md) and
[CAD validation](cad-validation.md).

| Foundation task | Status |
| --- | --- |
| 1: build, Forge identity, Angelica baseline | Implemented, strictly verified and independently reviewed |
| 2: piece/spell documents and real Forge NBT codec | Implemented, strictly verified and independently reviewed |
| 3: grid transforms | Implemented, strictly verified and independently reviewed |

Task 1 has two real red assertions before implementation, two passing tests,
a strict dependency-verified build, and Java 8 bytecode/processed metadata
inspection. It contains build configuration, tests, licensing/attribution,
metadata and a minimum Forge entry. At the end of task 1, gameplay, storage
and rendering had not yet been implemented; task 2 subsequently added storage.
No actual client/dedicated-server launch was tested; the isolated
classloader test checks entry loading/initialization with client packages denied.

Tool/dependency evidence and narrow workarounds are in `build-baseline.md` and
the local `.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-1-report.md`.

Task 2 adds registration-independent NBT spell storage. It preserves unknown
component IDs, component and root extensions, mod records, and legacy spell
labels. Each `params` member is treated as a direction: an integer from 0 to 4.
The reader rejects other values or NBT types; unknown parameter names remain
intact. Mod records require `modName`; `modVersion` is optional because
the source game omits it when a mod cannot be found. The writer validates
component structure and directions before emitting NBT. The document copy and
tag accessors isolate mutable NBT at each boundary.
Directed test and strict build details are in the local
`.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-2-report.md`.
`SpellDocumentCodec` passed independent task review after correcting optional mod versions and validating both read and write paths. The review accepted commit 0e10719.

Task 3 adds in-place rotation, vertical mirroring, and bounded translation for
the stored 9 by 9 grid. Rotation and mirroring update every parameter direction
on unknown pieces while retaining component and entry extensions. Invalid
parameter fields leave the whole grid unchanged. Translation supports dry runs,
rejects out-of-bounds offsets without integer overflow, and leaves directions
unchanged. Evidence and current validation scope are in the local
`.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-3-report.md`.
Task 3 passed independent review after the complete-grid validation correction (e271c43). All 24 tests and strict builds pass. Full foundation review passed; see foundation-validation.md for scope and archived evidence.

Compiler task 1 adds behavior/type contracts, stable ID registration, source-backed
NBT lookup priorities, and checked metadata arithmetic. Bandwidth measures the
entire occupied grid bounding box. No behaviors, compiler, execution context,
world/client adapters, CAD validation, multipliers, flags, constant folding,
error handling, prediction, delays, or permissions are implemented by this task.
The lossless document storage and locked Forge/Angelica toolchain are unchanged.
Detailed tests and interface handoff are in the local
`.superpowers/sdd/2026-10-06-psi-legacy-compiler/task-1-report.md`.

Compiler task 2 adds validated dependency compilation, shared Action stack ordering,
and isolated execution contexts. Compiler task 3 adds real Number, Sum, and Debug
behaviors through codec-round-tripped execution fixtures. Both passed independent
task review; task 2 also includes a reviewed independent-sibling regression test.
The latest full build records 84 tests with no failures/errors/skips and Java 8
runtime base classes. Existing JDT version and Spotless indentWithSpaces deprecation
warnings remain. Compiler task 4 adds ordinary and cross-connector redirection,
validates directions before remapping, tracks loops by cell and incoming side,
and counts redirector metadata once across entries and parameters. Its independent
review passed; the final offline build executed 100 tests with no failures/errors/skips.
Component coverage and remaining acceptance are recorded in parity-status.md.
Overall compiler review and its documentation re-review passed; the archived
100-test evidence and remaining gates are in compiler-validation.md.
No client, dedicated
server, multiplayer, or in-game casting verification is claimed.

Player energy task 1 adds isolated PlayerPsiState persistence with original NBT
defaults, preserved Eidos anchors/unknown extensions and deep-copy boundaries.
Its independent specification/quality review passed at d804370 with no
Critical/Important findings. The offline build recorded 107 tests with no
failures/errors/skips and 30 Java 8 runtime base classes. Regeneration, deduction,
real Forge player binding, CAD and synchronization remain subsequent tasks.

Player energy task 2 adds source-matched cooldown and configurable regeneration
allocation. Direct fixtures cover single/odd CAD points, limits/order, overflow
healing and modifier sequencing, including retained results after a nonzero
cooldown. Independent specification/quality review passed at a114e68 with no
Critical/Important findings; the full offline build recorded 121 tests with no
failures/errors/skips and 31 Java 8 runtime base classes. No Forge regeneration
event, cancellation or game-side application is claimed by the numeric class.

Player energy task 3 adds source-matched deduction, immutable result snapshots,
battery payment and overflow/shatter calculations. Independent specification and
quality review passed at 9ecde1e with no Critical/Important findings. The offline
build executed 134 tests with no failures/errors/skips and generated 33 Java 8
runtime base classes. Overall energy review passed with zero Critical/Important
findings. Its final test-only correction at a4a8cdb adds a double-versus-float
regression proven by an executed failing mutation and passing restored formula;
independent re-review accepted it. The final full offline build executed 135 tests
with no failures/errors/skips, retaining the same 33-class runtime JAR.
See energy-validation.md for actual evidence and the absent game integration.

Player binding task 1 connects PlayerPsiState to real IExtendedEntityProperties,
weak owners and canonical/legacy storage, with the actual mutable customData API
and independent copies. Its independent review passed at 2f05da1; the full offline
build recorded 141 tests with no failures/errors/skips and 34 Java 8 base classes.
Fixture environment errors were separately investigated and excluded from behavior RED.

Player binding task 2 registers watched 5000/25 attributes and the real Forge
construction/Clone listeners through preInit. Real modifier reads, early construction,
both death keepInventory rules and native dimension transfer are tested. Its review
passed at 54a1751; the final full offline build executed 145 tests with no
failures/errors/skips and 36 Java 8 base classes. The overall player binding review
passed with no Critical/Important findings and no repair wave. Raw evidence and
remaining CAD/tick/hurt/sync/game-launch gates are in player-binding-validation.md.

CAD task 1 registers the 36 static definitions/components with their original
resource bytes and adds immutable definitions, atomic replacement and
definition-first addon lookup. CAD task 2 registers the actual CAD and identity
slots, legacy component NBT reading, source battery calculations and a real
Forge CADStatEvent with creative/default/addon listeners. The shared fixtures
now load fresh Java8 production and release8 scenarios without Psi transformer
exclusions. All 145 original test counts remain; the 9 added tests bring the
total to 154 across 17 suites. Independent task and overall review passed.
Task 2's initial TDD deviation and corrective RED/GREEN restart remain explicitly
recorded, along with inherited toolchain warnings. Evidence is archived in
docs/reviews/cad-stats; no game launch or Angelica rendering is claimed.

Energy runtime task 1 adds unique whole-inventory CAD selection and the payment
phase before overload damage. Task 2 adds real cancellable regeneration, native
overload damage with source listener/sync/save ordering, and server snapshots.
Task 3 adds actual registered Forge codecs and owner transport, connection-scoped
client queues, FML END regeneration and login/respawn/dimension synchronization.
Nonpersistent view state preserves source interpolation and deduction animations.
All preceding test names/counts remain. Native logging heap-root diagnosis led to
test-class process isolation without increasing heap or weakening assertions.
Task 2's historical TDD reconstruction limit and Task 3's failed setup/style runs
are retained in the validation record rather than counted as passing evidence.

At that earlier checkpoint, the two dynamic colorizers left coverage at 36 of 38;
the colorizer stage above now registers all38 physical components.
Special bullets, cost/casting, actual
game/client/server/multiplayer/Angelica rendering acceptance and remaining
messages/content remain open. Spell behavior coverage at that checkpoint was 23
of 173 in the isolated common compiler. CAD time and vector memory have native
fixture coverage
as described in vector-cad-validation.md.

The native player incoming-damage hook now deducts after real Forge mitigation
and before absorption, with owner identity guards, native owner transport and
nested overload ordering covered in controlled fixtures. Both early-first and
manifest-first config discovery are exercised in separate JVMs. This stage adds
two tests while retaining all 172 prior cases; game launch remains unaccepted.
See damage-hook-validation.md and the stage report for raw verification details.
