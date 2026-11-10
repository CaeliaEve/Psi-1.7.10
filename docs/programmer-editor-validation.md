# Independent Programmer editor validation

Validated November 11, 2026 (Asia/Hong_Kong), at production commit
`e861a41f92b74b25826c3f14c3a6db767b6d9dd6`.
Task/stage BASE: `88278135de4cf3549141dd8ef9532a3a35ab6b3e`.

The five-file increment adds extension-preserving `withName`/`withData`,
an independent draft with atomic Codec validation, 25 undo steps and redo,
and the source numeric keystroke/Backspace rules. It introduces no client
singleton, GL, tile mutation or network behavior.

## Commands and observed results

The implementation used the fixed JDK25/Gradle environment recorded in the
plan. No build configuration, dependency, native hook, old test or shared
fixture changed.

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerEditorTest'
```

Before implementation: exit **1**, `BUILD FAILED in 1m 7s`; **2 tests /
2 failures / 0 errors / 0 skipped**. One assertion required the missing
detached document; the other contained 12 source-number assertion failures.
The actual source, log and XML were retained before behavior was implemented.

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerEditorTest' --tests '*SpellDocumentCodecTest' --tests '*SpellGridTransformsTest' reobfJar
```

After implementation: exit **0**, `BUILD SUCCESSFUL in 1m 17s`.
Fresh XML contains **24 tests / 0 failures / 0 errors / 0 skipped**:
editor 2, codec 12, transforms 10. Tests use actual NBT and compiler execution,
including the output changing 4.0→7.0 and returning to 4.0 after undo.
The preceding 235-test server acceptance was not repeated.

The retained distribution JAR has **106 base classes**, all Java8 (major 52),
including ProgrammerEditor and ProgrammerNumberInput. SHA-256:
`C6987D246047024106591A7A9C2A530A7304A9BEEB18A8CE1587613CE076B5E6`.

## Independent review and evidence

Independent specification, quality and whole-increment integration review
accepted `8827813..e861a41` with **no Critical/Important findings**.
The reviewer checked model-copy boundaries, Codec/transform integration,
source numeric rules, actual RED/GREEN XML, source hashes and JAR headers.
The RED/GREEN test differences were only comments and formatting.
Existing cache/Spotless/JDT/Mixin/JAVA_TOOL_OPTIONS notices remain a
nonblocking tooling observation; this increment did not change the toolchain.

The controller independently parsed the 24 testcases, matched all five live
task hashes to GREEN, checked both class entries and all base class versions,
and matched the retained JAR hash. Fixed Git scope contains exactly five task
files, with no old test, fixture or build changes.

Original source snapshots, hashes, logs, XML, JAR and independent review remain
in `.superpowers/sdd/2026-11-11-programmer-editor/`, including
`task-1-report.md`, `task-1-review.md`, `task-1-red/`, `task-1-green/`
and `red-green-test-format.diff`. Documentation bookkeeping does not represent
an additional test or build run.

This acceptance covers the independent editor core. Actual GuiScreen, snapshot
session, input focus, font/clipboard, multiplayer, models/TESR and Angelica
rendering remain separate work. Coverage remains **30/173 behaviors,
36/38 CAD components, 4/16 messages**; the full approved port remains active.
