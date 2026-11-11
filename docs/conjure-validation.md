# Conjure validation

Production 9576010cf68f7fd49b8c0ab7cd5a25f646bc7246, November 11, 2026.
Evidence/design: `.superpowers/sdd/2026-11-11-conjure/`.
The approved full Psi110 target and mandatory Angelica dependency remain unchanged.

## Behavior and native integration

Conjure Block and Light read position then optional dynamic time, validate the raw
position radius, floor coordinates and check focal-world permission. Both contribute
complexity 1/projection 1; potency/cost are 15/20 and 25/100. Sequence reads position,
target, constant max (int conversion), then time before checking position. It uses
the original ray helper, integer-corner radius checks and per-cell permission skips.
Fractional max compiles at full value and executes its int count; potency/cost are
(int)(max*15) and (int)(24+(max-1)*14). A zero direction keeps the original helper's
integer truncation behavior. Earlier successful cells remain on a later radius error.

All modes share one registered block, without an ItemBlock, with SOLID=1/LIGHT=2.
A pre-existing conjured block skips mode, color and TTL changes. Actual placement
checks the loaded chunk and permission and requires air or replaceability. It uses
native setBlock flags 3 with no extra direct PlaceEvent. A new block schedules
removal only when optional time.intValue()>0. Material.glass allows the native
scheduled queue to execute; TileConjured does not tick or own a countdown.
Solid collision/support is full cube; light collision is absent, selection is the
central half cube and emission is 15. Both are invisible normal geometry, nonopaque,
instant-break, glass sound, no drops and no creature spawning. The native tile
persists and synchronizes the complete returned colorizer stack. Legacy ItemStack
NBT aliases are copied on writing/reading, keeping disk and S35 snapshots independent.

CAD color lookup now resolves static definition color, then ICADColorizer, then
0xFF13C5FF. The interface is added; physical Rainbow/Psi colorizers and contributor
runtime are still pending. Modern CADComponentSlot itself persists only an ID and
reconstructs item stacks with contributor injection, so arbitrary CAD component NBT
storage is not an omitted parity requirement. Full tile stack persistence is separate.

## Original particles and Angelica path

Native randomDisplayTick calls the client proxy. Solid mode emits one Sparkle per
visible edge and suppresses the four shared edges of each same-mode neighbor;
colorizer differences do not prevent suppression. Light mode emits the original
probabilistic rising Wisp. Original sparkle_0/wisp PNG and blur metadata are copied.
Sparkle uses its fixed first sprite, world light, 45-tick lifetime and .9 motion drag.
Wisp uses fullbright, .98 drag with collision and its original growth/shrink envelope.

EntityFX layer 3 owns each texture/batch. It uses current camera interpolation
because the native normal-particle static camera coordinates update later. Brightness
is set after startDrawingQuads. Source particle-position light sampling replaces
legacy expanded-AABB sampling; the actual client chunk loaded flag is checked because
ChunkProviderClient.chunkExists always returns true. Block emission is the light floor.
GLSM manages additive blend, depth write suppression, alpha test, texture/lightmap
state and client texture unit; finally restores state and both Java brightness caches.
Local Angelica/native API inspection and compilation support this implementation;
no actual client frame, shader/backend combination or culling acceptance is claimed.

Modern parent brightness/size formulas were cross-checked against a fixed
Minecraft1.21.1-source decompiled/Yarn mirror at commit
bd62095599478fca526cd24e0392b3948a5964fc, not official unmodified Mojang source.
Three fetched files, URLs and SHA256 values are recorded in modern-references.json.
Modern waterlogging and beacon tint have no equivalent native 1.7.10 hook in this
implementation; normal Conjure tricks use the non-waterlogged Source state.

## Focused verification

- Missing-ID RED: 1 test, 1 expected failure, 19s.
- First green attempt: test helper omitted Execution.stop; compileLegacyForgeFixtures
  failed in 35s before tests. Copied old XML is explicitly excluded from evidence.
- After correcting the helper, four methods ran in 59s: metadata, catalog and panel
  passed; CAD failed exactly at the independent packet-snapshot assertion.
- Copy-on-write/read fixed that reproduced alias. Only the failed CAD method was
  rerun, passing 1/1 in 25s, zero failures/errors/skips. Four distinct methods pass.

The four methods are ConjureSpellPiecesTest.conjureContractsPreserveSourceMetadataAndPorts,
PsiCADCastingTest.rightClickExecutesTheSelectedSpellAfterServerPayment,
ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority
and ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices.
No new shared fixture, bootstrap or native entry was added; no broad suite was run.

The native CAD scenario verifies real paid casts (iron costs 28/142/74, fractional
sequence 38), mode conflicts in both directions, original tint/TTL preservation,
WorldServer.tickUpdates deletion at the first scheduled time, fractional lifetime
truncating to zero, collision/selection/emission APIs, blocked-cell continuation, partial success
before a radius error, read order, zero-ray coordinates, complete tile data and NBT
snapshot independence, default color and item-interface fallback. All three prediction
barriers are admitted real casts and prevent later predicted motion. It does not directly
exercise permission denial, replaceable nonair, wire serialization or rendered lighting.

## Package and open gates

One offline reobfJar passed in 11s at the production commit. Archive inspection
verified 209 Java8 base classes, 175 common/API/entry classes, 138 Java21 variants,
148 original Source/live/JAR resource matches, three original icons and six new keys
per locale. Prior classes remain and unchanged source families retain their class
bytes. All 28 allowed paths, 7590 protected tracked files, ten local Source references,
three cached mirror references and the inherited untracked file matched before docs edits.

JAR SHA256: `A2C2DF753503C03AE46D50A067F8D03FB375BF15B27786A3F5E36F706A1FFF24`.

Coverage is 129/173 behaviors (44 remaining), 36/38 CAD components, 6/16 messages;
129 catalog entries/132 choices on 25/25/25/25/25/7 pages. Actual client, dedicated
server, multiplayer, Angelica visual/backend acceptance and full port completion
remain open. These automated native fixtures are not launched-game verification.
