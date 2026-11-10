# Numeric spell components validation

November 11, 2026. Implementation range
`b8db6e26aea6a51540a9d485223916455bd486c5` through
`8c77b9615bbd6dea7b89783a9c42ebb159d9dffa`.
The two production commits are `380af2a` and `8c77b96`.

Twenty-four source scalar/trigonometric operators and Pi/E/Tau now execute
through real document NBT, the existing compiler and per-cast execution.
The Programmer exposes all 57 implemented behaviors with original icons,
parameter colors and English/Chinese text. Its four connector presets yield
60 choices over pages of 25/25/10. Number input search and GUI tooltips now
recognize the actual Number parameter contract.

Source integer-divisor checks, product denominators, binary-double BigDecimal
modulus, negative-root behavior and deferred nonfinite consumption are retained.
Log checks its target before reading its base; `log(-1,Gamma(172))` reports
negativenumber rather than prematurely rejecting the base's Infinity.
The complete Gamma helper differs from its source only in whitespace.
Compile-time constant evaluation and Wrapper remain the next increment.

## Focused verification

Task1 ran the new numeric class before implementation:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*NumberSpellPiecesTest'
```

Exit 1, three tests/three failures/zero errors/skips. One failure is the real
missing subtract-registration assertion; the other two are unknown-piece
compilation exceptions, not independent behavior assertion REDs.

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*NumberSpellPiecesTest'
```

Exit 0, `BUILD SUCCESSFUL in 1m 16s`, three tests/zero failures/errors/skips.
The tests cover all 27 real behaviors, optional inputs, source numeric branches
and actual error consumption using codec-round-tripped native documents.

Task2 first ran only the new actual Number-search scenario:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch'
```

Exit 1, one assertion failure: expected datatype.number, got datatype.vector3.

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerPiecePanelTest'
```

Exit 0, `BUILD SUCCESSFUL in 1m 23s`, three tests/zero failures/errors/skips.
The two directly affected existing tests retain document independence, codec,
search, numeric choice, defaults, reset and wraparound coverage.

There are six distinct passing focused tests: four new tests and two updated
existing tests. The controller independently parsed XML/log/exit evidence and
matched all final source hashes. No historical suite or successful same-source
test was repeated. Both task reviews and the complete increment review passed
with no Critical/Important findings; see the
[review](reviews/number-spell-pieces-review.md).

## Distribution verification

The controller ran exactly one final packaging invocation:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit 0, `BUILD SUCCESSFUL in 10s`. Subsequent actual ZIP/class-header/hash
inspection confirmed:

- 131 Java8 base classes (major52), including 18 required runtime entries.
- 106 common/API/entry classes without direct client constant-pool symbols.
- Five specifically checked test classes excluded from the distribution.
- All 72 source/live/JAR model/image resource hashes match, including 27 new PNGs.
- Both locales append exactly 61 source values, preserve all prior bytes and
  keys, contain no duplicate keys, and match the JAR.
- All 259 protected files and eight final GREEN Java hashes match; the exact
  implementation scope is 37 files. Original pack format4 bytes are retained.

The separately retained artifact matches
`build/libs/psi-1.7.10-0.1.0-foundation.jar`, SHA256:

`897886036C088573AA3BD1DCDE1BDF777D40A879BC53435608008B0A0153645E`

Evidence, binary copy, fixed diffs, reports and independent root inspection
remain in `.superpowers/sdd/2026-11-11-number-spell-pieces/`.
No game was launched or retried. The previous pre-window
downloadAssetManifest onlyIf failure remains undiagnosed beyond its reported
predicate. Actual editing/casting, font/icon display, GL and Angelica backend
acceptance remain open. Inherited build-output and Chinese automatic-name
observations remain deferred. Current counts are **57/173 spell behaviors,
36/38 CAD components and 4/16 messages**; this is not a complete port.
