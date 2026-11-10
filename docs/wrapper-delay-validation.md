# Wrapper and delayed continuation validation

November 11, 2026. Implementation range
`53efdb0a6b2ac0da9775e9297cbc8cad47421a66` through
`7be553063b074517056d15a951f9e23c3df0ca5b`.
Production commits are `bf965fa`, `2dbeabe` and `7be5530`.

Compile-time evaluation now supplies raw Number/Pi/E/Tau values through a
compile-local interface. Constant Wrapper evaluates only its bound at compile
time and reads its real target before its bound during execution. Its reentry
guard belongs to the individual compiled action and is cleared in finally.
That exceptional cleanup is an approved local robustness choice; the source
instance flag does not provide the same cleanup.

Delay validates a positive integer compile-time bound and contributes potency.
Its runtime duration uses the actual Number.intValue without clamping.
Each cast owns its remaining actions and saved results. A registered FML server
END handler resumes that same session after its countdown; continuation does
not repeat CAD admission, payment or casting events. Stop, errors, replacement
setters and server shutdown terminate or cancel queued work. The modern source
tick phase was not established; SERVER END is the approved legacy choice.

The actual Programmer exposes Wrapper and Delay with original PNGs and
English/Chinese values: 59 behaviors, 59 entries and 62 choices over pages of
25/25/12. CAD and message counts remain 36/38 and 4/16.

## Focused verification

Each task retained its original assertion RED, command, log, exit code, XML
and matching final source copies. No successful same-source test or historical
suite was repeated.

| Task | Original RED | Final GREEN |
| --- | --- | --- |
| CompileConstantsTest | 1 test, 1 failure, exit1 | 3 tests, zero failures/errors/skips, exit0; 1m17s |
| LegacyWrapperDelayTest | 1 test, 1 failure, exit1 | 1 test, zero failures/errors/skips, exit0; 1m24s |
| Catalog and Panel | 1 test, 1 failure, exit1 | 4 tests, zero failures/errors/skips, exit0; 1m25s |

Task1's first GREEN attempt had one failure because its cross-connector graph
did not actually form the intended cycle. The corrected test uses two connected
connectors. Task3's first GREEN attempt had one failure because an existing
numeric-search assertion required sum on the first page. It now accumulates
sum's presence through the existing pagination loop while retaining each
page's numeric-only, vector exclusion and type-key checks. Both failed attempts
and their source hashes remain preserved.

Final commands:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*CompileConstantsTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*LegacyWrapperDelayTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerPiecePanelTest'
```

These are eight distinct passing methods: five new and three updated existing
methods. The controller independently matched all 16 final Java hashes and
parsed the retained evidence. Task and complete-increment independent reviews
passed with no new Critical, Important or Minor findings.

The single native test uses one loader/environment/preInit and sequential
helpers. Real paid CAD casts share one compiled graph but have independent
sessions. The first pays 1000→875, retains 875 before Delay, and reads the
changed energy 800 after two real FML END events. The next pays 700→575 and
later reads 500. Pre/Post counts and payment packets do not increase on resume.
These are sequential casts, not simultaneous waiting paid casts.
Runtime Wrapper bounds, consecutive and final Delay, original-owner errors,
stop priority, setters, logical client and actual serverStopped are covered
in that same focused method.

## Distribution verification

The controller ran one final command at `7be5530`:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

Exit0, `BUILD SUCCESSFUL in 10s`. Actual ZIP/class-header/hash inspection found:

- 138 Java8 base classes, with 28 required runtime entries.
- 113 common/API/entry classes without direct client constant-pool references.
- Seven checked test families excluded.
- 74 matching source/live/JAR resources, including both new original PNGs.
- Seven added source values per locale, no duplicate keys, complete old
  language bytes preserved, and packaged language bytes matching the sources.
- All 283 protected files, 23 source Java references and 16 GREEN Java hashes
  unchanged; the implementation has exactly 20 allowed files.
- Original pack format4 bytes retained; the separate JAR copy matches.

The distribution `build/libs/psi-1.7.10-0.1.0-foundation.jar` has SHA256:

`45E0EC987FFBE0567C9E314E844F09EFE6AB4EB0234917296A787C7B20D258EE`

Evidence, fixed diffs, source copies, original failures, independent reports
and the binary copy remain in
`.superpowers/sdd/2026-11-11-wrapper-delay/`.
See the [review](reviews/wrapper-delay-review.md).

Native fixture events establish the automated casting/continuation path.
They do not establish launched-game, multiplayer, GL or Angelica acceptance.
No game was launched or retried. The earlier pre-window downloadAssetManifest
onlyIf failure remains undiagnosed beyond the reported predicate. Inherited
build-output and Chinese automatic-name spacing observations remain deferred.
The full Psi port remains active.
