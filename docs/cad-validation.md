# CAD component, stat and battery validation

This checkpoint implements actual Forge registration and ItemStack behavior for
the approved independent Psi 1.7.10 backport. Angelica remains a required dependency.
It does not complete CAD gameplay or the full Psi port.

The later [energy runtime checkpoint](energy-runtime-validation.md) adds unique
CAD selection, cancellable regeneration, native overload damage and three
synchronization messages. The historical evidence below remains this CAD stage's
scope; its listed player tick/network gaps are addressed by that later checkpoint.
Incoming-damage hooks, casting and actual game/render acceptance remain open.

## Implemented behavior

- All 36 static source definitions and their component items are registered under
  stable `psi` IDs, alongside `psi:cad`. Component items and CAD stack to one.
  Definitions are immutable; replacement validates the whole input before
  publishing it. Registry definitions take precedence over Java addon interfaces.
- Assembly/core/socket/battery stat sources and static dye colors/models retain
  the source values. JSON parsing has explicit legacy validation rules; equivalence
  to every exceptional modern Codec input has not been established. File-based
  overrides, reloads and definition synchronization remain absent.
- CAD slots save item identity as stable IDs, return fresh component stacks and
  accept legacy component ItemStack tags. Unknown IDs remain in NBT, queries do
  not create tags, and serialized CAD copies have independent balances/slots.
- Every stat query posts a real non-cancelable Forge `CADStatEvent`. The creative
  listener gives bandwidth 9, sockets 12 and other stats -1. Lower-priority addon
  listeners can change those values. Results are not cached.
- Actual battery reads, regeneration and consumption preserve the source's
  signed-int calculations, clamping to the current overflow stat, no-op write
  branches and infinite cases. Overflow queries run before raw battery reads;
  finite regeneration repeats the query as the source does.

## Evidence and review

Both tasks and the overall plan review passed with no Critical/Important findings.
One inherited toolchain warning finding remains deferred. Detailed original records
are preserved in [CAD reviews](reviews/cad-stats/cad-review.md).
The overall review covers base `6600d09` through head `89b4616`.

The final implementation build was started after a separate successful
`spotlessApply clean`; its log records that both compiled production and
production downgrade directories were absent **before configuration**. It then ran:

```powershell
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

Actual exit code: 0. Actual XML totals: **154 tests, 0 failures, 0 errors, 0 skipped**,
17 suites. All 14 original suites retain their 145 passing test counts.
The runtime artifact has **50 base classes, all major 52**, and no direct client,
LWJGL or Angelica GLSM links in entry/API/common classes. All 36 copied and
packaged JSONs match the source SHA-256; their committed Git blobs were checked,
and resource-specific Git attributes prevent Windows checkout conversion.

Runtime artifact SHA-256:
`e0f72828b1937b3a9ef5f4add34067acb28b064737173ec4f740a458366cc1db`.

Forge fixture child loaders prioritize fresh Java8 production and release8
fixtures. There are no Psi transformer exclusions. Tests exercise the official
EventSubscriptionTransformer, independent event listener lists, actual EventBus
dispatch, addon modifications and real ItemStack/NBT byte serialization.
These fixtures run on the build JDK25; they are not a Java8 game launch.

Task 1 records missing/skeleton assertion RED before implementation. Task 2's
initial attempt had only a compiler failure before full implementation and
violated TDD. The implementer reports deleting it and rewriting after a restart.
The saved XML independently establishes three real assertion failures followed
by GREEN; final artifacts cannot prove the entire deletion/rewriting process. An additional
40-versus-10 failure proves the event-before-battery-read regression. Invalid
compiler/fixture failures remain separately recorded rather than counted as RED.

Inherited JDT/Spotless configuration and generated Minecraft compiler advisories remain. Final formatting,
Checkstyle, tests and build pass; warning-free output is not claimed.

## Remaining gates

Rainbow/Psi dynamic colorizers remain unregistered: this checkpoint covers
**36 of 38** component identities and static definitions, not all CAD content.
Time, vector memory, bullets/selected slot, crafting, cost modifiers and casting
remain unported. No client textures/models, CAD Assembler or Programmer GUI,
Angelica HUD/rendering, player tick/hurt/regen cancellation, network synchronization,
client launch, dedicated-server launch or multiplayer acceptance is established.

Spell behavior coverage remains **5 of 173**. The full scope in
`approved-design.md` and `source-inventory.json` is unchanged.
