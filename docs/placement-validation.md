# Placement and target-slot validation

November 11, 2026. Production: 5a9e887b1cb6485519b61341213e5e11c9b4b7ef.
Target remains the approved full Psi 110 backport with mandatory Angelica.

## Behavior

Three Source IDs are implemented: trick_place_block, trick_place_in_sequence,
trick_switch_target_slot. Native slot arithmetic retains one-time +10 and Java
remainder, custom slot handling and CAD lookup. Public slot fields belong to the
SpellContext owner; runtime adapters share that owner across Delay. Default empty
compiled executions clone their adapter to prevent state leaking between casts.
Switch reads position before shift, shift wins, neither resets to relative +1;
customTargetSlot is unchanged. Both enabled ports yield exclusiveparams at the
actual component coordinates. Metadata is complexity 1 only for Switch.

Place contributes complexity/projection 1, potency/cost 8. Sequence bills the
original positive Double max before execution truncates it, uses the existing DDA,
checks each integer corner and obtains the target slot separately on every visit.
Helper failures continue; range errors keep earlier placements and consumption.
Both preserve Source read ordering and allow zero vectors. All three tricks stop
client prediction before their action and subsequent predicted tricks.

Placement checks the focal loaded chunk and permission, captures the old block,
posts direct PlaceEvent unconditionally with the above block and real held CAD,
then applies Source air-or-replaceable eligibility. Air bypasses cancellation.
Inventory selection happens after the event; reverse full count/meta/NBT matching
copies the stack. Native ItemBlock.onItemUse receives the copy, real player and
fresh caster world. On true, reverse matching consumes one original item; creative
copies without consumption. Logical offhand 40 is empty on bare 1.7.10. Extreme
negative indexes keep Source's invalid-index behavior rather than being clamped.

Direction selection narrows to float, uses the six full dot products in original
order with strict comparison and NORTH default. Global ZERO hit becomes local
(0-x,0-y,0-z) relative to the clicked block. Native callbacks observe substituted
horizontal yaw; piston/dispenser families also receive temporary position fields
for native eye-height orientation. Changed fields restore in finally. No teleport,
bounding-box, pitch, chunk, packet or held-item swap is introduced.

## Engine boundaries

Native canPlayerEdit/collision/support checks, callback side effects and sound
remain native. Base onItemUse may return true even if placeBlockAt returns false;
the adapter respects that boolean, so this boundary can consume one without a new
block. Current dynamic tests cover false-return/no-debit and callback exceptions;
the base true/failed-place branch is source-reviewed, not directly asserted.
Synchronous mod callbacks see temporary yaw/position. Modern candidate-direction
arrays and real-player-yaw APIs cannot all be represented by this bridge. Native
non-ItemBlock use items are not silently converted to BlockItems. Backhand offhand
integration, complete Sable coordinates and universal modern engine equivalence
are not claimed. No extra placement transaction, 2001 effect or new HUD was added.

Modern engine references are pinned decompiled mirror files, not claimed as
unmodified official Mojang source. Their URLs and SHA256 are retained in the stage
modern-references.json. Local Psi source hashes are in baseline.json.

## Evidence

Stage: .superpowers/sdd/2026-11-11-placement/.
The initial RED was one missing-ID assertion, exit 1, 16s. Initial combined run
was 5 methods/4 failures, 35s: fixture keys lacked underscores, one older catalog
assertion still expected the missing component, and a delayed test graph exceeded
the basic socket bandwidth. Corrected affected checks were 4/1 failure, 21s:
the supplied sequence owner lacked its compiled spell. After that correction,
CAD alone failed in 19s on a test expectation: native stairs yaw 180 maps to
metadata 3. Final CAD alone passed in 16s. All failed evidence remains available.

Five distinct methods have final passing evidence: two PlacementSpellPiecesTest
methods, existing CAD success scenario, catalog and panel. Panel passed in the
first run, contract/catalog in green-fixed, CAD in native-green. No full suite was
run. The same production code/resources were used across these attempts; only
failing test setup/expectations were corrected. The final native-green and package
snapshots match all 16 allowed paths. All 7574 protected tracked files and the
inherited untracked file matched through packaging; modern Source was unchanged.

The native scene covers reverse full-stack debit, real CAD identity and payment,
Delay slot replacement, per-block retargeting, air vs replaceable cancellation,
slot math and no-CAD, native piston/dispenser/log/slab/stairs/furnace placement,
creative/no-offhand handling, callback restoration, false-return nonconsumption,
partial-radius placement and the client prediction barrier. The isolated checks
cover contracts, metadata, float directions, compiler error coordinates and
default-execution isolation. Catalog/resources and six-page navigation are checked.

One reobfJar passed in 10s at the production commit. Archive inspection found
194 Java8 base classes, 164 common/API/entry classes and 131 Java21 variants;
all prior 191 runtime classes remain, with unchanged bytes outside edited source
families. All 138 original/live/JAR resources match. Three original icons and eight
new text keys per locale were added without changing earlier language bytes.
Mixin mappings, multi-release metadata, pack format 4 and test exclusion are intact.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: 0F7C537262B68DB59CC4D5DE4B53D4E837816A6DC21D526C7388EDE600E72490

Coverage: 123/173 behaviors, 36/38 CAD definitions, 6/16 messages; 123 catalog
entries/126 choices on 25/25/25/25/25/1 pages. Client, dedicated-server, multiplayer
and Angelica rendering still require actual launched-game acceptance. The full
port remains active. Next: Change Slot, Item Presence and Item Count.
