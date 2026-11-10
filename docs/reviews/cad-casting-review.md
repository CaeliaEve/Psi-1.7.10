# CAD casting review record

Stage range: `daf5739..d2632e7`. Final repair: `d2632e7..674bfd5`.
The independent stage review ran on November 10, 2026; the directed repair
review completed on November 11.

The three tasks passed specification and quality review. The stage review
confirmed source metadata/cost ordering, authoritative casting and events,
selected-bullet programming and transient cooldown behavior. Its single
Important finding was readable feedback missing for default non-finite
number spells. There were no Critical findings.

`674bfd5` supplies zero-argument English/Chinese `nan` and reachable `nocad`
translations. Existing native errors coverage now exercises NaN and
overflow-to-infinity casts, payment/Post/suppression and actual chat rendering.
The directed reviewer read the fixed diff, verified the original missing-key
assertion RED and fresh three-test GREEN, and independently checked the
distribution JAR, preserved copy, language bytes and source hashes.
The finding is closed; the repair introduced no new Critical/Important issue.

The original controller full run remains 228 tests / 35 suites, all passing,
at `a1fc423` on November 5. It was not repeated for this repair. Fresh runtime
packaging at `674bfd5` retains 95 Java8 base classes. The final JAR SHA-256 is
`62232E31783F6CA67EEFA38BE884CAAD6985A69511E0056FE48CB89D5B9BA2F4`.
Build/locks/strict verification and native hooks remain unchanged.

Inherited JDT/Spotless notices and native fixture output remain a deferred
toolchain-maintenance Minor. Historical evidence limits and failed setup/cache
attempts remain explicit in the validation record.

Original full reports, fixed review packages, RED/GREEN XML/logs, complete
repair source/binary snapshots and hash records remain local under
`.superpowers/sdd/2026-11-05-cad-casting/`, including
`final-stage-review.md` and `final-fix-re-review.md`.
See [CAD casting validation](../cad-casting-validation.md).

This accepts the scoped CAD stage. Coverage remains 30/173 behaviors,
36/38 CAD components and 3/16 messages. Programmer/GUI, remaining content,
actual client/server/multiplayer and Angelica rendering acceptance remain
future work. The branch and workspace are retained; no push/merge/release.
