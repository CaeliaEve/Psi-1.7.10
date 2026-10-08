# Task 2 interrupted implementation handoff

Baseline remains 514b6d1a440c7d498ea78947506cd5d67104bb8f. Task 1 accepted.
Task 2 production/tests are uncommitted. The prior implementer was interrupted
before writing its report. No active Gradle worker remains at recovery inspection.

Read task-2-brief.md for requirements, task-2-evidence-index.json for actual
saved XML/exit summaries, and the individual command/run.log/XML records.
The prior implementer reported tick/hurt/damage assertion RED→GREEN. Full3
included 3 outer JUnit tests executing all 11 named runtime scenarios, but failed
later with OOM. Earlier full1/full2 also OOM; full4 instead includes fixture
ClassCastException from WorldServer.getChunkSaveLocation casting IChunkLoader
to AnvilChunkLoader, then later OOM. Do not repeat the inaccurate earlier claim
that full4's runtime scenarios passed. No full test/build acceptance exists.

Current tests use real native MinecraftServer subclass, WorldServer and
EntityPlayerMP, no override of attackEntityFrom/damageEntity. Fixture fixed spawn,
stops snooper, groups bootstrap reuse, unloads own DimensionManager world, and
recently attempted in-memory chunk disk boundary. The in-memory chunk loader
must obey native AnvilChunkLoader cast contracts. Keep player NBT/save tests real.
Thread context scan reported no child-loader non-test thread; JMX classloader
reports were inconclusive. Neither disk IO thread nor logging has been proven as
the root cause of OOM. A valid full result is still required.

Controller approved replacing only external chunk disk IO in test fixtures;
all real damage/events/player/CAD/NBT assertions must remain. Do not change
production behavior to suit tests. Do not close/delete prior stage workspaces.
Do not raise heap blindly. First investigate root cause and the suitability of
repeated native Forge bootstrap in one small JUnit worker; if evidence supports
process isolation, a narrowly scoped Gradle test isolation change can be proposed
and executed within the authorized implementation, while retaining all prior
suite/test counts and dependency locks/verification.

Current plan docs checkbox changes are controller-owned; do not stage them.
No network implementation or ordinary incoming hurt hook is within task 2.
