# CAD next-stage source input

Prepared read-only while player storage is being implemented. These notes do not
claim CAD implementation, runtime behavior or a completed design.

## Source content counts

`ModCADComponents.java` registers 38 component items: six assemblies, five cores,
five sockets, three batteries and nineteen colorizers. The generated
`data/psi/psi/cad_component` registry contains 36 JSON definitions: the same
assembly/core/socket/battery sets and seventeen static dyes. Rainbow and Psi
colorizers use Java interfaces for dynamic client colors, with contributor handling
for Psi. The 36 definitions are therefore not the complete 38-item scope.
Actual JSON values and raw hashes are saved in
`evidence/cad-next-stage-definitions.json` by `cad-source-scan.py`.

## Behavior and extension boundaries

- Eight stats have fixed source types: assembly efficiency/potency; core
  complexity/projection; socket bandwidth/sockets/saved_vectors; battery overflow.
  A static definition rejects stats belonging to another type. Definition lookup
  has priority over ICADComponent fallback; absent definitions keep the Java API.
- CAD component slots serialize stable item IDs, whether the item uses a registry
  definition or a Java interface. Missing slots and unknown definitions need real
  old ItemStack/NBT resolution and explicit import behavior; modern Holder/Codec
  types must be replaced rather than emulated.
- getStatValue publishes mutable CADStatEvent after resolving the component stat.
  PsiCommonRuntime registers DefaultStats.modifyCreativeAssemblyStats: a creative
  assembly changes BANDWIDTH to 9, SOCKETS to 12 and every other stat to -1,
  including OVERFLOW despite the physical battery's finite definition. This must
  remain a real event listener, with later addon listeners able to change the
  result; reading only the creative assembly's JSON misses most creative behavior.
  getStoredPsi is min(raw battery, current overflow stat). regenPsi is inert for
  overflow=-1; consumePsi(0) and storedPsi=-1 return zero remaining demand.
  Actual balance writes and ItemStack copies must be observed in tests.
  The current fixture's whole `vazkii.psi.` transformer exclusion only serves
  ordinary native JDK25 classes in this plan. Future custom Forge Event subclasses
  require an explicit actual Java8 bytecode/official transformer test path; ASM5
  cannot parse their native JDK25 outputs. Do not silently reuse this exclusion
  and accept shared untransformed ListenerLists as event integration.
- CADDataValue persists Time/Battery/Memory separately from components, selected
  slot, bullets and contributor. Existing legacy time/storedPsi/storedVectorN import
  code in ItemCAD must be inspected in full before specifying old NBT keys.
- getRealCost returns original cost without CAD or at efficiency=0, and -1 at
  efficiency=-1. Otherwise it divides cost by efficiency/100.0, applies a bullet
  modifier only when the bullet is a spell container, then truncates to int.
  Spell metadata/CAD acceptance and cast's Math.max(cost-reservoir,0) are separate
  source branches; preserving one formula alone does not establish casting.

## Energy integration ordering

PlayerData.deductPsi updates player energy/cooldown and pays the actual battery,
then invokes hurt on the server, then marks overflow and sends overflow,
deduction and save in that order. Nested hurt listeners observe the pre-existing
overflow flag and the current energy/cooldown; sync must read the state after
those listeners. The isolated helper already sets overflow before returning, so
the adapter needs an explicit, tested ordering design. No direct helper-then-hurt
shortcut may be accepted as event parity.

PlayerData.applyRegen pays CAD before player recovery, caps player energy,
clears healed overflow, applies cooldown, then conditionally syncs/saves. A
cancelled event applies none of those results. The earlier tick truncation and
creative capacity=-1 fill branch are outside cancellation.

## Required old-platform adaptation

Build actual registered items and stat definitions first, then attach actual CAD
selection, cancellable RegenPsiEvent, tick/hurt and server-owned synchronization.
Dynamic colors belong behind client initialization and the Angelica renderer
boundary. FML tick/login/respawn/dimension and Forge construction/clone/hurt use
different real buses. Full/deduction/overflow packet semantics and game-thread
dispatch remain separate acceptance gates, followed by game launch and multiplayer.
