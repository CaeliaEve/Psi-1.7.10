# Backport progress

The full approved target remains the Psi 110 content baseline in
`approved-design.md` and `source-inventory.json`.

| Foundation task | Status |
| --- | --- |
| 1: build, Forge identity, Angelica baseline | Implemented and verified; independent task review pending |
| 2: piece/spell documents and real Forge NBT codec | Not implemented |
| 3: grid transforms | Not implemented |

Task 1 has two real red assertions before implementation, two passing tests,
a strict dependency-verified build, and Java 8 bytecode/processed metadata
inspection. It contains build configuration, tests, licensing/attribution,
metadata and a minimum Forge entry. Gameplay, storage and rendering are not
implemented. No actual client/dedicated-server launch was tested; the isolated
classloader test checks entry loading/initialization with client packages denied.

Tool/dependency evidence and narrow workarounds are in `build-baseline.md` and
the local `.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-1-report.md`.
