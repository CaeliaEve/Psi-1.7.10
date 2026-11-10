# CAD costs, casting and programming validation

This increment implements the next part of the approved Psi 110 backport.
Angelica remains required. Coverage stays **30/173 spell behaviors, 36/38 CAD
components and 3/16 custom messages**; the new events are Forge events.

## Implemented behavior

`SpellMetadata` stores one raw integer map, separate double multipliers, flags
and error suppression. Raw additions remain checked for integer overflow.
Stat reads truncate; CAD admission rounds up and compares the four targeted
stats, accepting unlimited `-1` limits. Cost is not an admission target.
`ItemCAD.getRealCost` retains the source efficiency `-1`, zero and ordinary
branches, including the ordinary bullet modifier; reservoir is subtracted
afterward and the result is clamped to zero.

CAD right-click requires the actual unique inventory CAD and uses its selected
bullet. The server rejects invalid players, overflow, zero energy, invalid
spells and insufficient CAD attributes. It compiles through the real default
registry without a global UUID-only cache, then posts cancellable
`PreSpellCastEvent`. Changes to spell/context and final event fields are used.
Cancellation gives translated feedback without payment, execution or Post.

Accepted casts pay through the existing energy runtime and owner transport
before sound and the actual ordinary-bullet dispatch. Post follows execution;
known runtime errors retain payment and Post, while suppression omits their
red translated error chat. Unknown exceptions are not swallowed.
Ordinary bullets return an actual empty entity list. Zero cost does not deduct
energy, reset regeneration cooldown or play shooting audio.

The CAD's stack-bound spell acceptor reads the selected bullet copy, delegates
to its real acceptor, and writes the same slot only after successful encoding.
Other slots, time, batteries, selection and extension data remain intact.
The CAD is not ammunition, has no own spell and requires sneaking when a
Programmer uses this acceptor. Successful programming sets a private ten-tick
player cooldown. Only server END ticks decrement it; right-click remains
blocked through nine END ticks and resumes after the tenth. This state is
neither serialized nor transferred by Forge Clone.

## Focused verification

The three production commits are `dd7221a` (metadata/cost),
`4754588` (casting/events) and `a1fc423` (programming/cooldown).
Each task passed independent specification and quality review with no
Critical/Important findings.

| Task | Initial assertion RED | Final focused GREEN |
| --- | --- | --- |
| Metadata/CAD costs | 4 failures, no errors | 4 passing tests |
| Ordinary-bullet casting | 3 failures, no errors | 7 passing tests, including metadata/cost |
| Selected-bullet programming | 2 failures, no errors | 11 passing tests, including casting/items/magazines |

The nine new top-level tests reuse actual Forge preInit, NBT, CADs, inventory,
players, MP transport and Forge/FML events. Literal checks include payment
1000→875 before Debug output `875.0`, same-UUID spell replacement producing
`7.0`, cancellation atomicity, efficiency/reservoir ordering, paid runtime
errors, suppression, selected-slot isolation and ten actual SERVER END ticks.
No generic mock framework, mutation matrix or text-scanning test was added.

Failed attempts remain separate from successful evidence. Task 1 first hit
native metaspace allocation failure before test execution; an unchanged
retry passed. Task 2's first GREEN failed constructing a real FakePlayer
without FML's server delegate; scoped test-only official server wiring fixed
the fixture and is restored in finally. Task 3's first GREEN exposed an
incorrect test assumption about omitted empty `customData`; the fixture now
uses meaningful addon data while retaining strict NBT and Clone assertions.
None of these failures is counted as successful verification or behavior RED.
Complete historical RED-source snapshots were not retained; saved logs/XML
prove the actual missing-behavior assertion failures.

## Controller acceptance

On November 5, 2026, at production commit
`a1fc423e8486430186c40d351d839afabb8e207f`, the controller ran:

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
./gradlew.bat --offline --no-daemon --max-workers=1 test --rerun build
```

The command exited **0**, `BUILD SUCCESSFUL in 2m 9s`.
Actual fresh XML records **35 suites / 228 tests / 0 failures / 0 errors /
0 skipped**. The original 31 suites still contain 219 tests; their source
files are unchanged except for added native scenario routing.
Checkstyle and Spotless checks passed. There was one stage-wide full run.

The actual runtime JAR and its retained local copy have SHA-256
`1DA3353DE1C58C7FFA14C58AA71A4FAFD87415580A3625F189B1EE5F68BE3BFE`.
All **95 runtime base classes** and **60 native fixture classes** are
major version 52. New metadata, event, session, coordinator and programming
classes are present. `cad_shoot.ogg` matches source, working tree and JAR;
its SHA-256 is
`CFB073D449B19A94F5F2C48A025278E09140156E7F89C239F0696EADC7FDBAFE`.
Both language files and legacy sound registration are in the artifact.
Ten source-reference hashes remain unchanged.

Build configuration, dependency locks/verification, memory/fork settings and
native loading/damage hooks have no diff from the stage baseline `daf5739`.
The existing `ModContractTest` passed common/API client-symbol and server
entry-loading checks.

Original logs, XML, reports, review packages, ledger and retained binary remain
local under `.superpowers/sdd/2026-11-05-cad-casting/`.
Controller records are `controller-full.log`, `controller-tests.json` and
`controller-artifact.json`. Stage-wide review and its directed repair review
are complete; see [the review record](reviews/cad-casting-review.md).
No push, merge, release or workspace deletion was performed.

## Final review repair

The November 10 stage review found one Important issue: default number
constants `"NaN"` and `"1e309"` could produce a raw translation key instead
of readable runtime feedback. Commit `674bfd5` adds zero-argument English
and Chinese `nan` text matching the existing message contract, plus the
currently reachable `nocad` text. No production Java behavior changed.
The existing errors scenario now exercises both real non-finite casts,
payment/Post/suppression and native per-language chat rendering; no new
top-level test was added.

On November 11, 2026, the focused offline Spotless/test invocation passed
**3 tests, zero failures/errors/skips**, after the preserved missing-key RED
of 3 tests / 1 assertion failure. A separate offline `reobfJar --rerun`
passed and produced the actual distribution JAR; the convention's plain
`jar` task alone produces an intermediate archive. Its SHA-256 is
`62232E31783F6CA67EEFA38BE884CAAD6985A69511E0056FE48CB89D5B9BA2F4`.
The 95 base classes remain Java8, and both packaged language resources
match the current source bytes. Logs, fresh XML, complete source/binary
snapshots and hash manifest are retained as `final-fix-*` and
`controller-final-fix-*` in the same local workspace.

The intervening cache failures are not behavior RED or GREEN. Strict
verification, locks and build settings were preserved while approved
dependencies and their original repository associations were restored.
The directed review independently checked the repair and artifact evidence,
closed the Important finding and found no new Critical/Important issue.
The original 228-test full-stage acceptance was retained without rerunning it.

## Remaining acceptance

Programmer block/editor/upload/download, recipes and empty-magazine alchemy,
special bullets, prediction, delays, error-coordinate messages, unlock/config
definitions, Debug AQUA/reset label styling, particles and physical client
sound remain open. Controlled `isRemote` checks do not establish an actual
client launch. This stage does not establish a client, dedicated-server,
multiplayer or Angelica rendering acceptance, or a complete playable port.

Inherited JDT version-format and Spotless deprecation messages remain a build
maintenance item. Repeated `JAVA_TOOL_OPTIONS` echoes, Netty direct-buffer
fallback INFO, compiler processor notes and Gradle notices are retained output;
they are not hidden or described as clean output. Protected toolchain settings
were not changed to suppress them.
