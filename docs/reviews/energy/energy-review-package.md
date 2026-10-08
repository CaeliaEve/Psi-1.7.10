# Review package: 60b07e7ea6241665221c156d94c2055aeccc7234..78239071af53655de3e666da8f731323b744bfb9

## Commits
7823907 docs: accept deduction review and record energy validation scope
9ecde1e feat: isolate legacy player energy deduction and overflow results
266b2c0 docs: accept regeneration review and clarify overflow result
a114e68 feat: isolate legacy Psi regeneration allocation
a7fd57b docs: accept isolated player state review
d804370 feat: add isolated legacy player psi state

## Files changed
 docs/energy-validation.md                          |  91 ++++++++
 docs/parity-status.md                              |  17 ++
 docs/progress.md                                   |  27 ++-
 .../plans/2026-10-06-psi-legacy-energy.md          |  38 ++--
 .../psi/common/legacy/player/PlayerPsiState.java   |  85 +++++++
 .../common/legacy/player/PsiEnergyDeduction.java   | 110 +++++++++
 .../psi/common/legacy/player/PsiRegeneration.java  | 183 +++++++++++++++
 .../common/legacy/player/PlayerPsiStateTest.java   | 250 +++++++++++++++++++++
 .../legacy/player/PsiEnergyDeductionTest.java      | 202 +++++++++++++++++
 .../common/legacy/player/PsiRegenerationTest.java  | 205 +++++++++++++++++
 10 files changed, 1189 insertions(+), 19 deletions(-)

## Diff
diff --git a/docs/energy-validation.md b/docs/energy-validation.md
new file mode 100644
index 0000000..7a211e1
--- /dev/null
+++ b/docs/energy-validation.md
@@ -0,0 +1,91 @@
+# Player energy validation scope
+
+This gate covers isolated common persistence and numeric energy calculations for
+the approved Psi 110 backport. Task 1 and task 2 passed independent specification
+and quality review, as did task 3. The overall review is pending. It does not establish
+a playable mod or complete PlayerData/CAD integration.
+
+| Class | Verified behavior |
+| --- | --- |
+| PlayerPsiState | Fresh energy/cooldown/overflow defaults 0/0/false; original NBT numeric/default reads; five Double anchors and one Int anchor; known energy tag updates; unknown root/nested extensions; lazy customData and detached read/write/copy/getter/setter boundaries. |
+| PsiRegeneration | Cooldown decrement before recovery; CAD-first allocation including one/odd recovery points; configurable order/rate/limits; overflow healing cost; repeated recalculation from snapshots; source early return retaining results when cooldown becomes nonzero. |
+| PsiEnergyDeduction | Player payment before battery query; maximum cooldown; real battery deficit/remaining balance; normal and loop overflow damage; shatter and existing overflow; present infinite CAD shortcut; source damage deduction formula with positive guards and available-energy cap. |
+
+`Result.becameOverflowed` signals execution of the positive non-shatter overflow
+branch, including repeated overflow while already overflowed. It can inform the
+later damage/sync adapter. `Result` holds immutable scalar values; no mutable state
+or battery object is retained. A non-null battery callback identifies a present
+CAD, including an empty battery; without a callback there is no CAD shortcut.
+
+## Evidence
+
+The [task 1 report](reviews/energy/task-1-report.md),
+[task 2 report](reviews/energy/task-2-report.md) and
+[task 3 report](reviews/energy/task-3-report.md) distinguish class-absence assertions,
+direct behavioral failures and passing real tests. Task 1's intermediate missing
+reflection-method failure is explicitly excluded from persistence behavior RED.
+Task 3's initial zero-only guard fixture passed the zero-returning inert stub;
+its separate negative-return stub run is recorded separately. The final suites use
+direct calls, native NBTTagCompound and a balance-changing battery fixture, with
+literal expected outcomes rather than mocks or a copied expectation algorithm.
+
+The final [offline build log](reviews/energy/evidence/task3-06-full-test-build.log)
+records `gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`,
+`BUILD SUCCESSFUL` and [exit 0](reviews/energy/evidence/task3-06-full-test-build.exit).
+The saved [JUnit XML directory](reviews/energy/evidence/task3-06-full-test-build-xml/)
+contains **134 tests, zero failures/errors/skips**, across twelve suites. The three
+energy suites account for 7 + 14 + 13 = 34 tests. `:test` actually ran, together
+with compilation, downgrade/JAR/reobfuscation, Spotless and Checkstyle checks;
+the log reports 13 executed and 16 up-to-date actionable tasks. Convention/setup
+Gradle tasks marked SKIPPED are distinct from JUnit tests; no JUnit test was skipped.
+
+The [controller artifact inspection](reviews/energy/evidence/controller-task-3-inspection.json)
+confirms those XML counts and **33 runtime base classes at major 52 (Java 8)**,
+including both deduction classes. Psi/common classes contain no direct Minecraft
+client, LWJGL or Angelica GLSM links. Unit tests run against the native JDK 25
+compile outputs; the downgraded/reobfuscated Java 8 runtime artifact is inspected
+separately. Neither check proves dedicated-server or client launch behavior.
+
+Runtime JAR: `build/libs/psi-1.7.10-0.1.0-foundation.jar`.
+SHA-256: `849fc98d4b622c7e116c2b02310f4b250ca72a50719511aaae740da48d2ea572`.
+Code commits: state `d804370`, regeneration `a114e68`, deduction `9ecde1e`.
+The [source baseline](reviews/energy/evidence/source-baseline.json) identifies the
+four unchanged source files used for the energy rules. Delivery hashes and source
+checks are saved with each report. Strict dependency verification, locking and the
+Forge/Angelica/GTNHLib build versions are unchanged.
+
+Existing Eclipse JDT version normalization and Spotless `indentWithSpaces`
+deprecation notices remain in the logs. Output is not warning-free. They retain
+the deferred disposition in [compiler validation](compiler-validation.md), as does
+the existing LWJGL timestamp/SNAPSHOT verification-writer constraint. No dependency
+cache deletion, version change or verification bypass was needed for this plan.
+
+## Integration gates
+
+The next implementation must bind real Forge players through
+IExtendedEntityProperties, restore/import `PlayerPersisted/PsiData`, register
+modifiable 5000/25 attributes, expose the real mutable custom-data extension API,
+and cover death copies separately from dimension property transfer/re-init.
+EntityConstructing occurs before the player subclass constructor finishes;
+registration must not assume inventory or other later fields already exist.
+
+The actual cancellable Forge regeneration event must forward all numeric settings.
+Cancellation prevents applying event cooldown, player/CAD regeneration and overflow
+healing, while retaining earlier capacity truncation. The CAD capacity `-1` tick
+fill branch and stored energy `-1` deduction shortcut require separate fixtures.
+Real CAD ItemStack battery/efficiency/component definitions, both event buses,
+server tick and LivingHurtEvent, game-thread packet dispatch and
+SimpleNetworkWrapper synchronization remain absent.
+
+The numeric helper mutates state and returns damage, but performs no world attack.
+The server adapter must verify the original observable order around actual damage,
+overflow marking, nested hurt callbacks and synchronization, rather than treating
+a scalar result as complete event parity. Source integer arithmetic is retained;
+these fixtures do not comprehensively characterize integer extremes, malformed
+snapshots or arbitrary callback returns. Definitions and all extension events
+remain full-content acceptance gates.
+
+Client, dedicated-server, multiplayer, actual casting, HUD/GUI and Angelica/Iris/
+SDL rendering have not been run. The target remains all **173 components and all
+current content** in [approved design](approved-design.md); the existing compiler
+still contains five real component behaviors. See [parity status](parity-status.md).
diff --git a/docs/parity-status.md b/docs/parity-status.md
index 7e0df4d..e44293a 100644
--- a/docs/parity-status.md
+++ b/docs/parity-status.md
@@ -31,20 +31,37 @@ without a matching output reports `psi.spellerror.nullparam` at the consumer. Du
 enabled cross sides report `psi.spellerror.samesideparams` at the connector. Redirection
 visits are tracked by both cell and incoming direction, so a legitimate second channel
 on the same walk is accepted, but a repeated pair reports `psi.spellerror.loop` without
 coordinates, matching source grid errors. Cross complexity counts once across repeated
 walks, parameters and entries. Executable dependencies retain the existing HashSet
 traversal and shared Action move rules; only the final resolved component is executed.
 Codec-round-tripped connector tests cover four directions, both cross channels in four
 orientations, literal outputs, direct/double lookup, real Sum inputs, parameter aliases,
 empty targets, loops, validation precedence, evaluation types and metadata deduplication.
 
+## Isolated player energy
+
+PlayerPsiState preserves original player NBT defaults, anchors and unknown
+extensions, with deep copies and the source custom-data initialization distinction.
+PsiRegeneration matches source allocation, configurable rate/order/limits,
+overflow healing and cooldown modifier sequencing. PsiEnergyDeduction returns
+immutable payment/overflow results and mutates player energy/cooldown/overflow;
+the test battery changes a real numeric balance. The source damage formula and
+infinite-CAD/shatter branches are implemented. Each task passed independent review;
+the overall energy review is pending. Validation is recorded in
+[energy validation](energy-validation.md).
+
+There is no real player binding, 5000/25 attribute registration, Forge cancellable
+regen event, real CAD ItemStack, world hurt or network synchronization yet.
+No game, client, dedicated-server, multiplayer or rendering verification follows
+from these isolated calculations. Component coverage remains five of 173.
+
 ## Remaining acceptance
 
 The final acceptance scope remains all **173 components and all current content**.
 Five isolated behaviors do not establish a complete port. Remaining
 components, world/caster adapters, CAD checks, energy/multipliers, prediction, delay,
 error handlers, permissions and live player/config/unlock adapters remain absent.
 There has been no client or dedicated-server launch verification for this chain.
 
 The compiler currently hashes raw document NBT with coordinates, while source
 `SpellPiece.hashCode()` is `Objects.hash(x, y, toNBT())`, using coordinates and
diff --git a/docs/progress.md b/docs/progress.md
index c482039..97882a5 100644
--- a/docs/progress.md
+++ b/docs/progress.md
@@ -54,12 +54,37 @@ Compiler task 2 adds validated dependency compilation, shared Action stack order
 and isolated execution contexts. Compiler task 3 adds real Number, Sum, and Debug
 behaviors through codec-round-tripped execution fixtures. Both passed independent
 task review; task 2 also includes a reviewed independent-sibling regression test.
 The latest full build records 84 tests with no failures/errors/skips and Java 8
 runtime base classes. Existing JDT version and Spotless indentWithSpaces deprecation
 warnings remain. Compiler task 4 adds ordinary and cross-connector redirection,
 validates directions before remapping, tracks loops by cell and incoming side,
 and counts redirector metadata once across entries and parameters. Its independent
 review passed; the final offline build executed 100 tests with no failures/errors/skips.
 Component coverage and remaining acceptance are recorded in parity-status.md.
-Overall compiler review precedes the player energy plan. No client, dedicated
+Overall compiler review and its documentation re-review passed; the archived
+100-test evidence and remaining gates are in compiler-validation.md.
+No client, dedicated
 server, multiplayer, or in-game casting verification is claimed.
+
+Player energy task 1 adds isolated PlayerPsiState persistence with original NBT
+defaults, preserved Eidos anchors/unknown extensions and deep-copy boundaries.
+Its independent specification/quality review passed at d804370 with no
+Critical/Important findings. The offline build recorded 107 tests with no
+failures/errors/skips and 30 Java 8 runtime base classes. Regeneration, deduction,
+real Forge player binding, CAD and synchronization remain subsequent tasks.
+
+Player energy task 2 adds source-matched cooldown and configurable regeneration
+allocation. Direct fixtures cover single/odd CAD points, limits/order, overflow
+healing and modifier sequencing, including retained results after a nonzero
+cooldown. Independent specification/quality review passed at a114e68 with no
+Critical/Important findings; the full offline build recorded 121 tests with no
+failures/errors/skips and 31 Java 8 runtime base classes. No Forge regeneration
+event, cancellation or game-side application is claimed by the numeric class.
+
+Player energy task 3 adds source-matched deduction, immutable result snapshots,
+battery payment and overflow/shatter calculations. Independent specification and
+quality review passed at 9ecde1e with no Critical/Important findings. The offline
+build executed 134 tests with no failures/errors/skips and generated 33 Java 8
+runtime base classes. A double-versus-float regression fixture is a recorded
+nonblocking review suggestion; the overall energy review remains the next gate.
+See energy-validation.md for actual evidence and the absent game integration.
diff --git a/docs/superpowers/plans/2026-10-06-psi-legacy-energy.md b/docs/superpowers/plans/2026-10-06-psi-legacy-energy.md
index ced9ba2..a3d1f33 100644
--- a/docs/superpowers/plans/2026-10-06-psi-legacy-energy.md
+++ b/docs/superpowers/plans/2026-10-06-psi-legacy-energy.md
@@ -31,70 +31,72 @@
 | `PsiEnergyDeductionTest.java` | 电池请求、过载伤害、shatter、无限电池与伤害扣能 |
 
 `PlayerPsiState` 的最小契约：构造器无参数；`availablePsi()` / `availablePsi(int)`、`regenCooldown()` / `regenCooldown(int)`、`overflowed()` / `overflowed(boolean)`；`read(NBTTagCompound)`、`write()` 返回独立 NBTTagCompound、`copy()`；`customData()` 返回独立副本、`customData(NBTTagCompound)` 隔离入参。这不是绑定 EntityPlayer 的完整 PlayerData API。
 
 `PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed, int previousCooldown, int baseRegenRate)`。数值 getter 和修改方法采用源类名称：getPlayerPsiCapacity/getPlayerPsi/getCadPsiCapacity/getCadPsi/getBaseRegenRate/getPreviousRegenCooldown/wasOverflowed/getRegenRate/getRegenCooldown/getPlayerRegen/getCadRegen/getCadRegenCost/willHealOverflow/getMaxPlayerRegen/getMaxCadRegen/willRegenCadFirst；setRegenCooldown/addRegen/removeRegen/setMaxPlayerRegen/setMaxCadRegen/regenCadFirst。类本身不发布 Forge 事件、不处理取消；接入计划中的真实可取消事件持有并转发这个计算对象，取消时不应用其结果。
 
 `PsiEnergyDeduction.deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi, IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter)` 返回不可变 `Result`：previousPsi/availablePsi/regenCooldown/batteryRequested/overflowRemaining/overflowDamage/becameOverflowed/skipped。电池函数入参是不足部分，返回未满足部分；只在不足且电池存在时调用。没有 CAD 使用 cadStoredPsi=0、consumeBattery=null；非 null 函数表示真实 CAD 存在，即使它的电池当前为 0，也应保留原消费查询。`damageDeduction(int totalPsi, int availablePsi, float damage)` 返回按原公式截断且不超过 availablePsi 的非负伤害扣能值。
 
 ## 任务 1：隔离的玩家存档状态
 
-- [ ] 写缺类与初始值测试，运行 `gradlew.bat test --tests '*PlayerPsiStateTest' --offline` 保存预期红灯，再定义类并改用直接调用。
+- [x] 写缺类与初始值测试，运行 `gradlew.bat test --tests '*PlayerPsiStateTest' --offline` 保存预期红灯，再定义类并改用直接调用。
 
 ```java
 PlayerPsiState state = new PlayerPsiState();
 assertEquals(0, state.availablePsi());
 assertEquals(0, state.regenCooldown());
 assertFalse(state.overflowed());
 ```
 
-- [ ] 写真实 NBT fixture：availablePsi=1234、regenCd=17、overflowed=true；六个锚点坐标/角度/时间字段以及 customData 和未知根字段均保留。读取再写回，按标签内容逐项断言；新增状态写出原已知标签默认值。
-- [ ] 实现 read/write。原字段名为 availablePsi、regenCd、overflowed、eidosAnchorX/Y/Z、eidosAnchorPitch/Yaw、eidosAnchorTime、customData；锚点字段本计划仅存储，不注册空 Eidos 行为。已知能量字段更新覆盖旧值；其他原标签不因修改能量被丢弃。读取保留原 getInteger/getBoolean 默认读取语义，不以新格式标记替换旧字段。
-- [ ] 写复制隔离测试：读入后修改输入根与嵌套 customData；修改 write() 输出；修改 copy() 的能量与 customData；各次修改均不能影响另一持有者。实现所有 NBT 边界深拷贝。临时施法上下文、扣能动画和循环状态不序列化。
-- [ ] 运行定向测试、完整 `test build --offline`，检查 Java 8/common 隔离，自审、独立审查后提交。
+- [x] 写真实 NBT fixture：availablePsi=1234、regenCd=17、overflowed=true；六个锚点坐标/角度/时间字段以及 customData 和未知根字段均保留。读取再写回，按标签内容逐项断言；新增状态写出原已知标签默认值。
+- [x] 实现 read/write。原字段名为 availablePsi、regenCd、overflowed、eidosAnchorX/Y/Z、eidosAnchorPitch/Yaw、eidosAnchorTime、customData；锚点字段本计划仅存储，不注册空 Eidos 行为。已知能量字段更新覆盖旧值；其他原标签不因修改能量被丢弃。读取保留原 getInteger/getBoolean 默认读取语义，不以新格式标记替换旧字段。
+- [x] 写复制隔离测试：读入后修改输入根与嵌套 customData；修改 write() 输出；修改 copy() 的能量与 customData；各次修改均不能影响另一持有者。实现所有 NBT 边界深拷贝。临时施法上下文、扣能动画和循环状态不序列化。
+- [x] 运行定向测试、完整 `test build --offline`，检查 Java 8/common 隔离，自审、独立审查后提交。
 
 ## 任务 2：当前恢复分配规则
 
-- [ ] 写缺类断言红灯，建立最小类型后写正常行为红灯，运行 `gradlew.bat test --tests '*PsiRegenerationTest' --offline`。
-- [ ] 冷却为 1 的 fixture 在构造时变为 0，同 tick 恢复；冷却 2 变 1，无恢复。先计算 max(0,previousCooldown-1)。例如无 CAD、容量 5000、玩家 100、恢复率 25：冷却 1 输出 playerRegen=25、cadRegen=0。
+- [x] 写缺类断言红灯，建立最小类型后写正常行为红灯，运行 `gradlew.bat test --tests '*PsiRegenerationTest' --offline`。
+- [x] 冷却为 1 的 fixture 在构造时变为 0，同 tick 恢复；冷却 2 变 1，无恢复。先计算 max(0,previousCooldown-1)。例如无 CAD、容量 5000、玩家 100、恢复率 25：冷却 1 输出 playerRegen=25、cadRegen=0。
 
 ```java
 PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, 1, 25);
 assertEquals(0, regen.getRegenCooldown());
 assertEquals(25, regen.getPlayerRegen());
 assertEquals(0, regen.getCadRegen());
 ```
 
-- [ ] 验证默认 CAD 优先：电池缺口 1、恢复点 1→电池 1/玩家 0；恢复点 3→电池 1/玩家 1；电池缺口 100、恢复点 25→电池 12/玩家 0，cadRegenCost=25。保留 `min(regenLeft, deficit*2)` 与 `min(max(1,cost/2),deficit)` 的原边界，不用 regenRate/2 代替。
-- [ ] 验证玩家优先与上限：玩家缺口 10、电池缺口 10、恢复点 25、regenCadFirst(false)→玩家 10/电池 7；maxPlayerRegen=3 改变剩余分配；maxCadRegen=0 禁止电池恢复。负恢复率不产生正恢复；每个修改方法重新计算，不累加先前结果。
-- [ ] 验证清除过载：玩家和电池全满、正恢复点→willHealOverflow=true；玩家缺口恰好用完恢复点→false；玩家优先且 wasOverflowed=true 时，清除过载占用 1 个剩余恢复点，再给电池。
-- [ ] 根据原源码补充修改顺序 fixture：先 setRegenCooldown(0) 产生结果，再 setRegenCooldown(2)，原 applyRegen 的早返回保留此前结果。保留并明确记录此源码语义，不能静默改变为清空。所有 getter 与修改方法有直接调用测试，不把取消功能冒充为本数值类能力。
-- [ ] 实现分配规则；保存红绿证据，运行定向与完整 test/build，自审、独立审查后提交。
+- [x] 验证默认 CAD 优先：电池缺口 1、恢复点 1→电池 1/玩家 0；恢复点 3→电池 1/玩家 1；电池缺口 100、恢复点 25→电池 12/玩家 0，cadRegenCost=25。保留 `min(regenLeft, deficit*2)` 与 `min(max(1,cost/2),deficit)` 的原边界，不用 regenRate/2 代替。
+- [x] 验证玩家优先与上限：玩家缺口 10、电池缺口 10、恢复点 25、regenCadFirst(false)→玩家 10/电池 7；maxPlayerRegen=3 改变剩余分配；maxCadRegen=0 禁止电池恢复。负恢复率不产生正恢复；每个修改方法重新计算，不累加先前结果。
+- [x] 验证清除过载：玩家和电池全满、正恢复点→willHealOverflow=true；玩家缺口恰好用完恢复点→false；玩家优先且 wasOverflowed=true 时，清除过载占用 1 个剩余恢复点，再给电池。
+- [x] 根据原源码补充修改顺序 fixture：先 setRegenCooldown(0) 产生结果，再 setRegenCooldown(2)，原 applyRegen 的早返回保留此前结果。保留并明确记录此源码语义，不能静默改变为清空。所有 getter 与修改方法有直接调用测试，不把取消功能冒充为本数值类能力。
+- [x] 实现分配规则；保存红绿证据，运行定向与完整 test/build，自审、独立审查后提交。
 
 ## 任务 3：扣能、电池及过载结果
 
-- [ ] 写明确缺类失败，定义类型后用真实 PlayerPsiState 及简单电池数值 fixture 写行为红灯。运行 `gradlew.bat test --tests '*PsiEnergyDeductionTest' --offline`。
-- [ ] 玩家 100、消耗 150、电池 20：玩家为 0，请求电池 50，电池函数消费 20 后返回 30，普通伤害为 30/125；循环为 30/50。冷却取既有与请求最大值。输出不足部分、伤害与新过载状态，state 与 Result 值一致。
+`Result.becameOverflowed` 表示本次扣能执行了原源码的非 shatter、正剩余过载分支，供服务端伤害/同步适配器使用；玩家此前已经 overflowed 时，再次触发该分支仍返回 true。短路、shatter 和无剩余过载返回 false，既有过载状态保留在 state。
+
+- [x] 写明确缺类失败，定义类型后用真实 PlayerPsiState 及简单电池数值 fixture 写行为红灯。运行 `gradlew.bat test --tests '*PsiEnergyDeductionTest' --offline`。
+- [x] 玩家 100、消耗 150、电池 20：玩家为 0，请求电池 50，电池函数消费 20 后返回 30，普通伤害为 30/125；循环为 30/50。冷却取既有与请求最大值。输出不足部分、伤害与新过载状态，state 与 Result 值一致。
 
 ```java
 PlayerPsiState state = new PlayerPsiState();
 state.availablePsi(100);
 PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(
     state, 150, 20, 20, requested -> requested - 20, false, false);
 assertEquals(0, state.availablePsi());
 assertEquals(50, result.batteryRequested());
 assertEquals(30, result.overflowRemaining());
 assertEquals(0.24F, result.overflowDamage(), 0.000001F);
 assertTrue(state.overflowed());
 ```
 
-- [ ] 验证 shatter=true：仍扣玩家/电池与更新冷却，但不制造新过载或伤害；既有 overflowed=true 不被扣能清除。电池足够与玩家足够的 fixture 不产生过载，玩家足够时不调用电池函数。
-- [ ] 有 CAD（consumeBattery 非 null）且 cadStoredPsi=-1 时完整短路：玩家、冷却、过载均不变，不调用电池函数，Result.skipped=true。无 CAD（consumeBattery=null）时直接保留不足部分并计算过载，不尝试调用 null。电池容量 -1 的 tick 置满逻辑属于真实恢复适配器，不能误用为 storedPsi=-1 的同一判断。
-- [ ] damageDeduction 使用 `(int)(totalPsi * 0.02 * damage)`，容量 5000/伤害 1.5→150；availablePsi=40 时结果 40；无正扣能时结果 0。真实伤害调用使用 cooldown=20、shatter=true，在玩家绑定计划接入。
-- [ ] 扣能纯计算不调用 World、EntityPlayer.hurt/attackEntityFrom 或任何网络/客户端对象；Result 的 damage 只能由服务端接入层应用。测试可观察电池函数实际数值变化，不能仅断言调用次数。
+- [x] 验证 shatter=true：仍扣玩家/电池与更新冷却，但不制造新过载或伤害；既有 overflowed=true 不被扣能清除。电池足够与玩家足够的 fixture 不产生过载，玩家足够时不调用电池函数。
+- [x] 有 CAD（consumeBattery 非 null）且 cadStoredPsi=-1 时完整短路：玩家、冷却、过载均不变，不调用电池函数，Result.skipped=true。无 CAD（consumeBattery=null）时直接保留不足部分并计算过载，不尝试调用 null。电池容量 -1 的 tick 置满逻辑属于真实恢复适配器，不能误用为 storedPsi=-1 的同一判断。
+- [x] damageDeduction 使用 `(int)(totalPsi * 0.02 * damage)`，容量 5000/伤害 1.5→150；availablePsi=40 时结果 40；无正扣能时结果 0。真实伤害调用使用 cooldown=20、shatter=true，在玩家绑定计划接入。
+- [x] 扣能纯计算不调用 World、EntityPlayer.hurt/attackEntityFrom 或任何网络/客户端对象；Result 的 damage 只能由服务端接入层应用。测试可观察电池函数实际数值变化，不能仅断言调用次数。
 - [ ] 保存红绿日志；完整 `gradlew.bat test build --offline`、产物检查及独立审查后提交。三项全部通过后做一次整体审查，更新状态与范围记录。
 
 ## 接入顺序与验收边界
 
 本计划之后立即进入真实 Forge 玩家绑定与 CAD/网络闭环计划：IExtendedEntityProperties、两个事件总线、5000/25 可修改玩家属性、取消恢复事件、服务端 tick 与伤害、死亡深拷贝和维度转交、真实 CAD 电池与效率、SimpleNetworkWrapper 同步。该计划须使用已核对的 clonePlayer 实际语义，不能假设维度转交已经有两个独立属性对象。
 
 完整移植仍覆盖全部当前内容和 173 个术式组件。数值结果、NBT 与构建通过不等于客户端、专服、多人或游戏施法通过。源整数极值、定义扩展及全部事件集成继续纳入最终验收，不能凭通常容量的 fixture 宣称所有配置组合已验证。
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
new file mode 100644
index 0000000..7ad1e6a
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
@@ -0,0 +1,85 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+/** Isolated persisted player energy, without player or world side effects. */
+public final class PlayerPsiState {
+
+    private int availablePsi;
+    private int regenCooldown;
+    private boolean overflowed;
+
+    private NBTTagCompound root = new NBTTagCompound();
+    private NBTTagCompound customData;
+
+    public void read(NBTTagCompound tag) {
+        root = (NBTTagCompound) tag.copy();
+        availablePsi = root.getInteger("availablePsi");
+        regenCooldown = root.getInteger("regenCd");
+        overflowed = root.getBoolean("overflowed");
+        customData = (NBTTagCompound) root.getCompoundTag("customData")
+            .copy();
+    }
+
+    public NBTTagCompound write() {
+        NBTTagCompound result = (NBTTagCompound) root.copy();
+        result.setInteger("availablePsi", availablePsi);
+        result.setInteger("regenCd", regenCooldown);
+        result.setBoolean("overflowed", overflowed);
+        result.setDouble("eidosAnchorX", root.getDouble("eidosAnchorX"));
+        result.setDouble("eidosAnchorY", root.getDouble("eidosAnchorY"));
+        result.setDouble("eidosAnchorZ", root.getDouble("eidosAnchorZ"));
+        result.setDouble("eidosAnchorPitch", root.getDouble("eidosAnchorPitch"));
+        result.setDouble("eidosAnchorYaw", root.getDouble("eidosAnchorYaw"));
+        result.setInteger("eidosAnchorTime", root.getInteger("eidosAnchorTime"));
+        if (customData != null) {
+            result.setTag("customData", customData.copy());
+        }
+        return result;
+    }
+
+    public PlayerPsiState copy() {
+        PlayerPsiState result = new PlayerPsiState();
+        result.availablePsi = availablePsi;
+        result.regenCooldown = regenCooldown;
+        result.overflowed = overflowed;
+        result.root = (NBTTagCompound) root.copy();
+        result.customData = customData == null ? null : (NBTTagCompound) customData.copy();
+        return result;
+    }
+
+    public NBTTagCompound customData() {
+        if (customData == null) {
+            customData = new NBTTagCompound();
+        }
+        return (NBTTagCompound) customData.copy();
+    }
+
+    public void customData(NBTTagCompound tag) {
+        customData = (NBTTagCompound) tag.copy();
+    }
+
+    public int availablePsi() {
+        return availablePsi;
+    }
+
+    public void availablePsi(int value) {
+        availablePsi = value;
+    }
+
+    public int regenCooldown() {
+        return regenCooldown;
+    }
+
+    public void regenCooldown(int value) {
+        regenCooldown = value;
+    }
+
+    public boolean overflowed() {
+        return overflowed;
+    }
+
+    public void overflowed(boolean value) {
+        overflowed = value;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
new file mode 100644
index 0000000..23724e4
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
@@ -0,0 +1,110 @@
+package vazkii.psi.common.legacy.player;
+
+import java.util.function.IntUnaryOperator;
+
+/** Pure player-energy deduction, with battery consumption supplied by the adapter. */
+public final class PsiEnergyDeduction {
+
+    private PsiEnergyDeduction() {}
+
+    public static Result deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
+        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
+        int previousPsi = state.availablePsi();
+        if (consumeBattery != null && cadStoredPsi == -1) {
+            return new Result(previousPsi, previousPsi, state.regenCooldown(), 0, 0, 0F, false, true);
+        }
+
+        state.availablePsi(previousPsi - amount);
+        if (state.regenCooldown() < cooldown) {
+            state.regenCooldown(cooldown);
+        }
+
+        int batteryRequested = 0;
+        int overflow = 0;
+        float damage = 0F;
+        boolean becameOverflowed = false;
+        if (state.availablePsi() < 0) {
+            overflow = -state.availablePsi();
+            state.availablePsi(0);
+            if (consumeBattery != null) {
+                batteryRequested = overflow;
+                overflow = consumeBattery.applyAsInt(overflow);
+            }
+            if (!shatter && overflow > 0) {
+                damage = (float) overflow / (loopcasting ? 50 : 125);
+                state.overflowed(true);
+                becameOverflowed = true;
+            }
+        }
+        return new Result(
+            previousPsi,
+            state.availablePsi(),
+            state.regenCooldown(),
+            batteryRequested,
+            overflow,
+            damage,
+            becameOverflowed,
+            false);
+    }
+
+    public static int damageDeduction(int totalPsi, int availablePsi, float damage) {
+        int deduction = (int) (totalPsi * 0.02 * damage);
+        return deduction > 0 && availablePsi > 0 ? Math.min(deduction, availablePsi) : 0;
+    }
+
+    public static final class Result {
+
+        private final int previousPsi;
+        private final int availablePsi;
+        private final int regenCooldown;
+        private final int batteryRequested;
+        private final int overflowRemaining;
+        private final float overflowDamage;
+        private final boolean becameOverflowed;
+        private final boolean skipped;
+
+        private Result(int previousPsi, int availablePsi, int regenCooldown, int batteryRequested,
+            int overflowRemaining, float overflowDamage, boolean becameOverflowed, boolean skipped) {
+            this.previousPsi = previousPsi;
+            this.availablePsi = availablePsi;
+            this.regenCooldown = regenCooldown;
+            this.batteryRequested = batteryRequested;
+            this.overflowRemaining = overflowRemaining;
+            this.overflowDamage = overflowDamage;
+            this.becameOverflowed = becameOverflowed;
+            this.skipped = skipped;
+        }
+
+        public int previousPsi() {
+            return previousPsi;
+        }
+
+        public int availablePsi() {
+            return availablePsi;
+        }
+
+        public int regenCooldown() {
+            return regenCooldown;
+        }
+
+        public int batteryRequested() {
+            return batteryRequested;
+        }
+
+        public int overflowRemaining() {
+            return overflowRemaining;
+        }
+
+        public float overflowDamage() {
+            return overflowDamage;
+        }
+
+        public boolean becameOverflowed() {
+            return becameOverflowed;
+        }
+
+        public boolean skipped() {
+            return skipped;
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java b/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java
new file mode 100644
index 0000000..db3fae8
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java
@@ -0,0 +1,183 @@
+package vazkii.psi.common.legacy.player;
+
+/**
+ * Isolated numeric allocation from RegenPsiEvent. A game adapter owns event cancellation
+ * and applying these results to player and battery state.
+ */
+public final class PsiRegeneration {
+
+    private final int playerPsiCapacity;
+    private final int playerPsi;
+    private final int cadPsiCapacity;
+    private final int cadPsi;
+    private final boolean wasOverflowed;
+    private final int previousRegenCooldown;
+    private final int baseRegenRate;
+    private int regenRate;
+    private int cadRegenCost;
+    private boolean regenCadFirst = true;
+    private int maxPlayerRegen = -1;
+    private int maxCadRegen = -1;
+    private int playerRegen;
+    private int cadRegen;
+    private boolean healOverflow;
+    private int regenCooldown;
+
+    public PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed,
+        int previousCooldown, int baseRegenRate) {
+        this.playerPsiCapacity = playerCapacity;
+        this.playerPsi = playerPsi;
+        this.cadPsiCapacity = cadCapacity;
+        this.cadPsi = cadPsi;
+        this.wasOverflowed = wasOverflowed;
+        this.previousRegenCooldown = previousCooldown;
+        this.regenRate = this.baseRegenRate = baseRegenRate;
+        this.regenCooldown = Math.max(0, this.previousRegenCooldown - 1);
+        applyRegen();
+    }
+
+    public int getPlayerPsiCapacity() {
+        return playerPsiCapacity;
+    }
+
+    public int getPlayerPsi() {
+        return playerPsi;
+    }
+
+    public int getCadPsiCapacity() {
+        return cadPsiCapacity;
+    }
+
+    public int getCadPsi() {
+        return cadPsi;
+    }
+
+    public int getBaseRegenRate() {
+        return baseRegenRate;
+    }
+
+    public int getPreviousRegenCooldown() {
+        return previousRegenCooldown;
+    }
+
+    public boolean wasOverflowed() {
+        return wasOverflowed;
+    }
+
+    public int getRegenRate() {
+        return regenRate;
+    }
+
+    public int getRegenCooldown() {
+        return regenCooldown;
+    }
+
+    public int getPlayerRegen() {
+        return playerRegen;
+    }
+
+    public int getCadRegen() {
+        return cadRegen;
+    }
+
+    public int getCadRegenCost() {
+        return cadRegenCost;
+    }
+
+    public boolean willHealOverflow() {
+        return healOverflow;
+    }
+
+    public int getMaxPlayerRegen() {
+        return maxPlayerRegen;
+    }
+
+    public int getMaxCadRegen() {
+        return maxCadRegen;
+    }
+
+    public boolean willRegenCadFirst() {
+        return regenCadFirst;
+    }
+
+    public void setRegenCooldown(int regenCooldown) {
+        this.regenCooldown = regenCooldown;
+        applyRegen();
+    }
+
+    public void addRegen(int amount) {
+        regenRate += amount;
+        applyRegen();
+    }
+
+    public void removeRegen(int amount) {
+        regenRate -= amount;
+        applyRegen();
+    }
+
+    public void setMaxPlayerRegen(int maxPlayerRegen) {
+        this.maxPlayerRegen = maxPlayerRegen;
+        applyRegen();
+    }
+
+    public void setMaxCadRegen(int maxCadRegen) {
+        this.maxCadRegen = maxCadRegen;
+        applyRegen();
+    }
+
+    public void regenCadFirst(boolean regenCadFirst) {
+        this.regenCadFirst = regenCadFirst;
+        applyRegen();
+    }
+
+    private void applyRegen() {
+        // Preserve the source method-order behavior: cooldown changes retain prior results.
+        if (regenCooldown != 0) {
+            return;
+        }
+        cadRegenCost = 0;
+        cadRegen = 0;
+        playerRegen = 0;
+        int regenLeft = regenRate;
+        if (regenCadFirst) {
+            regenLeft = applyCadRegen(regenLeft);
+        }
+        regenLeft = applyPlayerRegen(regenLeft);
+        if (!regenCadFirst) {
+            applyCadRegen(regenLeft);
+        }
+    }
+
+    private int applyPlayerRegen(int regenLeft) {
+        int playerRegenTotal = Math.min(playerPsiCapacity - playerPsi, regenLeft);
+        if (maxPlayerRegen >= 0) {
+            playerRegenTotal = Math.min(maxPlayerRegen, playerRegenTotal);
+        }
+        if (regenLeft > 0 && playerRegenTotal > 0) {
+            playerRegen = playerRegenTotal;
+            regenLeft -= playerRegenTotal;
+        } else {
+            playerRegen = 0;
+        }
+        healOverflow = regenLeft > 0;
+        if (healOverflow && wasOverflowed) {
+            regenLeft--;
+        }
+        return regenLeft;
+    }
+
+    private int applyCadRegen(int regenLeft) {
+        int cadRegenTotal = cadPsiCapacity - cadPsi;
+        if (maxCadRegen >= 0) {
+            cadRegenTotal = Math.min(maxCadRegen, cadRegenTotal);
+        }
+        cadRegenCost = Math.min(regenLeft, cadRegenTotal * 2);
+        if (cadRegenCost > 0) {
+            cadRegen = Math.min(Math.max(1, cadRegenCost / 2), cadRegenTotal);
+            regenLeft -= cadRegenCost;
+        } else {
+            cadRegen = 0;
+        }
+        return regenLeft;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java b/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java
new file mode 100644
index 0000000..38f4fea
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java
@@ -0,0 +1,250 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.nbt.NBTTagList;
+import net.minecraft.nbt.NBTTagString;
+
+import org.junit.jupiter.api.Test;
+
+class PlayerPsiStateTest {
+
+    @Test
+    void newPlayerStartsWithoutEnergyCooldownOrOverflow() {
+        PlayerPsiState state = new PlayerPsiState();
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+    }
+
+    @Test
+    void freshSaveHasOriginalAnchorDefaultsAndLazyCustomData() {
+        PlayerPsiState state = new PlayerPsiState();
+        NBTTagCompound saved = state.write();
+        assertEquals(0, saved.getInteger("availablePsi"));
+        assertEquals(0, saved.getInteger("regenCd"));
+        assertFalse(saved.getBoolean("overflowed"));
+        for (String key : new String[] { "eidosAnchorX", "eidosAnchorY", "eidosAnchorZ", "eidosAnchorPitch",
+            "eidosAnchorYaw" }) {
+            assertTrue(saved.hasKey(key, 6), key);
+            assertEquals(0.0, saved.getDouble(key), key);
+        }
+        assertTrue(saved.hasKey("eidosAnchorTime", 3));
+        assertEquals(0, saved.getInteger("eidosAnchorTime"));
+        assertFalse(saved.hasKey("customData"));
+        assertFalse(
+            state.copy()
+                .write()
+                .hasKey("customData"));
+        assertTrue(
+            state.customData()
+                .hasNoTags());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+    }
+
+    @Test
+    void roundTripPreservesAnchorsCustomDataAndRootExtensionsWhileUpdatingEnergy() {
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(fixture());
+        assertEquals(1234, state.availablePsi());
+        assertEquals(17, state.regenCooldown());
+        assertTrue(state.overflowed());
+        state.availablePsi(-3);
+        state.regenCooldown(8);
+        state.overflowed(false);
+        NBTTagCompound saved = state.write();
+        assertEquals(-3, saved.getInteger("availablePsi"));
+        assertEquals(8, saved.getInteger("regenCd"));
+        assertFalse(saved.getBoolean("overflowed"));
+        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
+        assertEquals(-2.5, saved.getDouble("eidosAnchorY"));
+        assertEquals(3.75, saved.getDouble("eidosAnchorZ"));
+        assertEquals(-45.5, saved.getDouble("eidosAnchorPitch"));
+        assertEquals(120.25, saved.getDouble("eidosAnchorYaw"));
+        assertEquals(97, saved.getInteger("eidosAnchorTime"));
+        assertEquals(
+            "inside",
+            saved.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            "future",
+            saved.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "entry",
+            saved.getCompoundTag("customData")
+                .getTagList("list", 8)
+                .getStringTagAt(0));
+        PlayerPsiState restored = new PlayerPsiState();
+        restored.read(saved);
+        assertEquals(saved, restored.write());
+    }
+
+    @Test
+    void missingAndWrongTypedEnergyUseOriginalNbtGetterSemanticsAndReplacePriorState() {
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(fixture());
+        state.read(new NBTTagCompound());
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+        assertFalse(
+            state.write()
+                .hasKey("external"));
+        NBTTagCompound numeric = new NBTTagCompound();
+        numeric.setDouble("availablePsi", 12.9);
+        numeric.setShort("regenCd", (short) -4);
+        numeric.setByte("overflowed", (byte) 2);
+        state.read(numeric);
+        assertEquals(12, state.availablePsi());
+        assertEquals(-4, state.regenCooldown());
+        assertTrue(state.overflowed());
+        numeric.setString("availablePsi", "99");
+        numeric.setString("regenCd", "9");
+        numeric.setString("overflowed", "true");
+        state.read(numeric);
+        assertEquals(0, state.availablePsi());
+        assertEquals(0, state.regenCooldown());
+        assertFalse(state.overflowed());
+    }
+
+    @Test
+    void readAndWriteDeepCopyRootNestedCompoundsAndLists() {
+        NBTTagCompound input = fixture();
+        PlayerPsiState state = new PlayerPsiState();
+        state.read(input);
+        mutate(input);
+        assertUnchanged(state);
+        NBTTagCompound output = state.write();
+        mutate(output);
+        assertUnchanged(state);
+    }
+
+    @Test
+    void customDataSetterAndGetterAreIsolatedAndInitializeTheSaveTag() {
+        PlayerPsiState state = new PlayerPsiState();
+        NBTTagCompound data = fixture().getCompoundTag("customData");
+        state.customData(data);
+        data.getCompoundTag("nested")
+            .setString("value", "changed");
+        data.getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+        NBTTagCompound returned = state.customData();
+        returned.getCompoundTag("nested")
+            .setString("value", "changed");
+        returned.getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+        assertEquals(
+            "inside",
+            state.customData()
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            1,
+            state.customData()
+                .getTagList("list", 8)
+                .tagCount());
+        assertTrue(
+            state.write()
+                .hasKey("customData", 10));
+    }
+
+    @Test
+    void copiesOwnIndependentEnergyCustomDataAndRootExtensions() {
+        PlayerPsiState original = new PlayerPsiState();
+        original.read(fixture());
+        PlayerPsiState copy = original.copy();
+        assertEquals(original.write(), copy.write());
+        copy.availablePsi(7);
+        copy.regenCooldown(9);
+        copy.overflowed(false);
+        NBTTagCompound data = copy.customData();
+        data.getCompoundTag("nested")
+            .setString("value", "copy");
+        copy.customData(data);
+        assertUnchanged(original);
+        assertEquals(7, copy.availablePsi());
+        assertEquals(9, copy.regenCooldown());
+        assertFalse(copy.overflowed());
+        original.read(new NBTTagCompound());
+        assertEquals(
+            "future",
+            copy.write()
+                .getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "copy",
+            copy.customData()
+                .getCompoundTag("nested")
+                .getString("value"));
+    }
+
+    private static void assertUnchanged(PlayerPsiState state) {
+        assertEquals(1234, state.availablePsi());
+        assertEquals(17, state.regenCooldown());
+        assertTrue(state.overflowed());
+        NBTTagCompound saved = state.write();
+        assertEquals(1.25, saved.getDouble("eidosAnchorX"));
+        assertEquals(
+            "future",
+            saved.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            "inside",
+            saved.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getString("value"));
+        assertEquals(
+            1,
+            saved.getCompoundTag("customData")
+                .getTagList("list", 8)
+                .tagCount());
+    }
+
+    private static void mutate(NBTTagCompound root) {
+        root.setInteger("availablePsi", 99);
+        root.setInteger("regenCd", 99);
+        root.setBoolean("overflowed", false);
+        root.setDouble("eidosAnchorX", 99);
+        root.getCompoundTag("external")
+            .setString("value", "changed");
+        root.getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setString("value", "changed");
+        root.getCompoundTag("customData")
+            .getTagList("list", 8)
+            .appendTag(new NBTTagString("changed"));
+    }
+
+    private static NBTTagCompound fixture() {
+        NBTTagCompound root = new NBTTagCompound();
+        root.setInteger("availablePsi", 1234);
+        root.setInteger("regenCd", 17);
+        root.setBoolean("overflowed", true);
+        root.setDouble("eidosAnchorX", 1.25);
+        root.setDouble("eidosAnchorY", -2.5);
+        root.setDouble("eidosAnchorZ", 3.75);
+        root.setDouble("eidosAnchorPitch", -45.5);
+        root.setDouble("eidosAnchorYaw", 120.25);
+        root.setInteger("eidosAnchorTime", 97);
+        NBTTagCompound data = new NBTTagCompound();
+        NBTTagCompound nested = new NBTTagCompound();
+        nested.setString("value", "inside");
+        data.setTag("nested", nested);
+        NBTTagList list = new NBTTagList();
+        list.appendTag(new NBTTagString("entry"));
+        data.setTag("list", list);
+        root.setTag("customData", data);
+        NBTTagCompound external = new NBTTagCompound();
+        external.setString("value", "future");
+        root.setTag("external", external);
+        return root;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
new file mode 100644
index 0000000..e174dac
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
@@ -0,0 +1,202 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.util.function.IntUnaryOperator;
+
+import org.junit.jupiter.api.Test;
+
+class PsiEnergyDeductionTest {
+
+    // Catches missing player deduction, wrong battery request, or reversed mutation order.
+    @Test
+    void normalOverflowConsumesPlayerThenBatteryAndRaisesCooldown() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(20, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 30, 0.24F, true, false);
+        assertState(state, 0, 20, true);
+        assertEquals(0, battery.balance);
+        assertEquals(50, battery.requested);
+    }
+
+    // Catches using the normal damage denominator for looping, or lowering existing cooldown.
+    @Test
+    void loopingOverflowKeepsLongerCooldownAndUsesLoopDamage() {
+        PlayerPsiState state = state(100, 35, false);
+        Battery battery = new Battery(20, state, 35);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, false);
+        assertResult(result, 100, 0, 35, 50, 30, 0.6F, true, false);
+        assertState(state, 0, 35, true);
+        assertEquals(0, battery.balance);
+    }
+
+    // Catches returning false merely because the previous state was already overflowed.
+    @Test
+    void repeatedOverflowStillReportsTheOverflowBranch() {
+        PlayerPsiState state = state(100, 5, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, false);
+        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches skipping consumption for shatter or creating shatter damage/overflow state.
+    @Test
+    void shatterConsumesBatteryWithoutCreatingOverflow() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(20, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, true, true);
+        assertResult(result, 100, 0, 20, 50, 30, 0F, false, false);
+        assertState(state, 0, 20, false);
+        assertEquals(0, battery.balance);
+    }
+
+    // Catches clearing existing overflow during a shatter deduction.
+    @Test
+    void shatterRetainsExistingOverflow() {
+        PlayerPsiState state = state(100, 5, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, null, false, true);
+        assertResult(result, 100, 0, 20, 0, 50, 0F, false, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches over-consuming a battery or treating fully satisfied overflow as damage.
+    @Test
+    void sufficientBatteryLeavesItsRemainderAndPreservesExistingOverflow() {
+        PlayerPsiState state = state(100, 5, true);
+        Battery battery = new Battery(80, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 80, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 0, 0F, false, false);
+        assertState(state, 0, 20, true);
+        assertEquals(30, battery.balance);
+    }
+
+    // Catches querying/consuming a battery when the player can pay, including exact payment.
+    @Test
+    void sufficientPlayerDoesNotConsumeBattery() {
+        for (int amount : new int[] { 40, 100 }) {
+            PlayerPsiState state = state(100, 5, true);
+            Battery battery = new Battery(80, state, 20);
+            PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, amount, 20, 80, battery, false, false);
+            assertResult(result, 100, amount == 40 ? 60 : 0, 20, 0, 0, 0F, false, false);
+            assertState(state, amount == 40 ? 60 : 0, 20, true);
+            assertEquals(80, battery.balance);
+            assertEquals(-1, battery.requested);
+        }
+    }
+
+    // Catches applying any mutation or battery request before the infinite-CAD guard.
+    @Test
+    void infiniteStoredBatteryShortCircuitsEveryMutation() {
+        PlayerPsiState state = state(100, 5, true);
+        Battery battery = new Battery(80, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, battery, false, false);
+        assertResult(result, 100, 100, 5, 0, 0, 0F, false, true);
+        assertState(state, 100, 5, true);
+        assertEquals(80, battery.balance);
+        assertEquals(-1, battery.requested);
+    }
+
+    // Catches confusing empty storage with an absent CAD and suppressing its consumption query.
+    @Test
+    void emptyButPresentCadStillReceivesTheBatteryRequest() {
+        PlayerPsiState state = state(100, 5, false);
+        Battery battery = new Battery(0, state, 20);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 0, battery, false, false);
+        assertResult(result, 100, 0, 20, 50, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+        assertEquals(0, battery.balance);
+        assertEquals(50, battery.requested);
+    }
+
+    // Catches calling an absent battery or applying the -1 guard without a real CAD.
+    @Test
+    void absentCadLeavesTheWholeDeficitForOverflow() {
+        PlayerPsiState state = state(100, 5, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, -1, null, false, false);
+        assertResult(result, 100, 0, 20, 0, 50, 0.4F, true, false);
+        assertState(state, 0, 20, true);
+    }
+
+    // Catches adding an unauthorized nonnegative clamp to the source subtraction/cooldown.
+    @Test
+    void zeroAndNegativeDeductionRetainSourceArithmetic() {
+        PlayerPsiState state = state(100, -5, false);
+        PsiEnergyDeduction.Result zero = PsiEnergyDeduction.deduct(state, 0, -8, 0, null, false, false);
+        assertResult(zero, 100, 100, -5, 0, 0, 0F, false, false);
+        PsiEnergyDeduction.Result negative = PsiEnergyDeduction.deduct(state, -20, -3, 0, null, false, false);
+        assertResult(negative, 100, 120, -3, 0, 0, 0F, false, false);
+        assertState(state, 120, -3, false);
+    }
+
+    // Catches changed floating-point promotion, rounding up, or missing available-energy cap.
+    @Test
+    void damageDeductionTruncatesSourceFormulaAndCapsAtAvailableEnergy() {
+        assertEquals(150, PsiEnergyDeduction.damageDeduction(5000, 5000, 1.5F));
+        assertEquals(40, PsiEnergyDeduction.damageDeduction(5000, 40, 1.5F));
+        assertEquals(1, PsiEnergyDeduction.damageDeduction(75, 100, 1F));
+    }
+
+    // Catches negative results or deductions when damage/player energy is not positive.
+    @Test
+    void damageDeductionNeverReturnsNegativeEnergy() {
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, -1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 100, 0F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, 0, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(5000, -10, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(-5000, 100, 1F));
+        assertEquals(0, PsiEnergyDeduction.damageDeduction(10, 100, 1F));
+    }
+
+    private static PlayerPsiState state(int psi, int cooldown, boolean overflowed) {
+        PlayerPsiState state = new PlayerPsiState();
+        state.availablePsi(psi);
+        state.regenCooldown(cooldown);
+        state.overflowed(overflowed);
+        return state;
+    }
+
+    private static void assertState(PlayerPsiState state, int psi, int cooldown, boolean overflowed) {
+        assertAll(
+            () -> assertEquals(psi, state.availablePsi()),
+            () -> assertEquals(cooldown, state.regenCooldown()),
+            () -> assertEquals(overflowed, state.overflowed()));
+    }
+
+    private static void assertResult(PsiEnergyDeduction.Result result, int previousPsi, int psi, int cooldown,
+        int requested, int remaining, float damage, boolean becameOverflowed, boolean skipped) {
+        assertAll(
+            () -> assertEquals(previousPsi, result.previousPsi()),
+            () -> assertEquals(psi, result.availablePsi()),
+            () -> assertEquals(cooldown, result.regenCooldown()),
+            () -> assertEquals(requested, result.batteryRequested()),
+            () -> assertEquals(remaining, result.overflowRemaining()),
+            () -> assertEquals(damage, result.overflowDamage(), 0.000001F),
+            () -> assertEquals(becameOverflowed, result.becameOverflowed()),
+            () -> assertEquals(skipped, result.skipped()));
+    }
+
+    private static final class Battery implements IntUnaryOperator {
+
+        private int balance;
+        private int requested = -1;
+        private final PlayerPsiState state;
+        private final int expectedCooldown;
+
+        private Battery(int balance, PlayerPsiState state, int expectedCooldown) {
+            this.balance = balance;
+            this.state = state;
+            this.expectedCooldown = expectedCooldown;
+        }
+
+        @Override
+        public int applyAsInt(int requested) {
+            assertEquals(0, state.availablePsi(), "Player must be drained before consuming battery");
+            assertEquals(expectedCooldown, state.regenCooldown(), "Cooldown must be applied before battery query");
+            this.requested = requested;
+            int consumed = Math.min(balance, requested);
+            balance -= consumed;
+            return requested - consumed;
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java
new file mode 100644
index 0000000..b6805a1
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java
@@ -0,0 +1,205 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import org.junit.jupiter.api.Test;
+
+class PsiRegenerationTest {
+
+    // Catches restoring pre-decrement cooldown gating instead of same-tick regeneration.
+    @Test
+    void cooldownOneRegeneratesInTheSameTick() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, 1, 25);
+        assertEquals(0, regen.getRegenCooldown());
+        assertEquals(25, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+    }
+
+    @Test
+    void cooldownTwoPreventsRegenerationUntilExplicitlyReleased() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, true, 2, 25);
+        assertEquals(1, regen.getRegenCooldown());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.setRegenCooldown(0);
+        assertEquals(25, regen.getPlayerRegen());
+    }
+
+    @Test
+    void negativePreviousCooldownBecomesZero() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, -3, 25);
+        assertEquals(0, regen.getRegenCooldown());
+        assertEquals(25, regen.getPlayerRegen());
+    }
+
+    // Catches dropping the minimum one CAD point, wrong cost, or rounding up odd cost.
+    @Test
+    void cadFirstHandlesSingleOddAndExhaustedRegenPoints() {
+        PsiRegeneration one = new PsiRegeneration(5000, 100, 10, 9, false, 0, 1);
+        assertTrue(one.willRegenCadFirst());
+        assertEquals(1, one.getCadRegen());
+        assertEquals(1, one.getCadRegenCost());
+        assertEquals(0, one.getPlayerRegen());
+        PsiRegeneration three = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
+        assertEquals(1, three.getCadRegen());
+        assertEquals(2, three.getCadRegenCost());
+        assertEquals(1, three.getPlayerRegen());
+        PsiRegeneration twentyFive = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
+        assertEquals(12, twentyFive.getCadRegen());
+        assertEquals(25, twentyFive.getCadRegenCost());
+        assertEquals(0, twentyFive.getPlayerRegen());
+    }
+
+    @Test
+    void playerFirstUsesRemainingPointsForCad() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
+        regen.regenCadFirst(false);
+        assertFalse(regen.willRegenCadFirst());
+        assertEquals(10, regen.getPlayerRegen());
+        assertEquals(7, regen.getCadRegen());
+        assertEquals(15, regen.getCadRegenCost());
+    }
+
+    @Test
+    void playerLimitReallocatesFromTheOriginalSnapshot() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, false, 0, 25);
+        regen.regenCadFirst(false);
+        assertEquals(-1, regen.getMaxPlayerRegen());
+        regen.setMaxPlayerRegen(3);
+        assertEquals(3, regen.getMaxPlayerRegen());
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        regen.setMaxPlayerRegen(3);
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        regen.setMaxPlayerRegen(-1);
+        assertEquals(10, regen.getPlayerRegen());
+        assertEquals(7, regen.getCadRegen());
+    }
+
+    @Test
+    void cadLimitZeroDisablesBatteryAndRestoresPlayerAllocation() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, false, 0, 25);
+        assertEquals(-1, regen.getMaxCadRegen());
+        regen.setMaxCadRegen(3);
+        assertEquals(3, regen.getCadRegen());
+        assertEquals(6, regen.getCadRegenCost());
+        assertEquals(19, regen.getPlayerRegen());
+        regen.setMaxCadRegen(0);
+        assertEquals(0, regen.getMaxCadRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertEquals(25, regen.getPlayerRegen());
+        regen.setMaxCadRegen(-1);
+        assertEquals(12, regen.getCadRegen());
+        assertEquals(0, regen.getPlayerRegen());
+    }
+
+    @Test
+    void modifiersRecalculateInsteadOfAccumulatingPreviousResults() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 10, 9, false, 0, 3);
+        regen.addRegen(2);
+        assertEquals(5, regen.getRegenRate());
+        assertEquals(3, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+        regen.removeRegen(4);
+        assertEquals(1, regen.getRegenRate());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+        assertEquals(1, regen.getCadRegenCost());
+        regen.regenCadFirst(false);
+        assertEquals(1, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        regen.regenCadFirst(true);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(1, regen.getCadRegen());
+    }
+
+    @Test
+    void negativeRateProducesNoPositiveRegenAndRetainsSourceCost() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 100, 100, 0, true, 0, 25);
+        regen.removeRegen(30);
+        assertEquals(-5, regen.getRegenRate());
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(-5, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.addRegen(5);
+        assertEquals(0, regen.getRegenRate());
+        assertEquals(0, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+    }
+
+    @Test
+    void sparePointsHealOverflowEvenWhenNeitherReserveCanStoreMore() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 5000, 100, 100, true, 0, 25);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertTrue(regen.willHealOverflow());
+        PsiRegeneration notOverflowed = new PsiRegeneration(5000, 5000, 100, 100, false, 0, 1);
+        assertTrue(notOverflowed.willHealOverflow());
+    }
+
+    @Test
+    void exactPlayerDeficitLeavesNoPointToHealOverflow() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4975, 0, 0, true, 0, 25);
+        assertEquals(25, regen.getPlayerRegen());
+        assertFalse(regen.willHealOverflow());
+    }
+
+    @Test
+    void healingConsumesOnePointBeforePlayerFirstCadAllocation() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 0, 25);
+        regen.regenCadFirst(false);
+        assertEquals(10, regen.getPlayerRegen());
+        assertTrue(regen.willHealOverflow());
+        assertEquals(14, regen.getCadRegenCost());
+        assertEquals(7, regen.getCadRegen());
+    }
+
+    // Catches clearing results before the source cooldown early return.
+    @Test
+    void laterNonzeroCooldownRetainsAlreadyCalculatedResults() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 2, 25);
+        regen.setRegenCooldown(0);
+        assertEquals(5, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        assertFalse(regen.willHealOverflow());
+        regen.setRegenCooldown(2);
+        regen.addRegen(100);
+        regen.setMaxPlayerRegen(0);
+        regen.setMaxCadRegen(0);
+        regen.regenCadFirst(false);
+        assertEquals(2, regen.getRegenCooldown());
+        assertEquals(125, regen.getRegenRate());
+        assertEquals(5, regen.getPlayerRegen());
+        assertEquals(10, regen.getCadRegen());
+        assertEquals(20, regen.getCadRegenCost());
+        regen.setRegenCooldown(0);
+        assertEquals(0, regen.getPlayerRegen());
+        assertEquals(0, regen.getCadRegen());
+        assertEquals(0, regen.getCadRegenCost());
+        assertTrue(regen.willHealOverflow());
+        regen.setRegenCooldown(-1);
+        regen.removeRegen(200);
+        assertTrue(regen.willHealOverflow());
+    }
+
+    @Test
+    void inputSnapshotRemainsUnchangedByModifiers() {
+        PsiRegeneration regen = new PsiRegeneration(5000, 4990, 100, 90, true, 1, 25);
+        regen.addRegen(2);
+        regen.setRegenCooldown(0);
+        assertEquals(5000, regen.getPlayerPsiCapacity());
+        assertEquals(4990, regen.getPlayerPsi());
+        assertEquals(100, regen.getCadPsiCapacity());
+        assertEquals(90, regen.getCadPsi());
+        assertEquals(25, regen.getBaseRegenRate());
+        assertEquals(1, regen.getPreviousRegenCooldown());
+        assertTrue(regen.wasOverflowed());
+        assertEquals(27, regen.getRegenRate());
+    }
+}
