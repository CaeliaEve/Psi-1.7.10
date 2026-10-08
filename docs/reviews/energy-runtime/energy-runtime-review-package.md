# Review package 43c5e43fcc8dbeddcecf30e7652a20ee661911be..dfef1e2c635edb24ffa1b3da238e1818f946f2de

## Commits
dfef1e2 feat: synchronize player energy through Forge networking
d006f97 feat: apply cancellable regeneration and ordered overload damage
514b6d1 feat: preserve unique CAD selection and pre-hurt energy phase
4c40d2c docs: plan live player energy and Forge synchronization

## Files
 build.gradle.kts                                   |   4 +
 .../plans/2026-10-08-psi-legacy-energy-runtime.md  | 176 +++++
 src/main/java/vazkii/psi/Psi.java                  |  10 +
 src/main/java/vazkii/psi/api/PsiAPI.java           |  30 +
 .../java/vazkii/psi/api/cad/RegenPsiEvent.java     | 141 ++++
 .../java/vazkii/psi/client/ClientEnergyInbox.java  |  45 ++
 src/main/java/vazkii/psi/client/ClientProxy.java   |  49 ++
 src/main/java/vazkii/psi/common/CommonProxy.java   |  15 +
 .../common/legacy/player/NetworkPlayerPsiSync.java |  36 +
 .../psi/common/legacy/player/PlayerPsiSync.java    |  10 +
 .../common/legacy/player/PsiEnergyDeduction.java   |  11 +-
 .../psi/common/legacy/player/PsiEnergyRuntime.java | 102 +++
 .../common/legacy/player/PsiPlayerEnergyView.java  |  73 ++
 .../common/legacy/player/PsiPlayerGameplay.java    |  51 ++
 .../common/legacy/player/PsiPlayerProperties.java  |  15 +
 .../java/vazkii/psi/common/network/PsiNetwork.java |  55 ++
 .../psi/common/network/message/EnergyMessage.java  |  12 +
 .../common/network/message/MessageDataSync.java    |  50 ++
 .../common/network/message/MessageDeductPsi.java   |  63 ++
 .../common/network/message/MessagePsiOverflow.java |  42 ++
 src/main/resources/mcmod.info                      |   2 +-
 src/test/java/vazkii/psi/ModContractTest.java      |  81 ++-
 .../player/LegacyEnergyNetworkScenarios.java       | 793 +++++++++++++++++++++
 .../player/LegacyEnergyRuntimeScenarios.java       | 541 ++++++++++++++
 .../player/LegacyEnergySelectionScenarios.java     |  91 +++
 .../legacy/player/LegacyEnergyServerFixture.java   | 171 +++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   |  14 +
 .../common/legacy/player/PsiCADSelectionTest.java  |  27 +
 .../legacy/player/PsiEnergyDeductionTest.java      |  39 +
 .../common/legacy/player/PsiEnergyNetworkTest.java |  51 ++
 .../common/legacy/player/PsiEnergyRuntimeTest.java |  31 +
 31 files changed, 2828 insertions(+), 3 deletions(-)

## Diff
diff --git a/build.gradle.kts b/build.gradle.kts
index 62af0ab..2391cee 100644
--- a/build.gradle.kts
+++ b/build.gradle.kts
@@ -53,14 +53,18 @@ tasks.withType<Test>().configureEach {
     // outputs; on the first clean build this makes the convention skip tests.
     // Use compiler output providers and the native build JDK for unit tests.
     val compiledTests = tasks.named<JavaCompile>("compileTestJava").flatMap { it.destinationDirectory }
     val compiledMain = tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory }
     testClassesDirs = files(compiledTests)
     classpath = files(compiledTests, compiledMain) + sourceSets["test"].runtimeClasspath
     javaLauncher.set(javaToolchains.launcherFor {
         languageVersion.set(JavaLanguageVersion.of(25))
     })
     maxParallelForks = 1
+    // Each fresh Forge bootstrap installs process-wide FML print streams and
+    // Log4j shutdown hooks that retain its LaunchClassLoader until JVM exit.
+    // Bound that lifetime to one test class without weakening tests or increasing heap.
+    forkEvery = 1
     minHeapSize = "16m"
     maxHeapSize = "128m"
     jvmArgs("-XX:+UseSerialGC")
 }
diff --git a/docs/superpowers/plans/2026-10-08-psi-legacy-energy-runtime.md b/docs/superpowers/plans/2026-10-08-psi-legacy-energy-runtime.md
new file mode 100644
index 0000000..28ba0b2
--- /dev/null
+++ b/docs/superpowers/plans/2026-10-08-psi-legacy-energy-runtime.md
@@ -0,0 +1,176 @@
+# 玩家能量运行时与同步实现计划
+
+> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务执行；测试先行，逐任务独立规格与质量审查，最后审查本计划完整变更。用户已批准路线 A 和分阶段完整移植，本计划落实既有设计，无需重新请求执行授权。
+
+**目标：** 将唯一 CAD 选择、实际电池支付、严格顺序的过载伤害、可取消恢复与三种能量同步连接到 Forge 玩家。
+
+**架构：** 保留隔离计算器，把扣能分成伤害前计算和伤害后标记两个阶段。真实 Forge RegenPsiEvent 委托已验收的恢复算法；一个小型运行时负责实际玩家/CAD/持久化操作，明确注入同步接口。最后用 SimpleNetworkWrapper 与客户端线程队列实现该接口，并通过 FML tick/login/respawn/dimension 接入。
+
+**技术栈：** Forge 10.13.4.1614、真实 IExtendedEntityProperties/EventBus、SimpleNetworkWrapper/Netty ByteBuf、Java8 runtime、JUnit5、GTNH conventions 2.0.27、JDK25。
+
+---
+
+## 范围与来源
+
+已批准完整设计：`docs/approved-design.md`。阶段基点 `43c5e43fcc8dbeddcecf30e7652a20ee661911be`，分支 `port/legacy-foundation`；不触碰 main/master，不推送/合并/发布。前序 CAD 已验收，36 静态组件、真实 CAD 电池、创意/附加 stat 事件可复用；5/173 术式行为保持当前计数。
+
+现代源根 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`：
+
+- `api/PsiAPI.java`：唯一 CAD 和唯一槽位查询。
+- `api/cad/RegenPsiEvent.java`：构造快照、事件 modifier 与取消规则。
+- `common/core/handler/PlayerData.java`：tick 的能量段、applyRegen、deductPsi、damage、addDeduction、Deduction。
+- `common/core/handler/PlayerDataHandler.java`：玩家事件，登录同步。
+- `common/platform/PsiPlayerDataSync.java`；`common/network/message/MessageDataSync.java`、`MessageDeductPsi.java`、`MessagePsiOverflow.java`：三种实际消息与客户端应用。
+- `Xplat/src/generated/resources/data/psi/damage_type/psi_overload.json` 与对应六个 minecraft damage_type tags：旧 DamageSource 的语义依据。
+
+本阶段不安装普通 LivingHurtEvent 扣能监听器。现代 NeoForge 的 LivingDamageEvent.Pre / Fabric actuallyHurt 注入发生在减伤后、吸收前；1.7 Forge LivingHurt 更早。把未减伤的 event.ammount 直接输入公式不等价。运行时保留 `damage(properties, amount, sync)` 能力，后续精确 hook 单独验收。盔甲触发、循环施法、Eidos、CAD 时间/记忆/弹仓、HUD 绘制、额外 13 类消息与实际启动验收也仍为后续范围；本计划不为其提供空实现。
+
+## 全局约束
+
+- 返回唯一实际 CAD ItemStack 身份；扫描全部 `InventoryPlayer.getSizeInventory()`，null 或 count<=0 为 empty。两个非空 ICAD 栈返回 null/slot=-1，即使 ItemStack 是同一对象。
+- 保留 Java signed-int 运算和原查询顺序；扣能 `storedPsi==-1` 早退不等于 tick 的 OVERFLOW stat==-1 填满。
+- 扣能顺序是 player energy/cooldown → 实际 CAD battery → server attackEntityFrom → overflow=true → overflow sync → deduction sync（读取当时 state）→ save。伤害内嵌监听器看到新 energy/cooldown 和原 overflow 标记。不要先设置再回滚。
+- 原 `PsiEnergyDeduction.deduct` 的已验收对外行为必须保持；新增伤害前阶段供运行时用。`Result.becameOverflowed` 表示本次正剩余非 shatter 分支，已经 overflowed 的玩家再次发生该分支也可 true。
+- tick 先 cap energy，再查 CAD OVERFLOW；capacity=-1 直接填满，绕过可取消恢复事件，不更新 cooldown/overflow 或强制 sync/save。
+- 恢复事件未取消时 CAD.regenPsi → player cap/apply → heal overflow → cooldown → 条件 sync/save。取消不应用恢复或 cooldown；tick 的前置 cap 仍发生。仅电池改变不进入原 `anyChange` 玩家同步分支。
+- 恢复 modifier 改 cooldown 回非零必须保留已计算结果；复用 PsiRegeneration，不复制算法块。
+- damage 公式使用 double `0.02`，cooldown=20、sync=true、shatter=true；它消费最多当前玩家能量，避免伤害递归。
+- 弱 owner 缺失时返回，不重新绑定旧实体；properties.get 继续纯查询。服务端显式 save 写入 Forge PlayerPersisted/PsiData，IEEP 的正常 saveNBTData 仍是正式持久化路径；客户端不写该存储。
+- Forge/FML 监听器用真实 EventBus；场景通过既有 release8 fixture + fresh downgraded main + 官方 transformer，不能添加 Psi transformer exclusions 或假事件。
+- 同步只服务端发给所属玩家，三类 packet 为 CLIENT 接收。客户端网络线程只入队，FML ClientTick.START 在游戏线程按 FIFO 应用；连接身份检查防止已断开的包污染新连接。不能用 callback spy 代替 SimpleNetworkWrapper/真实 codec 验证。
+- common/API/entry 不直接链接 client、LWJGL 或 Angelica GLSM。客户端边界通过 @SidedProxy，server-denied-client classloader 必须可加载公共入口。
+- 不改变 dependencies/locks 或关闭 verification；保持离线验证。实际客户端/专服/多人/Angelica 渲染未经执行就不宣称通过。
+
+## 文件职责与接口
+
+- 新 `api/PsiAPI.java`：当前仅提供 `getPlayerCAD(EntityPlayer)`、`getPlayerCADSlot(EntityPlayer)` 两个已经实现的真实能力。
+- 修改 `common/legacy/player/PsiEnergyDeduction.java`：package-private `prepare(...)` 与保持原语义的 public `deduct(...)`；prepare 不设置新 overflow 标记。
+- 新 `api/cad/RegenPsiEvent.java`：`@Cancelable` Forge Event；构造参数 `(EntityPlayer, PsiPlayerProperties, ItemStack)`，完整快照/modifier API 委托 PsiRegeneration。
+- 新 `common/legacy/player/PlayerPsiSync.java`：运行时依赖的实际同步契约 `sendDeduction(EntityPlayerMP,int previous,int current,int cooldown,boolean shatter)` 与 `sendOverflow(EntityPlayerMP,boolean)`；无默认 noop 服务。
+- 新 `common/legacy/player/PsiEnergyRuntime.java`：静态 `deduct(properties,amount,cooldown,syncRequested,shatter,loopcasting,sync)`、`damage(properties,float amount,sync)`、`tick(properties,sync)`，实际 player/CAD/伤害/恢复应用。
+- 修改 `PsiPlayerProperties.java`：`save()` 写服务端快照，保持 canonical IEEP 与旧 NBT 读取。
+- 新 `common/legacy/player/PsiPlayerEnergyView.java`：lastAvailablePsi/deductTick/20 tick deduction animation 的非持久状态；properties `energyView()` 持有它。网络消息应用/运行时 tick 使用它，游戏 HUD 后续消费。
+- 新 `common/network/PsiNetwork.java`、`common/network/message/{MessageDataSync,MessageDeductPsi,MessagePsiOverflow}.java`：真实 SimpleNetworkWrapper 注册、IMessage 编解码与客户端应用。
+- 新 `common/legacy/player/NetworkPlayerPsiSync.java`：上面运行时接口的实际发包实现；sendFull(EntityPlayerMP) 用 state.write() 深拷贝。
+- 新 `common/legacy/player/PsiPlayerGameplay.java`：FML PlayerTick.END、login、respawn、dimension full sync；幂等注册。tick 两侧执行能量段，只有 MP 发送。
+- 新 `common/CommonProxy.java`、`client/ClientProxy.java` 与 `client/ClientEnergyInbox.java`：仅客户端链接 Minecraft；Netty 队列 + ClientTick.START + connection/disconnection 清理。CommonProxy 客户端接收路径明确拒绝误侧调用，不能吞掉包。
+- 修改 `Psi.java`：@SidedProxy；preInit 初始化 network、gameplay、客户端接收 hook。保持前序 component/stat/lifecycle 注册。
+- 新外层测试 `PsiCADSelectionTest`、`PsiEnergyRuntimeTest`、`PsiEnergyNetworkTest` 与 release8 场景 `LegacyEnergy*Scenarios`；扩展既有 fixture runtime 的路由。纯 prepare 测试放既有 PsiEnergyDeductionTest；客户端 queue 通过线程/连接身份/实际 properties 应用验证。
+
+## 验证环境
+
+```powershell
+$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
+$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
+$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
+```
+
+为每轮保存 command、exit code、完整日志和 XML 到本计划 workspace。类缺失/编译失败只证明脚手架缺失，不是充分的 TDD behavior RED；补最小无行为签名后必须实际得到 assertion RED，再写实现。测试 expected 来自下述字面值和手工源核对，不用生产计算器生成 expected。新增 tests 先点名能捕获的现实破坏。fixture 环境错误另记，不冒充 RED。
+
+## 任务 1：唯一 CAD 查询与扣能阶段边界
+
+**创建：** api/PsiAPI.java、PsiCADSelectionTest、LegacyEnergySelectionScenarios。
+**修改：** PsiEnergyDeduction.java、PsiEnergyDeductionTest、LegacyForgeFixtureRuntime 路由。
+
+- [ ] 编写选择 fixture。复用当前真实 world/player/preInit；分别放 CAD 到 mainInventory 与 armorInventory（全库存扫描），另一个 ordinary Item 与 null/count0/negative count CAD 不计数。唯一 CAD 返回 assertSame 实际 stack 和对应 slot；两个 CAD 返回 null/-1；null player 返回 null/-1。读取不得修改 NBT 或数量，不依据仅主手判断。
+
+```java
+player.inventory.mainInventory[17] = cad;
+assertSame(cad, PsiAPI.getPlayerCAD(player));
+assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+player.inventory.armorInventory[0] = second;
+assertNull(PsiAPI.getPlayerCAD(player));
+assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+```
+
+- [ ] 先写 package 同域 prepare assertion 测试；无行为 skeleton 后得到真实 RED。damage 前：player=20,amount=100,cd=7,stored=10,consume 实际按 requested80 支付10→remaining70；期望 player0/cd7、overflowDamage0.56F、result.becameOverflowed=true、**state.overflowed=false**。初始 overflow=true 仍保持 true；shatter 不伤害不置标记。旧 public deduct 同参数仍置 true。
+
+```java
+PlayerPsiState state = new PlayerPsiState();
+state.availablePsi(20);
+PsiEnergyDeduction.Result beforeHurt = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, false);
+assertEquals(0, state.availablePsi());
+assertEquals(7, state.regenCooldown());
+assertFalse(state.overflowed());
+assertEquals(0.56F, beforeHurt.overflowDamage());
+assertTrue(beforeHurt.becameOverflowed());
+```
+
+- [ ] 运行 targeted RED 保存证据：
+
+```powershell
+./gradlew.bat test --tests '*PsiCADSelectionTest' --tests '*PsiEnergyDeductionTest' --rerun --offline --no-daemon --max-workers=1
+```
+
+- [ ] 实现选择扫描；两入口共享唯一槽位逻辑。抽出 prepare 保持原算术、battery callback 时机与 Result，public deduct 调 prepare 后在本次 overload 分支置 overflow。不改旧测试以迎合新实现。
+- [ ] targeted GREEN → spotlessApply → full test/build。确认前序 154 tests 保留；提交代码/测试，完整 task-1-report.md，含 fresh fixture 来源与 RED/GREEN。
+
+```powershell
+./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
+./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
+git add src
+git commit -m "feat: preserve unique CAD selection and pre-hurt energy phase"
+```
+
+## 任务 2：实际恢复、过载伤害与存储
+
+**创建：** RegenPsiEvent、PlayerPsiSync、PsiEnergyRuntime、PsiEnergyRuntimeTest、LegacyEnergyRuntimeScenarios。
+**修改：** PsiPlayerProperties.save() 与 fixture 路由。
+
+- [ ] 编写真实 Forge event/ItemStack/player 场景。RegenPsiEvent 注册 listener 独立于 CADStatEvent，@Cancelable 生效。snapshot cap/current/cd/rate 和 actual cad 身份；modifiers 委托已经源核对的数值能力。用实际 EventBus cancellation 判定应用结果，不使用 fake event。
+- [ ] 取消场景：player=6000,total=5000,cd=4,overflow=true,battery raw10；tick 先 cap 到5000，然后被取消，cd4/overflowtrue/battery10 全保持；没有 save 快照。capacity=-1 CAD + 取消监听器：player10/cd4/overflowtrue → player5000，**不发 RegenPsiEvent**，cd4/overflowtrue/raw10 均保持。
+- [ ] 实际 battery100 容量：player100,cd0,battery90,regen25 → battery100/player105；battery-only：player5000/battery90 → battery100/player5000，不 save/sync。无 CAD player4990,cd1,overflowtrue → player5000/cd0/overflowfalse（剩余点足够 heal）。addon 将 cd0 再设3仍应用已算 player regen，保留源结果。
+- [ ] 用真实 player.attackEntityFrom 与真实 LivingHurtEvent listener 验证伤害阶段，玩家开启生命/实际 world 必要初始化。player20,cd0,battery10，扣100/cd7 → player0/cd7/battery0，伤害0.56F；监听器见 overflow=false，结束 overflow=true；预先 overflow=true 与 loopcasting 50 分母另测。注入同步接口的测试替身只记录运行时边界，不把它作为网络验收。
+- [ ] 内嵌伤害监听器修改 player energy/cooldown，扣能同步和保存必须使用 listener 后的 live state，而非 prepare Result 缓存。比如 listener 将 player energy=3/cd=9，最终 deduction 是 previous20/current3/cd9。取消 hurt 不取消 overflow 标记。
+- [ ] stored=-1、两个 CAD、无 CAD、shatter、syncRequested=false、client world、弱 owner=null 分支；有唯一 CAD 实际 pay 才能改变它，重复 CAD 不消费任一。damage 方法手工期待：total5000/player200/damage3 → 扣200/cd20/shattertrue，不对 battery 额外支付；保留 double 0.02 既有回归。
+
+```java
+PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, transport);
+assertEquals(0, properties.state().availablePsi());
+assertTrue(properties.state().overflowed());
+assertEquals(0, cad.getTagCompound().getInteger("storedPsi"));
+assertEquals(7, player.getEntityData().getCompoundTag("PlayerPersisted").getCompoundTag("PsiData").getInteger("regenCd"));
+```
+
+- [ ] 得到实际 assertion RED 后实现。RegenPsiEvent snapshot 依源先属性/player 数据，再 CAD capacity/stored；只包裹算法，不重写它。PsiEnergyRuntime.tick cap 后查唯一 CAD stat；非无限则创建/发布 event，按照全局顺序应用。anyChange 只来自源 player regen、overflow heal、cooldown。
+- [ ] PsiEnergyRuntime.deduct 捕获 previous，检查 bound owner，唯一 CAD stored=-1 早退；调用 prepare；非 client 且本次 overflow 正值且 !shatter 用自定义 DamageSource("psi_overload").setDamageBypassesArmor().setDamageIsAbsolute()，exhaustion0。之后标记并按 syncRequested+EntityPlayerMP 发 overflow，再以 live state 发 deduction，最后 properties.save()。不回滚 overflow 标记。damage 调用上述 shatter 路径。
+- [ ] save 只服务器把 state.write() 的独立快照写入 player entity data 的 PlayerPersisted/PsiData；保留其中其它模组键。IEEP serialization 和兼容 load 不变；client/null owner 无写入。
+- [ ] targeted RED/GREEN 保存日志/XML，最终 format、full test/build、提交，并记录真实伤害调用中 fixture 的限制（不能称为游戏启动）。
+
+```powershell
+./gradlew.bat test --tests '*PsiEnergyRuntimeTest' --rerun --offline --no-daemon --max-workers=1
+./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
+./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
+git add src
+git commit -m "feat: apply cancellable regeneration and ordered overload damage"
+```
+
+## 任务 3：真实网络、客户端线程与 FML 接入
+
+**创建：** 文件职责节的网络、proxy、client inbox、gameplay、energy view 及网络测试场景。
+**修改：** Psi.preInit、properties.energyView、runtime.tick 的 view tracking、fixture 路由；必要的 bytecode side check 扩展既有测试，不改工具链依赖。
+
+- [ ] 编写真实 SimpleNetworkWrapper 注册/编解码场景。频道 `psi`，discriminator0 full/1 deduction/2 overflow，均 Side.CLIENT；使用注册的 actual encoder/decoder 或 actual FMLIndexedMessageToMessageCodec + EmbeddedChannel 验证 discriminator/payload/decoded message，不只分别直接 fromBytes/toBytes。字段：full NBT 独立快照；deduction INT prev/current/cd + boolean shatter；overflow boolean。decode 用新 public noarg message，packet 数据独立于 source/state 后续变更。
+- [ ] 网络 roundtrip 字面量：full available=321/cd7/overflowtrue/customData addon8/unknown anchor extension 保留；deduction prev321/current-9/cd4/shattertrue 和 false；overflowtrue/false。ByteBuf 编码/解码边界真实读取，所有 buffer 释放。畸形截断不得悄悄生成可应用消息。
+- [ ] 实际 message 客户端应用：full 应用前 last=当前77，再读 state321；deduction current30/cd4 前 state77 → last77/current30/deductTicktrue，addDeduction(previous100,70,20,shattertrue)；prev-current negative/overflow arithmetic、zero/clamp 依源规则。overflowfalse 只改标记。tick 有 deductTick 时仅清 flag，下一 tick 更新 last；deductions 20 ticks 失效，源次 tick 清理顺序保留。
+- [ ] 客户端线程队列测试：工作线程 enqueue decoded messages，state 在 drain 前保持77，游戏线程 drain 后321；同一连接 FIFO 保持 full→overflow→deduction；断开后 pending 清空，旧 connection identity 无法覆盖新连接数据，空 player/空 connection 不应用。测试运行队列生产算法与实际 messages/properties，不建立只有测试才调用的生产 reset 方法。
+- [ ] FML 与 Forge bus 真实场景：preInit 连续两次不重复 tick/网络注册；START 不恢复，END 一次25；PlayerLoggedInEvent/PlayerRespawnEvent/PlayerChangedDimensionEvent 发送 full state。尽量使用真实 EntityPlayerMP+FML codec 通道获取 outbound payload，而非断言 spy call。不能创建只有测试使用的生产 setter/transport reset。
+- [ ] 新 `PsiNetwork` 构建真实 wrapper，注册 message handlers。`NetworkPlayerPsiSync` 将运行时发送转换为 actual packets，server only；客户端 handler 只通过 SidedProxy 入队并返回 null。所有 packets immutable payload snapshots，decode 不共享 NBT。
+- [ ] ClientProxy 注册客户端 tick 与连接生命周期监听器；queue 绑定接收的 context.netHandler 身份，drain 将其与 Minecraft.getMinecraft().getNetHandler() 比较，应用给当前 thePlayer。ClientTick.START drain，PlayerTick.END 恢复，连接变化清空旧任务。CommonProxy 接收包误侧明确抛出异常。按 Forge 支持的 @SidedProxy 注入，不在 common static initializer 引用 Minecraft 类。
+- [ ] PsiPlayerGameplay 幂等注册到 FML bus；PlayerTick.END 调真实运行时，login/respawn/dimension full sync 对 EntityPlayerMP 发包。普通 hurt hook 不注册（范围节已解释），不把未完成盔甲/loopcast/Eidos 设置空 listener。
+- [ ] `PsiPlayerEnergyView` 实现源 last/deductTick 与 Deduction 消费规则；不进入 PlayerPsiState NBT。tick 进入能量段前追踪 last，退出后更新 deductions。
+- [ ] targeted assertion RED/GREEN → format → full test/build；CommonProxy+entry 用拒绝 client 的 loader 验证；JAR 全部 base major52，common/entry API 无 client/LWJGL/GLSM 直接符号。最终独立 clean 与 build：先单独 spotlessApply clean，再确认 production/downgrade 不存在，然后 test --rerun build。记录继承告警，不声称 warning-free。提交。
+
+```powershell
+./gradlew.bat test --tests '*PsiEnergyNetworkTest' --rerun --offline --no-daemon --max-workers=1
+./gradlew.bat spotlessApply clean --offline --no-daemon --max-workers=1
+./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
+git add src
+git commit -m "feat: synchronize player energy through Forge networking"
+```
+
+## 独立审查与记录
+
+每任务分派前记录实际 dispatch BASE；审查包包含该 BASE..HEAD 的完整 log/stat/diff，不用 HEAD~1。简报仅含该任务+全局约束。实现者采用 gpt-6.1-sol medium；独立任务审查 gpt-6.1-sol high；整体审查 gpt-6.1-sol xhigh（该环境已验证可用，Astra 历史 signature failure 不无变化重试）。任何 Critical/Important 均进入技能修复循环；Minor 记录账本并交整体审查判断。
+
+完成后更新 docs/progress.md、parity-status.md 与 energy-runtime-validation.md，归档本计划逐字节证据和 SHA-256 manifest 到 docs/reviews/energy-runtime。不要尝试删除此前审批拒绝的其他计划 workspace。完整移植仍在推进；本阶段不请求合并/发布菜单。
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index dfba7c4..06adbcc 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -1,33 +1,43 @@
 /*
  * This class is distributed as part of the Psi Mod.
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
+import cpw.mods.fml.common.SidedProxy;
 import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import vazkii.psi.common.CommonProxy;
 import vazkii.psi.common.item.base.ModCADComponents;
 import vazkii.psi.common.item.base.ModCADItem;
 import vazkii.psi.common.item.component.DefaultStats;
+import vazkii.psi.common.legacy.player.PsiPlayerGameplay;
 import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
+import vazkii.psi.common.network.PsiNetwork;
 
 /** Forge identity for the independent 1.7.10 backport foundation. */
 @Mod(
     modid = "psi",
     name = "Psi",
     version = "1.7.10-0.1.0-foundation",
     acceptedMinecraftVersions = "[1.7.10]",
     dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
 public final class Psi {
 
+    @SidedProxy(clientSide = "vazkii.psi.client.ClientProxy", serverSide = "vazkii.psi.common.CommonProxy")
+    public static CommonProxy proxy;
+
     @Mod.EventHandler
     public void preInit(FMLPreInitializationEvent event) {
         ModCADComponents.register();
         ModCADItem.register();
         DefaultStats.register();
         PsiPlayerLifecycle.register();
+        PsiNetwork.initialize();
+        PsiPlayerGameplay.register();
+        proxy.registerHandlers();
     }
 }
diff --git a/src/main/java/vazkii/psi/api/PsiAPI.java b/src/main/java/vazkii/psi/api/PsiAPI.java
new file mode 100644
index 0000000..8190261
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/PsiAPI.java
@@ -0,0 +1,30 @@
+package vazkii.psi.api;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+
+import vazkii.psi.api.cad.ICAD;
+
+/** Player CAD queries preserve the unique inventory stack's identity. */
+public final class PsiAPI {
+
+    private PsiAPI() {}
+
+    public static ItemStack getPlayerCAD(EntityPlayer player) {
+        int slot = getPlayerCADSlot(player);
+        return slot == -1 ? null : player.inventory.getStackInSlot(slot);
+    }
+
+    public static int getPlayerCADSlot(EntityPlayer player) {
+        if (player == null) return -1;
+        int slot = -1;
+        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
+            ItemStack stack = player.inventory.getStackInSlot(i);
+            if (stack != null && stack.stackSize > 0 && stack.getItem() instanceof ICAD) {
+                if (slot != -1) return -1;
+                slot = i;
+            }
+        }
+        return slot;
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java b/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java
new file mode 100644
index 0000000..ceff074
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java
@@ -0,0 +1,141 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+
+import cpw.mods.fml.common.eventhandler.Cancelable;
+import cpw.mods.fml.common.eventhandler.Event;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+import vazkii.psi.common.legacy.player.PsiRegeneration;
+
+/** Cancellable snapshot of one regeneration tick; modifiers preserve source numeric ordering. */
+@Cancelable
+public class RegenPsiEvent extends Event {
+
+    private final EntityPlayer player;
+    private final PsiPlayerProperties playerData;
+    private final ItemStack cad;
+    private final PsiRegeneration regeneration;
+
+    public RegenPsiEvent(EntityPlayer player, PsiPlayerProperties playerData, ItemStack cad) {
+        int capacity = playerData.getTotalPsi();
+        int current = playerData.state()
+            .availablePsi();
+        int rate = playerData.getRegenPerTick();
+        boolean overflow = playerData.state()
+            .overflowed();
+        int cooldown = playerData.state()
+            .regenCooldown();
+        int cadCapacity = 0;
+        int stored = 0;
+        if (cad != null) {
+            ICAD item = (ICAD) cad.getItem();
+            cadCapacity = item.getStatValue(cad, EnumCADStat.OVERFLOW);
+            stored = item.getStoredPsi(cad);
+        }
+        this.player = player;
+        this.playerData = playerData;
+        this.cad = cad;
+        regeneration = new PsiRegeneration(capacity, current, cadCapacity, stored, overflow, cooldown, rate);
+    }
+
+    public EntityPlayer getPlayer() {
+        return player;
+    }
+
+    public PsiPlayerProperties getPlayerData() {
+        return playerData;
+    }
+
+    public ItemStack getCad() {
+        return cad;
+    }
+
+    public int getPlayerPsiCapacity() {
+        return regeneration.getPlayerPsiCapacity();
+    }
+
+    public int getPlayerPsi() {
+        return regeneration.getPlayerPsi();
+    }
+
+    public int getCadPsiCapacity() {
+        return regeneration.getCadPsiCapacity();
+    }
+
+    public int getCadPsi() {
+        return regeneration.getCadPsi();
+    }
+
+    public int getBaseRegenRate() {
+        return regeneration.getBaseRegenRate();
+    }
+
+    public int getPreviousRegenCooldown() {
+        return regeneration.getPreviousRegenCooldown();
+    }
+
+    public boolean wasOverflowed() {
+        return regeneration.wasOverflowed();
+    }
+
+    public int getRegenRate() {
+        return regeneration.getRegenRate();
+    }
+
+    public int getRegenCooldown() {
+        return regeneration.getRegenCooldown();
+    }
+
+    public int getPlayerRegen() {
+        return regeneration.getPlayerRegen();
+    }
+
+    public int getCadRegen() {
+        return regeneration.getCadRegen();
+    }
+
+    public int getCadRegenCost() {
+        return regeneration.getCadRegenCost();
+    }
+
+    public boolean willHealOverflow() {
+        return regeneration.willHealOverflow();
+    }
+
+    public int getMaxPlayerRegen() {
+        return regeneration.getMaxPlayerRegen();
+    }
+
+    public int getMaxCadRegen() {
+        return regeneration.getMaxCadRegen();
+    }
+
+    public boolean willRegenCadFirst() {
+        return regeneration.willRegenCadFirst();
+    }
+
+    public void setRegenCooldown(int regenCooldown) {
+        regeneration.setRegenCooldown(regenCooldown);
+    }
+
+    public void addRegen(int amount) {
+        regeneration.addRegen(amount);
+    }
+
+    public void removeRegen(int amount) {
+        regeneration.removeRegen(amount);
+    }
+
+    public void setMaxPlayerRegen(int maxPlayerRegen) {
+        regeneration.setMaxPlayerRegen(maxPlayerRegen);
+    }
+
+    public void setMaxCadRegen(int maxCadRegen) {
+        regeneration.setMaxCadRegen(maxCadRegen);
+    }
+
+    public void regenCadFirst(boolean regenCadFirst) {
+        regeneration.regenCadFirst(regenCadFirst);
+    }
+}
diff --git a/src/main/java/vazkii/psi/client/ClientEnergyInbox.java b/src/main/java/vazkii/psi/client/ClientEnergyInbox.java
new file mode 100644
index 0000000..7e9e239
--- /dev/null
+++ b/src/main/java/vazkii/psi/client/ClientEnergyInbox.java
@@ -0,0 +1,45 @@
+package vazkii.psi.client;
+
+import java.util.ArrayDeque;
+import java.util.Queue;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.network.INetHandler;
+
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** Connection-scoped FIFO: the network thread only copies, the game thread applies. */
+public final class ClientEnergyInbox {
+
+    private final Queue<EnergyMessage> pending = new ArrayDeque<>();
+    private INetHandler active;
+
+    public synchronized void connected(INetHandler connection) {
+        if (active == connection) return;
+        pending.clear();
+        active = connection;
+    }
+
+    public synchronized void disconnected(INetHandler connection) {
+        if (active != connection) return;
+        pending.clear();
+        active = null;
+    }
+
+    public synchronized void enqueue(INetHandler connection, EnergyMessage message) {
+        if (connection != null && connection == active) pending.add(message.snapshot());
+    }
+
+    public synchronized void drain(INetHandler connection, EntityPlayer player) {
+        // Minecraft has no play handler until its player/world is ready. Keep the first login full state.
+        if (connection == null) return;
+        // The connection event can precede Minecraft replacing its old play handler.
+        // Every queued message already belongs to active; a stale drain must leave that FIFO intact.
+        if (connection != active) return;
+        if (player == null) return;
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        while (!pending.isEmpty()) pending.remove()
+            .apply(properties);
+    }
+}
diff --git a/src/main/java/vazkii/psi/client/ClientProxy.java b/src/main/java/vazkii/psi/client/ClientProxy.java
new file mode 100644
index 0000000..7cc3bc1
--- /dev/null
+++ b/src/main/java/vazkii/psi/client/ClientProxy.java
@@ -0,0 +1,49 @@
+package vazkii.psi.client;
+
+import net.minecraft.client.Minecraft;
+import net.minecraft.network.INetHandler;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+import cpw.mods.fml.common.network.FMLNetworkEvent;
+import vazkii.psi.common.CommonProxy;
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** The only boundary that links Minecraft's client singleton. */
+public final class ClientProxy extends CommonProxy {
+
+    private final ClientEnergyInbox inbox = new ClientEnergyInbox();
+    private boolean registered;
+
+    @Override
+    public synchronized void registerHandlers() {
+        if (registered) return;
+        FMLCommonHandler.instance()
+            .bus()
+            .register(this);
+        registered = true;
+    }
+
+    @Override
+    public void enqueue(INetHandler connection, EnergyMessage message) {
+        inbox.enqueue(connection, message);
+    }
+
+    @SubscribeEvent
+    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
+        inbox.connected(event.handler);
+    }
+
+    @SubscribeEvent
+    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
+        inbox.disconnected(event.handler);
+    }
+
+    @SubscribeEvent
+    public void tick(TickEvent.ClientTickEvent event) {
+        if (event.phase != TickEvent.Phase.START) return;
+        Minecraft minecraft = Minecraft.getMinecraft();
+        inbox.drain(minecraft.getNetHandler(), minecraft.thePlayer);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/CommonProxy.java b/src/main/java/vazkii/psi/common/CommonProxy.java
new file mode 100644
index 0000000..88471e7
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/CommonProxy.java
@@ -0,0 +1,15 @@
+package vazkii.psi.common;
+
+import net.minecraft.network.INetHandler;
+
+import vazkii.psi.common.network.message.EnergyMessage;
+
+/** Dedicated-server boundary; only the injected client proxy may accept client packets. */
+public class CommonProxy {
+
+    public void registerHandlers() {}
+
+    public void enqueue(INetHandler connection, EnergyMessage message) {
+        throw new IllegalStateException("Client energy packet received through the server proxy");
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java b/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java
new file mode 100644
index 0000000..2b5f6d0
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java
@@ -0,0 +1,36 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+
+import vazkii.psi.common.network.PsiNetwork;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+/** The runtime's server-only transport, always addressed to the owning player. */
+public final class NetworkPlayerPsiSync implements PlayerPsiSync {
+
+    public static final NetworkPlayerPsiSync INSTANCE = new NetworkPlayerPsiSync();
+
+    private NetworkPlayerPsiSync() {}
+
+    public void sendFull(EntityPlayerMP player) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(
+                new MessageDataSync(
+                    PsiPlayerProperties.get(player)
+                        .state()
+                        .write()),
+                player);
+    }
+
+    public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(new MessageDeductPsi(previous, current, cooldown, shatter), player);
+    }
+
+    public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
+        if (!player.worldObj.isRemote) PsiNetwork.channel()
+            .sendTo(new MessagePsiOverflow(overflowed), player);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java
new file mode 100644
index 0000000..534b586
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java
@@ -0,0 +1,10 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+
+public interface PlayerPsiSync {
+
+    void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter);
+
+    void sendOverflow(EntityPlayerMP player, boolean overflowed);
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
index 23724e4..2b18158 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java
@@ -1,20 +1,30 @@
 package vazkii.psi.common.legacy.player;
 
 import java.util.function.IntUnaryOperator;
 
 /** Pure player-energy deduction, with battery consumption supplied by the adapter. */
 public final class PsiEnergyDeduction {
 
     private PsiEnergyDeduction() {}
 
     public static Result deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
+        IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
+        Result result = prepare(state, amount, cooldown, cadStoredPsi, consumeBattery, loopcasting, shatter);
+        if (result.becameOverflowed()) {
+            state.overflowed(true);
+        }
+        return result;
+    }
+
+    /** Applies payment before hurt listeners run, preserving the original overflow flag. */
+    static Result prepare(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi,
         IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter) {
         int previousPsi = state.availablePsi();
         if (consumeBattery != null && cadStoredPsi == -1) {
             return new Result(previousPsi, previousPsi, state.regenCooldown(), 0, 0, 0F, false, true);
         }
 
         state.availablePsi(previousPsi - amount);
         if (state.regenCooldown() < cooldown) {
             state.regenCooldown(cooldown);
         }
@@ -25,21 +35,20 @@ public final class PsiEnergyDeduction {
         boolean becameOverflowed = false;
         if (state.availablePsi() < 0) {
             overflow = -state.availablePsi();
             state.availablePsi(0);
             if (consumeBattery != null) {
                 batteryRequested = overflow;
                 overflow = consumeBattery.applyAsInt(overflow);
             }
             if (!shatter && overflow > 0) {
                 damage = (float) overflow / (loopcasting ? 50 : 125);
-                state.overflowed(true);
                 becameOverflowed = true;
             }
         }
         return new Result(
             previousPsi,
             state.availablePsi(),
             state.regenCooldown(),
             batteryRequested,
             overflow,
             damage,
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
new file mode 100644
index 0000000..668a378
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java
@@ -0,0 +1,102 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.item.ItemStack;
+import net.minecraftforge.common.MinecraftForge;
+
+import vazkii.psi.api.PsiAPI;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICAD;
+import vazkii.psi.api.cad.RegenPsiEvent;
+
+/** Applies source-ordered energy changes to the bound player, unique CAD, Forge events and server snapshot. */
+public final class PsiEnergyRuntime {
+
+    private PsiEnergyRuntime() {}
+
+    public static void tick(PsiPlayerProperties properties, PlayerPsiSync sync) {
+        EntityPlayer player = properties.boundPlayer();
+        if (player == null) return;
+        properties.energyView()
+            .beginTick(
+                properties.state()
+                    .availablePsi());
+        try {
+            tickEnergy(properties, player, sync);
+        } finally {
+            properties.energyView()
+                .endTick();
+        }
+    }
+
+    private static void tickEnergy(PsiPlayerProperties properties, EntityPlayer player, PlayerPsiSync sync) {
+        PlayerPsiState state = properties.state();
+        int max = properties.getTotalPsi();
+        state.availablePsi(Math.min(max, state.availablePsi()));
+        ItemStack stack = PsiAPI.getPlayerCAD(player);
+        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
+        if (cad != null && cad.getStatValue(stack, EnumCADStat.OVERFLOW) == -1) {
+            state.availablePsi(max);
+            return;
+        }
+        RegenPsiEvent event = new RegenPsiEvent(player, properties, stack);
+        if (MinecraftForge.EVENT_BUS.post(event)) return;
+        if (cad != null) cad.regenPsi(stack, event.getCadRegen());
+        boolean anyChange = state.availablePsi() != max && event.getPlayerRegen() > 0;
+        int previous = state.availablePsi();
+        state.availablePsi(Math.min(max, state.availablePsi() + event.getPlayerRegen()));
+        if (state.overflowed() && event.willHealOverflow()) {
+            anyChange = true;
+            state.overflowed(false);
+        }
+        if (state.regenCooldown() != event.getRegenCooldown()) anyChange = true;
+        state.regenCooldown(event.getRegenCooldown());
+        if (anyChange) {
+            if (!player.worldObj.isRemote && player instanceof EntityPlayerMP) sync
+                .sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), false);
+            properties.save();
+        }
+    }
+
+    public static void deduct(PsiPlayerProperties properties, int amount, int cooldown, boolean syncRequested,
+        boolean shatter, boolean loopcasting, PlayerPsiSync sync) {
+        PlayerPsiState state = properties.state();
+        int previous = state.availablePsi();
+        EntityPlayer player = properties.boundPlayer();
+        if (player == null) return;
+        ItemStack stack = PsiAPI.getPlayerCAD(player);
+        ICAD cad = stack == null ? null : (ICAD) stack.getItem();
+        int stored = cad == null ? 0 : cad.getStoredPsi(stack);
+        if (cad != null && stored == -1) return;
+        PsiEnergyDeduction.Result payment = PsiEnergyDeduction.prepare(
+            state,
+            amount,
+            cooldown,
+            stored,
+            cad == null ? null : requested -> cad.consumePsi(stack, requested),
+            loopcasting,
+            shatter);
+        if (payment.becameOverflowed()) {
+            if (!player.worldObj.isRemote) player.attackEntityFrom(
+                new net.minecraft.util.DamageSource("psi_overload").setDamageBypassesArmor()
+                    .setDamageIsAbsolute(),
+                payment.overflowDamage());
+            state.overflowed(true);
+            if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
+                sync.sendOverflow((EntityPlayerMP) player, true);
+        }
+        if (syncRequested && !player.worldObj.isRemote && player instanceof EntityPlayerMP)
+            sync.sendDeduction((EntityPlayerMP) player, previous, state.availablePsi(), state.regenCooldown(), shatter);
+        properties.save();
+    }
+
+    public static void damage(PsiPlayerProperties properties, float amount, PlayerPsiSync sync) {
+        int deduction = PsiEnergyDeduction.damageDeduction(
+            properties.getTotalPsi(),
+            properties.state()
+                .availablePsi(),
+            amount);
+        if (deduction > 0) deduct(properties, deduction, 20, true, true, false, sync);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java
new file mode 100644
index 0000000..695cba0
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerEnergyView.java
@@ -0,0 +1,73 @@
+package vazkii.psi.common.legacy.player;
+
+import java.util.ArrayList;
+import java.util.Collections;
+import java.util.Iterator;
+import java.util.List;
+
+/** Transient interpolation and deduction animations; never serialized with PlayerPsiState. */
+public final class PsiPlayerEnergyView {
+
+    private int lastAvailablePsi;
+    private boolean deductTick;
+    private final List<Deduction> deductions = new ArrayList<>();
+
+    public int lastAvailablePsi() {
+        return lastAvailablePsi;
+    }
+
+    public boolean deductTick() {
+        return deductTick;
+    }
+
+    public List<Deduction> deductions() {
+        return Collections.unmodifiableList(deductions);
+    }
+
+    public void capture(int available) {
+        lastAvailablePsi = available;
+    }
+
+    public void deducted(int previous, int amount, boolean shatter) {
+        deductTick = true;
+        if (amount > previous) amount = previous;
+        if (amount < 0) amount = 0;
+        if (amount != 0) deductions.add(new Deduction(previous, amount, shatter));
+    }
+
+    void beginTick(int available) {
+        if (deductTick) deductTick = false;
+        else lastAvailablePsi = available;
+    }
+
+    void endTick() {
+        for (Iterator<Deduction> iterator = deductions.iterator(); iterator.hasNext();) {
+            Deduction deduction = iterator.next();
+            if (deduction.invalid) iterator.remove();
+            else deduction.tick();
+        }
+    }
+
+    public static final class Deduction {
+
+        public final int current, deduct, cd = 20;
+        public final boolean shatter;
+        public int elapsed;
+        public boolean invalid;
+
+        private Deduction(int current, int deduct, boolean shatter) {
+            this.current = current;
+            this.deduct = deduct;
+            this.shatter = shatter;
+        }
+
+        private void tick() {
+            elapsed++;
+            if (elapsed >= cd) invalid = true;
+        }
+
+        public float getPercentile(float partialTicks) {
+            return 1F - Math.min(1F, (elapsed + partialTicks) / cd);
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java
new file mode 100644
index 0000000..ab3dd91
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java
@@ -0,0 +1,51 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import cpw.mods.fml.common.gameevent.PlayerEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+
+/** Only the implemented energy tick and synchronization lifecycle are installed. */
+public final class PsiPlayerGameplay {
+
+    private static final PsiPlayerGameplay INSTANCE = new PsiPlayerGameplay();
+    private static boolean registered;
+
+    private PsiPlayerGameplay() {}
+
+    public static synchronized void register() {
+        if (registered) return;
+        FMLCommonHandler.instance()
+            .bus()
+            .register(INSTANCE);
+        registered = true;
+    }
+
+    @SubscribeEvent
+    public void tick(TickEvent.PlayerTickEvent event) {
+        if (event.phase == TickEvent.Phase.END)
+            PsiEnergyRuntime.tick(PsiPlayerProperties.get(event.player), NetworkPlayerPsiSync.INSTANCE);
+    }
+
+    @SubscribeEvent
+    public void login(PlayerEvent.PlayerLoggedInEvent event) {
+        full(event.player);
+    }
+
+    @SubscribeEvent
+    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
+        full(event.player);
+    }
+
+    @SubscribeEvent
+    public void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
+        full(event.player);
+    }
+
+    private static void full(EntityPlayer player) {
+        if (player instanceof EntityPlayerMP) NetworkPlayerPsiSync.INSTANCE.sendFull((EntityPlayerMP) player);
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
index ca6914d..c823db7 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -6,26 +6,31 @@ import net.minecraft.entity.Entity;
 import net.minecraft.entity.player.EntityPlayer;
 import net.minecraft.nbt.NBTTagCompound;
 import net.minecraft.world.World;
 import net.minecraftforge.common.IExtendedEntityProperties;
 
 /** Player-owned persisted state; rebinding never resets progress. */
 public final class PsiPlayerProperties implements IExtendedEntityProperties {
 
     public static final String KEY = "psi.player_data";
     private PlayerPsiState state = new PlayerPsiState();
+    private final PsiPlayerEnergyView energyView = new PsiPlayerEnergyView();
     private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
 
     public PlayerPsiState state() {
         return state;
     }
 
+    public PsiPlayerEnergyView energyView() {
+        return energyView;
+    }
+
     public EntityPlayer boundPlayer() {
         return owner.get();
     }
 
     @Override
     public void init(Entity entity, World world) {
         if (!(entity instanceof EntityPlayer)) {
             throw new IllegalArgumentException("Psi properties require a player");
         }
         owner = new WeakReference<>((EntityPlayer) entity);
@@ -51,20 +56,30 @@ public final class PsiPlayerProperties implements IExtendedEntityProperties {
             }
         }
         state = loaded;
     }
 
     /** Mutable owner data. The state's public accessor still returns an isolated copy. */
     public NBTTagCompound getCustomData() {
         return state.customDataForOwner();
     }
 
+    /** Explicit server snapshot; Forge IEEP serialization remains the canonical persistence path. */
+    public void save() {
+        EntityPlayer player = boundPlayer();
+        if (player == null || player.worldObj.isRemote) return;
+        NBTTagCompound entityData = player.getEntityData();
+        NBTTagCompound persisted = entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
+        persisted.setTag("PsiData", state.write());
+        entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
+    }
+
     public int getTotalPsi() {
         return PsiPlayerAttributes.totalPsi(boundPlayer());
     }
 
     public int getRegenPerTick() {
         return PsiPlayerAttributes.regenPerTick(boundPlayer());
     }
 
     public void copyFrom(PsiPlayerProperties source) {
         state = source.state.copy();
diff --git a/src/main/java/vazkii/psi/common/network/PsiNetwork.java b/src/main/java/vazkii/psi/common/network/PsiNetwork.java
new file mode 100644
index 0000000..4fc2ba4
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/PsiNetwork.java
@@ -0,0 +1,55 @@
+package vazkii.psi.common.network;
+
+import cpw.mods.fml.common.network.NetworkRegistry;
+import cpw.mods.fml.common.network.simpleimpl.IMessage;
+import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
+import cpw.mods.fml.common.network.simpleimpl.MessageContext;
+import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
+import cpw.mods.fml.relauncher.Side;
+import vazkii.psi.Psi;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+public final class PsiNetwork {
+
+    private static SimpleNetworkWrapper network;
+
+    private PsiNetwork() {}
+
+    public static synchronized void initialize() {
+        if (network != null) return;
+        network = NetworkRegistry.INSTANCE.newSimpleChannel("psi");
+        network.registerMessage(FullHandler.class, MessageDataSync.class, 0, Side.CLIENT);
+        network.registerMessage(DeductionHandler.class, MessageDeductPsi.class, 1, Side.CLIENT);
+        network.registerMessage(OverflowHandler.class, MessagePsiOverflow.class, 2, Side.CLIENT);
+    }
+
+    public static SimpleNetworkWrapper channel() {
+        return network;
+    }
+
+    public static final class FullHandler implements IMessageHandler<MessageDataSync, IMessage> {
+
+        public IMessage onMessage(MessageDataSync message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+
+    public static final class DeductionHandler implements IMessageHandler<MessageDeductPsi, IMessage> {
+
+        public IMessage onMessage(MessageDeductPsi message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+
+    public static final class OverflowHandler implements IMessageHandler<MessagePsiOverflow, IMessage> {
+
+        public IMessage onMessage(MessagePsiOverflow message, MessageContext context) {
+            Psi.proxy.enqueue(context.netHandler, message);
+            return null;
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java b/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java
new file mode 100644
index 0000000..4f83583
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/EnergyMessage.java
@@ -0,0 +1,12 @@
+package vazkii.psi.common.network.message;
+
+import cpw.mods.fml.common.network.simpleimpl.IMessage;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** A decoded energy update, copied before crossing into the game thread. */
+public interface EnergyMessage extends IMessage {
+
+    EnergyMessage snapshot();
+
+    void apply(PsiPlayerProperties properties);
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java b/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java
new file mode 100644
index 0000000..f6013f6
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessageDataSync.java
@@ -0,0 +1,50 @@
+package vazkii.psi.common.network.message;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+import cpw.mods.fml.common.network.ByteBufUtils;
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** Full persisted state, isolated both at construction and after native decoding. */
+public final class MessageDataSync implements EnergyMessage {
+
+    private NBTTagCompound payload;
+
+    public MessageDataSync() {}
+
+    public MessageDataSync(NBTTagCompound tag) {
+        if (tag == null) throw new IllegalArgumentException("Missing full state");
+        payload = (NBTTagCompound) tag.copy();
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        payload = null;
+        NBTTagCompound decoded = ByteBufUtils.readTag(buffer);
+        if (decoded == null) throw new IllegalArgumentException("Missing full state");
+        payload = (NBTTagCompound) decoded.copy();
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        ByteBufUtils.writeTag(buffer, state());
+    }
+
+    public EnergyMessage snapshot() {
+        return new MessageDataSync(state());
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        NBTTagCompound tag = state();
+        properties.energyView()
+            .capture(
+                properties.state()
+                    .availablePsi());
+        properties.state()
+            .read(tag);
+    }
+
+    private NBTTagCompound state() {
+        if (payload == null) throw new IllegalStateException("Full state has not been decoded");
+        return payload;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java b/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java
new file mode 100644
index 0000000..cdd993c
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessageDeductPsi.java
@@ -0,0 +1,63 @@
+package vazkii.psi.common.network.message;
+
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+/** Fixed-width signed integers retain the original deduction arithmetic. */
+public final class MessageDeductPsi implements EnergyMessage {
+
+    private int previous, current, cooldown;
+    private boolean shatter, initialized;
+
+    public MessageDeductPsi() {}
+
+    public MessageDeductPsi(int previous, int current, int cooldown, boolean shatter) {
+        this.previous = previous;
+        this.current = current;
+        this.cooldown = cooldown;
+        this.shatter = shatter;
+        initialized = true;
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        initialized = false;
+        int decodedPrevious = buffer.readInt(), decodedCurrent = buffer.readInt(), decodedCooldown = buffer.readInt();
+        boolean decodedShatter = buffer.readBoolean();
+        previous = decodedPrevious;
+        current = decodedCurrent;
+        cooldown = decodedCooldown;
+        shatter = decodedShatter;
+        initialized = true;
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        requirePayload();
+        buffer.writeInt(previous)
+            .writeInt(current)
+            .writeInt(cooldown)
+            .writeBoolean(shatter);
+    }
+
+    public EnergyMessage snapshot() {
+        requirePayload();
+        return new MessageDeductPsi(previous, current, cooldown, shatter);
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        requirePayload();
+        properties.energyView()
+            .capture(
+                properties.state()
+                    .availablePsi());
+        properties.state()
+            .availablePsi(current);
+        properties.state()
+            .regenCooldown(cooldown);
+        properties.energyView()
+            .deducted(previous, previous - current, shatter);
+    }
+
+    private void requirePayload() {
+        if (!initialized) throw new IllegalStateException("Deduction has not been decoded");
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java b/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java
new file mode 100644
index 0000000..b7a03b5
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/network/message/MessagePsiOverflow.java
@@ -0,0 +1,42 @@
+package vazkii.psi.common.network.message;
+
+import io.netty.buffer.ByteBuf;
+import vazkii.psi.common.legacy.player.PsiPlayerProperties;
+
+public final class MessagePsiOverflow implements EnergyMessage {
+
+    private boolean overflowed, initialized;
+
+    public MessagePsiOverflow() {}
+
+    public MessagePsiOverflow(boolean overflowed) {
+        this.overflowed = overflowed;
+        initialized = true;
+    }
+
+    public void fromBytes(ByteBuf buffer) {
+        initialized = false;
+        overflowed = buffer.readBoolean();
+        initialized = true;
+    }
+
+    public void toBytes(ByteBuf buffer) {
+        requirePayload();
+        buffer.writeBoolean(overflowed);
+    }
+
+    public EnergyMessage snapshot() {
+        requirePayload();
+        return new MessagePsiOverflow(overflowed);
+    }
+
+    public void apply(PsiPlayerProperties properties) {
+        requirePayload();
+        properties.state()
+            .overflowed(overflowed);
+    }
+
+    private void requirePayload() {
+        if (!initialized) throw new IllegalStateException("Overflow has not been decoded");
+    }
+}
diff --git a/src/main/resources/mcmod.info b/src/main/resources/mcmod.info
index 1bc2b0a..3cb80b0 100644
--- a/src/main/resources/mcmod.info
+++ b/src/main/resources/mcmod.info
@@ -1,17 +1,17 @@
 {
   "modListVersion": 2,
   "modList": [
     {
       "modid": "${modId}",
       "name": "${modName}",
-      "description": "Independent Forge 1.7.10 backport of Psi. Foundation only; gameplay is not implemented.",
+      "description": "Independent Forge 1.7.10 backport of Psi. Partial implementation with CAD components and synchronized player energy; full gameplay port in progress.",
       "version": "${modVersion}",
       "mcversion": "${minecraftVersion}",
       "url": "https://github.com/Vazkii/Psi",
       "authorList": ["Vazkii", "Psi contributors"],
       "credits": "Original Psi by Vazkii and contributors. Independent 1.7.10 platform changes by Caelia with Codex assistance.",
       "requiredMods": ["angelica", "gtnhlib"],
       "dependencies": ["angelica", "gtnhlib"],
       "useDependencyInformation": false
     }
   ]
diff --git a/src/test/java/vazkii/psi/ModContractTest.java b/src/test/java/vazkii/psi/ModContractTest.java
index 4dc2f69..b085655 100644
--- a/src/test/java/vazkii/psi/ModContractTest.java
+++ b/src/test/java/vazkii/psi/ModContractTest.java
@@ -1,15 +1,16 @@
 package vazkii.psi;
 
 import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
 import static org.junit.jupiter.api.Assertions.assertEquals;
 import static org.junit.jupiter.api.Assertions.assertNotNull;
+import static org.junit.jupiter.api.Assertions.assertThrows;
 import static org.junit.jupiter.api.Assertions.assertTrue;
 import static org.junit.jupiter.api.Assertions.fail;
 
 import org.junit.jupiter.api.Test;
 
 import cpw.mods.fml.common.Mod;
 
 class ModContractTest {
 
     // Detects a missing entry, a wrong Forge identity, or an absent required mod.
@@ -32,21 +33,21 @@ class ModContractTest {
     @Test
     void dedicatedServerLoadsAndInitializesTheEntryWithoutClientClasses() {
         ClassLoader serverLoader = new ClassLoader(getClass().getClassLoader()) {
 
             @Override
             protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                 if (name.startsWith("net.minecraft.client.") || name.startsWith("org.lwjgl.")
                     || name.startsWith("com.gtnewhorizons.angelica.glsm.")) {
                     throw new ClassNotFoundException("Client class unavailable on dedicated server: " + name);
                 }
-                if (!name.equals("vazkii.psi.Psi")) {
+                if (!name.startsWith("vazkii.psi.") || name.startsWith("vazkii.psi.client.")) {
                     return super.loadClass(name, resolve);
                 }
                 Class<?> loaded = findLoadedClass(name);
                 if (loaded == null) {
                     String resource = name.replace('.', '/') + ".class";
                     try (java.io.InputStream input = getParent().getResourceAsStream(resource)) {
                         if (input == null) {
                             throw new ClassNotFoundException(name);
                         }
                         byte[] bytes = input.readAllBytes();
@@ -61,21 +62,99 @@ class ModContractTest {
                 return loaded;
             }
         };
         entryPoint(serverLoader);
         assertDoesNotThrow(() -> {
             Class<?> entry = Class.forName("vazkii.psi.Psi", true, serverLoader);
             entry.getDeclaredFields();
             entry.getDeclaredMethods();
             entry.getDeclaredConstructor()
                 .newInstance();
+            Class<?> proxy = Class.forName("vazkii.psi.common.CommonProxy", true, serverLoader);
+            proxy.getDeclaredFields();
+            proxy.getDeclaredMethods();
+            proxy.getDeclaredConstructor()
+                .newInstance();
         });
+        // Also catch direct client symbols in common/API methods that entry initialization has not called yet.
+        assertDoesNotThrow(() -> {
+            java.nio.file.Path output = java.nio.file.Path.of(System.getProperty("psi.fixture.main"));
+            try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(output)) {
+                for (java.nio.file.Path file : files.filter(
+                    path -> path.toString()
+                        .endsWith(".class"))
+                    .toList()) {
+                    String name = output.relativize(file)
+                        .toString()
+                        .replace('\\', '/');
+                    if (name.startsWith("vazkii/psi/common/") || name.startsWith("vazkii/psi/api/")
+                        || name.equals("vazkii/psi/Psi.class")) assertCommonBytecode(file);
+                }
+            }
+        });
+    }
+
+    // Detects silently dropping client packets at the dedicated-server side boundary.
+    @Test
+    void commonProxyRejectsClientEnergyPackets() {
+        assertThrows(
+            IllegalStateException.class,
+            () -> new vazkii.psi.common.CommonProxy()
+                .enqueue(null, new vazkii.psi.common.network.message.MessagePsiOverflow(true)));
+    }
+
+    private static void assertCommonBytecode(java.nio.file.Path file) throws java.io.IOException {
+        try (java.io.DataInputStream input = new java.io.DataInputStream(java.nio.file.Files.newInputStream(file))) {
+            assertEquals(0xcafebabe, input.readInt());
+            input.readUnsignedShort();
+            assertEquals(52, input.readUnsignedShort(), "Common/API base bytecode must be Java8: " + file);
+            int size = input.readUnsignedShort();
+            for (int index = 1; index < size; index++) {
+                int tag = input.readUnsignedByte();
+                switch (tag) {
+                    case 1:
+                        String symbol = input.readUTF();
+                        assertTrue(
+                            !symbol.contains("net/minecraft/client/") && !symbol.contains("org/lwjgl/")
+                                && !symbol.contains("com/gtnewhorizons/angelica/glsm/"),
+                            "Client symbol in common/API bytecode: " + file + " " + symbol);
+                        break;
+                    case 3:
+                    case 4:
+                    case 9:
+                    case 10:
+                    case 11:
+                    case 12:
+                    case 17:
+                    case 18:
+                        input.skipNBytes(4);
+                        break;
+                    case 5:
+                    case 6:
+                        input.skipNBytes(8);
+                        index++;
+                        break;
+                    case 7:
+                    case 8:
+                    case 16:
+                    case 19:
+                    case 20:
+                        input.skipNBytes(2);
+                        break;
+                    case 15:
+                        input.skipNBytes(3);
+                        break;
+                    default:
+                        fail("Unexpected class constant tag " + tag + " in " + file);
+                }
+            }
+        }
     }
 
     private static Class<?> entryPoint(ClassLoader loader) {
         try {
             return Class.forName("vazkii.psi.Psi", false, loader);
         } catch (ClassNotFoundException absent) {
             fail("Forge Psi entry point is not implemented");
             throw new AssertionError(absent);
         }
     }
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java
new file mode 100644
index 0000000..c10d1cc
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java
@@ -0,0 +1,793 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.lang.reflect.Field;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.network.INetHandler;
+import net.minecraft.util.IChatComponent;
+
+import cpw.mods.fml.common.FMLCommonHandler;
+import cpw.mods.fml.common.discovery.ASMDataTable;
+import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import cpw.mods.fml.common.gameevent.TickEvent;
+import cpw.mods.fml.common.network.ByteBufUtils;
+import cpw.mods.fml.common.network.FMLEmbeddedChannel;
+import cpw.mods.fml.common.network.FMLNetworkEvent;
+import cpw.mods.fml.common.network.NetworkRegistry;
+import cpw.mods.fml.common.network.internal.FMLProxyPacket;
+import cpw.mods.fml.common.network.simpleimpl.SimpleChannelHandlerWrapper;
+import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
+import cpw.mods.fml.relauncher.Side;
+import io.netty.buffer.ByteBuf;
+import io.netty.buffer.Unpooled;
+import io.netty.channel.embedded.EmbeddedChannel;
+import vazkii.psi.Psi;
+import vazkii.psi.client.ClientEnergyInbox;
+import vazkii.psi.common.network.PsiNetwork;
+import vazkii.psi.common.network.message.EnergyMessage;
+import vazkii.psi.common.network.message.MessageDataSync;
+import vazkii.psi.common.network.message.MessageDeductPsi;
+import vazkii.psi.common.network.message.MessagePsiOverflow;
+
+/** Exercises production packets/queues through the wrapper's registered native codec. */
+public final class LegacyEnergyNetworkScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        // Native Forge exception logging needs the same relaunch-side context as the MP fixture.
+        Field logSide = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
+        logSide.setAccessible(true);
+        logSide.set(null, Side.SERVER);
+        try {
+            if (scenario.endsWith("lifecycle")) {
+                lifecycle(directory);
+                return;
+            }
+            if (scenario.endsWith("gameplay")) {
+                gameplay(directory);
+                return;
+            }
+            PsiNetwork.initialize();
+            if (scenario.endsWith("outbound")) {
+                outbound(directory);
+                return;
+            }
+            if (scenario.endsWith("codec")) codec();
+            else {
+                EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "clientenergy");
+                PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+                if (scenario.endsWith("application")) application(properties);
+                else if (scenario.endsWith("handlers")) handlers(player, properties);
+                else inbox(player, properties);
+            }
+            System.out.println(
+                "ENERGY_NETWORK_EVIDENCE " + scenario
+                    + " native registered codec/production messages/inbox; no game acceptance");
+        } finally {
+            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
+            LegacyEnergyServerFixture.cleanup();
+        }
+    }
+
+    static NBTTagCompound full() {
+        NBTTagCompound tag = new NBTTagCompound();
+        tag.setInteger("availablePsi", 321);
+        tag.setInteger("regenCd", 7);
+        tag.setBoolean("overflowed", true);
+        NBTTagCompound custom = new NBTTagCompound();
+        custom.setInteger("addon", 8);
+        tag.setTag("customData", custom);
+        tag.setDouble("eidosAnchorX", 12.5);
+        tag.setString("extension", "unknown");
+        return tag;
+    }
+
+    static EmbeddedChannel codecChannel() throws Exception {
+        Field field = SimpleNetworkWrapper.class.getDeclaredField("packetCodec");
+        field.setAccessible(true);
+        EmbeddedChannel channel = new EmbeddedChannel(
+            (io.netty.channel.ChannelHandler) field.get(PsiNetwork.channel()));
+        channel.attr(NetworkRegistry.FML_CHANNEL)
+            .set("psi");
+        return channel;
+    }
+
+    static EnergyMessage roundtrip(EnergyMessage message) throws Exception {
+        EmbeddedChannel channel = codecChannel();
+        FMLProxyPacket packet = null;
+        try {
+            assertTrue(channel.writeOutbound(message));
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertEquals("psi", packet.channel());
+            assertTrue(channel.writeInbound(packet));
+            EnergyMessage decoded = (EnergyMessage) channel.readInbound();
+            assertNotSame(message, decoded);
+            assertNull(channel.readInbound());
+            return decoded;
+        } finally {
+            if (packet != null) packet.payload()
+                .release();
+            channel.finish();
+        }
+    }
+
+    static void codec() throws Exception {
+        // Catches wire omission, wrong discriminator/field order and sharing the source NBT.
+        NBTTagCompound source = full();
+        MessageDataSync full = new MessageDataSync(source);
+        source.setInteger("availablePsi", 1);
+        source.getCompoundTag("customData")
+            .setInteger("addon", 9);
+        source.setString("extension", "changed");
+        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(full);
+        try {
+            ByteBuf wire = packet.payload();
+            assertEquals("psi", packet.channel());
+            assertEquals(0, wire.readUnsignedByte());
+            assertTrue(wire.readableBytes() > 2, "full packet must contain an independent NBT snapshot");
+            NBTTagCompound tag = ByteBufUtils.readTag(wire);
+            assertFull(tag);
+            assertEquals(0, wire.readableBytes());
+        } finally {
+            packet.payload()
+                .release();
+        }
+        assertTrue(roundtrip(full) instanceof MessageDataSync);
+        for (boolean flag : new boolean[] { true, false }) {
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(new MessageDeductPsi(321, -9, 4, flag));
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(-9, wire.readInt());
+                assertEquals(4, wire.readInt());
+                assertEquals(flag, wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            PsiPlayerProperties data = new PsiPlayerProperties();
+            roundtrip(new MessageDeductPsi(321, -9, 4, flag)).apply(data);
+            assertEquals(
+                -9,
+                data.state()
+                    .availablePsi());
+            assertEquals(
+                4,
+                data.state()
+                    .regenCooldown());
+            assertEquals(
+                flag,
+                data.energyView()
+                    .deductions()
+                    .get(0).shatter);
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(new MessagePsiOverflow(flag));
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(2, wire.readUnsignedByte());
+                assertEquals(flag, wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            data.state()
+                .overflowed(!flag);
+            roundtrip(new MessagePsiOverflow(flag)).apply(data);
+            assertEquals(
+                flag,
+                data.state()
+                    .overflowed());
+        }
+        // Catches a truncated payload being accepted as a usable default-valued message.
+        for (int discriminator : new int[] { 0, 1, 2 }) {
+            EmbeddedChannel channel = codecChannel();
+            ByteBuf wire = Unpooled.buffer()
+                .writeByte(discriminator);
+            try {
+                assertThrows(
+                    io.netty.handler.codec.DecoderException.class,
+                    () -> channel.writeInbound(new FMLProxyPacket(wire, "psi")));
+                assertNull(channel.readInbound());
+            } finally {
+                wire.release();
+                channel.finish();
+            }
+        }
+        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
+        FMLEmbeddedChannel server = NetworkRegistry.INSTANCE.getChannel("psi", Side.SERVER);
+        assertEquals(3, handlerCount(client));
+        assertEquals(0, handlerCount(server));
+    }
+
+    static int handlerCount(FMLEmbeddedChannel channel) {
+        int count = 0;
+        for (java.util.Map.Entry<String, io.netty.channel.ChannelHandler> handler : channel.pipeline())
+            if (handler.getValue() instanceof SimpleChannelHandlerWrapper) count++;
+        return count;
+    }
+
+    static void assertFull(NBTTagCompound tag) {
+        assertEquals(321, tag.getInteger("availablePsi"));
+        assertEquals(7, tag.getInteger("regenCd"));
+        assertTrue(tag.getBoolean("overflowed"));
+        assertEquals(
+            8,
+            tag.getCompoundTag("customData")
+                .getInteger("addon"));
+        assertEquals(12.5, tag.getDouble("eidosAnchorX"));
+        assertEquals("unknown", tag.getString("extension"));
+    }
+
+    static void application(PsiPlayerProperties properties) throws Exception {
+        // Catches skipping previous-energy capture, deductTick, or source animation clamp/expiration ordering.
+        properties.state()
+            .availablePsi(77);
+        EnergyMessage full = roundtrip(new MessageDataSync(full()));
+        full.apply(properties);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertFull(
+            properties.state()
+                .write());
+        properties.getCustomData()
+            .setInteger("addon", 44);
+        PsiPlayerProperties independent = new PsiPlayerProperties();
+        full.apply(independent);
+        assertFull(
+            independent.state()
+                .write());
+        properties.state()
+            .availablePsi(77);
+        roundtrip(new MessageDeductPsi(100, 30, 4, true)).apply(properties);
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        assertTrue(
+            properties.energyView()
+                .deductTick());
+        PsiPlayerEnergyView.Deduction d = properties.energyView()
+            .deductions()
+            .get(0);
+        assertEquals(100, d.current);
+        assertEquals(70, d.deduct);
+        assertEquals(20, d.cd);
+        assertTrue(d.shatter);
+        roundtrip(new MessagePsiOverflow(false)).apply(properties);
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        LegacyEnergyRuntimeScenarios.RecordingSync sync = new LegacyEnergyRuntimeScenarios.RecordingSync(null);
+        PsiEnergyRuntime.tick(properties, sync);
+        assertFalse(
+            properties.energyView()
+                .deductTick());
+        assertEquals(
+            77,
+            properties.energyView()
+                .lastAvailablePsi());
+        int after = properties.state()
+            .availablePsi();
+        PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(
+            after,
+            properties.energyView()
+                .lastAvailablePsi());
+        for (int tick = 2; tick < 20; tick++) PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(20, d.elapsed);
+        assertTrue(d.invalid);
+        assertEquals(
+            1,
+            properties.energyView()
+                .deductions()
+                .size());
+        PsiEnergyRuntime.tick(properties, sync);
+        assertTrue(
+            properties.energyView()
+                .deductions()
+                .isEmpty());
+        int[][] values = { { 100, 110, 0 }, { 100, -30, 100 }, { 0, -5, 0 }, { -5, -10, 0 },
+            { Integer.MAX_VALUE, -1, 0 }, { Integer.MIN_VALUE, 1, 0 } };
+        for (int[] value : values) {
+            PsiPlayerProperties data = new PsiPlayerProperties();
+            roundtrip(new MessageDeductPsi(value[0], value[1], 0, false)).apply(data);
+            assertEquals(
+                value[2] == 0 ? 0 : 1,
+                data.energyView()
+                    .deductions()
+                    .size());
+            if (value[2] > 0) assertEquals(
+                value[2],
+                data.energyView()
+                    .deductions()
+                    .get(0).deduct);
+        }
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("deductTick"));
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("lastAvailablePsi"));
+    }
+
+    static final class Connection implements INetHandler {
+
+        public void onDisconnect(IChatComponent reason) {}
+
+        public void onNetworkTick() {}
+
+        public void onConnectionStateTransition(net.minecraft.network.EnumConnectionState oldState,
+            net.minecraft.network.EnumConnectionState newState) {}
+    }
+
+    static void inbox(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
+        // Catches network-thread mutation, non-FIFO application, stale connection writes and lost initial login data.
+        ClientEnergyInbox inbox = new ClientEnergyInbox();
+        Connection old = new Connection(), fresh = new Connection();
+        inbox.connected(old);
+        properties.state()
+            .availablePsi(77);
+        final EnergyMessage full = roundtrip(new MessageDataSync(full()));
+        Thread worker = new Thread(() -> inbox.enqueue(old, full), "psi-network-fixture");
+        worker.start();
+        worker.join();
+        assertEquals(
+            77,
+            properties.state()
+                .availablePsi());
+        inbox.drain(old, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
+        inbox.enqueue(old, roundtrip(new MessagePsiOverflow(false)));
+        inbox.enqueue(old, roundtrip(new MessageDeductPsi(100, 30, 4, true)));
+        inbox.drain(old, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(
+            321,
+            properties.energyView()
+                .lastAvailablePsi());
+        inbox.enqueue(old, roundtrip(new MessageDataSync(full())));
+        inbox.disconnected(old);
+        inbox.connected(fresh);
+        inbox.enqueue(old, full);
+        inbox.drain(fresh, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(null, full);
+        inbox.drain(null, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(fresh, full);
+        inbox.drain(null, null);
+        inbox.drain(fresh, null);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        inbox.drain(fresh, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.enqueue(fresh, roundtrip(new MessageDeductPsi(321, 20, 4, false)));
+        inbox.drain(old, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi(),
+            "old game handler must not apply new connection data");
+        inbox.drain(fresh, player);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        inbox.connected(fresh);
+        inbox.enqueue(fresh, full);
+        inbox.disconnected(old);
+        inbox.drain(fresh, player);
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        // Reusing native decoder objects after enqueue must not mutate an already accepted snapshot.
+        inbox.enqueue(fresh, full);
+        ByteBuf changed = Unpooled.buffer();
+        try {
+            NBTTagCompound tag = full();
+            tag.setInteger("availablePsi", 999);
+            tag.getCompoundTag("customData")
+                .setInteger("addon", 99);
+            ByteBufUtils.writeTag(changed, tag);
+            full.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertFull(
+            properties.state()
+                .write());
+        EnergyMessage deduction = roundtrip(new MessageDeductPsi(100, 30, 4, true));
+        inbox.enqueue(fresh, deduction);
+        changed = Unpooled.buffer()
+            .writeInt(10)
+            .writeInt(9)
+            .writeInt(1)
+            .writeBoolean(false);
+        try {
+            deduction.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            4,
+            properties.state()
+                .regenCooldown());
+        EnergyMessage overflow = roundtrip(new MessagePsiOverflow(false));
+        inbox.enqueue(fresh, overflow);
+        changed = Unpooled.buffer()
+            .writeBoolean(true);
+        try {
+            overflow.fromBytes(changed);
+        } finally {
+            changed.release();
+        }
+        inbox.drain(fresh, player);
+        assertFalse(
+            properties.state()
+                .overflowed());
+    }
+
+    static void gameplay(File directory) throws Exception {
+        Psi psi = new Psi();
+        FMLPreInitializationEvent event = new FMLPreInitializationEvent(new ASMDataTable(), directory);
+        psi.preInit(event);
+        psi.preInit(event);
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "tickenergy");
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
+        assertEquals(
+            25,
+            properties.state()
+                .availablePsi(),
+            "END must regenerate once after repeated preInit");
+        assertNotNull(PsiNetwork.channel());
+    }
+
+    static void handlers(EntityPlayer player, PsiPlayerProperties properties) throws Exception {
+        // Catches an installed message handler dropping a decoded update, replying, or applying it off-thread.
+        vazkii.psi.client.ClientProxy proxy = new vazkii.psi.client.ClientProxy();
+        Psi.proxy = proxy;
+        Field field = proxy.getClass()
+            .getDeclaredField("inbox");
+        field.setAccessible(true);
+        ClientEnergyInbox inbox = (ClientEnergyInbox) field.get(proxy);
+        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(true);
+        net.minecraft.client.network.NetHandlerPlayClient connection = new net.minecraft.client.network.NetHandlerPlayClient(
+            null,
+            null,
+            manager);
+        manager.setNetHandler(connection);
+        proxy.registerHandlers();
+        proxy.registerHandlers();
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new FMLNetworkEvent.ClientConnectedToServerEvent(manager, "MODDED"));
+        properties.state()
+            .availablePsi(77);
+        FMLEmbeddedChannel client = NetworkRegistry.INSTANCE.getChannel("psi", Side.CLIENT);
+        client.attr(NetworkRegistry.NET_HANDLER)
+            .set(connection);
+        FMLProxyPacket packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(new MessageDataSync(full()));
+        try {
+            final FMLProxyPacket incoming = packet;
+            Thread worker = new Thread(() -> client.writeInbound(incoming), "psi-codec-thread");
+            worker.start();
+            worker.join();
+            client.checkException();
+            assertEquals(
+                77,
+                properties.state()
+                    .availablePsi());
+            inbox.drain(connection, player);
+            assertEquals(
+                321,
+                properties.state()
+                    .availablePsi());
+            assertNull(client.readOutbound());
+            assertNull(client.readInbound());
+        } finally {
+            packet.payload()
+                .release();
+        }
+        for (EnergyMessage message : new EnergyMessage[] { new MessagePsiOverflow(false),
+            new MessageDeductPsi(100, 30, 4, true) }) {
+            packet = (FMLProxyPacket) PsiNetwork.channel()
+                .getPacketFrom(message);
+            try {
+                client.writeInbound(packet);
+            } finally {
+                packet.payload()
+                    .release();
+            }
+        }
+        assertEquals(
+            321,
+            properties.state()
+                .availablePsi());
+        inbox.drain(connection, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            321,
+            properties.energyView()
+                .lastAvailablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        packet = (FMLProxyPacket) PsiNetwork.channel()
+            .getPacketFrom(new MessageDataSync(full()));
+        try {
+            client.writeInbound(packet);
+        } finally {
+            packet.payload()
+                .release();
+        }
+        FMLCommonHandler.instance()
+            .bus()
+            .post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(manager));
+        inbox.drain(connection, player);
+        assertEquals(
+            30,
+            properties.state()
+                .availablePsi());
+        FMLCommonHandler.instance()
+            .bus()
+            .unregister(proxy);
+    }
+
+    static EmbeddedChannel transport(net.minecraft.entity.player.EntityPlayerMP player) throws Exception {
+        net.minecraft.network.NetworkManager manager = new net.minecraft.network.NetworkManager(false);
+        EmbeddedChannel channel = new EmbeddedChannel(manager);
+        manager.setConnectionState(net.minecraft.network.EnumConnectionState.PLAY);
+        new net.minecraft.network.NetHandlerPlayServer(player.mcServer, manager, player);
+        cpw.mods.fml.common.network.handshake.NetworkDispatcher
+            .allocAndSet(manager, player.mcServer.getConfigurationManager());
+        return channel;
+    }
+
+    static void outbound(File directory) throws Exception {
+        // Catches send-to-owner being omitted or using the wrong packet/side, through native MP/dispatcher/codec.
+        net.minecraft.entity.player.EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        properties.state()
+            .read(full());
+        EmbeddedChannel channel = transport(player);
+        net.minecraft.entity.player.EntityPlayerMP neighbor = new net.minecraft.entity.player.EntityPlayerMP(
+            player.mcServer,
+            (net.minecraft.world.WorldServer) player.worldObj,
+            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "neighbor"),
+            new net.minecraft.server.management.ItemInWorldManager(player.worldObj));
+        EmbeddedChannel neighborChannel = transport(neighbor);
+        try {
+            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
+            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet, "full must reach the owning native network channel");
+            try {
+                assertEquals(
+                    0,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertFull(ByteBufUtils.readTag(packet.payload()));
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, -9, 4, true);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(-9, wire.readInt());
+                assertEquals(4, wire.readInt());
+                assertTrue(wire.readBoolean());
+                assertEquals(0, wire.readableBytes());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, false);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                assertEquals(
+                    2,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertFalse(
+                    packet.payload()
+                        .readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            player.worldObj.isRemote = true;
+            NetworkPlayerPsiSync.INSTANCE.sendFull(player);
+            NetworkPlayerPsiSync.INSTANCE.sendDeduction(player, 321, 30, 4, false);
+            NetworkPlayerPsiSync.INSTANCE.sendOverflow(player, true);
+            assertNull(channel.readOutbound());
+            player.worldObj.isRemote = false;
+            PsiEnergyRuntime.deduct(properties, 400, 7, true, false, false, NetworkPlayerPsiSync.INSTANCE);
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                assertEquals(
+                    2,
+                    packet.payload()
+                        .readUnsignedByte());
+                assertTrue(
+                    packet.payload()
+                        .readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(321, wire.readInt());
+                assertEquals(0, wire.readInt());
+                assertEquals(7, wire.readInt());
+                assertFalse(wire.readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            assertNull(channel.readOutbound());
+            assertNull(neighborChannel.readOutbound(), "energy only synchronizes to its owning player");
+        } finally {
+            player.worldObj.isRemote = false;
+            channel.finish();
+            neighborChannel.finish();
+        }
+    }
+
+    static void lifecycle(File directory) throws Exception {
+        // Catches missing login/respawn/dimension synchronization or duplicated FML registration.
+        Psi psi = new Psi();
+        FMLPreInitializationEvent preInit = new FMLPreInitializationEvent(new ASMDataTable(), directory);
+        psi.preInit(preInit);
+        SimpleNetworkWrapper initial = PsiNetwork.channel();
+        psi.preInit(preInit);
+        assertSame(initial, PsiNetwork.channel());
+        net.minecraft.entity.player.EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.get(player);
+        properties.state()
+            .read(full());
+        EmbeddedChannel channel = transport(player);
+        cpw.mods.fml.common.eventhandler.Event[] events = {
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent(player),
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent(player),
+            new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent(player, 0, 1) };
+        try {
+            for (cpw.mods.fml.common.eventhandler.Event event : events) {
+                FMLCommonHandler.instance()
+                    .bus()
+                    .post(event);
+                FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+                assertNotNull(packet, "lifecycle must send full state");
+                try {
+                    assertEquals(
+                        0,
+                        packet.payload()
+                            .readUnsignedByte());
+                    assertFull(ByteBufUtils.readTag(packet.payload()));
+                } finally {
+                    packet.payload()
+                        .release();
+                }
+                assertNull(channel.readOutbound(), "registering twice must not duplicate full synchronization");
+            }
+            properties.state()
+                .availablePsi(0);
+            properties.state()
+                .regenCooldown(0);
+            FMLCommonHandler.instance()
+                .bus()
+                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi());
+            assertNull(channel.readOutbound());
+            FMLCommonHandler.instance()
+                .bus()
+                .post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
+            assertEquals(
+                25,
+                properties.state()
+                    .availablePsi());
+            FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
+            assertNotNull(packet);
+            try {
+                ByteBuf wire = packet.payload();
+                assertEquals(1, wire.readUnsignedByte());
+                assertEquals(0, wire.readInt());
+                assertEquals(25, wire.readInt());
+                assertEquals(0, wire.readInt());
+                assertFalse(wire.readBoolean());
+            } finally {
+                packet.payload()
+                    .release();
+            }
+            assertNull(channel.readOutbound());
+        } finally {
+            channel.finish();
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java
new file mode 100644
index 0000000..84c2904
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java
@@ -0,0 +1,541 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.util.ArrayList;
+import java.util.List;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.living.LivingHurtEvent;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import vazkii.psi.api.cad.CADStatEvent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.RegenPsiEvent;
+import vazkii.psi.common.item.ItemCAD;
+
+/** Literal, source-worked scenarios through actual Minecraft players, CADs and Forge event dispatch. */
+public final class LegacyEnergyRuntimeScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        // Each group shares one fresh official loader; Gradle bounds process-global bootstrap state to this suite.
+        if (scenario.endsWith("-group")) {
+            String[] cases = scenario.contains("regeneration")
+                ? new String[] { "regen", "cancel", "infinite", "allocation" }
+                : scenario.contains("hurt")
+                    ? new String[] { "hurt", "hurt-live", "hurt-cancel", "hurt-loop", "hurt-overflow" }
+                    : new String[] { "damage", "boundaries", "save" };
+            for (String entry : cases) run("energy-runtime-" + entry, new File(directory, entry));
+            return;
+        }
+        new vazkii.psi.Psi().preInit(
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        try {
+            if (scenario.startsWith("energy-runtime-hurt")) hurt(scenario, directory);
+            else if (scenario.equals("energy-runtime-damage")) damage(directory);
+            else if (scenario.equals("energy-runtime-boundaries")) boundaries(directory);
+            else if (scenario.equals("energy-runtime-save")) save(directory);
+            else tick(scenario, directory);
+        } finally {
+            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
+            LegacyEnergyServerFixture.cleanup();
+        }
+        System.out.println(
+            "ENERGY_RUNTIME_EVIDENCE scenario=" + scenario
+                + " actual Forge events/native players; no game loop or network acceptance");
+    }
+
+    static NBTTagCompound saved(EntityPlayer player) {
+        return player.getEntityData()
+            .getCompoundTag("PlayerPersisted")
+            .getCompoundTag("PsiData");
+    }
+
+    static void state(PsiPlayerProperties properties, int energy, int cd, boolean overflow) {
+        properties.state()
+            .availablePsi(energy);
+        properties.state()
+            .regenCooldown(cd);
+        properties.state()
+            .overflowed(overflow);
+    }
+
+    static void tick(String scenario, File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        RecordingSync sync = new RecordingSync(player);
+        RegenListener listener = new RegenListener();
+        MinecraftForge.EVENT_BUS.register(listener);
+        try {
+            if (scenario.equals("energy-runtime-regen")) {
+                // Catches missing player regeneration, cooldown decrement, overflow healing or persistence.
+                state(properties, 4990, 1, true);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    0,
+                    properties.state()
+                        .regenCooldown());
+                assertFalse(
+                    properties.state()
+                        .overflowed());
+                assertEquals(1, listener.regens);
+                assertEquals(1, sync.events.size());
+                assertEquals("deduction:4990:5000:0:false", sync.events.get(0));
+                assertEquals(5000, saved(player).getInteger("availablePsi"));
+            } else if (scenario.equals("energy-runtime-cancel") || scenario.equals("energy-runtime-infinite")) {
+                // Catches cancellation rolling back the initial cap, or applying cd/battery/save despite cancellation.
+                ItemStack cad = scenario.endsWith("infinite")
+                    ? ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"))
+                    : LegacyCADItemScenarios.cad();
+                player.inventory.mainInventory[17] = cad;
+                LegacyCADItemScenarios.raw(cad, 10);
+                listener.cancel = true;
+                state(properties, scenario.endsWith("infinite") ? 10 : 6000, 4, true);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    4,
+                    properties.state()
+                        .regenCooldown());
+                assertTrue(
+                    properties.state()
+                        .overflowed());
+                assertEquals(10, LegacyCADItemScenarios.raw(cad));
+                assertEquals(scenario.endsWith("infinite") ? 0 : 1, listener.regens);
+                assertTrue(sync.events.isEmpty());
+                assertFalse(
+                    player.getEntityData()
+                        .hasKey("PlayerPersisted"));
+                if (!scenario.endsWith("infinite")) {
+                    assertSame(cad, listener.last.getCad());
+                    assertSame(properties, listener.last.getPlayerData());
+                    assertSame(player, listener.last.getPlayer());
+                    assertEquals(5000, listener.last.getPlayerPsiCapacity());
+                    assertEquals(5000, listener.last.getPlayerPsi());
+                    assertEquals(4, listener.last.getPreviousRegenCooldown());
+                    assertEquals(25, listener.last.getBaseRegenRate());
+                    assertTrue(listener.last.wasOverflowed());
+                    assertEquals(10, listener.last.getCadPsi());
+                }
+            } else if (scenario.equals("energy-runtime-allocation")) {
+                // Catches wrong half-rate battery allocation and spurious save/sync for battery-only changes.
+                ItemStack cad = LegacyCADItemScenarios.cad();
+                player.inventory.mainInventory[0] = cad;
+                LegacyCADItemScenarios.raw(cad, 90);
+                listener.capacity = 100;
+                state(properties, 100, 0, false);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(100, LegacyCADItemScenarios.raw(cad));
+                assertEquals(
+                    105,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(100, listener.last.getCadPsiCapacity());
+                assertEquals(90, listener.last.getCadPsi());
+                assertEquals("deduction:100:105:0:false", sync.events.get(0));
+                player.getEntityData()
+                    .removeTag("PlayerPersisted");
+                sync.events.clear();
+                state(properties, 5000, 0, false);
+                LegacyCADItemScenarios.raw(cad, 90);
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(100, LegacyCADItemScenarios.raw(cad));
+                assertEquals(
+                    5000,
+                    properties.state()
+                        .availablePsi());
+                assertTrue(sync.events.isEmpty());
+                assertFalse(
+                    player.getEntityData()
+                        .hasKey("PlayerPersisted"));
+                // Catches recomputing/erasing an already calculated regeneration when an addon reinstates cd.
+                player.inventory.mainInventory[0] = null;
+                state(properties, 100, 0, false);
+                listener.cooldown = 3;
+                PsiEnergyRuntime.tick(properties, sync);
+                assertEquals(
+                    125,
+                    properties.state()
+                        .availablePsi());
+                assertEquals(
+                    3,
+                    properties.state()
+                        .regenCooldown());
+                assertEquals("deduction:100:125:3:false", sync.events.get(0));
+            } else throw new IllegalArgumentException(scenario);
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(listener);
+        }
+    }
+
+    public static final class RegenListener {
+
+        int regens;
+        int capacity = Integer.MIN_VALUE;
+        int cooldown = -1;
+        boolean cancel;
+        RegenPsiEvent last;
+
+        @SubscribeEvent
+        public void regen(RegenPsiEvent event) {
+            regens++;
+            last = event;
+            if (cooldown >= 0) event.setRegenCooldown(cooldown);
+            if (cancel) event.setCanceled(true);
+        }
+
+        @SubscribeEvent
+        public void stat(CADStatEvent event) {
+            if (capacity != Integer.MIN_VALUE && event.getStat() == EnumCADStat.OVERFLOW) event.setStatValue(capacity);
+        }
+    }
+
+    static void hurt(String scenario, File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = cad;
+        LegacyCADItemScenarios.raw(cad, 10);
+        boolean loop = scenario.endsWith("loop");
+        boolean initialOverflow = scenario.endsWith("overflow");
+        boolean live = scenario.endsWith("live");
+        boolean canceled = scenario.endsWith("cancel");
+        state(properties, 20, 0, initialOverflow);
+        HurtListener listener = new HurtListener(properties, initialOverflow, live, canceled);
+        RecordingSync sync = new RecordingSync(player);
+        MinecraftForge.EVENT_BUS.register(listener);
+        try {
+            // Catches marking overflow too early, cached deduction sync/save, or skipping marking canceled hurt.
+            PsiEnergyRuntime.deduct(properties, 100, 7, true, false, loop, sync);
+            assertEquals(1, listener.calls, "must enter actual LivingHurtEvent");
+            assertEquals(loop ? 1.4F : 0.56F, listener.damage);
+            assertEquals(initialOverflow, listener.overflow);
+            assertEquals(
+                live ? 3 : 0,
+                properties.state()
+                    .availablePsi());
+            assertEquals(
+                live ? 9 : 7,
+                properties.state()
+                    .regenCooldown());
+            assertTrue(
+                properties.state()
+                    .overflowed());
+            assertEquals(0, LegacyCADItemScenarios.raw(cad));
+            assertEquals(canceled ? 20F : loop ? 18.6F : 19.44F, player.getHealth(), 0.00001F);
+            assertEquals(2, sync.events.size());
+            assertEquals("overflow:true", sync.events.get(0));
+            assertEquals(live ? "deduction:20:3:9:false" : "deduction:20:0:7:false", sync.events.get(1));
+            assertEquals(live ? 3 : 0, saved(player).getInteger("availablePsi"));
+            assertEquals(live ? 9 : 7, saved(player).getInteger("regenCd"));
+            assertTrue(saved(player).getBoolean("overflowed"));
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(listener);
+        }
+    }
+
+    public static final class HurtListener {
+
+        final PsiPlayerProperties properties;
+        final boolean initialOverflow;
+        final boolean live;
+        final boolean cancel;
+        int calls;
+        float damage;
+        boolean overflow;
+
+        HurtListener(PsiPlayerProperties properties, boolean initialOverflow, boolean live, boolean cancel) {
+            this.properties = properties;
+            this.initialOverflow = initialOverflow;
+            this.live = live;
+            this.cancel = cancel;
+        }
+
+        @SubscribeEvent
+        public void hurt(LivingHurtEvent event) {
+            calls++;
+            damage = event.ammount;
+            overflow = properties.state()
+                .overflowed();
+            assertSame(properties.boundPlayer(), event.entityLiving);
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi());
+            assertEquals(
+                7,
+                properties.state()
+                    .regenCooldown());
+            assertEquals(initialOverflow, overflow);
+            assertEquals(0, LegacyCADItemScenarios.raw(properties.boundPlayer().inventory.mainInventory[0]));
+            assertEquals("psi_overload", event.source.damageType);
+            assertTrue(event.source.isUnblockable());
+            assertTrue(event.source.isDamageAbsolute());
+            assertEquals(0F, event.source.getHungerDamage());
+            assertFalse(
+                properties.boundPlayer()
+                    .getEntityData()
+                    .hasKey("PlayerPersisted"),
+                "save must occur after hurt");
+            if (live) state(properties, 3, 9, initialOverflow);
+            if (cancel) event.setCanceled(true);
+        }
+    }
+
+    /** Records only the runtime boundary contract, without claiming network delivery/codec coverage. */
+    static final class RecordingSync implements PlayerPsiSync {
+
+        final EntityPlayerMP owner;
+        final List<String> events = new ArrayList<String>();
+
+        RecordingSync(EntityPlayerMP owner) {
+            this.owner = owner;
+        }
+
+        public void sendDeduction(EntityPlayerMP player, int previous, int current, int cooldown, boolean shatter) {
+            assertSame(owner, player);
+            assertFalse(player.worldObj.isRemote);
+            events.add("deduction:" + previous + ":" + current + ":" + cooldown + ":" + shatter);
+        }
+
+        public void sendOverflow(EntityPlayerMP player, boolean overflowed) {
+            assertSame(owner, player);
+            assertFalse(player.worldObj.isRemote);
+            events.add("overflow:" + overflowed);
+        }
+    }
+
+    static void damage(File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = cad;
+        LegacyCADItemScenarios.raw(cad, 10);
+        state(properties, 200, 0, false);
+        RecordingSync sync = new RecordingSync(player);
+        // Catches missing shatter flag, recursive overload or paying beyond current player energy.
+        PsiEnergyRuntime.damage(properties, 3F, sync);
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            20,
+            properties.state()
+                .regenCooldown());
+        assertEquals(10, LegacyCADItemScenarios.raw(cad));
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(20F, player.getHealth());
+        assertEquals(1, sync.events.size());
+        assertEquals("deduction:200:0:20:true", sync.events.get(0));
+        assertEquals(20, saved(player).getInteger("regenCd"));
+        sync.events.clear();
+        player.getEntityData()
+            .removeTag("PlayerPersisted");
+        PsiEnergyRuntime.damage(properties, 3F, sync);
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+    }
+
+    static void boundaries(File directory) {
+        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        RecordingSync sync = new RecordingSync(player);
+        // Catches stored=-1 early return, duplicate CAD consumption, unconditional sync/client damage/save, or owner
+        // rebinding.
+        ItemStack infinite = ItemCAD.makeCAD(LegacyCADItemScenarios.component("cad_assembly_creative"));
+        player.inventory.mainInventory[0] = infinite;
+        LegacyCADItemScenarios.raw(infinite, 10);
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals(10, LegacyCADItemScenarios.raw(infinite));
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        ItemStack negativeStored = LegacyCADItemScenarios.cad();
+        player.inventory.mainInventory[0] = negativeStored;
+        LegacyCADItemScenarios.raw(negativeStored, -1);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            20,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertEquals(-1, LegacyCADItemScenarios.raw(negativeStored));
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        ItemStack first = LegacyCADItemScenarios.cad();
+        ItemStack second = LegacyCADItemScenarios.cad();
+        LegacyCADItemScenarios.raw(first, 10);
+        LegacyCADItemScenarios.raw(second, 10);
+        player.inventory.mainInventory[0] = first;
+        player.inventory.mainInventory[1] = second;
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, true, false, sync);
+        assertEquals(10, LegacyCADItemScenarios.raw(first));
+        assertEquals(10, LegacyCADItemScenarios.raw(second));
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertEquals("deduction:20:0:7:true", sync.events.get(0));
+        player.inventory.mainInventory[0] = null;
+        player.inventory.mainInventory[1] = null;
+        state(properties, 200, 0, false);
+        sync.events.clear();
+        PsiEnergyRuntime.deduct(properties, 50, 7, false, false, false, sync);
+        assertEquals(
+            150,
+            properties.state()
+                .availablePsi());
+        assertEquals(7, saved(player).getInteger("regenCd"));
+        assertTrue(sync.events.isEmpty());
+        // No CAD still overloads, while client overload updates local energy/flag without server hurt or persisted
+        // storage.
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, false, false, false, sync);
+        assertEquals(19.36F, player.getHealth(), 0.00001F);
+        assertTrue(
+            properties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        assertTrue(saved(player).getBoolean("overflowed"));
+        player.setHealth(20F);
+        player.worldObj.isRemote = true;
+        player.getEntityData()
+            .removeTag("PlayerPersisted");
+        state(properties, 20, 0, false);
+        PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, sync);
+        assertEquals(
+            0,
+            properties.state()
+                .availablePsi());
+        assertTrue(
+            properties.state()
+                .overflowed());
+        assertEquals(20F, player.getHealth());
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        state(properties, 4990, 1, true);
+        PsiEnergyRuntime.tick(properties, sync);
+        assertEquals(
+            5000,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            properties.state()
+                .regenCooldown());
+        assertFalse(
+            properties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        assertFalse(
+            player.getEntityData()
+                .hasKey("PlayerPersisted"));
+        player.worldObj.isRemote = false;
+        EntityPlayer ordinary = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "ordinary");
+        ordinary.setHealth(20F);
+        PsiPlayerProperties ordinaryProperties = PsiPlayerProperties.attach(ordinary);
+        state(ordinaryProperties, 20, 0, false);
+        PsiEnergyRuntime.deduct(ordinaryProperties, 100, 7, true, false, false, sync);
+        assertEquals(19.36F, ordinary.getHealth(), 0.00001F);
+        assertTrue(
+            ordinaryProperties.state()
+                .overflowed());
+        assertTrue(sync.events.isEmpty());
+        PsiPlayerProperties detached = new PsiPlayerProperties();
+        state(detached, 20, 0, false);
+        PsiEnergyRuntime.tick(detached, sync);
+        PsiEnergyRuntime.deduct(detached, 100, 7, true, false, false, sync);
+        detached.save();
+        assertNull(detached.boundPlayer());
+        assertEquals(
+            20,
+            detached.state()
+                .availablePsi());
+        assertEquals(
+            0,
+            detached.state()
+                .regenCooldown());
+        assertFalse(
+            detached.state()
+                .overflowed());
+    }
+
+    static void save(File directory) {
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "save");
+        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
+        NBTTagCompound persisted = new NBTTagCompound();
+        persisted.setString("otherMod", "keep");
+        player.getEntityData()
+            .setTag("PlayerPersisted", persisted);
+        state(properties, 77, 9, true);
+        properties.getCustomData()
+            .setInteger("addon", 8);
+        properties.save();
+        // Catches destroying other mod keys, shallow snapshot aliases or client writes.
+        assertEquals(
+            "keep",
+            player.getEntityData()
+                .getCompoundTag("PlayerPersisted")
+                .getString("otherMod"));
+        NBTTagCompound snapshot = saved(player);
+        assertEquals(77, snapshot.getInteger("availablePsi"));
+        assertEquals(9, snapshot.getInteger("regenCd"));
+        state(properties, 3, 0, false);
+        properties.getCustomData()
+            .setInteger("addon", 9);
+        assertEquals(77, snapshot.getInteger("availablePsi"));
+        assertEquals(
+            8,
+            snapshot.getCompoundTag("customData")
+                .getInteger("addon"));
+        player.worldObj.isRemote = true;
+        properties.save();
+        assertSame(snapshot, saved(player));
+        assertEquals(77, saved(player).getInteger("availablePsi"));
+        PsiPlayerProperties detached = new PsiPlayerProperties();
+        detached.save();
+        assertNull(detached.boundPlayer());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java
new file mode 100644
index 0000000..90f9469
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java
@@ -0,0 +1,91 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.DataInputStream;
+import java.io.File;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+
+import vazkii.psi.api.PsiAPI;
+
+public final class LegacyEnergySelectionScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        new vazkii.psi.Psi().preInit(
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        EntityPlayer player = LegacyPlayerFixture.player(LegacyPlayerFixture.world(directory), "selection");
+        // Ensures the new API executes fresh downgraded production under the official fixture loader.
+        try (DataInputStream stream = new DataInputStream(PsiAPI.class.getResourceAsStream("PsiAPI.class"))) {
+            assertEquals(0xCAFEBABE, stream.readInt());
+            stream.readUnsignedShort();
+            assertEquals(52, stream.readUnsignedShort());
+        }
+        assertTrue(
+            PsiAPI.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation()
+                .toString()
+                .contains("downgradeMainClasses/main"));
+        ItemStack cad = LegacyCADItemScenarios.cad();
+        if (scenario.equals("energy-selection-unique")) {
+            // Catches hand-only scans, missed armor slots, copying the stack, or query-time NBT writes.
+            player.inventory.mainInventory[17] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+            NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
+                .copy();
+            int count = cad.stackSize;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(before, cad.getTagCompound());
+            assertEquals(count, cad.stackSize);
+            player.inventory.mainInventory[17] = null;
+            player.inventory.armorInventory[3] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(39, PsiAPI.getPlayerCADSlot(player));
+            assertEquals(before, cad.getTagCompound());
+            assertEquals(count, cad.stackSize);
+        } else if (scenario.equals("energy-selection-duplicates")) {
+            // Catches accepting two CAD slots, including aliasing the same object in both slots.
+            player.inventory.mainInventory[17] = cad;
+            ItemStack second = LegacyCADItemScenarios.cad();
+            player.inventory.armorInventory[0] = second;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.armorInventory[0] = cad;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.armorInventory[0] = null;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+        } else if (scenario.equals("energy-selection-empty")) {
+            // Catches counting ordinary items or nonpositive CAD stacks, and null-player crashes.
+            assertNull(PsiAPI.getPlayerCAD(null));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(null));
+            player.inventory.mainInventory[0] = LegacyCADItemScenarios.component("cad_battery_basic");
+            ItemStack zero = LegacyCADItemScenarios.cad();
+            zero.stackSize = 0;
+            ItemStack negative = LegacyCADItemScenarios.cad();
+            negative.stackSize = -1;
+            player.inventory.mainInventory[1] = zero;
+            player.inventory.armorInventory[2] = negative;
+            assertNull(PsiAPI.getPlayerCAD(player));
+            assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
+            player.inventory.mainInventory[17] = cad;
+            assertSame(cad, PsiAPI.getPlayerCAD(player));
+            assertEquals(17, PsiAPI.getPlayerCADSlot(player));
+            assertEquals(0, zero.stackSize);
+            assertEquals(-1, negative.stackSize);
+        } else throw new IllegalArgumentException(scenario);
+        System.out.println(
+            "ENERGY_SELECTION_EVIDENCE scenario=" + scenario
+                + " major=52 source="
+                + PsiAPI.class.getProtectionDomain()
+                    .getCodeSource()
+                    .getLocation());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java
new file mode 100644
index 0000000..a5ef026
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java
@@ -0,0 +1,171 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.net.Proxy;
+import java.util.UUID;
+
+import net.minecraft.entity.player.EntityPlayerMP;
+import net.minecraft.server.MinecraftServer;
+import net.minecraft.server.management.ItemInWorldManager;
+import net.minecraft.server.management.ServerConfigurationManager;
+import net.minecraft.world.EnumDifficulty;
+import net.minecraft.world.WorldServer;
+import net.minecraft.world.WorldSettings;
+import net.minecraft.world.WorldType;
+import net.minecraft.world.chunk.Chunk;
+import net.minecraft.world.chunk.storage.IChunkLoader;
+import net.minecraft.world.storage.SaveHandler;
+
+import com.mojang.authlib.GameProfile;
+
+/** Native constructors without starting a server thread, socket or game loop. */
+final class LegacyEnergyServerFixture {
+
+    private static WorldServer activeWorld;
+
+    static EntityPlayerMP player(File directory) {
+        try {
+            java.lang.reflect.Field side = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
+            side.setAccessible(true);
+            side.set(null, cpw.mods.fml.relauncher.Side.SERVER);
+            java.lang.reflect.Field home = cpw.mods.fml.relauncher.FMLRelaunchLog.class
+                .getDeclaredField("minecraftHome");
+            home.setAccessible(true);
+            home.set(null, directory);
+        } catch (ReflectiveOperationException error) {
+            throw new IllegalStateException(error);
+        }
+        Server server = new Server(directory);
+        // The native constructor creates a snooper Timer; release it so its context loader does not retain worlds.
+        server.getPlayerUsageSnooper()
+            .stopSnooper();
+        server.func_152361_a(new ServerConfigurationManager(server) {});
+        server.setBuildLimit(256);
+        WorldServer world = new FixtureWorld(
+            server,
+            new MemorySaveHandler(directory),
+            "mpworld",
+            0,
+            new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT),
+            server.theProfiler);
+        activeWorld = world;
+        server.worldServers = new WorldServer[] { world };
+        EntityPlayerMP player = new EntityPlayerMP(
+            server,
+            world,
+            new GameProfile(UUID.randomUUID(), "mpenergy"),
+            new ItemInWorldManager(world));
+        // Vanilla login protection would otherwise reject overload before LivingHurt.
+        try {
+            java.lang.reflect.Field protection = EntityPlayerMP.class.getDeclaredField("field_147101_bU");
+            protection.setAccessible(true);
+            protection.setInt(player, 0);
+        } catch (ReflectiveOperationException error) {
+            throw new IllegalStateException(error);
+        }
+        player.setHealth(20F);
+        return player;
+    }
+
+    static void cleanup() {
+        if (activeWorld != null && net.minecraftforge.common.DimensionManager.getWorld(0) == activeWorld)
+            net.minecraftforge.common.DimensionManager.setWorld(0, null);
+        activeWorld = null;
+    }
+
+    /** Only chunk disk IO is replaced; vanilla generates and owns real Chunk instances. */
+    private static final class MemorySaveHandler extends SaveHandler {
+
+        private final IChunkLoader chunks = new net.minecraft.world.chunk.storage.AnvilChunkLoader(
+            getWorldDirectory()) {
+
+            private final java.util.Map<Long, Chunk> saved = new java.util.HashMap<Long, Chunk>();
+
+            private long key(int x, int z) {
+                return ((long) x << 32) | (z & 0xffffffffL);
+            }
+
+            public Chunk loadChunk(net.minecraft.world.World world, int x, int z) {
+                return saved.get(key(x, z));
+            }
+
+            public void saveChunk(net.minecraft.world.World world, Chunk chunk) {
+                saved.put(key(chunk.xPosition, chunk.zPosition), chunk);
+            }
+
+            public void saveExtraChunkData(net.minecraft.world.World world, Chunk chunk) {}
+
+            public void chunkTick() {}
+
+            public void saveExtraData() {}
+        };
+
+        MemorySaveHandler(File directory) {
+            super(directory, "mpworld", false);
+        }
+
+        public IChunkLoader getChunkLoader(net.minecraft.world.WorldProvider provider) {
+            return chunks;
+        }
+    }
+
+    private static final class FixtureWorld extends WorldServer {
+
+        FixtureWorld(MinecraftServer server, net.minecraft.world.storage.ISaveHandler save, String name, int dimension,
+            WorldSettings settings, net.minecraft.profiler.Profiler profiler) {
+            super(server, save, name, dimension, settings, profiler);
+        }
+
+        // Spawn terrain search is irrelevant to energy and can allocate hundreds of chunks in this small test JVM.
+        protected void createSpawnPosition(WorldSettings settings) {
+            worldInfo.setSpawnPosition(0, 64, 0);
+        }
+    }
+
+    private static final class Server extends MinecraftServer {
+
+        Server(File directory) {
+            super(directory, Proxy.NO_PROXY);
+        }
+
+        protected boolean startServer() {
+            return false;
+        }
+
+        public boolean canStructuresSpawn() {
+            return false;
+        }
+
+        public WorldSettings.GameType getGameType() {
+            return WorldSettings.GameType.SURVIVAL;
+        }
+
+        public EnumDifficulty func_147135_j() {
+            return EnumDifficulty.NORMAL;
+        }
+
+        public boolean isHardcore() {
+            return false;
+        }
+
+        public int getOpPermissionLevel() {
+            return 0;
+        }
+
+        public boolean func_152363_m() {
+            return false;
+        }
+
+        public boolean isDedicatedServer() {
+            return true;
+        }
+
+        public boolean isCommandBlockEnabled() {
+            return false;
+        }
+
+        public String shareToLAN(WorldSettings.GameType gameType, boolean cheats) {
+            return null;
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index c2d154c..e534a6f 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -46,21 +46,35 @@ public final class LegacyForgeFixtureRuntime {
         Bootstrap.func_151354_b();
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
         metadata.modId = "psi";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
+        // FML normally injects this side boundary before preInit; the fresh fixture is a dedicated server.
+        vazkii.psi.Psi.proxy = new vazkii.psi.common.CommonProxy();
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("energy-network-")) {
+            LegacyEnergyNetworkScenarios.run(scenario, directory);
+            return;
+        }
+        if (scenario.startsWith("energy-runtime-")) {
+            LegacyEnergyRuntimeScenarios.run(scenario, directory);
+            return;
+        }
+        if (scenario.startsWith("energy-selection-")) {
+            LegacyEnergySelectionScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
             LegacyCADItemScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("cad-components-")) {
             LegacyCADScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("lifecycle-")) {
             LegacyLifecycleScenarios.run(scenario, directory);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java
new file mode 100644
index 0000000..c5dba50
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiCADSelectionTest.java
@@ -0,0 +1,27 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiCADSelectionTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void uniqueCadIncludesEveryInventorySlotWithoutMutatingStack() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-unique", directory.toFile());
+    }
+
+    @Test
+    void duplicateCadSlotsAreRejectedEvenWhenTheyShareIdentity() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-duplicates", directory.toFile());
+    }
+
+    @Test
+    void emptyInvalidAndOrdinaryStacksAreIgnored() throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-selection-empty", directory.toFile());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
index 5b5b78e..346e6ae 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
@@ -1,20 +1,59 @@
 package vazkii.psi.common.legacy.player;
 
 import static org.junit.jupiter.api.Assertions.*;
 
 import java.util.function.IntUnaryOperator;
 
 import org.junit.jupiter.api.Test;
 
 class PsiEnergyDeductionTest {
 
+    // Catches setting overflow before damage listeners can observe the original flag.
+    @Test
+    void prepareAppliesEnergyAndBatteryBeforeHurtWithoutSettingOverflow() {
+        PlayerPsiState state = state(20, 0, false);
+        Battery battery = new Battery(10, state, 7);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, battery, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, false);
+        assertEquals(0, battery.balance);
+        assertEquals(80, battery.requested);
+    }
+
+    // Catches resetting an existing flag or suppressing a repeated overflow branch.
+    @Test
+    void prepareRetainsExistingOverflow() {
+        PlayerPsiState state = state(20, 0, true);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, true);
+    }
+
+    // Catches bypassing battery consumption in shatter or creating overload damage/flag.
+    @Test
+    void prepareShatterConsumesWithoutDamageOrNewOverflow() {
+        PlayerPsiState state = state(20, 0, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, true);
+        assertResult(result, 20, 0, 7, 80, 70, 0F, false, false);
+        assertState(state, 0, 7, false);
+    }
+
+    // Catches breaking the public adapter's previously accepted overflow mutation.
+    @Test
+    void publicDeductStillSetsOverflowWithThePreHurtFixture() {
+        PlayerPsiState state = state(20, 0, false);
+        PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 100, 7, 10, n -> n - 10, false, false);
+        assertResult(result, 20, 0, 7, 80, 70, 0.56F, true, false);
+        assertState(state, 0, 7, true);
+    }
+
     // Catches missing player deduction, wrong battery request, or reversed mutation order.
     @Test
     void normalOverflowConsumesPlayerThenBatteryAndRaisesCooldown() {
         PlayerPsiState state = state(100, 5, false);
         Battery battery = new Battery(20, state, 20);
         PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(state, 150, 20, 20, battery, false, false);
         assertResult(result, 100, 0, 20, 50, 30, 0.24F, true, false);
         assertState(state, 0, 20, true);
         assertEquals(0, battery.balance);
         assertEquals(50, battery.requested);
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java
new file mode 100644
index 0000000..a2542c6
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyNetworkTest.java
@@ -0,0 +1,51 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiEnergyNetworkTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void registeredCodecPreservesDiscriminatorsWireValuesAndSnapshots() throws Throwable {
+        run("codec");
+    }
+
+    @Test
+    void decodedMessagesApplySourceViewAndAnimationRules() throws Throwable {
+        run("application");
+    }
+
+    @Test
+    void inboxAppliesOnlyOnDrainAndIsolatesConnections() throws Throwable {
+        run("inbox");
+    }
+
+    @Test
+    void preInitRegistersExactlyOneEndTickAndFullLifecycleSync() throws Throwable {
+        run("gameplay");
+    }
+
+    @Test
+    void nativeOwnerTransportCarriesAllThreePackets() throws Throwable {
+        run("outbound");
+    }
+
+    @Test
+    void registeredClientHandlersEnqueueActualDecodedMessages() throws Throwable {
+        run("handlers");
+    }
+
+    @Test
+    void fmlLifecycleSendsFullStateOnTheNativeOwnerChannel() throws Throwable {
+        run("lifecycle");
+    }
+
+    private void run(String scenario) throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-network-" + scenario, directory.toFile());
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java
new file mode 100644
index 0000000..1f1123c
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyRuntimeTest.java
@@ -0,0 +1,31 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiEnergyRuntimeTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void cancellableRegenerationPreservesSourceAllocationAndCooldownOrdering() throws Throwable {
+        run("regeneration-group");
+    }
+
+    @Test
+    void realOverloadHurtRetainsOrderedLiveStateAndLoopcastingSemantics() throws Throwable {
+        run("hurt-group");
+    }
+
+    @Test
+    void damagePersistenceAndDeductionHonorOwnerSideAndCadBoundaries() throws Throwable {
+        run("boundaries-group");
+    }
+
+    private void run(String scenario) throws Throwable {
+        LegacyForgeFixtureLauncher.run("energy-runtime-" + scenario, directory.toFile());
+    }
+}
