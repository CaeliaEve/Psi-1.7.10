# Execution control validation

November 11, 2026. Implementation range
`d30810a0609de4b7819690ccb6c40d8bf3c7c8e2` through
`054e1434af2507c42e4de89905ff1f6a5ea4f15f`.
Production changes are `592ac11` and `45b941b`; test-only review fixes are
`50e0a86` and `054e143`.

Four source behaviors now use the real NBT compiler/runtime:

- Error Suppressor sets the metadata flag. Errors still terminate the session;
  only runtime error chat is hidden.
- Die reads its double target and stops strictly inside (-1,1). Both endpoints
  continue. Its source client-prediction integration remains open.
- Evaluate leaves execution of its dependency to the compiler and does not read
  its parameter. A raw NaN dependency remains stored without an extra nan error.
- Random reads max before min, retains int truncation/subtraction/addition, and
  defaults only a null or failing minimum parameter read to zero.

The actual Programmer exposes all four with original icons and bilingual text.
Source sorting names put connectors/cross and the suppressor before translated
names. Target stable insertion remains intact; actual source registry/event
tie order was not established.
Common coverage is **63/173**, with 63 entries/66 choices over 25/25/16 pages.
CAD definitions and messages remain 36/38 and 4/16.

## Focused verification

Each task retains its original assertion RED, exact command, complete log,
exit, XML and source copies. The final evidence covers eight distinct methods:

| Class | Original RED | Final GREEN |
| --- | --- | --- |
| ExecutionControlTest | 1 test, 1 failure | 2 tests, zero failures/errors/skips |
| LegacyExecutionControlTest | No separate RED | 1 test, zero failures/errors/skips |
| ProgrammerPieceCatalogTest | 1 test, 1 failure | 3 tests, zero failures/errors/skips |
| ProgrammerPiecePanelTest | 1 test, 1 failure | 2 tests, zero failures/errors/skips |

Final commands:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ExecutionControlTest' --tests 'vazkii.psi.common.legacy.player.LegacyExecutionControlTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

Both exited0, in 17s and 21s respectively. Review fixes added finally cleanup for
consumed unexpected packets and extracted one class-local icon-hash helper.
Only the original affected classes were run after those source changes; the
original successful runs remain archived. No historical suite or unchanged
successful test invocation was repeated.

The native test uses one loader/environment/preInit. Real CAD casts pay
1000→875 and post Pre/Post once. Registered START/END events resume
Delay→debug7→Die(.5), produce only 7.0 and never execute debug9 or pay again.
A separate helper reuses its player for the same delayed divide failure with
and without the real suppressor: both casts terminate and retain payment;
only the unsuppressed cast emits one dividebyzero chat.

The directory checks retain numeric search across every page, numeric-only
filtering, vector exclusion, independent 2.5 choice, fresh NBT/default/reset,
debug/delay selection and last→first→last wrapping. The new actual entries also
compile and execute through their real behaviors.

Task and whole-increment independent reviews passed with no new Critical,
Important or Minor findings. All 16 final files match their GREEN copies;
the aggregated Java manifest contains 10 files.

## Distribution verification

The controller ran one final command at `054e143`:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit0, `BUILD SUCCESSFUL in 10s`. Actual ZIP/class/hash inspection found:

- 142 Java8 base classes; all 138 previously delivered base class names retained.
- 117 common/API/entry classes inspected for client dependencies.
- 88 separate multi-release helper classes, outside the base-major52 check.
- All 76 checked test-source families excluded, with no test infrastructure.
- 78 source/live/JAR resources matched, including four new original PNGs.
- Ten new source values per locale, no duplicate keys, both complete old
  language byte prefixes preserved and JAR language bytes equal to live files.
- All 294 protected files, 34 unique source references/40 manifest rows,
  ten GREEN Java hashes and the inherited `.mixin.out` path/hash preserved.
- Exactly 16 implementation paths, original pack-format4 bytes and a matching
  separate JAR copy.

The first static inspection falsely rejected the inherited Forge
`@SidedProxy` string. The corrected checker allows only that exact value in
Psi.class after proving its complete bytes equal the SHA-verified preceding
JAR's class. All other slash/dot client-symbol checks remain active. The old
checker and diagnosis remain preserved; this correction required no rebuild.

The JAR `build/libs/psi-1.7.10-0.1.0-foundation.jar` has SHA256:

`5E17B74F162D57E3D7CE5CDBA3067894B09082F95760066533293B1A72E813F0`

Evidence and the artifact copy remain in
`.superpowers/sdd/2026-11-11-execution-control/`.
See [review](reviews/execution-control-review.md).

Game, multiplayer, GL, fonts and Angelica backend acceptance remain open,
as do Die client prediction and the inherited build-output/Chinese
automatic-name spacing observations. The earlier pre-window
downloadAssetManifest onlyIf failure was not retried or diagnosed here.
The full Psi port remains active.
