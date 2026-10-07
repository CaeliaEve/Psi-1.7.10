# Task 1 — behavior/type registry and metadata contract

Status: DONE; no unresolved task-scope concerns. Base: 24583b2cd510b7ea76354eb548c82d8da998593e.
Workspace: E:/codex/Psi-1.7.10. This report and evidence remain local in the ignored SDD directory.

## Delivered scope

Six production types under `vazkii.psi.common.spell`: PieceBehavior, PieceRegistry,
SpellParameter, SpellMetadata, SpellCompilationException and SpellRuntimeException.
Two test suites add 18 tests; existing 24 foundation tests remain unchanged.
Updated docs/progress.md to distinguish contracts from implemented compilation/gameplay.
No storage classes, build metadata, Forge/Angelica requirements, lockfiles or dependency
verification settings changed. No compiler, CompiledSpell, context, actual component,
world/client integration, CAD checks, multiplier, flags, folding, error handler,
prediction, delay or permission support is claimed.

## Exact handoff for task 2

- `PieceBehavior.Kind`: SELECTOR, OPERATOR, CONSTANT, CONNECTOR, MODIFIER, TRICK,
  ERROR_HANDLER. TRICK/MODIFIER are execution-entry kinds for the next compiler.
- Behavior methods: `Kind kind()`, `Class<?> evaluationType()`,
  `List<SpellParameter> parameters()`,
  `void addToMetadata(PieceDocument, SpellMetadata)`,
  `Object execute(PieceDocument, PieceBehavior.Execution)`.
- `PieceBehavior.Execution` declares exactly `Object parameter(String name)`,
  `void debug(String message)`, `void stop()`. No default methods and no production
  fake context/behavior. Task 2's real context should implement this nested interface.
- `SpellParameter(String name, Class<?> requiredType, boolean canDisable,
  boolean requiresConstant)` exposes name(), requiredType(), canDisable(),
  requiresConstant(), boolean canAccept(PieceBehavior), and
  `SpellParameter.Side side(PieceDocument)`.
- Pass full canonical parameter names, e.g. `psi.spellparam.number1`. Lookup in
  the `params` compound checks that complete name first, then `_number1`. Missing
  keys read as OFF. Side ordinals: OFF=0, TOP=1, BOTTOM=2, LEFT=3, RIGHT=4; public
  final offx/offy are respectively (0,0), (0,-1), (0,1), (-1,0), (1,0). Direction
  values rely on the previously reviewed codec's integer 0..4 validation.
- `SpellParameter.Any.class` is the ANY marker. Otherwise matching uses
  requiredType.isAssignableFrom(evaluationType); requiresConstant additionally
  enforces CONSTANT kind, including when ANY is used.
- `PieceRegistry.register(String, PieceBehavior)` / `resolve(String)` are instance
  methods. `public static String canonicalId(String)` converts leading `_foo` to
  `psi:foo` only. `public static String id(PieceDocument)` selects `spellKey` when
  present (including empty), otherwise `key`, then canonicalizes it.
  `resolve(PieceDocument)` delegates through id(). Unknown IDs return null.
  Both registering and resolving normalize aliases; duplicate canonical IDs throw
  IllegalArgumentException without replacing the existing behavior. Foreign IDs
  remain verbatim; no guessed historic class names or extra third-party aliases.
  Parsing reads deep-copy NBT and never rewrites document keys.
- SpellMetadata has complexity(), potency(), cost(), projection(), bandwidth()
  and corresponding addComplexity/addPotency/addCost/addProjection/addBandwidth(int).
  Checked Math.addExact translates signed overflow/underflow into
  SpellCompilationException("psi.spellerror.statoverflow") before mutating a field.
  `void setBandwidth(SpellDocument)` computes maximum inclusive bounding-box edge
  over ALL occupied cells. Empty grid=0; singleton=1. This method does not accumulate
  graph metadata; reachable-behavior contributions remain task 2's responsibility.
- `SpellCompilationException(String key)` defaults x()/y() to -1/-1;
  `(String key, int x, int y)` preserves supplied coordinates. Runtime exception:
  `SpellRuntimeException(String key)`. Both preserve the key as getMessage().

## Red/green and final evidence

All command invocations use process-local JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2
and JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC. Gradle uses existing strict
verification/locks with --offline. No machine-level environment changes.

| Evidence prefix | Command | Exit | Observed result |
|---|---|---:|---|
| 01-missing-red | gradlew.bat test --tests '*PieceRegistryTest' --offline | 1 | 1 test, explicit AssertionFailedError for missing registry; test compilation succeeded |
| 02-contract-green | same | 0 | Class-presence test green after defining types |
| 03-behavior-red | gradlew.bat test --tests '*PieceRegistryTest' --tests '*SpellMetadataTest' --offline | 1 | 8 tests, 7 assertion failures: alias, duplicates, type, ANY, constant, abbreviated parameter, overflow |
| 04-behavior-green | same | 0 | 8 tests pass after minimal implementations |
| 05-document-bounds-red | same | 1 | 15 tests, 7 assertion failures: missing document ID/grid-bandwidth methods caught via reflection and five independently exercised unchecked overflow paths |
| 06-document-bounds-green | same | 0 | 15 tests pass; reflection tests replaced with real calls |
| 07-priority-vertical-mutation-red | same | 1 | 18 tests, 4 assertion failures after disabling register normalization, legacy priority and vertical bandwidth; production restored immediately |
| 08-format-apply | gradlew.bat spotlessApply --offline | 0 | formatter succeeds |
| 09-directed-final | gradlew.bat test --tests '*PieceRegistryTest' --tests '*SpellMetadataTest' spotlessCheck --offline | 0 | 18 tests, 0 failures/errors; format check succeeds |
| 10-full-build | gradlew.bat test build --offline | 0 | 42 tests, 0 failures/errors; strict build and checkstyle succeed |
| 11-bytecode | javap -verbose -classpath build/libs/psi-1.7.10-0.1.0-foundation.jar [all 10 new class names] | 0 | all six outer and four nested classes have major version 52 (Java 8) |

Evidence directory contains logs and .exit files for each invocation. Initial XML
is 01-missing-red.xml; the behavior red XML is in TEST-*.xml; later red and final
XML snapshots are in 05-xml, 07-xml, 09-xml, 10-xml. Restorable pre-mutation source
snapshots are preserved as registry.pre-mutation.txt / metadata.pre-mutation.txt.
The final XML totals are PieceRegistryTest=12, SpellMetadataTest=6,
SpellDocumentCodecTest=12, SpellGridTransformsTest=10, ModContractTest=2.

## Self-review

Reviewed all new production methods and tests against the brief and source
SpellPiece.createFromNBT/readFromNBT and SpellParam.canAccept/Side. Verified
unknown lookup never synthesizes components, canonical duplicates cannot replace
behavior, documents retain original tags, metadata overflow preserves the prior
valid integer, and bandwidth includes isolated/unreferenced cells and shrinks when
cells are removed. Side decoding preserves original ordinals/default and modern
parameter names. Existing storage and build files are unchanged. Exact runtime
exceptions and located compilation errors will first be consumed by task 2;
this task adds their contract, not execution. No concern blocks handoff.

Controller independent delivery inspection also confirms 42 tests with no
failures/errors/skips, all 15 Psi base classes at major 52 and no
client/LWJGL/GLSM references under common. See evidence/controller-task-1-inspection.json.

Local commit: ba3b3833c5c590f35423458881fabbed786b8495. No publication performed.
