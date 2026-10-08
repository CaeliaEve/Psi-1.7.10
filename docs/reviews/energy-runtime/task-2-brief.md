## 任务 2：实际恢复、过载伤害与存储

**创建：** RegenPsiEvent、PlayerPsiSync、PsiEnergyRuntime、PsiEnergyRuntimeTest、LegacyEnergyRuntimeScenarios。
**修改：** PsiPlayerProperties.save() 与 fixture 路由。根据 task-2-diagnosis/heap-roots.txt 的实际堆引用证据，build.gradle.kts 增加 forkEvery=1，按测试类隔离进程；保留128m heap、maxParallelForks=1、全部前序suite/test数和原生Forge引导。不侵入式拆除Forge/Log4j的JVM退出钩子。

- [ ] 编写真实 Forge event/ItemStack/player 场景。RegenPsiEvent 注册 listener 独立于 CADStatEvent，@Cancelable 生效。snapshot cap/current/cd/rate 和 actual cad 身份；modifiers 委托已经源核对的数值能力。用实际 EventBus cancellation 判定应用结果，不使用 fake event。
- [ ] 取消场景：player=6000,total=5000,cd=4,overflow=true,battery raw10；tick 先 cap 到5000，然后被取消，cd4/overflowtrue/battery10 全保持；没有 save 快照。capacity=-1 CAD + 取消监听器：player10/cd4/overflowtrue → player5000，**不发 RegenPsiEvent**，cd4/overflowtrue/raw10 均保持。
- [ ] 实际 battery100 容量：player100,cd0,battery90,regen25 → battery100/player105；battery-only：player5000/battery90 → battery100/player5000，不 save/sync。无 CAD player4990,cd1,overflowtrue → player5000/cd0/overflowfalse（剩余点足够 heal）。addon 将 cd0 再设3仍应用已算 player regen，保留源结果。
- [ ] 用真实 player.attackEntityFrom 与真实 LivingHurtEvent listener 验证伤害阶段，玩家开启生命/实际 world 必要初始化。player20,cd0,battery10，扣100/cd7 → player0/cd7/battery0，伤害0.56F；监听器见 overflow=false，结束 overflow=true；预先 overflow=true 与 loopcasting 50 分母另测。注入同步接口的测试替身只记录运行时边界，不把它作为网络验收。
- [ ] 内嵌伤害监听器修改 player energy/cooldown，扣能同步和保存必须使用 listener 后的 live state，而非 prepare Result 缓存。比如 listener 将 player energy=3/cd=9，最终 deduction 是 previous20/current3/cd9。取消 hurt 不取消 overflow 标记。
- [ ] stored=-1、两个 CAD、无 CAD、shatter、syncRequested=false、client world、弱 owner=null 分支；有唯一 CAD 实际 pay 才能改变它，重复 CAD 不消费任一。damage 方法手工期待：total5000/player200/damage3 → 扣200/cd20/shattertrue，不对 battery 额外支付；保留 double 0.02 既有回归。

```java
PsiEnergyRuntime.deduct(properties, 100, 7, true, false, false, transport);
assertEquals(0, properties.state().availablePsi());
assertTrue(properties.state().overflowed());
assertEquals(0, cad.getTagCompound().getInteger("storedPsi"));
assertEquals(7, player.getEntityData().getCompoundTag("PlayerPersisted").getCompoundTag("PsiData").getInteger("regenCd"));
```

- [ ] 得到实际 assertion RED 后实现。RegenPsiEvent snapshot 依源先属性/player 数据，再 CAD capacity/stored；只包裹算法，不重写它。PsiEnergyRuntime.tick cap 后查唯一 CAD stat；非无限则创建/发布 event，按照全局顺序应用。anyChange 只来自源 player regen、overflow heal、cooldown。
- [ ] PsiEnergyRuntime.deduct 捕获 previous，检查 bound owner，唯一 CAD stored=-1 早退；调用 prepare；非 client 且本次 overflow 正值且 !shatter 用自定义 DamageSource("psi_overload").setDamageBypassesArmor().setDamageIsAbsolute()，exhaustion0。之后标记并按 syncRequested+EntityPlayerMP 发 overflow，再以 live state 发 deduction，最后 properties.save()。不回滚 overflow 标记。damage 调用上述 shatter 路径。
- [ ] save 只服务器把 state.write() 的独立快照写入 player entity data 的 PlayerPersisted/PsiData；保留其中其它模组键。IEEP serialization 和兼容 load 不变；client/null owner 无写入。
- [ ] targeted RED/GREEN 保存日志/XML，最终 format、full test/build、提交，并记录真实伤害调用中 fixture 的限制（不能称为游戏启动）。

```powershell
./gradlew.bat test --tests '*PsiEnergyRuntimeTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src
git commit -m "feat: apply cancellable regeneration and ordered overload damage"
```



## 共享约束

- 返回唯一实际 CAD ItemStack 身份；扫描全部 `InventoryPlayer.getSizeInventory()`，null 或 count<=0 为 empty。两个非空 ICAD 栈返回 null/slot=-1，即使 ItemStack 是同一对象。
- 保留 Java signed-int 运算和原查询顺序；扣能 `storedPsi==-1` 早退不等于 tick 的 OVERFLOW stat==-1 填满。
- 扣能顺序是 player energy/cooldown → 实际 CAD battery → server attackEntityFrom → overflow=true → overflow sync → deduction sync（读取当时 state）→ save。伤害内嵌监听器看到新 energy/cooldown 和原 overflow 标记。不要先设置再回滚。
- 原 `PsiEnergyDeduction.deduct` 的已验收对外行为必须保持；新增伤害前阶段供运行时用。`Result.becameOverflowed` 表示本次正剩余非 shatter 分支，已经 overflowed 的玩家再次发生该分支也可 true。
- tick 先 cap energy，再查 CAD OVERFLOW；capacity=-1 直接填满，绕过可取消恢复事件，不更新 cooldown/overflow 或强制 sync/save。
- 恢复事件未取消时 CAD.regenPsi → player cap/apply → heal overflow → cooldown → 条件 sync/save。取消不应用恢复或 cooldown；tick 的前置 cap 仍发生。仅电池改变不进入原 `anyChange` 玩家同步分支。
- 恢复 modifier 改 cooldown 回非零必须保留已计算结果；复用 PsiRegeneration，不复制算法块。
- damage 公式使用 double `0.02`，cooldown=20、sync=true、shatter=true；它消费最多当前玩家能量，避免伤害递归。
- 弱 owner 缺失时返回，不重新绑定旧实体；properties.get 继续纯查询。服务端显式 save 写入 Forge PlayerPersisted/PsiData，IEEP 的正常 saveNBTData 仍是正式持久化路径；客户端不写该存储。
- Forge/FML 监听器用真实 EventBus；场景通过既有 release8 fixture + fresh downgraded main + 官方 transformer，不能添加 Psi transformer exclusions 或假事件。
- 同步只服务端发给所属玩家，三类 packet 为 CLIENT 接收。客户端网络线程只入队，FML ClientTick.START 在游戏线程按 FIFO 应用；连接身份检查防止已断开的包污染新连接。不能用 callback spy 代替 SimpleNetworkWrapper/真实 codec 验证。
- common/API/entry 不直接链接 client、LWJGL 或 Angelica GLSM。客户端边界通过 @SidedProxy，server-denied-client classloader 必须可加载公共入口。
- 不改变 dependencies/locks 或关闭 verification；保持离线验证。实际客户端/专服/多人/Angelica 渲染未经执行就不宣称通过。


## 接口与验证环境

- 新 `api/PsiAPI.java`：当前仅提供 `getPlayerCAD(EntityPlayer)`、`getPlayerCADSlot(EntityPlayer)` 两个已经实现的真实能力。
- 修改 `common/legacy/player/PsiEnergyDeduction.java`：package-private `prepare(...)` 与保持原语义的 public `deduct(...)`；prepare 不设置新 overflow 标记。
- 新 `api/cad/RegenPsiEvent.java`：`@Cancelable` Forge Event；构造参数 `(EntityPlayer, PsiPlayerProperties, ItemStack)`，完整快照/modifier API 委托 PsiRegeneration。
- 新 `common/legacy/player/PlayerPsiSync.java`：运行时依赖的实际同步契约 `sendDeduction(EntityPlayerMP,int previous,int current,int cooldown,boolean shatter)` 与 `sendOverflow(EntityPlayerMP,boolean)`；无默认 noop 服务。
- 新 `common/legacy/player/PsiEnergyRuntime.java`：静态 `deduct(properties,amount,cooldown,syncRequested,shatter,loopcasting,sync)`、`damage(properties,float amount,sync)`、`tick(properties,sync)`，实际 player/CAD/伤害/恢复应用。
- 修改 `PsiPlayerProperties.java`：`save()` 写服务端快照，保持 canonical IEEP 与旧 NBT 读取。
- 新 `common/legacy/player/PsiPlayerEnergyView.java`：lastAvailablePsi/deductTick/20 tick deduction animation 的非持久状态；properties `energyView()` 持有它。网络消息应用/运行时 tick 使用它，游戏 HUD 后续消费。
- 新 `common/network/PsiNetwork.java`、`common/network/message/{MessageDataSync,MessageDeductPsi,MessagePsiOverflow}.java`：真实 SimpleNetworkWrapper 注册、IMessage 编解码与客户端应用。
- 新 `common/legacy/player/NetworkPlayerPsiSync.java`：上面运行时接口的实际发包实现；sendFull(EntityPlayerMP) 用 state.write() 深拷贝。
- 新 `common/legacy/player/PsiPlayerGameplay.java`：FML PlayerTick.END、login、respawn、dimension full sync；幂等注册。tick 两侧执行能量段，只有 MP 发送。
- 新 `common/CommonProxy.java`、`client/ClientProxy.java` 与 `client/ClientEnergyInbox.java`：仅客户端链接 Minecraft；Netty 队列 + ClientTick.START + connection/disconnection 清理。CommonProxy 客户端接收路径明确拒绝误侧调用，不能吞掉包。
- 修改 `Psi.java`：@SidedProxy；preInit 初始化 network、gameplay、客户端接收 hook。保持前序 component/stat/lifecycle 注册。
- 新外层测试 `PsiCADSelectionTest`、`PsiEnergyRuntimeTest`、`PsiEnergyNetworkTest` 与 release8 场景 `LegacyEnergy*Scenarios`；扩展既有 fixture runtime 的路由。纯 prepare 测试放既有 PsiEnergyDeductionTest；客户端 queue 通过线程/连接身份/实际 properties 应用验证。

## 验证环境

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
```

为每轮保存 command、exit code、完整日志和 XML 到本计划 workspace。类缺失/编译失败只证明脚手架缺失，不是充分的 TDD behavior RED；补最小无行为签名后必须实际得到 assertion RED，再写实现。测试 expected 来自下述字面值和手工源核对，不用生产计算器生成 expected。新增 tests 先点名能捕获的现实破坏。fixture 环境错误另记，不冒充 RED。


## 来源

已批准完整设计：`docs/approved-design.md`。阶段基点 `43c5e43fcc8dbeddcecf30e7652a20ee661911be`，分支 `port/legacy-foundation`；不触碰 main/master，不推送/合并/发布。前序 CAD 已验收，36 静态组件、真实 CAD 电池、创意/附加 stat 事件可复用；5/173 术式行为保持当前计数。

现代源根 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`：

- `api/PsiAPI.java`：唯一 CAD 和唯一槽位查询。
- `api/cad/RegenPsiEvent.java`：构造快照、事件 modifier 与取消规则。
- `common/core/handler/PlayerData.java`：tick 的能量段、applyRegen、deductPsi、damage、addDeduction、Deduction。
- `common/core/handler/PlayerDataHandler.java`：玩家事件，登录同步。
- `common/platform/PsiPlayerDataSync.java`；`common/network/message/MessageDataSync.java`、`MessageDeductPsi.java`、`MessagePsiOverflow.java`：三种实际消息与客户端应用。
- `Xplat/src/generated/resources/data/psi/damage_type/psi_overload.json` 与对应六个 minecraft damage_type tags：旧 DamageSource 的语义依据。

本阶段不安装普通 LivingHurtEvent 扣能监听器。现代 NeoForge 的 LivingDamageEvent.Pre / Fabric actuallyHurt 注入发生在减伤后、吸收前；1.7 Forge LivingHurt 更早。把未减伤的 event.ammount 直接输入公式不等价。运行时保留 `damage(properties, amount, sync)` 能力，后续精确 hook 单独验收。盔甲触发、循环施法、Eidos、CAD 时间/记忆/弹仓、HUD 绘制、额外 13 类消息与实际启动验收也仍为后续范围；本计划不为其提供空实现。
