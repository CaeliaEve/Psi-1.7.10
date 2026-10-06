# Task 3 report — legacy spell grid transforms

Date: 2026-10-06. Branch `port/legacy-foundation`, base
`b025cca22abec84dc10550d260742c5fda7ca130`.
Local commit: `4295312140dc83a6fa5f66ad72050b8f9aa82b0c`
(`feat: retain spell grid editing transforms`). No remote publication.

## Implementation and handoff

`SpellGridTransforms` provides the static in-place `rotate`, `mirrorVertical`,
and `shift` methods from the task brief. `rotate(false)` moves `(2,7)` to
`(7,6)` and changes TOP (1) to LEFT (3); `rotate(true)` reverses it. Vertical
mirroring maps `(2,7)` to `(2,1)` and swaps TOP/BOTTOM. Every `params` child is
interpreted as a direction, including unknown parameter names. OFF stays 0.
Unknown piece IDs, nested data, and grid-entry extension tags survive each
operation because transformed pieces use the package-level data-plus-entry
constructor.

Rotation and mirroring prepare a complete replacement grid before writing any
slot. A malformed parameter type or value raises `IllegalArgumentException`
with the `params` field path and leaves the original grid unchanged. `shift`
also validates parameter fields. It checks every destination with `long`
arithmetic before applying the new grid;
an out-of-bounds component prevents all movement. A dry run changes nothing.
An empty grid returns false; a nonempty zero-offset shift returns true.

The next editing/compilation task can call these methods on `SpellDocument`
without registering components. It may serialize afterward with
`SpellDocumentCodec.write`, which still validates piece structure. No compiler,
runtime spell execution, UI, or Minecraft launch is included in this task.

## TDD and verification evidence

All commands ran in `E:/codex/Psi-1.7.10` with process-local
`JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2` and
`JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`. Gradle was invoked with
`--offline --console=plain` against existing locked dependencies; strict
dependency verification remained enabled. Every command and exit code is saved
under `evidence/` with the names below.

| Step | Command | Exit | Observed result |
| --- | --- | ---: | --- |
| Reflective class red | `gradlew.bat test --tests *SpellGridTransformsTest` | 1 | One JUnit assertion failure: `SpellGridTransforms is not implemented`, caused by `ClassNotFoundException`; compilation succeeded. `task-3-class-red.log` |
| Minimal class green | Same directed command | 0 | One test passed. `task-3-class-green.log` |
| Rotation red | `gradlew.bat test --tests *SpellGridTransformsTest.rotateFalse*` | 1 | Expected missing `rotate` method assertion. `task-3-rotate-red.log` |
| Mirror red | `gradlew.bat test --tests *SpellGridTransformsTest.mirrorChanges*` | 1 | Expected missing `mirrorVertical` method assertion. `task-3-mirror-red.log` |
| Shift red | `gradlew.bat test --tests *SpellGridTransformsTest.shiftChecks*` | 1 | Expected missing `shift` method assertion. `task-3-shift-red.log` |
| Initial directed green | `gradlew.bat test --tests *SpellGridTransformsTest` | 0 | Eight transform tests passed. `task-3-directed-green.log` |
| Shift validation red | `gradlew.bat test --tests *SpellGridTransformsTest.invalidShiftParameter*` | 1 | Assertion expected a field error but shift accepted a malformed parameter. `task-3-shift-validation-red.log` |
| Final formatting | `gradlew.bat spotlessJavaApply` | 0 | Java formatting applied. `task-3-format-final.log` |
| Final directed green | `gradlew.bat test --tests *SpellGridTransformsTest` | 0 | Nine transform tests passed. `task-3-directed-green-final.log` |
| Final full tests | `gradlew.bat test` | 0 | Test task executed after formatting. `task-3-test-final.log` |
| Final strict build | `gradlew.bat build` | 0 | Spotless Java/misc and Checkstyle main/test passed; build successful, 29 actionable tasks (8 executed, 21 up to date). `task-3-build-final.log` |

Final JUnit XML copies are `task-3-transform-results.xml` (9),
`task-3-codec-results.xml` (12), and `task-3-mod-results.xml` (2). Together
they report 23 tests, zero failures, errors, or skips. The final build's test
task was up to date after the immediately preceding full test run.

## Review and limits

Self-review checked the brief's coordinate and direction tables against the
approved source, entry-extension preservation after serialization, malformed
parameter atomicity, dry-run behavior, integer extremes, and the complete
diff. No build files or dependencies changed. `docs/progress.md` now states
task 1's original storage boundary as historical so it does not conflict with
task 2's completion. Existing convention warnings about Eclipse JDT version
and deprecated Spotless `indentWithSpaces` appeared during formatting/build;
they did not fail either command and were outside this task's allowed scope.
`git diff --cached --check` had no errors before commit; post-commit
`git status --short --branch` showed only the branch header and no changes.

## Review round 1 — shift validates later pieces after a boundary failure

Review found that `shift` returned `false` as soon as an early component moved
out of bounds, so a malformed parameter on a later component did not produce
the required field error. The new test puts a valid piece at `(0,0)` and a
piece with a string `params.foreign` at `(8,0)`, then shifts left. Before the
fix, the assertion expecting `IllegalArgumentException` failed: `shift`
returned `false`. The scan now records an out-of-bounds destination and
continues validating all components. It returns `false` only after the scan
if there are no invalid parameter fields.

All commands used the same process-local JDK, JVM options, offline mode and
strict dependency verification described above. New logs are in `evidence/`.

| Step | Command | Exit | Observed result |
| --- | --- | ---: | --- |
| Combination red | `gradlew.bat test --tests *SpellGridTransformsTest.shiftReportsLaterInvalidParameter* --offline --console=plain` | 1 | One JUnit assertion failure at the expected exception assertion, not a compilation failure. `task-3-review1-red.log` |
| Format | `gradlew.bat spotlessJavaApply --offline --console=plain` | 0 | `task-3-review1-format.log` |
| Directed tests | `gradlew.bat test --tests *SpellGridTransformsTest --offline --console=plain` | 0 | 10 transform tests passed. `task-3-review1-directed.log` |
| Full tests | `gradlew.bat test --offline --console=plain` | 0 | Test task executed. `task-3-review1-test.log` |
| Strict build | `gradlew.bat build --offline --console=plain` | 0 | Spotless and Checkstyle passed; 29 actionable tasks, 6 executed and 23 up to date. `task-3-review1-build.log` |

Final XML copies are `task-3-review1-transform-results.xml` (10),
`task-3-review1-codec-results.xml` (12), and `task-3-review1-mod-results.xml`
(2): 24 tests total, zero failures, errors, or skips. The preexisting JDT and
Spotless deprecation warnings remain deferred for build configuration review.
The review fix was committed locally as
`e271c4333d9ba7f8bf3ac3522003a4c5ab75a1b5`
(`fix: validate all spell pieces before rejecting shift`). Post-commit
`git status --short --branch` showed only the branch header.
