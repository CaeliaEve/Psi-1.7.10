# Complete potion trick group validation

November 11, 2026. Baseline 23d2b871fbe86fe5c8af64629583de83d230b3b6;
design/plan f2c376666816ed706f9183a51b761212651f7be8;
implementation/artifact HEAD d18ec33169009c55b5c55a0c45ec568e080dfa8b.
Later documentation commits do not change the artifact identity.

All thirteen source effects are implemented in a shared PotionSpellPieces:
Speed, Haste, Strength, Jump Boost, Water Breathing, Fire Resistance, Invisibility,
Regeneration, Resistance, Night Vision, Wither, Slowness and Weakness.
Each is TRICK/Void, complexity1/projection1, required Entity target, and positive
integer constant power/time; the four source power-free effects omit power.
Metadata reads both inputs before validation and preserves source multiplication
order, int wrapping and checked metadata addition. Runtime uses doubleValue,
int narrowing, duration/amplifier clamps and native PotionEffect application.

verifyEntity rejects null, then modern portal-ineligible entities, then custom
immunity. Throwable bypasses ordinary portal restrictions; FishHook/Dragon/Wither
are always rejected; others require alive, no ridingEntity and no Living sleep.
Do not equate legacy isRiding or IBossDisplayData with the modern rule.
The explicit old-platform extension is an ISpellImmune IEEP at psi:spell_immune,
ahead of an entity's own interface. It preserves provider false and portal hard
rejection; the precedence is a platform adaptation, not a modern dual-provider
rule. The source only directly registers its SpellCircle capability.
The context's 32-block check retains caster/focal identity shortcuts and raw
legacy geometry under route A.

Modern canUsePortal method bodies were checked against fixed 1.21.1 mirror
HIAS2GetDebbed/MinecraftDeobfuscated-Mojang commit
23503d052e5d897ae45c743dd671dd567b0e3f41. Entity/LivingEntity evidence is retained
in the preceding entity-look stage; this stage retains the four subclass sources.
It is a decompiled-source mirror, not an official signed source distribution.

Catalog includes all thirteen original PNGs, parameter colors and 27 appended
source values per locale (26 names/descriptions plus the immunity error), keeping
previous language bytes as prefixes. Current coverage: **104/173 common behaviors,
36/38 CAD definitions, 4/16 messages**; 104 entries/107 choices over
25/25/25/25/7 pages. These are component counts, not complete-mod completion.

## Verification

Three focused methods were added: two shared metadata/contract tests and one
table-driven resource test. Existing nativeReader, CAD success, Catalog consistency
and two Panel methods were extended/reused. No new fixture, loader, bootstrap,
native test entry, build or dependency changes; no full test suite.
Native CAD checks cover every effect's actual metadata, iron assembly payment
(92 Psi normally, 200 for Wither with level1/time1), effect duration/amplifier,
S1D addition packet and the removal packet. The existing event cost override is
disabled for this loop. Native entity cases cover source error/read order,
effect merging, runtime narrowing, portal overrides, IEEP priority/short-circuit,
exact/outside32 and NaN distances.

RED: two actual missing-ID failures, 2 tests/2 failures/0 errors/skips, 13s.
Formatting passed in 8s. Initial GREEN: eight methods, six passes, two metadata
failures, 35s. The failures exposed null unboxing in a conditional double/Double
expression before the required time read. Production was corrected to a boxed
default followed by explicit assignment. Only the two failed metadata methods
were rerun; both passed in 23s. All eight distinct methods have passing evidence;
this is not claimed as a single all-green run. Retained snapshots differ only by
that one initialization fix, with no runtime/CAD/resource/panel changes.
Inherited toolchain/deprecation notices remain.

Independent design and fixed implementation specification/quality/semantic
reviews found C0/I0/M0. All26 reviewed paths match the final snapshots.
Before documentation changes, 7493 protected tracked files, 35 Source references
and inherited untracked data matched the baseline.

## Actual JAR

The single offline/no-daemon/max-workers1 reobfJar passed in 11s, exit0:
2026-11-11T17:30:04.7662859+08:00 through 2026-11-11T17:30:16.8425217+08:00.
JDK25.0.2 at E:/codex/.tools/java/jdk-25.0.2;
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC;
GRADLE_USER_HOME=C:/Users/Caelia/.gradle;
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches.

Actual inspection: 160 Java8 base classes, 135 common/API/entry classes,
103 Java21 variants and 119 Source/live/JAR resource matches. All prior runtime
names remain; class bytes outside the six changed source families are unchanged.
All26 final source snapshots match. pack-format4/Multi-Release metadata remain;
test infrastructure is absent. Actual client acceptance is false.

JAR SHA256: D05E8B8F354C7577F25C54246447254AC334A445447EA8F64E889EC6519A0EDF

Logs, XML, source snapshots, fixed diff, reviews and retained JAR are under
.superpowers/sdd/2026-11-11-potion-tricks/.
Full motion prediction, projectile entities, Sable/Eidos, launched
game/server/multiplayer, GL/fonts/Angelica and inherited M1/M2 remain open.
Next: coherent Add Motion/Mass Add Motion with their real synchronization needs.
