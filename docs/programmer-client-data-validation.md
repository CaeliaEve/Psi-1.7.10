# Programmer client sessions and piece catalog

November 11, 2026. This increment continues the approved full Psi 110 backport
with Angelica required. Production commits are `966ab61` (snapshot provenance
and client session) and `0abec5e` (actual piece catalog).

## Implemented behavior

The native Programmer tile publishes an immutable runtime snapshot only after
the complete S35 payload and its independent document have been parsed and
copied. Failed packets leave the document, owner, edit identity, revision and
source unchanged. A successful null-manager packet retains ordinary parsing
but clears provenance. Successful disk loading, invalidation and chunk unload
also clear provenance; revision is not persisted or reset by cleanup.

The independent session captures the connection, world, player, tile and original
coordinates. Every edit and message construction checks the current identities,
open channel, loaded tile and interaction conditions. It waits for matching
provenance before creating a draft. Later snapshots preserve the draft and its
history. A different owner makes it read-only; restored ownership permits
editing again. Lost identity or provenance after binding makes the session
permanently invalid. Message construction returns an independent existing edit
payload; it does not send it or acknowledge saving.

The catalog contains exactly the 30 implemented behaviors and resolves their
actual kinds, result types and ordered parameters from the existing registry.
It adds source display keys, icon paths, parameter colors and arrow styles.
Factories produce independent default NBT; all parameters initially use OFF,
including mandatory parameters. Parameter editing honors full-key precedence
and preserves document extensions. Four connector presets share one behavior
ID, giving the later panel 33 choices without increasing behavior coverage.
See [the source table](programmer-piece-catalog.md).

## Executed checks

Both tasks obtained real assertion failures before behavior implementation:
the session tests observed a missing S35 snapshot and an unbound session; the
catalog test observed zero entries where 30 were required.

The session command was:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerClientSessionTest' --tests '*ProgrammerTileTest' --tests '*ProgrammerEditorTest'
```

It exited 0: **7 tests, zero failures/errors/skips** (session 2, tile 3, editor 2).
An earlier attempt failed compilation because it accessed protected `worldObj`;
the implementation uses `getWorldObj()`. That failure and its stale XML are
retained and are not counted as a passing test run.

The catalog command was:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerEditorTest' reobfJar
```

It exited 0: **3 tests, zero failures/errors/skips** (catalog 1, editor 2), with
successful runtime packaging. The commands cover eight distinct tests because
the two editor tests overlap. This stage adds only three top-level tests and
does not repeat the preceding 235-test server acceptance.

The controller independently parsed the archived XML, checked the relevant
source hashes against the live files and inspected the actual distribution:

- JAR: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
- SHA-256: `7413F9F2D1BE167E4152F64CBC8571B433B81D84EE30C64CE147E94EEAD56053`.
- **114 base classes**, all class-file major version **52** (Java 8).
- The eight added session, snapshot and catalog class entries are present.
- The predowngrade intermediate is distinct from the Java 8 distribution.

Existing cache/JDT/Spotless/Problems notices remain in the logs. Passing commands
are not described as having zero warnings; build maintenance remains deferred.
Protected build configuration, dependencies, old tests and shared fixtures were
not changed.

Both task implementations passed independent specification and quality review
without Critical/Important findings. The reviews retain the environment output
and identity-guard test-hardening observations described here.
The fixed whole-increment review through `ec69229` also passed without
Critical/Important findings; see [the review record](reviews/programmer-client-data-review.md).

## Evidence and remaining acceptance

Original reports, fixed review diffs, command logs, RED/GREEN source snapshots,
XML, hash manifests and the packaged binary remain under
`.superpowers/sdd/2026-11-11-programmer-client-data/`.
The controller's artifact inspection is `root-task-2-verification.json`.
These local evidence files and the existing `.mixin.out/` are retained.

The native session tests use actual WorldServer, EntityPlayerMP,
NetworkManager/EmbeddedChannel and S35 encoding with a controlled remote flag.
They verify this component's logic; they do not establish a launched client,
server authorization, actual disconnect/dimension transitions or multiplayer
acceptance. Direct checks for additional identity guard branches remain a
nonblocking test-hardening observation.

The catalog supplies resource paths only. This increment does not copy the
spell PNGs or implement the screen, input dispatch, search panel, actual message
sending, shared drawing, block model or TESR. Actual GUI, clipboard, fonts,
scaling and Angelica rendering require their own game observations.
Coverage remains **30/173 spell behaviors, 36/38 CAD components and 4/16 messages**.
