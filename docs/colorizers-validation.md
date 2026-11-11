# Colorizer validation

Production 97e67c01e9d537f5f18433a6d6335a70fb09f289, November11,2026.
Evidence/design: `.superpowers/sdd/2026-11-11-colorizers/`.
Full Psi110 route A and mandatory Angelica remain the approved target.

## Item and contributor behavior

Both dynamic colorizers are actual registered items implementing ICADColorizer.
They intentionally have no builtin static definition: definition-first lookup still
supports explicit overrides without freezing the default dynamic colors. All17
existing DYE items now share colorizer crafting/contributor behavior; their original
static definitions remain unchanged. Total physical components are38; definitions36.

Rainbow uses Source HSB time*.005. Psi preserves its sinusoidal RGB formula and
contributor palette fallback. CommonProxy supplies time0; ClientProxy uses the existing
paused tick plus partial-tick clock. Palette interpolation keeps float multiplication,
native cosine-table lookup, channel truncation and the exact-phase raw RGB return.
Source property decoding skips contributor properties containing invalid hex colors and atomically
replaces the map. Forge init starts one daemon loader at the Source URL; download
failure retains the normal fallback. No tests start the loader or access the network.

Crafting records contributor names using Locale.ROOT membership. Server CAD updates
record a contributor while DYE is occupied, retain spelling when equal ignoring case,
and never clear an old root on noncontributor handoff or empty DYE. Slots continue to
persist item IDs only; new and legacy formats reconstruct items, then inject a nonempty
root contributor into ICADColorizer DYE. Reads do not create tags or modify the CAD.
Conjured tiles retain the injected name through independent NBT/S35 snapshots.

## Native item layers and Angelica

The sixteen ordinary colorizers have three layers with only the middle tinted.
Empty has two untinted layers; Rainbow/Psi have three untinted layers with their
original animated middle texture. Common code uses IIcon/proxy methods; a client-only
Forge TextureStitchEvent.Pre listener registers all sprites on item atlas type1 and
replaces references on reload. Native item rendering handles drawing and GL state.
Seven original texture/mcmeta files are byte-matched. All19 names are added in English
and Chinese with legacy translation-key suffix conversion.

Cached native API and Angelica2.2.29 inspection confirms interpolated textures through
NotFine's InterpolatedIcon path. Smooth interpolation depends on the default-enabled
`enableNotFineFeatures`; disabling it yields native stepped frame animation. No
actual inventory/held/drop rendering, GL frame, resource reload or shader/backend
acceptance was performed. These are source/API/compile checks, not visual acceptance.

## Focused verification and package

Only existing PsiCADComponentsTest.actualPreInitRegistersStaticComponents was run.
RED: one expected missing-Rainbow assertion failed in32s. GREEN: one method passed
in32s, zero failures/errors/skips. Its native scenario covers dynamic fixed-time colors,
explicit definition priority, invalid palette entry/fallback, four representative
craft callbacks, static/dynamic/empty tint/pass behavior, CAD root update/case/no-clear
rules, ID-only slot and legacy reads, independent DYE reconstruction, native CAD save
and tile NBT/S35 propagation. It does not claim all19 craft callbacks were individually
exercised, an actual recipe chain, a paid dynamic-colorizer cast or wire roundtrip.
No new shared fixture/bootstrap, build/heap/fork change or broad regression suite.

Both independent gpt-6.1-sol read-only reviews passed specification and quality.
The first package succeeded in11s, but archive inspection caught normalization of
existing mixed locale newlines. Original byte prefixes were restored, preserving all
parsed entries and Git's canonical blobs. Consequently no new commit was needed.
An attempted commit correctly found no changes and its next runner refused the
existing output directory before Gradle; neither was a test execution. First package
and audit-failure evidence are preserved separately. No behavior test was rerun.
The final reobfJar succeeded in10s and actual archive inspection passed:

- 215 Java8 base classes;180 common/API/entry classes;141 Java21 variants.
- All209 previous base classes preserved; unchanged source families retain bytecode.
- 155 Source/live/JAR resource matches, including7 new textures/metadata.
- All21 final paths,7613 protected tracked files,9 Source references and inherited
  untracked data matched. Existing locale bytes remain exact prefixes;19 keys added each.

SHA256: `AF14BAA4545A9BAF29832987D7AAD36075B6850A66ACBEEFF72BBDF8E6DFDC4B`.

Current counts:129/173 behaviors (44 remain),38/38 physical CAD components,36 static
definitions,6/16 messages. The full port remains active. Colorizer recipes depend on
unported materials/recipe infrastructure, including the still-open old-version treatment
of Rainbow's prismarine ingredient; no silent replacement recipe was introduced.
Client/server/multiplayer and Angelica visual acceptance remain open.
