# Native Forge bootstrap retention diagnosis

Single hypothesis: fresh official Forge bootstraps in one 128m JUnit worker
register process-global references to each child LaunchClassLoader, so closing
the loader does not reclaim that bootstrap heap. Targeted runs use fewer
bootstraps and pass; full runs retain all prior bootstrap graphs and run out of
heap during subsequent suites. This is a fixture process-lifetime mismatch.

Minimal experiment: leave all assertions, heap sizes, bootstrap and world/player
classes unchanged; at the launcher boundary record weak references to previous
loaders and used/max heap immediately after System.gc(). Enable an OOM heap dump
only for this diagnostic run with diagnostic.init.gradle. Diagnostic modifications
are preserved in launcher-diagnostic.java and removed from final source.

Observed: priorAlive rises monotonically from 0 to 14 despite explicit GC.
Used bytes grow from 16,021,600 to 122,980,912; max is 129,761,280. Native runtime
suite executes all 11 scenarios in 3 outer tests with no failures; full test
still exits 1 on Java heap space. XML/logs accompany this file. This is an
environment failure, not a production behavior RED.

Heap dump: worker.hprof, 163,490,472 bytes, SHA-256
5FA90DBA05DE2D9308B1AF4B5F0ECFFC7E9FD1EDEC9A98B5135011D66656CCFD.
The local ignored dump is preserved for review; do not commit its binary.

analyze_heap.py parses HPROF classes/fields/roots and performs root-to-object BFS,
excluding java.lang.ref.Reference.referent from strong edges. It prints only
class/field/reference identifiers, not object content or environment data.
heap-roots.txt identifies all 15 LaunchClassLoader instances as strongly reachable:

- java.lang.ApplicationShutdownHooks (sticky class root) -> static hooks ->
  IdentityHashMap.table -> LoggerContext$ShutdownThread -> contextClassLoader ->
  LaunchClassLoader. These registered hooks have not started, so scanning live
  threads could not detect them.
- java.lang.System (sticky class root) -> static out -> FML TracingPrintStream ->
  its class -> classloader -> LaunchClassLoader.
- The currently executing loader also has a Java stack-frame root.

Source corroboration: build/rfg/minecraft-src/java/cpw/mods/fml/relauncher/
FMLRelaunchLog.java:54-55 replaces System.out/err with child-loaded
TracingPrintStream during configureLogging. Loader.close does not remove JVM
shutdown hooks or revert System streams. Earlier JMX/live-thread scans were
inconclusive and disk IO/logging guesses were not evidence of a root cause.

Architecture assessment and single fix: match native bootstrap lifetime to a
test-class process via Gradle Test.forkEvery=1. Keep maxParallelForks=1, 128m heap,
all prior suites/counts, fresh downgraded production, release8 scenarios, official
EventSubscriptionTransformer, and real WorldServer/EntityPlayerMP/attackEntityFrom/
EventBus/CAD/player NBT. Do not surgically dismantle native logging hooks, loosen
assertions or raise heap. Controller reviewed and approved this specific change.

Separate preceding fixture defect: WorldServer.getChunkSaveLocation casts its
chunk loader to AnvilChunkLoader (native source line 1143). The interrupted
implementation's plain IChunkLoader violated that contract. The final test-only
memory chunk loader extends real AnvilChunkLoader and replaces only chunk disk
IO. Native world/player/damage/events and explicit player entity-data snapshots
remain real. Earlier ClassCast logs stay in task-2-full-4/task-2-jmx evidence.
