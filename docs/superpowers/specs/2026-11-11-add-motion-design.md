# Add Motion / Mass Add Motion complete increment

Approved route A: current Psi gameplay on Forge 1.7.10; Angelica remains required.
This increment adds both motion tricks with actual CAD prediction and authoritative synchronization.
Root is the only writer/build executor. Review agents are read-only. Existing fixtures/build remain unchanged.

## Source contracts

- Both TRICK/Void, complexity/projection 1. Required target (Entity / EntityListWrapper), direction Vector3 and constant speed Number, OFF defaults; colors yellow/green/red.
- Single potency int(abs(speed)*50); cost int(max(1,abs(speed)*90-dc)); first metadata flag psi.addmotion grants dc=3. Mass uses 90/105 and no flag. Compile null speed defaults to 1; signed/zero/fraction/NaN/infinity retain Source casts; runtime numeric parameter guard remains authoritative.
- Execute reads target, direction, speed before entity verification. Mass preserves order, duplicates and partial effects before later failure. Helper verifies immunity and radius, copies/normalizes direction using Psi Vector3 then multiplies by 0.3*speed. Preserve exact Source fallDistance formula against current motionY.
- Prediction only reads direction/speed for caster target, or first caster list entry. Eligibility additionally requires focalPoint==caster. Public helper defaults unpredicted.
- AdditiveMotionHandler: WeakHashMap per entity with predicted and unpredicted buckets; exact zero returns before world access. Client eligible motion pushes immediately and records one tick bucket; server defers motion until global server WorldTick END. velocityChanged wins and queued entry is discarded.
- Non-MP uses addVelocity(total). MP retains server motion and receives each nonzero bucket separately; floatingTickCount is reduced by 160 twice, matching legacy threshold 80. Tracker receives total, even zero, excluding owner. Use existing native getTrackingPlayers, no S12 replacement.
- New double-precision packet (id 4) and independent ClientMotionInbox follow existing connection-scoped copy/START-drain lifecycle. Lookup entity before reconciliation; packet applies direct motion fields without isAirBorne. Prediction FIFO aggregates same player tick; discard only buckets older than tick-100 on predicted reconcile, then subtract first bucket. No invented cast IDs/rejection rollback; retain Source ledger semantics.
- IClientPredictable opt-in and CompiledSpell safe prefix: non-opt-in TRICK is a barrier; other pieces and catcher replacement retain execution semantics. Die/SaveVector opt in. Each prediction owns fresh state; no delayed scheduling or runtime error reporting.
- Both CAD client early returns are replaced by shared admission/payment/events then acceptor.predictSpell; default no-op, standard bullet delegates to safePredict. Server-only feedback/sound stay appropriately gated.
- NetHandlerPlayServer accessor is in both mixin config and early loader. Register motion handler once through existing preInit.
- Catalog, original two PNGs and both languages included. No Angelica rendering API changes needed for this gameplay/network increment.

## Validation and limits

RED one focused metadata/registration test, then implement. Extend existing native readers, CAD success/denied, client network handlers and codec, catalog and panel methods only where affected. Test the actual mixin-transformed handler and complete CAD→END→owner chain inside the existing LegacyDamageHookScenarios.run path; ordinary CAD scenarios validate client admission/prediction without an MP flush. Update the two existing fixed client handler counts for id 4. Add a focused safe-prefix test in the same small motion test class. No new native launch entry, fixtures or broad regression suite.
One format pass and targeted GREEN; repeat only failed/changed cases. Independent specification and quality review, local commit, one reobfJar and actual artifact/resource/class inspection. Game/Angelica/multiplayer visual acceptance remains open and will not be claimed.
