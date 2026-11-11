# Inventory slots validation

Production 19a41ea78d231e7fc539ddf6be02ec0e5754773b, November 11, 2026.
Source baseline is the approved local Psi110 snapshot; Angelica remains mandatory.
Evidence: `.superpowers/sdd/2026-11-11-inventory-slots/`.

## Implemented behavior

- Change Slot has required dynamic Number slot (RED), base complexity 1/projection 1,
  Source null/negative metadata validation and another complexity 1 after validation.
  Runtime int conversion sets customTargetSlot and targetSlot, preserving shiftTargetSlot.
  It stops client prediction. Existing finite-number runtime checks remain unchanged.
- Item Presence has optional dynamic Number slot (BLUE), complexity 1 and Double
  result. It reads the parameter first; omitted slots use getTargetSlot, explicit
  slots use abs(intValue - 1), followed by the main inventory length modulus.
  Explicit input works without a CAD. Source overflow and negative-index behavior remain.
- Item Count has no ports, complexity 1 and declared Double with actual Integer
  result. It directly indexes mainInventory[getTargetSlot()], then sums matching
  item identities across main inventory only, ignoring metadata/NBT. Integer overflow
  remains observable. A null/itemless/zero/negative legacy stack has modern empty count 0.
  No armor slots are included. Logical slot 40 wraps for Presence but errors for Count.

The original three icons and seven keys per locale were migrated. Programmer now
has 126 entries and 129 choices over 25/25/25/25/25/4 pages.

## Focused checks

The missing-ID contract RED failed as expected: 1 test, 1 failure, exit 1, 13s.
GREEN passed four methods in 40s, with zero failures/errors/skips:

- InventorySpellPiecesTest.inventoryContractsKeepSourceMetadataAndDynamicPorts
- PsiCADCastingTest.rightClickExecutesTheSelectedSpellAfterServerPayment
- ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority
- ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices

The existing native CAD scenario covers count across metadata/NBT (11), armor
exclusion, empty stacks, integer overflow, explicit slots without CAD, omitted-slot
NO_CAD, and logical-offhand boundaries. A paid Change Slot 18 -> Delay -> Place
cast changes its live slot to 19 during suspension and then places red wool with
metadata 14, debiting the correct stack once. Inventory, armor and CAD data are
restored after the scenario. No shared fixture/bootstrap or test entry was added.

Independent review found one test omission: Change Slot was absent from the
existing prediction barrier loop, making its new parameter branch unreachable.
The ID was added and only the affected CAD method rerun; barrier-green passed 1/1
in 21s, zero failures/errors/skips. The reviewer confirmed the branch now executes.
Production and final test review: C0/I0/M0. Four distinct methods passed overall;
the rerun is not a fifth distinct test. No broad regression suite was run.

## Package

One offline reobfJar at the production commit passed in 11s. The fixed JDK25,
JAVA_TOOL_OPTIONS, worker count and dependency caches were unchanged. Archive
inspection verified 199 Java8 base classes, 169 common/API/entry classes, 136
Java21 variants, 141 Source/live/JAR resource matches and both seven-key locale
additions. Earlier runtime classes remain; class bytes outside changed source
families match the previous package. Common/API code remains client-isolated.
All 12 final paths, 7586 protected tracked files, seven local Source references
and the inherited untracked file matched their captured hashes before docs edits.

JAR SHA256: `F0EBFB205BC710A72B9E3F78A7B62184F9C9492A0E2F746AE7C53A0AADA65045`.

Coverage is 126/173 behaviors (47 remaining), 36/38 CAD definitions and 6/16
messages. This is component coverage, not whole-mod completion. Client, dedicated
server, multiplayer, Angelica visual/backend acceptance and full content parity
remain open. No launched-game result is inferred from native fixtures or packaging.
