# Following CAD integration gates

Read-only source research while CAD task 2 executes. This is not a new approved
implementation plan and does not establish any of the following runtime behavior.

- Source `PsiAPI.getPlayerCAD` scans the whole inventory and returns empty when it
  finds a second nonempty ICAD stack. It returns the actual sole ItemStack identity.
  `getPlayerCADSlot` uses the same uniqueness rule. Null player has no CAD.
- Source `PlayerData.tick` caps player energy before querying CAD OVERFLOW. A -1
  overflow stat fills player energy immediately; it bypasses cancellable recovery.
  This differs from `deductPsi`'s `getStoredPsi()==-1` early return.
- Source `applyRegen` pays actual CAD first, then caps/applies player points,
  clears healed overflow, updates cooldown, and conditionally syncs/saves. Event
  cancellation suppresses this application. Battery-only changes do not force the
  source's `anyChange` player-sync branch.
- Source `deductPsi` captures previous player energy, resolves the sole CAD,
  checks stored=-1, deducts player points and updates cooldown, pays battery,
  hurts server-side, sets overflow=true, sends overflow, sends deduction using
  current state, then saves. Nested hurt listeners run before the new overflow flag.
  The accepted numeric helper sets overflow early; a game adapter needs an
  explicitly tested phase boundary, not just helper-then-hurt.
- `PlayerDataHandler` owns tick, incoming player damage, login full sync, jump and
  dimension reactions. Minecraft 1.7.10 uses separate FML tick/login buses and
  Forge hurt/construction/clone buses. Missing armor/loopcast hooks remain content
  gates, even when energy-only ticking is wired.
- Modern `CADDataValue` is Time/Battery/Memory, separate from component identity,
  bullets and selected slot. `withSavedVector` fills preceding slots with copied
  zero vectors and copies the incoming value. `CADData.getSavedVector` returns a
  copy; out-of-list access returns copied zero. ItemCAD validates slots against
  SAVED_VECTORS, mapping -1 to 255. Actual legacy vector/NBT import must preserve
  keys and validity separately from runtime memory checks.
- `ItemCAD.getRealCost` divides by efficiency/100.0, then applies an actual spell
  container modifier, then truncates to int. No CAD or efficiency=0 returns the
  original cost; efficiency=-1 returns -1. Cast separately subtracts reservoir and
  applies Math.max(cost-reservoir,0). CAD task 2 does not implement cost/casting.
- Dynamic Rainbow/Psi colors still need the client tick/contributor boundary.
  Their two items are not among the 36 currently implemented static components.

Source roots: `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`:
`api/PsiAPI.java`, `common/core/handler/PlayerData.java`,
`common/core/handler/PlayerDataHandler.java`, `common/item/ItemCAD.java`,
`common/core/handler/capability/CADData.java`, `common/item/data/CADDataValue.java`.
Source provenance hashes are in `evidence/next-stage-source-hashes.json`.
