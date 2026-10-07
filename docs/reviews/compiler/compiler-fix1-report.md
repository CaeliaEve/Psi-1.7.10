# Compiler final review — documentation fix wave 1 report

Status: DONE. Date: 2026-10-08.
Workspace: E:/codex/Psi-1.7.10; retained branch: port/legacy-foundation.
Dispatch base: cf4ba3b7e4dbf5761b1e30f9311d4aa18c244c0c.
Local commit: ddc2b6c — Document compiler validation scope and deferred maintenance.

## Per-finding disposition

1. **Source equality/hash precision — ADDRESSED.** Appended a correction to the
   local progress ledger without rewriting the historical Task 2 statement.
   Read source SpellPiece.java:426–447 directly: equals checks same class, x/y and
   canonical toNBT; hashCode is Objects.hash(x, y, toNBT()), without a class factor.
   Reinforced this distinction in parity-status and compiler-validation. Current
   production Action hashing remains unchanged. Full-content canonical serialization,
   aliases/extensions and observable sibling permutation parity remain acceptance gates.
2. **Inherited JDT/Spotless notices — DEFERRED WITH EVIDENCE.** New validation
   document links the final log and foundation review; it explicitly says final
   output is not warning-free, retaining JDT 4.19.0 → 4.19 and indentWithSpaces
   deprecation. An independent GTNH conventions/formatter maintenance update must
   revalidate locks, actual test discovery and downgraded artifacts. No toolchain
   change is requested or made in this wave.
3. **Inherited LWJGL timestamp/SNAPSHOT and writer limitation — DEFERRED WITH
   EVIDENCE.** New document records retained SNAPSHOT lock identity, configuration-
   limited timestamp normalization, exact artifact hashes and unsafe all-configuration
   writer regeneration; it links accepted foundation/build evidence. Strict verification
   and current locks remain mandatory. Later dependency/rendering work must inspect
   actual locked JARs and hashes, and cannot substitute Angelica-master interfaces
   for locked artifacts/backend operation. No verification bypass/config update.

## Files and scope

Committed exactly:

- docs/parity-status.md — source precision, Codec input boundary and validation link.
- docs/compiler-validation.md — accepted common scope, five behaviors, 100-test /
  Java 8 and runtime SHA-256 evidence, task freshness boundary, cache recovery,
  maintenance dispositions and remaining gates.

Local uncommitted/ignored working records:

- .superpowers/sdd/2026-10-06-psi-legacy-compiler/progress.md — append-only correction.
- .superpowers/sdd/2026-10-06-psi-legacy-compiler/compiler-fix1-report.md — this report.

Controller-supplied docs/reviews/compiler/ remains untracked and unstaged, for later
controller archival. No production/test/build/lock/verification files changed.
No suite rerun, mutation, cache deletion, temporary-directory cleanup, push or
publication. TDD is not applicable to this documentation-only correction; the
brief explicitly requires checking existing evidence without rerunning tests.

## Actual consistency checks

Ran a read-only PowerShell audit in the workspace with ErrorActionPreference=Stop:

- Parsed each XML in docs/reviews/compiler/evidence/task4-18-full-test-build-final-xml
  with Get-ChildItem / Get-Content / [xml] and summed attributes. Result: nine suites,
  tests=100, failures=0, errors=0, skipped=0. These are existing execution reports,
  not new tests run during this wave.
- Get-FileHash -Algorithm SHA256 against the runtime_jar path from
  controller-task-4-inspection.json, asserting equality with recorded sha256.
  Actual hash: 15dba9bba5b871dfb86c131defe7a38f8a6d8d27dde5cfc408e08bd4525d308a.
- Opened the actual runtime JAR using IO.Compression.ZipFile.OpenRead, counted
  vazkii/psi/*.class base entries and read their first eight bytes. All 29 have
  major version 52. Common isolation is the accepted controller/task report
  evidence; no game launch or renewed runtime isolation scan is claimed.
- Resolved every Markdown link in both delivered documents relative to its file
  with Join-Path/Test-Path. All 15 targets exist in the controller-provided archive
  or existing docs. Audit command exit 0.
- Read final task4-18 log and .exit: actual :test, BUILD SUCCESSFUL, exit 0, one
  executed and 28 UP-TO-DATE actionable tasks. Read task 4 report and checked
  task4-13/15/17 logs with rg: actual forced formatter execution; actual test/JAR
  output but failed Checkstyle resolution in 15; actual Checkstyle checks in 17.
  Checked task4-12 jsr305 downloads and task4-17 parent metadata downloads against
  the new recovery narrative. Read build baseline, Angelica notes and foundation
  review; inspected current build.gradle.kts/gradle.lockfile identities.
- git diff --check and git diff --cached --check: exit 0, no whitespace errors.
  Git emitted only configured LF-to-CRLF normalization notices when staging docs.
- git diff --cached --name-only/stat: exactly the two specified documents,
  111 insertions / 1 deletion. git commit exit 0.
- git show --stat --oneline HEAD confirmed ddc2b6c contains those two documents.
  Final git status --short shows only ?? docs/reviews/compiler/. Final
  git diff --check exit 0. The ignored ledger/report are intentionally not staged.

## Self-review and concerns

The brief checklist is complete. Both docs preserve all173/current-content,
canonical sibling ordering, real Codec validation before untrusted packet
compilation, world/caster/CAD/Programmer, gameplay and real client/dedicated-server/
multiplayer/Angelica combination gates. Default Availability is not presented as
progression. Native JDK 25 tests are distinguished from the Java 8 runtime JAR;
successful final up-to-date reuse is distinguished from actual execution and
initial configuration/cache failures are not counted as TDD RED.

No new correctness concerns. Deferred items remain explicit future acceptance or
maintenance requirements. Continue the approved independent energy plan after
controller directed re-review; this report does not claim game playability or
complete porting. No branch merge or removal performed.
