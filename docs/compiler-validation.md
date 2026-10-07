# Compiler validation scope

The basic compiler gate accepts isolated common compilation/execution over real
Minecraft NBT and five source-derived behaviors. The [overall review](reviews/compiler/compiler-review.md)
accepted specification and quality with zero Critical/Important and three Minor
findings at `cf4ba3b7e4dbf5761b1e30f9311d4aa18c244c0c`. This is unit/report/artifact
evidence, not in-game spell casting, a playable port or complete content delivery.
The approved route continues on the local development branch with the independent
player energy calculation/persistence plan after the documentation re-review.

| Stable ID | Verified common behavior |
| --- | --- |
| `psi:constant_number` | Double parsing, five-character limit and zero fallback; nonfinite Number rejection at parameter consumption. |
| `psi:operator_sum` | Required Number inputs 1/2, optional third input defaults to zero, Double output and complexity 1. |
| `psi:trick_debug` | Any target, optional Number label, source string/int-range formatting and per-execution injected sink. |
| `psi:connector` | Required target side redirects lookup; no executable action or metadata contribution. |
| `psi:cross_connector` | Four required distinct sides, opposite-output to input mapping, channel-aware loop detection and complexity counted once. |

[Parity status](parity-status.md) records literal codec-round-tripped output,
direction/error boundaries and absent game adapters. Registry creation includes
exactly these five behaviors; unknown IDs retain storage data but fail compilation.
The [task 3 report](reviews/compiler/task-3-report.md) and
[task 4 report](reviews/compiler/task-4-report.md) contain behavior and mutation evidence.

## Tests and runtime artifact

The saved final [offline log](reviews/compiler/evidence/task4-18-full-test-build-final.log)
records `test --rerun build` with `--offline --no-daemon --max-workers=1`,
`BUILD SUCCESSFUL` and [exit 0](reviews/compiler/evidence/task4-18-full-test-build-final.exit).
Its [XML directory](reviews/compiler/evidence/task4-18-full-test-build-final-xml/)
contains nine suites, **100 tests, zero failures/errors/skips**. The
[controller inspection](reviews/compiler/evidence/controller-task-4-inspection.json)
agrees with those counts and records 29 Psi runtime base classes, all major 52
(Java 8), with common isolation from client/LWJGL/Angelica GLSM references.

Runtime artifact: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
SHA-256: `15dba9bba5b871dfb86c131defe7a38f8a6d8d27dde5cfc408e08bd4525d308a`.
Unit tests use native JDK 25 compilation outputs; the downgraded/reobfuscated
Java 8 runtime JAR is inspected separately. Neither check proves client,
dedicated-server, multiplayer or rendering/backend operation.

The final invocation actually executes `:test` (100 fresh tests), while compilation,
JAR/downgrade/reobfuscation, Spotless and Checkstyle outputs are **UP-TO-DATE**;
`check` and `build` complete. It reports one executed and 28 up-to-date actionable
tasks, not a forced rebuild of every task. On the unchanged final source,
[task4-15](reviews/compiler/evidence/task4-15-full-test-build.log) actually ran
100 tests and generated the JAR but failed at Checkstyle dependency resolution;
[task4-17](reviews/compiler/evidence/task4-17-checkstyle-cache-recovery.log)
actually executed both Checkstyle checks, and
[task4-13](reviews/compiler/evidence/task4-13-format-offline-restored.log)
actually executed offline formatting with `--rerun-tasks`. Task4-14 compiled the
formatted source and checked formatting. These outputs support final up-to-date
reuse; task4-15 alone is not a successful complete build.

## Dependency cache recovery and inherited maintenance

The task 4 report distinguishes actual failures from cache/configuration failures.
The first offline attempt lacked javapoet/httpmime/httpclient/listenablefuture and
executed no tests, so is not TDD RED. Normal online resolution restored the locked,
strictly verified cache; the subsequent offline RED executed the connector tests.
Spotless serialization failures persisted with Gradle caches disabled; online
resolution downloaded `jsr305:3.0.2` and succeeded, followed by actual offline forced
formatting. Checkstyle recovery resolved missing `commons-parent:39`/`apache:16`
metadata for locked `commons-collections:3.2.2`, then final offline validation passed.
No cache deletion, lock/version/configuration change or verification bypass was used.

| Inherited issue | Evidence and deferred disposition |
| --- | --- |
| JDT/Spotless notices | The final log still recommends Eclipse JDT `4.19.0` → `4.19` and reports `indentWithSpaces` deprecated in favor of `leadingTabsToSpaces`. Output is not warning-free. Defer to an independent GTNH conventions/formatter maintenance task; revalidate locks, actual test discovery and downgraded artifacts with any update. |
| LWJGL timestamp/SNAPSHOT identity and verification writer | `gradle.lockfile` retains `3.4.2-SNAPSHOT`; only `lwjgl3Classpath` normalizes requests to `3.4.2-20260225.192616-2`. Exact artifact SHA-256 metadata supports ordinary strict builds, but duplicate timestamp identities prevent safe one-shot all-configuration writer regeneration. Preserve metadata and strict verification; a later dependency/rendering update must inspect actual locked JARs and exact hashes, then address the writer constraint. |

Both are inherited nonblocking findings from the
[foundation review](reviews/foundation/foundation-review.md), also recorded in
[build baseline](build-baseline.md). The independent energy plan needs no speculative
toolchain update. [Angelica adaptation notes](angelica-hud-backport-notes.md) retain
the distinction between local `Angelica-master` interfaces, the locked artifact and
actual runtime backends; source interface presence cannot substitute for either.

## Remaining acceptance gates

Source `SpellPiece.equals()` requires the same class, coordinates and canonical
`toNBT()`; `hashCode()` is `Objects.hash(x, y, toNBT())`, without a class factor.
Current Action hashing uses coordinates and raw snapshot NBT. HashSet traversal
and shared Action move/pop semantics are retained; tests prove dependency-before-
consumer and exact entry/shared-chain output, not complete independent sibling
permutation parity. Canonical serialization, aliases/extensions and observable
side-effect sibling order must be verified before full semantic equivalence.

Future Programmer/server packet adapters must validate untrusted input with
`SpellDocumentCodec` before compilation (ID/params structure and integer directions
0..4), preserving unknown data and root/entry extensions. A public `PieceDocument`
constructor is not evidence of this validation. Current real Codec fixtures satisfy
the boundary, but do not implement packet adapters.

Final scope remains **all 173 components and all current content**, with world/caster,
CAD/Programmer, progression/config/unlock, energy/multipliers and actual server
deduction, prediction, delay, handlers and permissions still requiring implementation
and acceptance. Default Availability is only an injectable common default, not
the game progression system. The energy plan may proceed independently; later CAD
integration must distinguish base metadata cost, CAD efficiency, bullet multipliers,
the -1 sentinel and server deduction. Client, dedicated-server, multiplayer and
Angelica/OpenGL/Iris/HUDCaching/SDL GPU combinations require real runtime evidence.
