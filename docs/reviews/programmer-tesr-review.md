# Programmer projection review

November 11, 2026. Independent task specification/quality and whole-increment
reviews accepted `c67756eea957610a123d81c19841fe046bacc0a1` through
`30fec14462f53647776c7a77c1da99a8650db339`.
There are no unresolved Critical or Important findings and no new
whole-increment findings.

Reviews checked source matrices/facings, authoritative document consumption,
shared renderer integration, animation time, normal/magical lighting, independent
brightness caches, restoration after all attribute pops, texture-unit finally
paths and live font bounds through the common/client proxy seam.
The single new test verifies actual native bounds using independent numeric
oracles. The controller subsequently verified its original RED/GREEN evidence,
six source hashes and the actual 127-class Java8 distribution, required runtime
entries, common constant pools and all 45 protected resource hashes.
See [validation](../programmer-tesr-validation.md).

Two inherited nonblocking observations remain deferred:

- M1: existing Spotless indentWithSpaces/JDT/cache/toolchain output. Original
  warnings remain in the logs; no build/environment changes were made.
- M2: source Chinese `启动式:调试` does not match automatic naming's
  `^启动式: (.+)$` spacing. An empty name is not automatically filled when
  selecting Debug; manual naming remains available. This stage does not change
  the source text or naming behavior.

No actual GL, world lighting, animation, font/reload, frustum or Angelica backend
acceptance is claimed. The earlier pre-window client failure remains separate.
Reports, fixed diff, evidence and binary copy are retained in
`.superpowers/sdd/2026-11-11-programmer-tesr/`; existing workspaces, caches and
`.mixin.out/` are preserved. The full port remains active.
