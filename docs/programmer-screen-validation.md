# Programmer screen and shared drawing validation

November 11, 2026. Production commits `c9ea0f5` and `75a6215` implement the
shared spell renderer and guarded legacy Programmer screen. The fixed increment
is `def5d180411965f8d98c1dd8bf5229aef3e49e3a` through
`75a6215cf50666a82dd960f2891792cd7bd99c2c`.

## Implemented behavior

Ordinary client activation opens a real GuiScreen through the sided proxy.
Existing drive and acceptor programming branches and the server's S35/END-tick
queue remain connected. S35 itself does not open a screen. The GUI uses the
accepted session, independent draft/history, number input, catalog, transforms
and codec. Every edit and send checks current connection/world/player identity;
ownership withdrawal preserves a browsable draft, and terminal identity loss
closes only this screen. Local sending does not claim a save acknowledgement.

The screen provides names, comments, parameter directions, numeric editing,
copy/cut/paste/delete/clear, undo/redo, grid transforms, guarded NBT import/export,
local compilation, CAD costs/tooltips and help. Text-field focus precedes grid
shortcuts. The real panel supplies 33 choices for 30 behaviors, in pages of
25 and 8, with source search rules and independent numeric presets.

The shared renderer draws source icons, numbers, connectors, parameter arrows
and comment marks. Its actual layout helper handles shared edges and NONE
connector channels without changing NBT. GUI grids and previews consume the
same renderer. Public Angelica GLSM protects state and matrices; native CAD and
tooltip drawing also restores both Java zLevel fields.

All 32 migrated PNGs match source bytes. Each language contains the 155 required
keys: English uses 152 source-derived keys; Chinese has 148 source originals,
four missing-key adaptations/translations; both add three local keys. The
version warning is adapted to avoid claiming comparable upstream versions.

## Executed checks

Each of the two new tests had a genuine assertion RED before implementation:
layout expected 2 arrows but got 0; panel expected 25 choices but got 0.
Both used nonnull empty declaration results, rather than failing class loading.

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*SpellRenderLayoutTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPiecePanelTest'
```

Each command exited 0 with **1 test, zero failures/errors/skips**: two distinct
new tests in total. The XML and source snapshots were independently checked.
The final GUI-only tooltip ordering change then passed
`spotlessApply compileJava`; unchanged panel/layout tests were not repeated.
The preceding 235-test server acceptance was retained without rerunning it.

After both task reviews and the whole-increment source review, the controller
executed this increment's single final packaging command:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit 0, `BUILD SUCCESSFUL in 8s`; reobfJar actually executed. A separate
Python ZIP/class-header inspection found:

- **125 base classes**, all major version **52** (Java 8).
- All nine required renderer/layout/nested and GUI/panel/button entries.
- Neither new test class in the distribution.
- All 32 source/JAR PNG hashes equal; all 37 Task1 files unchanged since GREEN.
- All 155 required keys per language present, without duplicate language keys.
- JAR SHA-256:
  `34A50EC518E3F2A51C6C017B3FB2F21A7AE12BC44D2CAE1BE3B5D1B33FB82DEC`.

The distribution and a stage-specific copy are retained. These checks verify
artifact structure and bytes, not actual game rendering.

## Actual client result and remaining acceptance

The fixed offline runClient was executed at 2026-11-11T02:55:37+08:00 on
`75a6215`. It exited 1 after 9 seconds before a game window opened:

```text
:downloadAssetManifest FAILED
Could not evaluate onlyIf predicate for task ':downloadAssetManifest'.
> Could not evaluate spec for 'Task satisfies onlyIf spec'.
```

Neither the ordinary output nor that invocation's daemon log exposed the inner
cause. Existing manifest files and absent checked assets directories do not
establish which asset or condition caused this failure. No alternative launcher,
download or build/environment change was used. The automatic jar/downgradeJar
prerequisites were separate from the subsequent final reobfJar above.

Six real-client groups remain unaccepted: activation/session event timing and
ownership/lifecycle; focused text/numeric/Chinese input; actual paging/search
and parameter controls; editing/history/transforms and extension preservation;
system clipboard and compilation/CAD/help feedback; fonts, scaling, clipping
and Angelica color/alpha/depth/zLevel restoration. Multiplayer and specific
Angelica backends likewise need actual observation.

Both task reviews and the whole-increment review passed without
Critical/Important findings. The final report explicitly records inherited
Spotless `indentWithSpaces` deprecation and Eclipse JDT `4.19.0` → `4.19`
suggestion, alongside the existing cache/Problems/JAVA_TOOL_OPTIONS/MIXIN
notices; successful commands are not described as warning-free.
A source-inherited Chinese Trick auto-naming mismatch remains a documented
Minor; manual naming works. See [review](reviews/programmer-screen-review.md).

All original reports, fixed diffs, RED/GREEN snapshots/XML/logs, source/resource
manifests, actual launch evidence and `root-artifact-verification.json` remain
under `.superpowers/sdd/2026-11-11-programmer-screen/`.
Final packaging evidence and the binary copy are in its `final-artifact/`.
Build/dependencies, old tests and shared fixtures were not changed.

Coverage stays **30/173 behaviors, 36/38 CAD components, 4/16 messages**.
World models, TESR, magical mode, tutorial and sharing are separate work;
this source/artifact acceptance does not establish a complete Programmer or port.
