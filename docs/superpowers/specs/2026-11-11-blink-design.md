# Complete Blink / Mass Blink increment

The approved full Psi110→1.7.10 route A and required Angelica dependency continue.
Previous motion increment was concrete progress, closed at ccc1b7d with packaged evidence.
Root is sole writer/build executor; agents are read-only. No new approval is required.

Both tricks are TRICK/Void with complexity/projection1, required target Entity or EntityListWrapper,
and constant distance Number, OFF defaults, yellow/red arrows. Compile null distance defaults1;
metadata int(abs(d)*30/40) for single,80/100 for mass. Preserve signed/fractional/zero/nonfinite casts,
no min-cost clamp. Runtime reads target then distance before entity validation.
Helper verifies entity and current32-block range, calculates modern float-table view direction using
body rotationYaw/rotationPitch (not the head-yaw proxy), and immediately calls Entity.setPosition.
Vertical offset permits signed travel for e.equals(caster), otherwise clamps to min0; eligibility uses
identity e==caster && focalPoint==caster. These comparisons must remain distinct.
No destination collision/chunk/range check, motion/fall reset, anti-fly mutation, world-END batching or
custom tracker packet. Zero offsets still set position, record eligible client prediction, and send MP packets.
Server MP receives immediate owner relative MessageBlink; observations use vanilla tracker.
Mass preserves order/duplicates and earlier effects on later failure, checking updated target positions.
Prediction lazily reads distance for caster identity only, first caster in a group; helper moves before
eligibility, so noncaster focal point does not cancel the caster position change.

MessageBlink uses three doubles plus eligible boolean and no entityId, new client discriminator5.
ClientBlinkInbox owns an independent packet queue/prediction ledger using existing connection lifecycle
and START drain; same-tick aggregation, strict older-than100 expiry at reconciliation only, FIFO subtraction.
Apply corrected offset to local player via setPosition; do not use S08/setPlayerLocation or reset velocity.
CommonProxy exposes no-client-class hooks; ClientProxy records using local player ticksExisted or0.
Reuse existing IClientPredictable, safe prefix and CAD/bullet prediction; no compiler/mixin/shared fixture changes.
Include both original PNGs, bilingual text and catalog entries.

Validation: one focused metadata/registration RED, then extend existing CAD success with native immediate
server move/owner packet and controlled client prediction, direct entity/group semantics within that scenario;
extend existing registered client-handler/codec cases for Blink and independence from motion ledger.
Update only affected catalog/panel and client-handler count expectations. No new native launch entry,
shared fixture/build/dependency changes, damage-hook/Mixin reruns or broad regressions. Frozen review,
one reobfJar and actual artifact checks follow; game/multiplayer/Angelica acceptance remains open.
