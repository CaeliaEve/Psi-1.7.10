# Nearby Rideables validation

November11,2026. BASE `fe5067fff0c4bf32905882e14bb6e5312502fcf3`;
implementation and artifact HEAD `99aa014838bc26249f33d775b19ce8c350612e6c`.
Later documentation commits do not change the artifact identity.

`psi:selector_nearby_vehicles` reuses Nearby query semantics and selects
ordinary minecarts, boats, saddled horses and saddled pigs. Other six minecart
types are excluded. Saddle state is read for every query; no tame, passenger
or alive restriction is added. Catalog includes the Source display name
Selector: Nearby Rideables, its original PNG and two values per locale.
Old language bytes remain prefixes. Coverage is **88/173 common behaviors,
36/38 CAD definitions and4/16 messages**; Programmer has88 entries/91 choices
over25/25/25/16 pages. This measures component coverage, not complete mod parity.

## Verification and review

Nine paths/six Java changed, text+72/-10 and one PNG. No new @Test, shared
fixture/helper or native entry point was added. Production Java adds ten
Nearby lines and one Catalog line. The original native method checks ordinary
cart/boat and all six other cart types, then five explicit horse/pig saddle
states FF/TF/TT/FT/FF using literal entity-reference arrays. Local Chunk entries
are removed and the reused pig's saddle state restored before the original
Nearby graph, geometry and exception assertions continue.

RED ran the two expanded metadata/resource methods: two missing vehicles
assertions, no compile error;2 tests/2 failures/0 errors/0 skipped,16s.
Standalone formatting passed in7s. The sole GREEN ran six existing methods:
CompileConstants1, native entity reader1, Catalog2 and Panel2, all zero
failures/errors/skips,23s. No full regression suite was run.
Root checked nine GREEN snapshots,7484 protected tracked files, four Source
references and inherited untracked hashes. Independent design and fixed-code
specification/quality reviews found **C0/I0/M0**.

## Actual JAR

One offline/no-daemon/max-workers1 reobfJar passed in10s, exit0,
15:26:31–15:26:41 +08:00. Recorded environment: JDK25.0.2 at
E:/codex/.tools/java/jdk-25.0.2; JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC;
GRADLE_USER_HOME=C:/Users/Caelia/.gradle;
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches.

Inspection accepted157 Java8 major52 base classes,132 common/API/entry
classes checked for client references,101 Java21 variants, all157 preceding
runtime names and103 Source/live/JAR resource matches. It checked pack-format4,
both languages, all nine packaged GREEN source snapshots and absence of test
infrastructure. Class bytes outside the two modified source families are unchanged.

The first inspection assumed nested classes in modified files must retain
identical bytes. Nearby's32 debug line entries shifted by10; normalized javap
output confirmed unchanged instructions. The same assumption later rejected
a Catalog nested class whose source line shifted by1. One intermediate inspector
also had a string-expansion syntax error. All failed inspector scripts/records
remain; the final inspection uses source-family boundaries and passed.
No test or reobfJar was rerun for these inspector corrections.

JAR SHA256:
`3E959F226D5AE570F5E77E2FA07EF47CF7F95A04C73442440D1DCAF21CE3C4F3`

Full original review, commands, logs, XML, source snapshots, JAR copy and
artifact JSON remain in `.superpowers/sdd/2026-11-11-nearby-vehicles/`.
Game, continuous server/multiplayer, GL/fonts/Angelica, locale/registry order,
client/modded poses, Die prediction, full Sable/Eidos and inherited M1/M2
remain open. Projectiles awaits the real Psi projectile hierarchy.
