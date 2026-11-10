# Programmer 方块与服务端编辑实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务实现，
> 每任务规格/质量审查，最后整体审查；按既有授权持续执行。

**目标：** 将原生 Programmer 存储、物品交互和可信编辑消息接入已有 CAD 施法。

**架构：** BlockContainer/TileEntity 管世界状态，原生 S35 管 tile 快照，
真实物品接受端管编程，窄队列在 SERVER END 应用编辑消息。
运行期 tile UUID 拒绝旧实例消息，网络线程不读世界。

**技术栈：** Forge 1.7.10、固定 GTNH/Angelica 依赖，JDK25→Java8。

## 全局约束

- 工作目录 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`。
  `E:/codex/Psi-master` 与 `E:/codex/ae2/GTNH/Angelica-master` 只读。
  规格 `docs/superpowers/specs/2026-11-10-programmer-server-design.md`；
  源行为以 Psi 110 本地清单为准，完整范围不缩减。
- 用户要求继续直到全部移植完成，子代理使用当前可用的 `gpt-6.1-sol`，
  不使用 `gpt-5.6-sol`，不重复请求路线/持续执行授权。
- 不改 build.gradle.kts、settings.gradle.kts、gradle.properties、
  dependencies.gradle、gradle/、依赖锁/strict verification、heap/fork、
  既有 native hooks 或共享玩家/网络 fixture。
  既有 Runtime 仅增加新场景分派。新增 SERVER 协议必需将
  LegacyEnergyNetworkScenarios 的 SERVER handler 数量断言 0→1；
  CLIENT=3 保留，不删除/弱化原 228 项测试的其它断言。
- `JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2`，
  `JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`。
  保留 `GRADLE_USER_HOME=C:/Users/Caelia/.gradle`，并使用现有官方只读缓存
  `GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches`。
  一次只运行一个 Gradle、一个生产实现者。
- 最多八个新增顶层测试，计划七个。真实缺失行为 AssertionFailedError RED，
  再实现和聚焦 GREEN；不把编译/环境失败当 RED。
  不新增 mock 框架、通用测试框架、文本扫描、变异或组合矩阵。
  RED 后保存日志/新鲜 XML 及本任务源码快照，不覆盖后再重建历史。
- 控制者最终一次 `test --rerun build`，不重跑已归档阶段。
  所有任务证据在 `.superpowers/sdd/2026-11-10-programmer-server/`。
  实现者只 stage 自己文件，不改计划/控制者账本。
- API/common 不直接引用客户端、LWJGL 或 GLSM 类。
  服务端是存储、编辑、锁、物品写入和冷却权威。
  不通过未加载目标 lookup 触发 chunk 生成。
- 不 push/merge/release；不删除证据/二进制/workspace/`.mixin.out/`；
  保留现有分支和专用实现检出。

## 文件职责

| 文件 | 职责 |
| --- | --- |
| common/block/SpellProgrammer.java | 源形状的编辑/存储盘/编译接口 |
| common/block/tile/TileProgrammer.java | 独立术式/玩家锁、NBT、同步、身份与权限校验 |
| common/block/BlockProgrammer.java | 方块 metadata、比较器、放置与真实激活 |
| common/block/base/ModProgrammerBlock.java | 原生方块/ItemBlock/tile 注册 |
| common/legacy/spell/SpellDocument.java | withUuid 深拷贝 |
| Psi.java | preInit 注册和停止时清队列 |
| common/item/ItemSpellDrive.java | 原生 onItemUse 导入/导出 |
| common/item/{ItemCAD,ItemSpellBullet}.java | 潜行交互的原生 onItemUse 编程转发 |
| common/network/message/MessageSpellModified.java | 注册协议载荷和文档验证 |
| common/network/PsiNetwork.java | SERVER discriminator3 handler |
| common/legacy/programmer/ProgrammerEditQueue.java | handler 快照与 SERVER END 应用 |
| LegacyProgrammer{Tile,Interaction,Network}Scenarios.java | 七个真实原生行为场景 |
| Programmer{Tile,Interaction,Network}Test.java | 对应精简顶层 JUnit 启动 |
| LegacyForgeFixtureRuntime.java | programmer-* 场景分派 |
| assets/psi/{textures/blocks,sounds,lang} | 源静态资源、编程声和反馈 |

## Task 1: 原生方块、tile 存储与所有权

读取同目录 global-constraints.md，源
`Xplat/src/main/java/vazkii/psi/common/block/{BlockProgrammer,SpellProgrammer}.java`、
`block/tile/TileProgrammer.java`、`block/base/ModProgrammerBlock.java`；
复用现有 Codec/Compiler/BasicSpellPieces。

- [x] **1. 写三个原生测试和必要无行为声明。**
  `test/.../legacy/player/ProgrammerTileTest.java` 与
  `LegacyProgrammerTileScenarios.java`，Runtime 分派 `programmer-tile-*`。
  先断言真实 preInit 注册存在，再取 block/tile，防止 lookup 异常冒充 RED。

```java
@Test void registeredTilePersistsSpellLockAndComparatorState() throws Throwable;
@Test void tileOwnershipAndInteractionChecksProtectEdits() throws Throwable;
@Test void nativeTilePacketsCopyStateAndInvalidateOldInstances() throws Throwable;
```

  使用真实 WorldServer/EntityPlayerMP，`world.setBlock` 实际注册方块，
  不 new 假世界。Debug+Number `4` 的可编译文档、未知 piece、空文档
  分别给出 comparator2/1/0；启用切换保留 facing5。
  原生 `TileEntity.createAndLoadEntity` NBT 重载保留术式/锁/扩展，
  输入/返回文档/返回包修改不影响 tile。放置四个 yaw 字面结果2/5/3/4。
  playerLock 测 owner/另一个真实玩家；空tile驱动导入取得锁、已启用锁拒绝，
  空锁编辑允许。距中心正好8允许、8.01拒绝；死、异world、client和
  被替换tile拒绝写。无效方向6文档不得改变术式/锁/NBT。
  原生 S35 经真实 PacketBuffer 或独立packet NBT往返，修改旧包不改源；
  重新实例化的 tile 有不同 editId，普通存档不含旧 editId，
  `onDataPacket` 的受控 client 接收同一服务器 editId。
  未启动客户端，明确记录受控逻辑侧。

- [x] **2. RED。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerTileTest'
```

  保存 `task-1-red.log`、新鲜 XML 与实际 RED 源快照；应是注册缺失的
  AssertionFailedError，而非类/环境异常。若环境错，保留并单独修正后再 RED。

- [x] **3. 实现真实 tile 与注册。**

```java
public interface SpellProgrammer {
    void setSpellFromEditor(EntityPlayer player, SpellDocument spell);
    boolean canCompile(EntityPlayer player);
    SpellDocument getSpellForDrive();
    boolean setSpellFromDrive(EntityPlayer player, SpellDocument spell);
}
// TileProgrammer extends TileEntity implements SpellProgrammer
public boolean isEnabled();
public String getPlayerLock();
public UUID getEditId();
public boolean canPlayerInteract(EntityPlayer player);
public boolean beginEditing(EntityPlayer player);
// native readFromNBT/writeToNBT/getDescriptionPacket/onDataPacket
```

  tile 私有 spell/playerLock，完整 Codec 写后读验证再提交独立副本；
  成功后 markDirty、保留朝向更新 bit8、通知比较器和 block update。
  原生 S35 包含运行期 `editIdMost/editIdLeast` 两long，仅同步包写入；
  常规存档不保存。`onDataPacket` 先验证全部载荷后一次应用；
  readFromNBT 不改变实例自己的 editId。getSpellForDrive 返回独立副本。
  canPlayerInteract 检查同world/活玩家/距离/已加载当前tile身份；
  写入口额外拒绝逻辑客户端。无锁editor写不隐式取得锁，
  drive/beginEditing 的取得规则严格按规格。
  BlockContainer 原生 facing/active metadata，compilation 已知异常只返回false，
  默认原生渲染/静态入口不冒充多元素模型。ItemBlock uncommon。
  GameRegistry 在真实 preInit active psi container 下注册 programmer 并防重复，
  实际断言 findBlock/findItem 的 psi namespace；不依赖旧版忽略参数的
  显式 modId 重载。tile id 使用字面 psi:programmer。
  拷贝源 programmer_bottom.png 到旧版 textures/blocks 路径作为静态入口，
  加 en_US/zh_CN 方块名；不引入空 GUI 或客户端类型。

- [x] **4. 聚焦 GREEN、自审、提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerTileTest' --tests '*PsiCADCastingTest'
```

  保存 task-1-green.log/新鲜 XML；`git diff --check` 后仅提交任务文件：
  `feat: add native Programmer block and spell storage (task 1)`。
  task-1-report.md 写命令/exit/实际数量/源hash/源码RED快照/边界，
  不粘贴全部日志。独立任务审查后才进入 Task2。

## Task 2: 方块编程与存储盘实际交互

读取同目录 global-constraints.md，源 BlockProgrammer.setSpell、
ItemCAD.useOn 和 ItemSpellDrive.useOn。前序提供真实tile的copy/validation/identity。
本任务两个场景，无编辑网络或 GUI。

- [x] **1. 先写测试和无行为 API 声明。**
  `ProgrammerInteractionTest.java`、`LegacyProgrammerInteractionScenarios.java`，
  Runtime 分派 `programmer-interaction-*`。

```java
@Test void blockProgramsRealBulletsAndSelectedCadWithFreshIdentity() throws Throwable;
@Test void drivesImportExportAndHonorTheProgrammerLock() throws Throwable;
```

  实际 tile 的 Debug+Number4文档，经真实
  player.theItemInWorldManager.activateBlockOrUseItem 写入手持
  两发普通子弹，原栈减一、库存得到一个已编程bullet；新uuid且扩展不丢。
  同一路径潜行普通bullet也能编程；潜行手持真实CAD选中槽2被更新、
  槽0不变、十tick冷却，证明原生跳过block activation仍能进入物品入口；
  未潜行CAD不编程而准备编辑。未知piece编译失败时物品不变、
  播compile_error；client只消费不写/不播；成功服务器bullet_create。
  保留源方块中心音效；使用真实 WorldManager 与玩家列表将原生
  `playSoundEffect` 接至既有 transport 的 S29 声音包，不改共享fixture，
  并在finally撤销本场景的监听与列表成员。核对声音名、中心坐标、
  volume0.5F和pitch编码63，不新增通用sound spy。
  drive经真实ItemInWorldManager，block激活先返回false且不取得编辑锁，
  再由真实onItemUse处理：
  空盘导出可编译文档且uuid不变，非空盘导入结构有效未知piece也可；
  其他owner且enabled拒绝并红色翻译，空tile可被新owner取得。
  读写后的盘/tile文档互不共享。保留已有空中潜行清空测试。

- [x] **2. RED。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerInteractionTest'
```

  保存 task-2-red.log/新鲜XML/任务RED源码；应为实际编程与onItemUse缺失断言。

- [x] **3. 实现。**

```java
// SpellDocument: preserve every root/entry/piece extension while replacing UUID.
public SpellDocument withUuid(UUID uuid);
// TileProgrammer: actual void acceptor callback, then source-document UUID commit.
public boolean program(EntityPlayer player, ISpellAcceptor acceptor);
// Native BlockProgrammer.onBlockActivated and
// ItemCAD/ItemSpellBullet/ItemSpellDrive.onItemUse overrides.
```

  BlockProgrammer 在实际已加载tile和player有效后，给手持ItemSpellDrive
  返回false以允许原生物品调用；接受端满足sneak规则才编程。
  tile.program 先编译、复制换UUID，再实际acceptor.setSpell，
  回调正常返回后更新tile副本并同步；不将void正常返回推断为选中CAD弹药已接受，
  不新增接受结果接口，禁止直接写bullet/cad根NBT。
  ItemCAD与普通ItemSpellBullet的onItemUse转发同一Programmer入口，
  使潜行时不依赖block activation；非Programmer返回false，不增全局事件hook。
  需要编程却编译失败，播放错误并消费；其他激活仅beginEditing，
  当前无GUI，文档不声称打开了屏幕。
  对MP交互后发送当前真实S35快照，包括只读访问者的现有锁；
  通过现有原生transport验证直接S35，明确与未接通登录watcher的广播证据边界，
  不增加一个自定义tile同步协议。
  源bullet_create.ogg逐字复制并加入legacy sounds.json；
  方块成功/盘成功server播放0.5F/1F，失败遵循源反馈。
  drive onItemUse先完整验证和权限判断，只有server改盘/tile，
  client返回消费结果不改数据。非programmer返回false。
  增加en_US/zh_CN not_your_programmer源翻译；
  保留前序CAD最终修复的nan可读反馈，不增getter/常量测试。

- [x] **4. 聚焦 GREEN、自审、提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerInteractionTest' --tests '*ProgrammerTileTest' --tests '*PsiCADProgrammingTest' --tests '*PsiSpellItemsTest'
```

  保存实际日志/XML，提交
  `feat: connect Programmer bullet and drive interactions (task 2)`；
  task-2-report.md记录所有真实行为、源hash及仍无GUI/游戏验收。

## Task 3: 原生服务器编辑消息与 END 队列

读取同目录 global-constraints.md，源 MessageSpellModified，
已接受的 TileProgrammer editId/权限入口、原生PsiNetwork handler风格。
两个原生场景，不把队列改为通用执行框架。

- [x] **1. 写测试和无行为声明。**
  `ProgrammerNetworkTest.java`、`LegacyProgrammerNetworkScenarios.java`，
  Runtime 分派 `programmer-network-*`。

```java
@Test void registeredEditPacketAppliesOnlyOnServerEndTick() throws Throwable;
@Test void staleOrInvalidEditsCannotMutateProgrammerState() throws Throwable;
```

  使用真实已注册Forge codec双向编码、实际MessageContext/NetHandlerPlayServer，
  worker调用真实handler后tile不变，SERVER START仍不变，END后文档变为
  Debug+Number7、扩展不丢、锁/metadata/原生tile同步正确；改源document
  或解码实例复用不改队列快照。断言discriminator3与全部字面字段。
  同第二场景少量顺序分支核对：当前锁不再授权、当前移出范围、维度不符、
  死亡/断线、tile替换editId不同、未加载目标拒绝，不做组合矩阵。
  非法方向6与截断NBT的decoder抛明确异常、无旧payload残留；
  serverStopped清掉既有请求，再END无旧写入。
  此处与既有228项外的新增总数为7，不增加独立安全测试框架。
  既有LegacyEnergyNetworkScenarios的SERVER handler数量预期0→1，
  不改CLIENT=3或transport；新场景验证新handler类型与discriminator3。

- [x] **2. RED。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerNetworkTest'
```

  先断言注册/实际END写入后再读取内容。保存任务RED日志/XML/源码。

- [x] **3. 实现协议和权威处理。**

```java
// implements IMessage; plus required public no-argument native decoder constructor.
public MessageSpellModified(int dimension, int x, int y, int z,
    UUID editId, SpellDocument spell);
public MessageSpellModified snapshot();
public int dimension();
public int x();
public int y();
public int z();
public UUID editId();
public SpellDocument spell();
// ProgrammerEditQueue:
public static void register();
public static void enqueue(NetHandlerPlayServer connection, MessageSpellModified message);
public static void clear();
// @SubscribeEvent public void tick(TickEvent.ServerTickEvent event);
```

  wire依次int dimension/x/y/z、long editIdMost/Least、ByteBufUtils tag；
  构造/snapshot先真实write→read验证，decoder先清载荷再read并验证。
  toBytes/getters对无效载荷抛明确异常；不返回陈旧document。
  handler仅snapshot+排队，不读tile/world。ConcurrentLinkedQueue放原始handler、
  player和消息，服务器END才实际读取世界；START不执行。
  拒绝handler与playerNetServerHandler身份不一致或已关闭、dead、
  dimension不符、x/z不在[-30000000,30000000)或y不在0..255、chunk未加载、
  非TileProgrammer/editId不符，最后调用tile权限/锁入口。
  editId来自原生tile同步，旧实例请求无法匹配新实例。
  PsiNetwork注册Side.SERVER3，Psi.preInit注册queue bus，
  Psi的FMLServerStoppedEvent仅清队列，不改既有能源sync。
  上述权限检查判断END应用时状态，不额外记录owner/距离/维度的历史变化。

- [x] **4. 聚焦 GREEN、自审、提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerNetworkTest' --tests '*ProgrammerInteractionTest' --tests '*ProgrammerTileTest' --tests '*PsiEnergyNetworkTest'
```

  保存task-3-green.log/实际新鲜XML，提交
  `feat: apply Programmer edits on the server thread (task 3)`；
  task-3-report.md明确只有原生fixture而非启动游戏/多人验收。

## 最终验收与持续完整目标

- [x] 每任务独立规格/质量审查通过，无未解决Critical/Important。
- [x] 控制者一次离线
  `./gradlew.bat --offline --no-daemon --max-workers=1 test --rerun build`；
  按实际新鲜XML核对原228项/35 suites保留，预期235项/38 suites。
- [x] 核对实际JAR/Java8/注册类/两语言/声音/纹理源hash和受保护文件，
  归档原始失败尝试/RED/GREEN/完整验收，不重跑旧阶段。
- [x] 更新README、progress、parity、programmer-server-validation，
  整体审查并归档简明review，保留分支/workspace。
  2026-11-11 独立整体审查接受固定
  `660494e85f5a9017d6a19f2ec4e032fd217eb535..c0045ec6d7225882e63e996fb87f2761bb346be2`，
  无 Critical/Important；当前消息计数文档 Minor 已修正为 4/16，
  继承 JDT/Spotless 输出及 Netty heap-buffer fallback INFO 两类 Minor 延期保留。
  简明记录见 `docs/reviews/programmer-server-review.md`。
  此次文档收尾未重跑测试/构建，235/38 与 JAR hash 沿用 `7968d49`
  控制者真实验收记录；GUI/game/watcher/Angelica 等边界仍未验收。
- [ ] 继续完整Programmer GUI、交互和Angelica渲染、配方、全部组件/玩法；
  不能以本段server能力完成作为全目标完成。
