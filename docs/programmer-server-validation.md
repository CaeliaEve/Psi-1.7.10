# Programmer server validation

This increment implements the approved native block/storage/interaction/edit
boundary. Angelica remains required. It adds one server protocol; coverage is
**30/173 spell behaviors, 36/38 CAD components and 4/16 messages**.

## Implemented behavior

`psi:programmer` is a real BlockContainer, ItemBlock and registered TileEntity.
Metadata encodes four facings and enabled state. Comparator values are 2/1/0
for compilable/nonempty/empty documents. Metadata changes preserve the tile.

The tile persists independent spell/owner data through the real document codec.
Writes check the live player, same world, loaded current tile and eight-block
range; editor/drive lock rules follow the source. S35 carries an independent
snapshot and runtime UUID. Disk saves omit that UUID, so an old-instance edit
cannot target a reloaded or replacement tile.

Real ItemInWorldManager activation programs ordinary bullets, sneaking bullets
and the selected CAD socket; sneaking item callbacks forward the same rules.
The tile compiles before copying/replacing the spell UUID and invoking the real
void acceptor, then commits after normal return. That return does not prove a
CAD contained usable selected ammunition. Other CAD sockets and the existing
ten-tick cooldown behavior are preserved.

Spell drives reach their real item callback: empty drives export compilable
spells without changing UUID, and nonempty drives import structurally valid
documents, including unknown components. Other owners cannot import into an
enabled locked tile. Source block-center sounds and red translated rejection
are preserved. Logical clients consume the relevant interaction without
performing authoritative writes.

`MessageSpellModified` is SERVER discriminator 3: dimension, coordinates,
runtime UUID and validated independent document. Failed decode clears old
payloads. The native handler only snapshots and queues; SERVER END rechecks the
current connection/player, life, dimension, bounds, loaded tile, runtime UUID,
range and owner before applying. START does not apply edits; server stop clears
pending requests.

## Task evidence

| Task / commit | Actual assertion RED | Final focused GREEN |
| --- | --- | --- |
| Block/tile `058ecc1` | 3 registration failures, 0 errors | 6 passing tests |
| Native interactions `3e1c734` | 2 missing-interaction failures, 0 errors | 10 passing tests |
| Server edit `7968d49` | 2 SERVER-registration failures, 0 errors | 14 passing tests |

Exactly seven top-level tests were added, using native Forge/NBT/WorldServer,
MP players, ItemInWorldManager, inventory, registered codecs/handlers and real
SERVER events. Source snapshots and fresh XML/logs were saved before production
changes. Task 3 passed a second focused run after a self-review adjustment to
capture the connection player once. Both successful attempts are retained.
Each task passed independent specification and quality review.

## Controller acceptance

On November 11, 2026, at production commit
`7968d4943c33ed496f4e5651650924994a9fd95d`, the controller ran:

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME='C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE='E:/codex/Thalia/Thalia/.gradle-run/caches'
./gradlew.bat --offline --no-daemon --max-workers=1 test --rerun build
```

Exit **0**, `BUILD SUCCESSFUL in 2m 10s`. All 38 XML suites are fresh:
**235 tests / 0 failures / 0 errors / 0 skipped**. The previous 35 suites
still contain 228 tests. Old test sources are unchanged except new native
scenario dispatch and the required SERVER-handler count 0→1; CLIENT=3 remains.
Build files, locks, strict verification and native hooks are unchanged.

The distributed `build/libs/psi-1.7.10-0.1.0-foundation.jar` has **104 base
classes, all major 52 (Java8)**; all **64 native fixture classes** are Java8.
JAR SHA-256:
`CA5533647957F2FF21A62AA6F388EFE5327C0C80BF4E1C18920FF23F10993DAE`.
The copied sound/texture match source bytes, language bytes match current
sources, and ten read-only source-reference hashes are unchanged.

Evidence is retained in `.superpowers/sdd/2026-11-10-programmer-server/`:
task RED/GREEN source snapshots/logs/XML, independent reviews,
`controller-full.log`, `controller-full-xml/`, `controller-suite-check.json`,
`controller-artifact.json` and `runtime-7968d49.jar`.

## Overall review

The independent November 11, 2026 overall review accepted the fixed increment
BASE `660494e85f5a9017d6a19f2ec4e032fd217eb535` to
HEAD `c0045ec6d7225882e63e996fb87f2761bb346be2`, with no Critical/Important
findings. It read the retained logs, XML and JAR without rerunning tests or
builds. The current message-count documentation Minor is corrected to 4/16;
inherited JDT/Spotless notices and Netty heap-buffer fallback INFO remain
nonblocking environment Minor findings. The durable
[review record](reviews/programmer-server-review.md) records their disposition.
This documentation closeout did not rerun tests or builds; the 235/38 result
and JAR hash above belong to the controller run at `7968d49`.

## Remaining acceptance

S35 evidence is direct snapshot serialization and native transport; it does not
establish logged-in chunk-watcher broadcast. Client checks controlled the
logical side, without launching the game. No GUI, complete model/TESR, client or
dedicated-server launch, multiplayer or Angelica backend result is claimed.
The next increment starts the independent editor draft/history and client
snapshot lifecycle, followed by the actual GUI and shared rendering.
