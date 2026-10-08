# Task 1: isolated player persistence

Implemented PlayerPsiState and seven real Minecraft NBT behavior tests. Production scope is exactly the two dispatched files; no compiler, build, dependency lock/verification, entrypoint, event, CAD or calculation changes. Parent performs the independent specification/quality review after this handoff.

## Interface handoff

Package `vazkii.psi.common.legacy.player`, final public class, implicit public no-argument constructor. Mutable scalar methods: `availablePsi()` / `availablePsi(int)`, `regenCooldown()` / `regenCooldown(int)`, `overflowed()` / `overflowed(boolean)`. Defaults are 0 / 0 / false, with no capacity or initial-full-energy assumption. `read(NBTTagCompound)` replaces existing state; `write()` returns a detached compound; `copy()` duplicates scalars, root and custom data. `customData()` lazily initializes internal empty data and returns a detached deep copy. `customData(NBTTagCompound)` takes a detached deep copy. Callers edit a retrieved custom compound and explicitly set it back. NBT parameters are non-null; no null semantics were specified.

Energy tags retain original `getInteger` / `getBoolean` semantics, including numeric coercion, missing and wrong-typed defaults. The state preserves root extension data and known anchor values; writes known anchors as five Doubles and one Int, including zero defaults. It overwrites the three known energy tags. Fresh state/copy omit customData until first getter/setter/read; reading an absent customData initializes the empty saved compound. Unknown root and nested data are deep copied, including lists. There is no serialization of new transient casting/animation/loop state.

## Source baseline

Before reading PlayerData.java, SHA-256 matched `evidence/source-baseline.json`: `9106a0497b2cfb6ad70101f01d89f44aa6323bd120e0b38afc7ce5ced0334bc0`. Read only its getCustomData/readFromNBT/writeToNBT section. A final source recheck is saved in `evidence/task1-09-source-check.json` and matches. Dispatch HEAD was `60b07e7ea6241665221c156d94c2055aeccc7234`, branch `port/legacy-foundation`.

## TDD and verification evidence

All commands ran from `E:/codex/Psi-1.7.10` with JAVA_HOME=`E:/codex/.tools/java/jdk-25.0.2`, JAVA_TOOL_OPTIONS=`-Xms8m -Xmx64m -XX:+UseSerialGC`. Common Gradle flags: `--offline --no-daemon --max-workers=1`. No dependency/cache recovery needed. Logs, exits and XML directories below are under this energy workspace's `evidence/`; no old compiler workspace was read or written.

1. RED: `./gradlew.bat test --tests '*PlayerPsiStateTest' --offline --no-daemon --max-workers=1`: `task1-01-missing-class-red.log`, `.exit` (1), `task1-01-missing-class-red-xml/`. One actual test fails AssertionFailedError with ClassNotFoundException and explicit message that state must exist; no production file existed.
2. Added scalar-only class, replaced reflection with direct construction/getters. Same command: `task1-02-initial-green.log`, `.exit` (0), `task1-02-initial-green-xml/`: 1 test passes.
3. `task1-03-persistence-red.log` and XML record an intermediate reflection method-signature failure (2 tests, 1 failure). This is NOT persistence behavior evidence. The parent requested strict direct-call behavior testing; signatures were added as inert stubs and this temporary reflection test was removed.
4. Behavior RED before persistence implementation, same command: `task1-04-behavior-red.log`, `.exit` (1), `task1-04-behavior-red-xml/`: 7 executed, 6 assertion failures. Real fixtures fail for anchor default tags, empty customData after read, round-trip scalar loading, setter/getter custom contents, read/write deep copy, and copied state contents. Only scalar initial defaults pass. Stubs did nothing/returned empty state; no persistence implementation preceded these failures.
5. Behavior GREEN after implementing read/write/copy/customData, same command: `task1-05-behavior-green.log`, `.exit` (0), `task1-05-behavior-green-xml/`: 7 tests, zero failures/errors/skips.
6. `./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1`: `task1-06-format.log`, `.exit` (0). Formatted only newly added Java files; git status confirms no existing source changed.
7. Final `./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`: `task1-07-full-test-build.log`, `.exit` (0), `task1-07-full-test-build-xml/`. BUILD SUCCESSFUL, 107 tests, zero failures/errors/skips, 13 tasks executed and 16 up-to-date. Test execution, compilation, downgrade, jar/reobf, Spotless Java and Checkstyle Main/Test actually ran. Existing JDT version and indentWithSpaces deprecation notices remain; output is not warning-free.
8. `python .superpowers/sdd/2026-10-06-psi-legacy-energy/inspect-delivery.py`: `task1-08-inspection.json`, `.exit` (0). Inspector confirms 107 tests, Forge contract discovery, runtime base classes at major 52/Java 8 and no common/client, LWJGL or Angelica GLSM references. Runtime jar SHA-256 is recorded there.

## Tests and self-review

Tests cover fresh zero energy/cooldown/overflow, five anchor Double zero tags and anchor Int zero, lazy customData including fresh copy, actual fixture availablePsi=1234/regenCd=17/overflowed=true and all six anchor values, custom nested compound/list and unknown root data, energy overwrites, read-write-read stability, replacing prior state, missing/wrong-typed/numeric-coerced getters, read input mutation, write output mutation, detached custom getter/setter, and independent copy mutations. Expected values are fixture literals; no mocks or custom NBT emulation.

Self-review found no remaining functional issue: removing an NBT copy breaks isolation assertions; omitting anchor/unknown-root preservation breaks fixture/default assertions; replacing getters with format validation or changing zero defaults breaks legacy semantics assertions. Direct-field copy retains the uninitialized customData state, which round-tripping a fresh copy through read() would lose. No unrelated files changed. The two Java files are the only files staged for the implementation commit; the report/evidence remain in the ignored SDD workspace.

## Boundaries / concerns

This proves isolated persistence and common/runtime artifact properties, not actual client, dedicated server, multiplayer, entity binding/death/dimension lifecycle, synchronization, player events, Eidos behavior, actual CAD capacity/battery, damage or casting. Regeneration and deduction classes remain subsequent tasks. Existing formatter notices are inherited and outside this task. Independent review remains the parent's next gate.

Implementation commit: d804370 — feat: add isolated legacy player psi state. Only the specified production/test files are committed.
