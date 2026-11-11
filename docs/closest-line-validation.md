# Closest To Line validation

November 11, 2026. Baseline a979003433ac6c4e96dbe00d44dc10d61ddba9dc;
design/plan commit 16241cb1744b135421d2f47f99124e64c11ab9b4;
implementation and artifact HEAD 93859ae18f4d833e1105ca118550fd6a27376b7e.
Later documentation commits do not change the artifact identity.

psi:operator_closest_to_line selects the closest original entity to a finite
segment. Endpoints are validated before the required list; an empty list returns
null before world access. Equal nonzero endpoints reuse Closest To Point.
Ordinary segments retain double arithmetic, strict normalization threshold,
endpoint clipping, cross-product distance, IEEE behavior and first-reference
ties. Inputs are not modified.

The 1.21.1 normalization body was read from decompiled source mirror
HIAS2GetDebbed/MinecraftDeobfuscated-Mojang at fixed commit
23503d052e5d897ae45c743dd671dd567b0e3f41, Vec3.java lines 67–70.
It uses double sqrt, strict length < 1.0E-4 and component-wise division.
This is a source mirror, not an official signed Mojang source distribution.
Local arithmetic avoids legacy Vec3 direction/float differences and Psi
Vector3's near-one dot-product clamping.

Programmer includes the actual entry, original PNG, RED/BLUE/GREEN inputs
and five original values per locale; old language bytes remain prefixes.
Coverage is **89/173 common behaviors, 36/38 CAD definitions and 4/16 messages**.
Catalog has 89 entries/92 choices over 25/25/25/17 pages. Component coverage
is not a percentage of complete mod parity.

## Verification

Two focused methods were added; the original native fixture method was extended
by 78 lines without changing its loader, bootstrap or cleanup. Literal segment
cases cover interior points, both endpoint clamps, reversal/coincidence, first
ties, oblique segments, below/exact normalization thresholds and near-one dot
products. Real player/item, codec/compiler and list instances exercise execution,
live coordinates, IEEE errors and unchanged inputs.

RED: two methods failed on missing real behavior/Catalog IDs; 2 tests,
2 failures, 0 errors/skips, 12s. Formatting passed in 7s. The single GREEN
ran seven affected methods: new line contract, existing point contract,
native entity reader, new line resources, Catalog consistency and two Panel
methods. All seven passed with zero failures/errors/skips in 35s.
No full suite or shared fixture/build/dependency changes. Inherited Gradle
toolchain/deprecation notices remain; tooling is not claimed warning-free.

Independent design and fixed implementation reviews passed; implementation
specification/quality findings were C0/I0/M0. Root and reviewer checked the
fixed diff and GREEN snapshots; root also checked 7485 protected tracked files,
seven Source references and the inherited untracked file.

## Actual JAR

The single offline/no-daemon/max-workers1 reobfJar passed in 11s, exit 0:
2026-11-11T16:12:08.6496919+08:00 through 2026-11-11T16:12:19.8701860+08:00.
Environment: JDK25.0.2 at E:/codex/.tools/java/jdk-25.0.2;
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC;
GRADLE_USER_HOME=C:/Users/Caelia/.gradle;
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches.

Inspection passed: 157 Java8 base classes, 132 common/API/entry classes,
101 Java21 variants and 104 Source/live/JAR resource matches. All preceding
runtime names remain; bytes outside the three changed source families are
unchanged. All ten GREEN source snapshots and both languages match.
pack-format4 and Multi-Release metadata are present; test infrastructure
is absent from the distribution.

JAR SHA256: 4C18D7ACC5D774186AFD61C1BFE326AB53570E1AF09B5267FE537F94AFAD7DBF

Commands, logs, XML, snapshots, raw Vec3 source, reviews and retained JAR are
in .superpowers/sdd/2026-11-11-closest-line/. The approved legacy Euclidean
adapter remains. Full Sable/Eidos, game/client/server/multiplayer,
GL/fonts/Angelica acceptance and inherited M1/M2 remain open.
Next: Entity Look and Entity Axial Look; Projectiles requires the real Psi
projectile hierarchy.
