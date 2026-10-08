## 任务 3：真实网络、客户端线程与 FML 接入

**创建：** 文件职责节的网络、proxy、client inbox、gameplay、energy view 及网络测试场景。
**修改：** Psi.preInit、properties.energyView、runtime.tick 的 view tracking、fixture 路由；必要的 bytecode side check 扩展既有测试，不改工具链依赖。更新 src/main/resources/mcmod.info 的 description 为 `Independent Forge 1.7.10 backport of Psi. Partial implementation with CAD components and synchronized player energy; full gameplay port in progress.`，去除已经过时的 gameplay is not implemented 说明。此可逆文字修正无需专门测试，但沿用既有元数据验证。

- [ ] 编写真实 SimpleNetworkWrapper 注册/编解码场景。频道 `psi`，discriminator0 full/1 deduction/2 overflow，均 Side.CLIENT；使用注册的 actual encoder/decoder 或 actual FMLIndexedMessageToMessageCodec + EmbeddedChannel 验证 discriminator/payload/decoded message，不只分别直接 fromBytes/toBytes。字段：full NBT 独立快照；deduction INT prev/current/cd + boolean shatter；overflow boolean。decode 用新 public noarg message，packet 数据独立于 source/state 后续变更。
- [ ] 网络 roundtrip 字面量：full available=321/cd7/overflowtrue/customData addon8/unknown anchor extension 保留；deduction prev321/current-9/cd4/shattertrue 和 false；overflowtrue/false。ByteBuf 编码/解码边界真实读取，所有 buffer 释放。畸形截断不得悄悄生成可应用消息。
- [ ] 实际 message 客户端应用：full 应用前 last=当前77，再读 state321；deduction current30/cd4 前 state77 → last77/current30/deductTicktrue，addDeduction(previous100,70,20,shattertrue)；prev-current negative/overflow arithmetic、zero/clamp 依源规则。overflowfalse 只改标记。tick 有 deductTick 时仅清 flag，下一 tick 更新 last；deductions 20 ticks 失效，源次 tick 清理顺序保留。
- [ ] 客户端线程队列测试：工作线程 enqueue decoded messages，state 在 drain 前保持77，游戏线程 drain 后321；同一连接 FIFO 保持 full→overflow→deduction；断开后 pending 清空，旧 connection identity 无法覆盖新连接数据，空 player/空 connection 不应用；同连接初始 full 包必须保留直到 player 可用，不能因世界尚未建立而丢失首次登录同步。测试运行队列生产算法与实际 messages/properties，不建立只有测试才调用的生产 reset 方法。
- [ ] FML 与 Forge bus 真实场景：preInit 连续两次不重复 tick/网络注册；START 不恢复，END 一次25；PlayerLoggedInEvent/PlayerRespawnEvent/PlayerChangedDimensionEvent 发送 full state。尽量使用真实 EntityPlayerMP+FML codec 通道获取 outbound payload，而非断言 spy call。不能创建只有测试使用的生产 setter/transport reset。
- [ ] 新 `PsiNetwork` 构建真实 wrapper，注册 message handlers。`NetworkPlayerPsiSync` 将运行时发送转换为 actual packets，server only；客户端 handler 只通过 SidedProxy 入队并返回 null。所有 packets immutable payload snapshots，decode 不共享 NBT。
- [ ] ClientProxy 注册客户端 tick 与连接生命周期监听器；queue 绑定接收的 context.netHandler 身份，drain 将其与 Minecraft.getMinecraft().getNetHandler() 比较，应用给当前 thePlayer。ClientTick.START drain，PlayerTick.END 恢复，连接变化清空旧任务。CommonProxy 接收包误侧明确抛出异常。按 Forge 支持的 @SidedProxy 注入，不在 common static initializer 引用 Minecraft 类。
- [ ] PsiPlayerGameplay 幂等注册到 FML bus；PlayerTick.END 调真实运行时，login/respawn/dimension full sync 对 EntityPlayerMP 发包。普通 hurt hook 不注册（范围节已解释），不把未完成盔甲/loopcast/Eidos 设置空 listener。
- [ ] `PsiPlayerEnergyView` 实现源 last/deductTick 与 Deduction 消费规则；不进入 PlayerPsiState NBT。tick 进入能量段前追踪 last，退出后更新 deductions。
- [ ] targeted assertion RED/GREEN → format → full test/build；CommonProxy+entry 用拒绝 client 的 loader 验证；JAR 全部 base major52，common/entry API 无 client/LWJGL/GLSM 直接符号。最终独立 clean 与 build：先单独 spotlessApply clean，再确认 production/downgrade 不存在，然后 test --rerun build。记录继承告警，不声称 warning-free。提交。

```powershell
./gradlew.bat test --tests '*PsiEnergyNetworkTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat spotlessApply clean --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src
git commit -m "feat: synchronize player energy through Forge networking"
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


### 网络平台裁定与前序环境

前序已在 build.gradle.kts 设置 forkEvery=1，原因有 task-2-diagnosis/heap-roots.txt 的原生日志JVM hook保留根证据；保持这一测试类隔离和128m heap。Native MP/WorldServer helper为 LegacyEnergyServerFixture，chunk disk边界内存化、固定spawn、保留原生attackEntityFrom，复用其已验收环境。SimpleNetworkWrapper 注册handler时用handler.getClass().getName()作为pipeline name，同一Handler class注册三次会重名；每类message必须有独立handler类或等效不重名的真实注册。IMessage.fromBytes是解码生命周期，成型payload/入队snapshot不得与原state/NBT或可再解码的对象共享可变引用，适配这一接口时可增加小型common message契约，不能为了字面final字段破坏真实Forge decoder。首次login full packet同连接等待player可用；断线旧connection消息不得污染新连接。
