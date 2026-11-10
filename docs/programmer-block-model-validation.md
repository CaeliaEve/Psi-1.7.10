# Programmer block model validation

November 11, 2026. Production commit
`9ef8464b615c4dac77fd4ccfc94bb3ef21bb223e`
continues the approved full Psi 110 backport with Angelica required.
The fixed increment starts at `bc399e610f6d6a3d2e031cb9c68fa23e7d2e1fe6`.

## Implemented behavior

ClientProxy registers the `psi` model domain and two native block/item properties
through locked GTNHLib 0.11.52 public APIs. Registration uses the existing
one-time preInit handler after the actual Block/ItemBlock exist. World facing
reads metadata mask 7, with nonhorizontal values falling back to SOUTH; enabled
reads bit 8. Item defaults independently select SOUTH and disabled.
The block now declares nonopaque/non-normal geometry and uses the source
particle texture as its native icon fallback.

GTNHLib consumes four original JSON files: a six-part, 28-face shape, inactive
and active submodels, and eight direction/enabled variants. Seven original PNGs
and two animation mcmeta files move from source `textures/block/` to the legacy
`textures/blocks/` directory. All thirteen files retain source bytes, including
reversed/offset UVs, missing pillar faces and the source's unusual side cullface.
Animation retains frametime 4, interpolation and the original frame sequence.
No separate ISBRH, geometry conversion, render ID or model cache was added.

A local root pack.mcmeta declares format 4. The fixed library's JAR resource
consumer rejects old-format JSON blockstates, while FML would otherwise provide
format 1. Fixed class/method-body inspection established this requirement;
the declaration is present in the actual distribution. Source item JSON is not
copied because this library selects block models using the item properties.

## Executed checks

The implementer executed once:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply compileJava
```

Exit 0, `BUILD SUCCESSFUL in 12s`; compileJava actually executed against the
locked APIs. The controller independently checked the original output,
two final Java hashes and all thirteen source/target hash pairs.
This declaration/resource increment added no tests or test hooks and did not
claim a behavioral TDD cycle. Accepted layout/panel and old server tests were
not repeated.

Independent task specification/quality and complete increment reviews both
passed with **0 Critical, 0 Important, 0 Minor** findings.
The controller then executed the stage's single final packaging command:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit 0, `BUILD SUCCESSFUL in 10s`. The new resources, jar, downgrade and reobf
tasks executed. A separate Python ZIP/JSON/class-header inspection confirmed:

- **125 Java8 base classes**, major version **52**.
- The nine required shared-renderer and screen runtime entries retained.
- The two layout/panel test classes absent from the distribution.
- **13 source/live/JAR hash triples equal**; local root metadata has format 4.
- Six model elements, 28 faces, eight source variants and both original animations.
- All 16 accepted source files still match the final packaging snapshot.
- JAR SHA-256:
  `7E998817126CC885E32350B1837D15E317F9F42E999297968B57C52180C64BBC`.

The current distribution is `build/libs/psi-1.7.10-0.1.0-foundation.jar`;
a separate stage binary copy is retained. Build/dependencies, old tests and
shared fixtures were not changed. Original compile output preserves the existing
JDT version-format suggestion, Spotless indentWithSpaces deprecation, cache
incubating message, Mixin processor notes and Problems report notice.

## Evidence and remaining acceptance

Reports, fixed review diff, compile command/log/result, source/hash records,
fixed-library API evidence and `root-artifact-verification.json` remain under
`.superpowers/sdd/2026-11-11-programmer-block-model/`.
Its `final-artifact/` retains the final command/log/exit/source hashes and binary.
See [review](reviews/programmer-block-model-review.md).

No new game launch was run. The preceding screen attempt failed before a window
at downloadAssetManifest's onlyIf predicate; its inner cause was not shown.
This increment does not diagnose a particular missing asset or turn that old
failed attempt into a current-model observation.

Actual model loading, transformed consumers, reload/stitch, four directions
and enabled/default-metadata states, inventory/hand/dropped item display,
UV/culling/light/particles, animation interpolation and Angelica backends remain
unaccepted without a real client. Static consumer evidence and original resource
bytes do not establish rendered results.

TESR projection/name drawing, magical mode, tutorial and sharing remain separate
implementation work. Coverage remains **30/173 behaviors, 36/38 CAD components,
4/16 messages**; this is not complete Programmer or full-port acceptance.
