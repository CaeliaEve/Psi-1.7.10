# Foundation validation

The three foundation tasks and the full foundation review passed. The compiler
plan follows on the existing local development branch.
This does not establish gameplay, a Minecraft launch, CADs, UI, or rendering.

## Verified behavior

- Real Forge mod identity and mandatory Angelica/GTNHLib dependencies.
- Current and historical spell NBT labels, stable UUID, unknown component IDs,
  root/piece/entry extensions and versionless mod records.
- Deep copies at document/NBT boundaries and validation on read and write.
- Source-equivalent rotation/mirror direction mappings; shifts validate the
  complete grid before applying it. Boundary rejection and dry-run preserve it.

## Test and build evidence

| Suite | Tests | Failures / errors / skips |
| --- | ---: | --- |
| ModContractTest | 2 | 0 / 0 / 0 |
| SpellDocumentCodecTest | 12 | 0 / 0 / 0 |
| SpellGridTransformsTest | 10 | 0 / 0 / 0 |
| Total | 24 | 0 / 0 / 0 |

The final implementation ran offline `test` and `build` with strict dependency
verification. Java/misc Spotless and main/test Checkstyle passed. Each new
behavior and each review correction has recorded red/green evidence. The final
transform correction is commit `e271c43`; codec correction is `0e10719`.

The artifact inspection found five Psi base classes, all class major 52, correct
processed Forge metadata, and no client/LWJGL/GLSM references in the entry/common
class bytes. This is a static artifact check and an isolated entry test, not a
dedicated-server startup test. Tests execute native compiler output on JDK 25;
the distributed JAR is separately downgraded and inspected.

Artifact: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
SHA-256: `726006bb682893e5c12567e12279581e10fac7d3836351cdc75f3c79e4972393`.
The machine-readable result is [artifact-inspection.json](reviews/foundation/artifact-inspection.json).
Task/review reports are archived in `docs/reviews/foundation/`; their original
execution workspace paths identify where evidence was generated.

## Deferred maintenance

The final reviewer accepted the inherited LWJGL timestamp/SNAPSHOT lock alias,
verification-writer maintenance limitation, and JDT/Spotless/Gradle notices as
two nonblocking maintenance items. See [the full review](reviews/foundation/foundation-review.md).
Ordinary strict builds succeeded; no dependency verification or source check
was disabled. Keep the pinned toolchain and revalidate updates deliberately.

The complete Psi 110 migration remains the approved target. Execution continues
with typed behavior registration, metadata,
source-order compilation, basic component execution and connectors, then player
energy, CAD/Programmer/network and the Angelica client implementation.
