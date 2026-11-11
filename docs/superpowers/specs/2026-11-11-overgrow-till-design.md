# Overgrow and Till design

The previous increment closed at 24016fa with verified native smelting. Continue the full approved Psi 110 route A backport; no scope reduction.

Add one BlockTrickSpellPieces family with two native item-use behaviors. Both are TRICK/Void, required blue Vector3 position, no constant requirement, OFF default, complexity/projection 1 and no prediction opt-in. Overgrow potency/cost are 100/200; Till cost/potency are 10/10 (retain Source accumulation order).

Runtime first reads position, rejects null or original zero vector with NULL_VECTOR, checks original double coordinates within squared distance 1024 of focal, then floors with existing Vector3.toBlockPos. Nonzero fractional vectors may floor to the block origin; negative values floor rather than truncate. Use !(distanceSquared <= 1024), preserving NaN/Infinity rejection. Existing route A native coordinates replace modern SpatialHelper/Sable transforms.

Read focal world after obtaining the block coordinates. Check its getChunkProvider().chunkExists(x>>4,z>>4), without forcing a chunk or adding a height test; then its canMineBlock(caster,x,y,z). Either rejection returns false without tool use. Call complete native Items.dye.onItemUse using a fresh dye stack(count1,meta15), or Items.iron_hoe.onItemUse using a fresh iron hoe. Use UP face and native zero hit offsets. Preserve actual held CAD throughout the event/item call; only the temporary tool can be consumed/damaged. Do not call raw growth/setBlock, no-player bone meal, or ItemStack placement wrappers.

World boundary to verify before freezing: Source constructs a player-bound UseOnContext after the focal-world gate. Proposed native mapping is focal world for gate and caster world for item use; exact 1.21.1 constructor source is under separate read-only verification. Do not claim this as confirmed until that evidence arrives.

Native bone meal/hoe behavior, supported blocks, permissions, events, growth, sounds and temporary consumption/durability are explicit engine adapters. canMineBlock is the native protection path, without claiming every modern world-border rule. Boolean is the native InteractionResult replacement; Void execution ignores the return. No added world-state framework, network or client rendering path.

Minimal verification: one focused contract/metadata method; extend existing CAD success with actual grass-to-farmland and wheat bone meal, real payment, unchanged CAD, canceled/ALLOW Forge events, original zero/null and raw-radius/floor cases, and unloaded chunks remaining unloaded. Public static native listener in the same scenario avoids Forge cross-loader visibility issues. The current server fixture has no real DedicatedServer spawn-protection rejection; do not claim that test or infer allowEdit=false denial (both native items canEditBlocks). Extend the existing client prediction barrier and affected catalog/panel checks only.

Original icons/bilingual text and both catalog entries. Expected counts: 114/173 common behaviors, 36/38 CAD definitions, 6/16 messages, 114 entries/117 choices with 25/25/25/25/17 pages. Root writes/builds; agents read/review. Keep failed evidence, protected paths and inherited .mixin.out. One final reobfJar after GREEN/review; full port and game/multiplayer/Angelica acceptance remain active/open.
