# Nearby six selectors validation

November 11, 2026. Formal BASE `6206559b3902fb5cee8f81ac038b00bff8206883`.
Task1 `24994857f4361f68b81fb3a301b34ea3fe3adc80`; Task2 and actual artifact
production HEAD `ba245e376e0995b3a510437b4cb6a0afc211bd42`. Later documentation
commits do not change this artifact identity.

Six real IDs use `psi:selector_nearby_` with items, living, players,
falling_blocks, animals and enemies. Shared SELECTOR behavior returns
EntityListWrapper, evaluates to null and contributes complexity 1. Position
is optional nonconstant Vector3; radius is optional constant Number; both OFF.
Metadata reads radius after complexity and defaults null to 64; only <=0
raises nonpositivevalue with the component coordinates. Runtime eagerly reads
raw focal position, then position and radius; null/SpellRuntimeException
falls back, while unchecked exceptions propagate. Query points must be within
32 of fresh focal coordinates, rejecting NaN before the caster-world query.
The AABB uses min(radius,64), but L1 uses original radius; classification,
caster/focal exclusion and fresh focal candidate distance retain Source order.
The native World/Chunk/boundingBox query has no extra alive filter.
Animals include WaterMob but exclude IMob; enemies include Slime.
Route A retains raw legacy geometry; complete Sable sublevels remain open.

The Programmer has 87 entries/90 choices over 25/25/25/15 pages. Page starts
remain connector/floor/subtract/loopcast_index; ClosestPoint stays global16.
The final page adds animals/enemies/falling_blocks/items/living/players;
actions occupy10..14. out:list contains eleven exact IDs; in:entity/in:list
remain unchanged. Six original PNGs and fourteen exact Source keys per locale
were added, preserving both complete old language byte prefixes.
Behavior/CAD/message counts are **87/173, 36/38 and 4/16**.

## Focused verification

| Phase | Actual result |
| --- | --- |
| Task1 RED | Missing real ID assertion; exit1,12s; XML1/1/0/0 |
| Task1 standalone formatting | exit0,12s |
| Task1 sole GREEN | exit0,23s; ordinary1/native1, no failures/errors/skips |
| Task2 RED | Missing real Catalog ID assertion; exit1,13s; XML1/1/0/0 |
| Task2 standalone formatting | exit0,11s |
| Task2 sole GREEN | exit0,28s; Catalog2/Panel2, no failures/errors/skips |

There are **six distinct successful methods**, with full original commands,
four environments, timings, logs, XML and source snapshots preserved. Tests
reuse the original native method, server/world and codec/compiler graph.
They cover raw defaults, nonfinite Number fallback, six classifications,
dead entities, identity exclusions, L1, nonzero query, empty output, 32 boundary,
64/80 filtering, exceptions and evaluation order. Expected entity references
are independently enumerated. Real Chunk registrations are removed in finally;
MP positions and chunk-index fields are restored. No native entry point,
shared fixture, loader, server or world was added.

Actual diff: fifteen paths/seven Java, text +496/-9 and six PNGs. Independent
design/tool/task/whole reviews found **new C0/I0/M0**; full original reports
were preserved and read. Source/XML audits tied all fifteen GREEN paths to
the fixed commits and preserved 7473 protected tracked files, 21 Source
references and inherited untracked bytes.

## Actual distribution

One offline/no-daemon/max-workers1 reobfJar at production HEAD exited0,
BUILD SUCCESSFUL in10s, from 15:02:16 to15:02:27 +08:00 on November11.
Its recorded environment was JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2,
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC,
GRADLE_USER_HOME=C:/Users/Caelia/.gradle and
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches.

Inspection accepted157 Java8 major52 base classes, all155 preceding runtime
names,132 common/API/entry classes checked for client symbols,101 Java21
variants and102 Source/live/JAR resource matches. Pack-format4, both old
language prefixes, fourteen unique Source keys per locale, all fifteen GREEN
paths and absence of test infrastructure were checked. The inspector ran no tests.

JAR SHA256:
`4B82D3C2C33B4175CFFEF26688B07E8FF101F4EB1B48B46A3E080FB97429DBC1`

Original JAR, logs, XML, source, failed RED attempts, reports and actual artifact
JSON remain in `.superpowers/sdd/2026-11-11-nearby-six/`.
See [review](reviews/nearby-six-review.md).

Actual game, continuous server/multiplayer, GL/fonts/Angelica, locale sorting,
registry tie order, Die prediction, client/modded poses and full Sable/Eidos
remain unaccepted. Inherited environment M1 and Chinese automatic-name spacing
M2 remain open. This component count does not establish full Psi parity.
Nearby Rideables is next; Projectiles needs the real Psi projectile hierarchy.
