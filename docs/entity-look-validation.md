# Entity Look / Entity Axial Look validation

November 11, 2026. Baseline 0c88b4140516230b5bcb9715e0c0eaf94ffe18fb;
design/plan 99ab020332123b3adc650dd851ad3c5b4c260149;
implementation and artifact HEAD e3b2219a35da9799403411f688eb83ecf33502c0.
Later documentation commits do not change the artifact identity.

Both operators are Vector3 OPERATORs with complexity 1 and one required,
nonconstant Entity target, default OFF. They read target once, reject null
with NULL_TARGET and do not access castContext. Look returns independent raw
motion for EntityArrow, EntityThrowable, EntityFireball, EntityFishHook,
EntityFireworkRocket and EntityFallingBlock, including subclasses. IProjectile
alone is not the modern Projectile class equivalent. Other entities use view
angles; Axial Look always uses view angles, including moving projectiles.

CommonProxy supplies living-head yaw or ordinary body yaw. ClientProxy changes
only unmounted EntityPlayerSP to body yaw; mounted local and remote/server
players retain head yaw. Common code contains no client class references.
The float degrees-to-radians multiply, MathHelper table trig and component
products match modern getViewVector(1F), before widening to double.
Axial lookup uses private DOWN/UP/NORTH/SOUTH/WEST/EAST order, full float dot
products, Float.MIN_VALUE and strict greater-than, with default NORTH.
Signed zero and NaN/infinite angle table behavior are not filtered.

Modern method bodies were read from the fixed 1.21.1 decompiled-source mirror
HIAS2GetDebbed/MinecraftDeobfuscated-Mojang commit
23503d052e5d897ae45c743dd671dd567b0e3f41: Entity, LivingEntity, LocalPlayer,
Mth and Direction. This mirror is not an official signed source distribution.
Old MathHelper table initialization/indexing and actual Forge-patched Session
construction were inspected locally.

Both original icons and four original values per locale were added, keeping
old language byte prefixes. Coverage is **91/173 common behaviors, 36/38 CAD
definitions and 4/16 messages**. Catalog has 91 entries/94 choices over
25/25/25/19 pages. This is not a complete-mod completion percentage.

## Verification

One focused catalog resource method was added. Existing metadata, native entity,
catalog consistency and two panel methods were extended/reused. No new fixture,
loader, bootstrap, native test method, build or dependency change.
Native checks use real legacy entities, live angle literals, both axis ties,
zero-vector fallback, raw finite/nonfinite motion, independent vectors,
single target reads, null errors and no cast-context access.
A local Session subclass returns a real GameProfile with valid UUID and empty
name, avoiding Forge's empty-username rewrite and skin singleton lookup.
Real local and remote client players are constructed without launching a game;
the proxy and original player/item angles are restored in finally.

RED: two methods failed for missing actual IDs, 2 failures, 0 errors/skips, 14s.
Formatting passed in 7s. Initial GREEN ran six affected methods in 27s:
five passed and the resource method failed because its expected SHA transposed
eb as be. Source/live PNG bytes already matched. Only that literal changed;
only the failed resource method was rerun, passing in 12s. All six distinct
methods have passing evidence; this is not claimed as a single all-green run.
The retained initial and rerun source snapshots differ only by that literal.
No full suite was run. Inherited toolchain/deprecation notices remain.

Independent design review's Session-construction I1 was corrected and closed.
Fixed implementation specification/quality and independent semantic reviews
all found C0/I0/M0. Twelve reviewed delivery paths match final snapshots.
Before documentation changes, 7488 protected tracked files, six Source
references and inherited untracked data matched the baseline.

## Actual JAR

The single offline/no-daemon/max-workers1 reobfJar passed in 10s, exit 0:
2026-11-11T16:51:55.7779125+08:00 through 2026-11-11T16:52:06.1399884+08:00.
Environment: JDK25.0.2 at E:/codex/.tools/java/jdk-25.0.2;
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC;
GRADLE_USER_HOME=C:/Users/Caelia/.gradle;
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches.

Inspection passed: 157 Java8 base classes, 132 common/API/entry classes,
101 Java21 variants and 106 Source/live/JAR resource matches. All preceding
runtime names remain; bytes outside the four changed source families are
unchanged. All twelve final source snapshots and both languages match.
pack-format4 and Multi-Release metadata remain; no test infrastructure is
packaged. Actual client acceptance is false.

JAR SHA256: D690621CC9DE9A9C36DDE332A07AFC2B3517388F58D490B82DB63406FA77BA56

Commands, logs, XML, snapshots, source evidence, reviews and retained JAR:
.superpowers/sdd/2026-11-11-entity-look/.
Full Psi projectile entities, Sable/Eidos, launched game/server/multiplayer,
GL/fonts/Angelica acceptance and inherited M1/M2 remain open.
