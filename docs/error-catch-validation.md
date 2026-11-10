# Error Catcher validation

November 11, 2026. Reviewed implementation range:
`d0f48c45e1f5b96a9f14bd85cff7f4362fc4e8ee` through
`5863fe0adbc810558a21a1c946ae3d6eb2e2cbc9`.
Task1 is `cefb56e`; Task2 is `5863fe0`.

The real `psi:error_catch` uses a declaration-only behavior. Compilation
preselects target handlers before entry checks, builds only reachable winners,
checks fallback assignability and carries the handled target through fallback
dependency traversal. Lower source coordinates win competing bindings.
Runtime catches only the currently executing action's SpellRuntimeException,
copies its same-session raw fallback and continues. It does not retry actions,
read Void replacements or suppress unchecked exceptions.

The Programmer exposes the actual behavior, original PNG and source bilingual
text. Coverage is **64/173 common behaviors**, 64 entries/67 choices over
25/25/17 pages; CAD definitions/messages remain 36/38 and 4/16.

## Focused verification

Each task preserved one genuine missing-ID or missing-directory assertion RED
(exit1, one test/one failure/zero errors/skips). Final GREEN evidence:

| Class | Tests | Failures/errors/skips |
| --- | ---: | --- |
| ErrorCatchTest | 2 | 0/0/0 |
| LegacyErrorCatchTest | 1 | 0/0/0 |
| ProgrammerPieceCatalogTest | 4 | 0/0/0 |
| ProgrammerPiecePanelTest | 2 | 0/0/0 |

The two exact GREEN commands exited0 in25s and20s:

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ErrorCatchTest' --tests 'vazkii.psi.common.legacy.player.LegacyErrorCatchTest'
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

The nine distinct methods cover selected/reachable handlers, compilation
precedence, type direction, deep loops, raw null/NaN, unchecked and Void paths,
session isolation and actual catalog/resource/pagination behavior.
The native test uses one bootstrap and a real player/CAD/bullet/transport.
It asserts payment1000→875, Pre/Post1/1, START silence, then registered END
debug values saved875/fresh800 despite direct reassignment of public cspell.
Later END/safeExecute produce no output or repayment. The XML retains the
corresponding marker as additional evidence, alongside actual assertions.
Successful unchanged code and historical suites were not rerun.

Task and whole-increment reviews passed C0/I0/M0/⚠️0. Root independently bound
all13 final paths/10Java to GREEN bytes and fixed commits, actual XML,16 source
references,7408 protected tracked files and inherited `.mixin.out/` evidence.
The larger protection count includes all tracked documentation.

## Actual distribution

Root ran exactly one final offline `reobfJar` at `5863fe0`; exit0,
BUILD SUCCESSFUL in10s. The actual ZIP inspection confirmed:

- 146 Java8 major52 base classes; all142 preceding base names preserved.
- 121 common/API/entry classes checked for client references.
- 91 separate Java21 major65 multi-release implementations.
- No test families or infrastructure; actual compiled production families match.
- 79 original source/live/JAR resource hashes match, including error_catch.png.
- Both complete old language byte prefixes preserved; exactly3 new source
  values per locale, no duplicate keys, packaged language bytes equal to live.
- Original pack-format4 bytes, all reviewed GREEN hashes and protected files.

The first inspector failed because it treated all multi-release classes as
unchanging external helpers. These are this mod's own Java21 implementations:
all88 old names remain,17 changed only in reviewed source families and3 were
added. Twelve old differences affect only debug line tables; the current
variants were also compared with existing downgrade/reobfuscation evidence.
The corrected inspector freezes all70 old classes outside reviewed families,
checks allowed families, compiled/base correspondence, self names, major65
and common client symbols. Three in-memory negative cases were rejected.
Only this ignored tool changed; the original checker, failure, guard and JAR
remain. The subsequent complete read-only inspection exited0 without rebuild.

Actual JAR SHA256:

`C5A203EAC90A04B855270224E05E5CB444D9CB036A5AE637AD7C56D3640F1FD9`

Artifact, logs, XML, original source copies, diagnosis and verification JSON
remain under `.superpowers/sdd/2026-11-11-error-catch/`.
See [review](reviews/error-catch-review.md).

Actual game, persistent server/multiplayer, GL/fonts and Angelica acceptance,
source registry tie order and Die prediction remain open, together with
inherited build-output/Chinese automatic-name spacing observations.
The complete Psi port remains active.
