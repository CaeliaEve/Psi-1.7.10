# Psi for Forge 1.7.10

The current migration checkpoint is **173/173 spell behaviors (100%)**,
**38/38 physical CAD components**, and **16/16 registered network messages**.
All five spell entities are registered. The remaining work is concentrated in
full utility-item/recipe/resource parity, entity and Angelica rendering,
tutorial/configuration compatibility, and launched-game/multiplayer acceptance.
The latest JDK 25 `compileJava compileTestJava` build passed, as did the focused
catalog, auxiliary-network, and base-registry tests.

This is an independent backport of Psi by Vazkii and its contributors. The target
is the full Psi 110 content baseline recorded in `docs/source-inventory.json`.
The approved design is in `docs/approved-design.md`.

Rainbow/Psi dynamic colorizers and contributor palettes are now registered, bringing
physical CAD component coverage to **38/38**, with the original **36 static definitions**
unchanged. All nineteen colorizer items use Source craft attribution and native item
layers; CAD DYE reconstruction injects root contributor data without changing ID-only
slot storage. The existing native CAD registration method passed in 32s after its
expected missing-item RED. Two independent reviews passed. The final package at
97e67c0 passed in 10s after restoring original locale newline bytes; archive inspection
found 215 Java8 base classes, 180 common/API/entry classes, 141 Java21 variants and
155 Source/live/JAR resource matches. Spell/message coverage stays **129/173 and 6/16**.
See [colorizer validation](docs/colorizers-validation.md). Recipes/material acquisition,
actual client rendering and full game/multiplayer acceptance remain open.


The current foundation preserves spells through real legacy NBT and implements
grid editing transforms. Registered CADs support component stats, batteries,
time/vector memory and bullet sockets with persistent selection. Ordinary spell
bullets and spell drives preserve spell documents in native item NBT; bullet
programming splits one item into the real player inventory or drop path. Native
player energy, damage deduction and three synchronization messages have
automated Forge fixture coverage. CAD right-click now compiles the selected
ordinary bullet, checks CAD limits, posts cancellable casting events, pays
server-side energy and executes the spell; clients predict only the explicitly safe
prefix. Add Motion and Mass Add Motion now share native entity motion aggregation,
owner/tracker synchronization and prediction reconciliation through a fifth message.
Blink and Mass Blink use immediate relative movement and independent client prediction
reconciliation through a sixth message.
Programming updates the selected
bullet and applies a transient ten-tick casting cooldown.
The native Programmer block now stores independent spell/owner data, programs
bullets and selected CAD sockets, imports/exports spell drives, and receives
validated edits through a server END-tick queue. Its native tile packets carry
a runtime instance identity so stale edits cannot target a replacement block.
An independent Programmer draft core preserves extension NBT through edits,
provides 25 undo steps and redo, and follows the source numeric input rules.
The client session now binds that draft to validated native snapshot provenance,
preserves it when ownership changes, and stops edits after identity loss. A
source-backed catalog exposes the 170 current behaviors and four connector presets.
Ordinary client activation now opens a guarded Programmer screen with editing,
history, search/paging, compilation feedback and NBT import/export. Its grid and
previews share an Angelica renderer using original PNGs and migrated English/
Chinese text. Two focused data tests and final runtime packaging passed; actual
GUI and GL acceptance remains open because the attempted client launch failed
before opening a game.
The Programmer block now selects its six-part source JSON model and active
textures through GTNHLib, including independent inactive item rendering and
the metadata needed to load models from the packaged mod. Source resources,
locked-API compilation and final Java8 packaging are verified; model visuals
and animation still require game acceptance.
The Programmer now also projects its authoritative spell through a native TESR,
with source normal/magipsi transforms and animation, panel/text lighting and
independent Angelica/native brightness restoration. Live font bounds include
long labels and names. One focused bounds test and final packaging passed;
that checkpoint's distribution contains 127 Java8 base classes. Actual projection visuals,
GL state and Angelica backend acceptance remain open.
The common compiler executes 160 of 173 source
component behaviors in isolation, including 27 new scalar operators/constants,
20 vector operators and seven explicit player/CAD selectors. The original
18 vector operators allocate or copy results; the two piecewise operators preserve
the source shared Vector3.zero result. The new
numeric behaviors and actual Programmer catalog passed focused verification
and independent review. Compile-time constants and Wrapper now supply static
bounds; real server END ticks resume per-cast Delay sessions with saved results
and no repeated payment. Error Suppressor, conditional Die, Evaluate and integer
Random now run through the same compiler and paid CAD continuation path.
The Programmer exposes their original icons/text and source sorting names.
Error Catcher now binds a reachable handler during compilation and recovers
only its failing action using the same cast's raw fallback value. Real server
END continuation preserves the original handler and paid cast.
CAD vector-memory reading and saving now use the original inventory CAD.
Successful saves lock the slot for that cast, including across Delay;
new casts receive independent locks. The Programmer includes both original
icons and bilingual text. That increment's ten focused methods and independent review passed.
Entity position, height and health now preserve the original live reads,
player-local eye-height formula and raw Float results. Their ten focused
methods and independent reviews passed.
Six list operators now preserve source entity references, duplicate entries,
set-operation choices and error/read ordering. The Programmer displays their
original icons, bilingual text and real list types over four pages. Twelve
focused methods and independent reviews passed. That checkpoint contains 155
Java8 base classes and 90 matching source resources.
Random Entity now returns an original list reference; Remove From List copies
the container and removes only the first equal entity. Their original resources
and Programmer types are present. Thirteen focused methods and independent
reviews passed; the final Java8 distribution was inspected.
Vector piecewise minimum/maximum now preserve source Math.min/max, both-input
read ordering and the shared mutable Vector3.zero result, including later-call
changes to earlier results. Thirteen focused methods and independent reviews
passed. That checkpoint contains 155 Java8 base classes and 94 matching source
resources.
Entity Motion now uses independent target-player position samples at START ticks,
with source threshold/velocity fallback and death, dimension and Clone clearing.
Its original icon and bilingual Programmer text are included. Six focused methods
and independent reviews passed. That checkpoint contains 155 Java8 base classes
and 95 matching source resources; full Eidos rewind remains separate work.
Closest To Point now returns the original entity nearest to a query point,
using raw legacy coordinates, source tie behavior and error ordering. Its
Programmer entry, original icon and bilingual text are present. Six focused
methods and independent reviews passed; the final Java8 JAR contains 155 base
classes and 96 matching source resources. Full Sable sublevel geometry remains
open.
Six Nearby selectors now query the real legacy World/Chunk path for items, living
entities, players, falling blocks, animals and enemies. They share source radius,
parameter fallback and filtering order; original icons and bilingual text are
available in the Programmer. Six focused methods and independent reviews passed.
The resulting Java8 JAR contains 157 base classes and 102 matching Source resources.
Nearby Rideables now includes ordinary minecarts, boats and currently saddled
horses/pigs, with its original Programmer icon and text. Six affected existing
methods passed; the inspected JAR has 157 Java8 base classes and 103 matching
Source resources.
Closest To Line now selects the closest original entity to a finite segment,
including endpoint clipping, coincident endpoints and source tie/error behavior.
Its original icon and bilingual Programmer entry are present. Seven focused
methods and independent review passed; the inspected Java8 JAR contains 157
base classes and 104 matching Source resources.
See [validation](docs/closest-line-validation.md).
Entity Look and Entity Axial Look now preserve raw projectile/falling-block
motion, modern float view angles and axis ties. The existing proxies retain
living-head yaw and local-player body/head behavior while keeping client types
out of common code. Both original icons and bilingual Programmer text are present.
Six affected methods passed across the initial run and one resource-only rerun;
independent reviews and the single final JAR inspection passed.
See [validation](docs/entity-look-validation.md).
All thirteen potion tricks now execute through the real CAD, applying native
effects with source costs, levels, duration and immunity/range rules. A shared
implementation covers movement, utility, defense and harmful effects. Each effect
passed native server payment, effect-state and S1D synchronization checks using
the existing transport. Original icons/text are available over five Programmer
pages. Eight focused methods passed across the initial run and a metadata-only
fix rerun; independent reviews and the final JAR inspection passed.
See [validation](docs/potion-tricks-validation.md).
Add Motion and Mass Add Motion now include safe-prefix CAD prediction, authoritative
motion messages and native flight-counter adaptation. Die and Save Vector participate
in that prefix. Eleven targeted methods and actual JAR inspection passed; launched-game
and Angelica acceptance remain open. See [validation](docs/add-motion-validation.md).
Blink and Mass Blink now preserve body-yaw direction, signed distance, entity/range
checks, zero offsets and ordered group effects. Both original icons and bilingual
text are available in Programmer. Eight focused methods and independent reviews
passed, followed by the single final JAR inspection.
See [validation](docs/blink-validation.md).
Mass Exodus and Ignite now use the authoritative motion and native legacy burning
paths, preserving parameter/metadata ordering and blocking client prediction.
Their original icons/text are available. Five distinct targeted methods, independent
reviews and final artifact inspection passed. Ignite follows native 1.7.10 burning
and Fire Protection rather than adding modern BURNING_TIME attributes.
See [validation](docs/exodus-ignite-validation.md).
Nearby Smeltables and Smelt Item now share native furnace lookup, with one-input
consumption and independent output stacks through authoritative CAD casting.
Original icons/text, five focused methods, independent reviews and the final JAR
inspection passed. See [validation](docs/smelting-validation.md).
Overgrow and Till now use native bone meal/hoe behavior, including Forge events and
temporary tools that retain the held CAD. Four targeted methods, independent
reviews and artifact inspection passed. See [validation](docs/overgrow-till-validation.md).
Explode and Smelt Block now use native explosion events and furnace/block replacement
through paid CAD casting. Raw explosion power, liquid behavior, BreakEvent order,
output effects and prediction barriers have focused coverage. Five distinct methods,
independent reviews and the single final JAR inspection passed.
See [validation](docs/explode-smelt-block-validation.md).
Break Block and Break In Sequence now preserve native harvesting, tool selection,
CAD harvest tiers and delayed tool replacement. Five distinct focused methods,
independent reviews and final artifact inspection passed. See
[validation](docs/harvesting-validation.md). Full game/Angelica acceptance remains open.
Smelt Block Sequence and Till Sequence now preserve per-block event cancellation,
continuation, fractional billing and their distinct radius checks. Six focused
methods and the final artifact inspection passed; see
[validation](docs/block-sequences-validation.md).
Place Block, Place In Sequence and Switch Target Slot now preserve per-cast slot
state through Delay and use native placement callbacks with inventory debit and
directional context. Five distinct focused methods and the final JAR inspection
passed; native engine boundaries and remaining acceptance are recorded in
[placement validation](docs/placement-validation.md).
Change Slot, Item Presence and Item Count now preserve live target slots through
Delay, Source slot arithmetic, item identity counting and legacy empty-stack
semantics. Four focused methods and final artifact inspection passed; see
[inventory validation](docs/inventory-slots-validation.md).
Conjure Block, Light and Block Sequence now create real native blocks with original
mode/repeat/lifetime rules and colorizer snapshots. Sparkle outlines and Wisp lights
use the original textures through Angelica GLSM. Four focused methods, independent
source/API reviews and artifact inspection passed; actual visuals remain unaccepted.
See [conjure validation](docs/conjure-validation.md).
See
`docs/parity-status.md`, `docs/vector-cad-validation.md`,
`docs/cast-selectors-validation.md` and
`docs/spell-items-magazine-validation.md`, `docs/cad-casting-validation.md`
and `docs/programmer-server-validation.md`, `docs/programmer-editor-validation.md`,
`docs/programmer-client-data-validation.md`, `docs/programmer-screen-validation.md`
and `docs/programmer-block-model-validation.md`,
`docs/programmer-tesr-validation.md`, `docs/number-spell-pieces-validation.md`
and `docs/wrapper-delay-validation.md`, `docs/execution-control-validation.md`,
`docs/error-catch-validation.md`, `docs/memory-validation.md`,
`docs/entity-readers-validation.md`, `docs/list-pieces-validation.md`,
`docs/list-selection-validation.md`, `docs/vector-piecewise-validation.md`,
`docs/entity-motion-validation.md`, `docs/closest-point-validation.md`,
`docs/nearby-six-validation.md`, `docs/nearby-vehicles-validation.md`
for evidence and remaining acceptance.
The Programmer server stage passed independent overall review on November 11,
2026 with no Critical/Important findings. The message-count documentation Minor
is corrected; two inherited environment Minor findings remain deferred. See
`docs/reviews/programmer-server-review.md`.
The Programmer GUI, launched-game casting and Angelica rendering have not been
accepted. This is not a playable release or a complete Psi 110 port.

## Build

Use JDK 25 for Gradle. The distributed mod targets Java 8 base bytecode through
JVM Downgrader; GTNHLib supplies its runtime stubs. Set Java only in the shell
used for this build, for example in PowerShell:

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
./gradlew.bat test
./gradlew.bat build
```

The wrapper pins Gradle 9.4.0 and GTNH conventions 2.0.27. Minecraft is 1.7.10
with Forge 10.13.4.1614. Dependency locks and SHA-256 verification record the
resolved build baseline. See `docs/build-baseline.md` for exact artifacts and
validation, and `docs/progress.md` for implementation status.

If your network requires a proxy, pass Java's `-Dhttps.proxyHost` /
`-Dhttps.proxyPort` and corresponding HTTP properties for that invocation.
Gradle does not automatically use the shell's `HTTPS_PROXY` variable. Do not
store proxy credentials or machine-specific JDK paths in this repository.

Angelica and GTNHLib are required on both installation sides. The foundation
does not initialize client rendering from common code. Dependencies are separate
artifacts and are not bundled into Psi. Successful unit tests do not establish
a full client or dedicated-server launch test.

## Attribution and license

Psi was created by [Vazkii](https://github.com/Vazkii/Psi). This backport alters
the platform/build target and is not an official upstream release. See `NOTICE`,
`LICENSE`, and the preserved upstream license source in `docs/licenses/`.
