# Programmer projection validation

November 11, 2026. Production commit
`30fec14462f53647776c7a77c1da99a8650db339`, based on
`c67756eea957610a123d81c19841fe046bacc0a1`.

The native Programmer TESR now consumes the enabled tile's authoritative spell
copy through the shared Angelica spell renderer. Source transforms, four
facings, normal/magipsi animation, panel and both text lines are implemented.
Normal projection uses fullbright; magical projection uses world light, with
both final text lines fullbright. Native and Angelica brightness caches are
saved independently and restored after all attribute pops; nested finally
blocks restore client/server texture units.

Client tick/render events supply source animation time. The actual tile bounds
delegate through the proxy and grow from the current font, translated label
and spell name. No font width cache, draft consumption or new model path was
introduced. Common code retains its client type separation.

## Focused verification

The implementer ran the new bounds scenario before implementation:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerRenderBoundsTest'
```

Exit 1: one test, one assertion failure, zero errors/skips. After the basic
native AABB passed, the long-name minX expected 7.5 and returned 10.0.
The failure exercised the real production entry/native AABB, without GL mocks.

After implementation:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerRenderBoundsTest'
```

Exit 0, `BUILD SUCCESSFUL in 1m 20s`: one executed test, zero
failures/errors/skips. Four hand-calculated boxes check world offsets, long
names, long labels and changed font height. The controller independently read
the logs, exit files and XML and matched all six final source hashes.
No preceding server, screen or model test suite was repeated.

Independent task specification/quality review found no Critical/Important
issue; whole-increment review found no new findings. Existing build-output and
Chinese automatic-name observations remain recorded in the
[review](reviews/programmer-tesr-review.md).

## Distribution verification

The controller ran exactly one final packaging invocation:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit 0, `BUILD SUCCESSFUL in 10s`. Independent ZIP/class-header/hash inspection
confirmed 127 Java8 base classes (major 52), fourteen required runtime classes,
three excluded test classes and 102 common/API/entry classes without direct
client symbols. All 45 source/live/JAR resource hashes, two unchanged language
files, pack format 4, 260 protected files and the six GREEN source hashes match.
The separately retained binary matches the distributed JAR:

`3E3848B10D08FA0FAE5554662B83EA1A2474E563EF8D2862BF18D5A7ACA4B678`

The distribution is `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
Evidence, review packages, XML, hash manifests and the separate artifact remain
in `.superpowers/sdd/2026-11-11-programmer-tesr/`.

No game was launched. The earlier client attempt stopped at the
downloadAssetManifest onlyIf predicate before opening a window, without an
inner cause; it was not retried or diagnosed as a specific missing asset.
Four-facing visuals, pause/animation, magical lighting, fonts/reload, frustum
edges, GL state leakage and Angelica backends still require actual observations.
Counts remain **30/173 spell behaviors, 36/38 CAD components, 4/16 messages**.
This checkpoint does not establish a playable release or complete port.
