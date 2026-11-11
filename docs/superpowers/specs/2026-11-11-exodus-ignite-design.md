# Mass Exodus and Ignite increment

Previous goal turn made concrete progress: Blink closed at3879ecc with verified JAR.
The approved full Psi110 backport remains active; this is the next two real behaviors.
Root is sole writer/Gradle executor. Existing routeA authorization covers this work.

Mass Exodus: TRICK/Void, complexity/projection1; required target EntityListWrapper
(yellow), position Vector3(green), constant speed Number(red), OFF defaults.
Static null speed defaults1. Potency int(abs(speed)*100), cost int(max(1,abs(speed)*100));
preserve signed/zero/fractional/nonfinite narrowing and do not set psi.addmotion.
Read target, position, speed before iteration. Each entry uses position.copy() minus
raw entity coordinates, then the existing public nonpredicted AddMotion helper.
No position range check, no deduplication, no prevalidation, no client prediction.
Empty list reads speed but never dereferences position. Prior queued effects remain
when a later entity fails. Reuse the established authoritative world-END motion path.

Ignite: TRICK/Void, complexity/projection1; required Entity target(yellow) and constant
Number time(red), OFF defaults. Compile rejects null, nonpositive, fractional and
nonfinite time with nonpositiveinteger; preserve int(time)*40/65 before accumulation.
Runtime reads target, then time.intValue, then verifyEntity and target.setFire(time).
There is no extra radius or LivingEntity check and no client-prediction opt-in.

RouteA uses the real1.7.10 setFire API: integer seconds*20 (native overflow), highest
Fire Protection equipment reduction and only extending existing fire. Modern engine
uses float seconds*20/floor and LivingEntity ceil(ticks*BURNING_TIME). These engine
boundary/attribute details are explicitly a legacy adapter, not bit-exact modern
engine parity. No new attribute framework, reflection access or fire-field Mixin.
Psi's own metadata/read/immune rules remain exact; native entities own burning,
damage, persistence and vanilla fire-flag synchronization.

Both IDs receive original PNGs, bilingual Source text and Programmer catalog entries.
Verification adds one focused contract/metadata method and extends existing CAD success
with real payment and native entity effects, reuse of WorldEND, partial order/negative
motion, no-prediction prefix and Ignite range/immune/fire behavior. Update only affected
catalog/panel methods. No new native entry, shared fixture, startup/Mixin rerun, full
suite, game launch or build/dependency changes. Preserve baseline/untracked bytes,
freeze evidence, independent review, local commit and one inspected reobfJar.
Full game/multiplayer/Angelica acceptance and full-mod scope remain open.
