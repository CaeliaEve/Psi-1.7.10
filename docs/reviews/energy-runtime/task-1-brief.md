## 任务 1：唯一 CAD 查询与扣能阶段边界

**创建：** api/PsiAPI.java、PsiCADSelectionTest、LegacyEnergySelectionScenarios。
**修改：** PsiEnergyDeduction.java、PsiEnergyDeductionTest、LegacyForgeFixtureRuntime 路由。

- [ ] 编写选择 fixture。复用当前真实 world/player/preInit；分别放 CAD 到 mainInventory 与 armorInventory（全库存扫描），另一个 ordinary Item 与 null/count0/negative count CAD 不计数。唯一 CAD 返回 assertSame 实际 stack 和对应 slot；两个 CAD 返回 null/-1；null player 返回 null/-1。读取不得修改 NBT 或数量，不依据仅主手判断。

```java
player.inventory.mainInventory[17] = cad;
assertSame(cad, PsiAPI.getPlayerCAD(player));
assertEquals(17, PsiAPI.getPlayerCADSlot(player));
player.inventory.armorInventory[0] = second;
assertNull(PsiAPI.getPlayerCAD(player));
assertEquals(-1, PsiAPI.getPlayerCADSlot(player));
```

- [ ] 先写 package 同域 prepare assertion 测试；无行为 skeleton 后得到真实 RED。damage 前：player=20,amount=100,cd=7,stored=10,consume 实际按 requested80 支付10→remaining70；期望 player0/cd7、overflowDamage0.56F、result.becameOverflowed=true、**state.overflowed=false**。初始 overflow=true 仍保持 true；shatter 不伤害不置标记。旧 public deduct 同参数仍置 true。

```java
PlayerPsiState state = new PlayerPsiState();
state.availablePsi(20);
PsiEnergyDeduction.Result beforeHurt = PsiEnergyDeduction.prepare(state, 100, 7, 10, n -> n - 10, false, false);
assertEquals(0, state.availablePsi());
assertEquals(7, state.regenCooldown());
assertFalse(state.overflowed());
assertEquals(0.56F, beforeHurt.overflowDamage());
assertTrue(beforeHurt.becameOverflowed());
```

- [ ] 运行 targeted RED 保存证据：

```powershell
./gradlew.bat test --tests '*PsiCADSelectionTest' --tests '*PsiEnergyDeductionTest' --rerun --offline --no-daemon --max-workers=1
```

- [ ] 实现选择扫描；两入口共享唯一槽位逻辑。抽出 prepare 保持原算术、battery callback 时机与 Result，public deduct 调 prepare 后在本次 overload 分支置 overflow。不改旧测试以迎合新实现。
- [ ] targeted GREEN → spotlessApply → full test/build。确认前序 154 tests 保留；提交代码/测试，完整 task-1-report.md，含 fresh fixture 来源与 RED/GREEN。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src
git commit -m "feat: preserve unique CAD selection and pre-hurt energy phase"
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
