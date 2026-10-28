# Native damage-hook evidence

This archive records the October 28, 2026 native player damage checkpoint.
The full-content backport remains incomplete. See ../../damage-hook-validation.md
for implemented behavior, exact validation and launched-game boundaries.

The manifest preserves byte identities of original stage records. It excludes
Minecraft classes, native dependency caches, JARs and other binary evidence;
these remain in the ignored local workspace with sizes and SHA-256 identities.
No binary is part of this textual evidence archive.

Main records are task-1-report.md, task-1-review.md, overall-review.md,
progress.md and evidence/controller/. Assertion RED, mutation and GREEN records
retain their own command/source/XML identities. Historical overwritten output
and format-only stale XML are identified explicitly in task-1-report.md.

Gradle dependency verification and the native FPL dependency resolver are distinct.
Native cache hashes identify observed bytes and do not imply Gradle verified them.
No real game/client/dedicated-server/multiplayer/Angelica GL acceptance is claimed.