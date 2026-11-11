# Additive motion validation

November 11, 2026. Baseline b73130164b682b6f4a0b65c01c82381c54ab28ad.
Implementation/artifact commit: 320c763c700136fd988a4b4568129e3649109780.
Later documentation commits do not change artifact identity.

Single and mass Add Motion now run through the real CAD compiler, admission,
payment and events. Metadata preserves signed/zero/fractional speed, Source casts,
null compile default and the shared first-use discount. The runtime copies and
normalizes vectors, preserves source fall-distance arithmetic and validates entity
immunity/range. Groups keep order, duplicates and effects before a later failure.

Server world-END aggregates predicted/unpredicted deltas. MP server motion remains
unchanged; native double-precision packets go to the owner and observers without
owner duplication. Vanilla velocityChanged supersedes queued motion. An actual
Mixin accessor reduces floatingTickCount by 160 twice, reflecting legacy threshold 80.
Client safe-prefix execution has explicit opt-in (including Die/Save Vector), fresh
state, catcher fallback, and barriers before nonpredictable tricks. Default acceptors
do not predict; ordinary bullets explicitly do. Both CAD client guards were replaced
with the shared admission/payment flow. The client motion inbox copies incoming
messages, rejects stale connections, and drains on START. Same-tick predictions
aggregate; only predicted reconciliation discards buckets older than 100 ticks and
subtracts the first remaining bucket. Source does not define a cast-ID rollback.

## Verification

One small metadata/registration test added; existing CAD, network, damage-hook,
catalog and panel scenarios extended. No new native fixture/entry/bootstrap,
build/dependency settings, game launch or broad regression suite.
RED failed on the actual missing ID (1 method, 15s). Initial GREEN: 8/10 passed,
55s. The two failures were local test setup: an unset native tracker view distance,
and a network test bootstrapping unrelated rendering models without fastutil in
its isolated classloader. The former now supplies a normal local tracking range;
the latter registers the actual ClientProxy event subscribers directly on FML.
Neither correction changes production code or shared fixtures. Only these two
methods reran, both passing in 23s. The existing manifest-first Mixin test then
passed in 19s. **11 distinct methods have passing evidence**, not one all-green run.
Two formatter passes (9s each) included only spacing changes after the corrections.

Assertions cover actual CAD right-click prediction/payment, safe-prefix barriers,
Save Vector, catcher recovery/fresh state, native server END and START ordering,
owner/observer transport including zero total, player motion ownership, -320 flight
counter change, vanilla velocity precedence, tiny nonzero vector normalization,
group duplicates/partial success, lazy prediction reads, same-tick reconciliation,
network-thread isolation, message snapshots, stale connections and age 100 boundary.
Both Mixin registration orders exercise the complete native CAD/server motion path.

Independent frozen specification, quality and Source reviews: C0/I0/M0.
All 34 final paths match retained snapshots; 7497 protected tracked files and 11
Source references match. Native Mixin tests regenerated debug .mixin.out exports;
the before hashes and actual generated outputs are recorded and retained separately.
This does not represent a production source change.

The sole reobfJar succeeded in 10s. Actual JAR inspection accepted 170 Java8 base
classes, 142 common/API/entry classes and 110 Java21 variants; prior 160 runtime
classes are retained and bytes outside changed source families match. All 121
Source/live/JAR resources match, including both new PNGs. Six appended keys per
locale preserve the prior language prefixes. The packaged accessor maps
floatingTickCount to field_147365_f:I; pack-format 4/MR metadata remain intact,
and no test facilities are packaged.

Artifact: build/libs/psi-1.7.10-0.1.0-foundation.jar
SHA256: 0D3E3B22E2F89241221FA90A6EB7742C02D1A5D853D048CD5D3882C163E67B6F

Current coverage: **106/173 common behaviors, 36/38 CAD definitions, 5/16 messages**;
106 Programmer entries/109 choices, pages 25/25/25/25/9. These are component counts,
not an overall full-mod completion percentage. Actual client/render initialization,
game/multiplayer/Angelica, complete projectile entities, Sable/Eidos and inherited
M1/M2 remain open. The client fixture uses controlled logical-side entities and
direct inbox draining; no full rendered-client or live multiplayer acceptance claim.

Evidence: .superpowers/sdd/2026-11-11-add-motion/.
