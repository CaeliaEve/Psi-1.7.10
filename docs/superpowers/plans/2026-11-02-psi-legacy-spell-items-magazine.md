# 术式物品与 CAD 弹仓实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [x]`）语法来跟踪进度。

**目标：** 将真实术式保存到普通子弹/存储盘，并通过 CAD 弹仓和原生存档接入现有编译执行器。

**架构：** ItemSpellDrive 复用现有文档codec；ISpellAcceptor.Provider 显式提供绑定栈的普通子弹适配器。ISocketable lookup 为 ICAD 栈创建 LegacyCADMagazine，实时读取容量并保存独立槽位NBT。

**技术栈：** 既定 Forge1.7.10/GTNH、JDK25构建、Java8基础字节码、JUnit5与现有原生Forge fixture。

## 全局约束

- 工程 E:/codex/Psi-1.7.10，分支 port/legacy-foundation；源 E:/codex/Psi-master 与 Angelica 源只读。不 push/merge/release，不删除 workspace/原始证据。
- 用户最新要求“不要写臃肿的回归测试”。复用真实fixture，仅新增约六个行为场景，不引入mock库存、getter套件、文本扫描测试、通用证据框架或大规模变异运行。
- 213个已有测试保留。平台、依赖锁、strict verification、heap/fork、原生hooks、36个既有CAD资源不改。每任务仅聚焦RED/GREEN，阶段结束一次完整测试/build；审查不重复套件。
- 术式使用根键 spell 和既有 SpellDocumentCodec；写入先编码，失败不得损坏已有栈或减少子弹。空读不分配NBT，读写及ItemStack副本隔离。
- 注册 psi:spell_bullet（上限16）与 psi:spell_drive（上限1）；存储盘不是ISpellAcceptor。普通子弹可装弹仓、cost modifier1.0、非CAD-only。
- 弹仓最多12格；容量实时读取SOCKETS，-1或>12按12。使用 bullet0..bullet11 原生ItemStack NBT及 selectedSlot int，选择槽不归一化。缩容保留隐藏栈；底层setter不额外检查弹药类型。
- 不新增尚未可用的cast/predict/loopcast空入口。CAD acceptor/编程冷却、右键施法、Programmer、特殊子弹及活动材质仍为后续范围；不得宣称游戏或Angelica渲染验收。

## 文件与职责

| 文件 | 职责 |
| --- | --- |
| api/spell/ISpellAcceptor.java | 存取契约、Provider和显式lookup |
| common/item/ItemSpellDrive.java | 共享术式NBT、存储盘名称/稀有度/清空 |
| common/item/ItemSpellBullet.java | 普通子弹、拆分编程适配器 |
| common/item/base/ModSpellItems.java、Psi.java | 两物品幂等原生注册及preInit接入 |
| api/cad/ISocketable.java、common/legacy/cad/LegacyCADMagazine.java | 弹仓契约、容量和独立NBT槽 |
| api/cad/ICAD.java、common/item/ItemCAD.java | 更新接口/类能力注释 |
| test/.../PsiSpellItemsTest.java、LegacySpellItemScenarios.java | 三个真实物品行为场景 |
| test/.../PsiCADMagazineTest.java、LegacyCADMagazineScenarios.java | 三个真实弹仓行为场景 |
| LegacyForgeFixtureRuntime.java | 新场景路由，在通用cad路由之前 |
| assets/psi/{textures/items,lang,sounds}、sounds.json | 两静态图标、名称和清空音效 |
| docs/spell-items-magazine-validation.md、progress.md、parity-status.md、README.md | 实际验证与能力边界 |

## Task 1: 术式物品保存与普通子弹编程

**工作目录：** E:/codex/Psi-1.7.10。
**新增：** src/main/java/vazkii/psi/api/spell/ISpellAcceptor.java，
common/item/ItemSpellDrive.java、ItemSpellBullet.java、base/ModSpellItems.java；
src/test/java/vazkii/psi/common/legacy/player/PsiSpellItemsTest.java、
LegacySpellItemScenarios.java。生产java均在 src/main/java/vazkii/psi 下。
**修改：** Psi.java、LegacyForgeFixtureRuntime.java。读取本简报同目录的 global-constraints.md。

- [x] **1. 先写三个场景和无行为API声明。** 读取现有codec、ModCADItem、
LegacyPlayerFixture、Launcher/Runtime及源 ItemSpellDrive、ItemSpellBullet、
ISpellAcceptor、ModSpellItems、LibItemNames。只增加编译所需声明，
暂不注册或保存数据；先记录真实缺失行为assertion，不以编译失败当RED。

```java
// JUnit层只启动已有原生fixture；各场景自身使用真实物品与库存。
@Test void spellItemsKeepIndependentSpellsThroughNativeNbt() throws Throwable {
    LegacyForgeFixtureLauncher.run("spell-items-storage", directory.toFile());
}
@Test void programmingOneBulletConservesTheStackWithEitherInventoryOutcome() throws Throwable {
    LegacyForgeFixtureLauncher.run("spell-items-programming", directory.toFile());
}
@Test void onlySneakingRightClickClearsTheStoredSpell() throws Throwable {
    LegacyForgeFixtureLauncher.run("spell-items-clear", directory.toFile());
}
```

每场景初始化 `new Psi().preInit(event)`，清理原生world文件句柄。
storage：两真实注册ID、默认空读无NBT；固定UUID文档和自定义根键经过
原生ItemStack/CompressedStreamTools往返；修改原文档、读回文档和栈副本
不会改变原栈术式。验证名称/RARE随术式存在变化。非法params方向5使
codec写入失败时原栈完全保留；一个错误类型spell键验证明确拒绝。
勿重测codec整个网格。
programming：从3枚子弹写入一枚，原栈余2且原术式/扩展不变，
新的一枚包含新术式。空余库存与满库存各走真实插入或captureDrops/
原生EntityItem路径，总数均为3；单枚原地保存。失败编码不得减栈。
clear：有/无潜行分别右键两物品；只清除spell，保留扩展NBT，
返回同栈，无术式也能安全右键。以实际库存和NBT断言，不mock音效。

- [x] **2. 运行聚焦RED。** 使用既定构建环境和
`./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*PsiSpellItemsTest'`。
JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2；
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC。
将完整命令、输出和exit保存在本阶段workspace的task-1-red.log与报告，
检查测试XML确实来自这次运行。预期是未注册/无法保存术式的真实断言失败。

- [x] **3. 实现最少完整生产逻辑。** API签名：

```java
public interface ISpellAcceptor {
    interface Provider { ISpellAcceptor getSpellAcceptor(ItemStack stack); }
    static boolean isAcceptor(ItemStack stack);
    static boolean isContainer(ItemStack stack);
    static boolean hasSpell(ItemStack stack);
    static ISpellAcceptor acceptor(ItemStack stack); // 无适配器抛异常
    void setSpell(EntityPlayer player, SpellDocument spell);
    SpellDocument getSpell();
    default boolean containsSpell() { return getSpell() != null; }
    default boolean castableFromSocket() { return false; }
    default double getCostModifier() { return 1.0; }
    default boolean isCADOnlyContainer() { return false; }
}
// 普通子弹实现Provider；绑定适配器委托共享存储。
ItemSpellDrive.setSpell(ItemStack stack, SpellDocument spell);
ItemSpellDrive.getSpell(ItemStack stack);
```

lookup识别非null、count>0且物品实现Provider；不要增加通用注册框架。
setSpell先`SpellDocumentCodec.write(spell)`再取得可写根NBT；
null仅移除spell。getSpell无键返回null，键存在但非compound抛
IllegalArgumentException，compound交给codec读取。
ItemSpellDrive/ItemSpellBullet用原生getItemStackDisplayName、getRarity、
onItemRightClick；bullet显示非空术式名，drive显示默认名及绿色术式名。
共享清空逻辑可使用紧凑包内helper，勿使bullet成为drive的子类。
子弹拆分先`newStack=stack.copy(); newStack.stackSize=1; setSpell(...)`，
成功后原栈减1，真实inventory插入失败调用dropPlayerItemWithRandomChoice。
不捕获并吞掉codec错误，不放入任何cast占位。
ModSpellItems提供`public static final ItemSpellBullet SPELL_BULLET`、
`public static final ItemSpellDrive SPELL_DRIVE`，register幂等，
preInit在CAD注册后接入。
复制源两个普通PNG到旧版textures/items路径，compile_error.ogg到sounds，
添加旧版sounds.json的compile_error定义及en_US/zh_CN两名称。
使用setTextureName，避免common代码直接引用客户端渲染类。
活动图标、工具提示扩展不在本任务宣称实现。

- [x] **4. 格式化并验证GREEN。**
`./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*PsiSpellItemsTest'`。
确认三场景实际执行、0失败；记录task-1-green.log及简短报告。
不跑旧阶段完整审计、变异或全量套件。

- [x] **5. 自审并提交。** 只stage任务文件，
`git commit -m "feat: port spell item storage and bullet programming (task 1)"`。
写task-1-report.md，给出RED/GREEN命令、实际结果、API、源参考、
边界与提交。不修改本计划/控制者账本。随后独立规格/质量审查。

## Task 2: CAD 弹仓与持久化执行链

**工作目录：** E:/codex/Psi-1.7.10。
**新增：** src/main/java/vazkii/psi/api/cad/ISocketable.java、
common/legacy/cad/LegacyCADMagazine.java；
src/test/java/vazkii/psi/common/legacy/player/PsiCADMagazineTest.java、
LegacyCADMagazineScenarios.java。
**修改：** LegacyForgeFixtureRuntime.java、ICAD/ItemCAD能力注释。
使用Task1的ISpellAcceptor、ModSpellItems和ItemSpellDrive公开API。
读取本简报同目录的 global-constraints.md，保持其所有约束。

- [x] **1. 先写三个聚焦原生场景与无行为API声明。**
读取源CADData和ISocketable、现有LegacyCADData/ItemCAD、默认socket JSON
以及BasicSpellPieces/SpellCompiler的真实调用。

```java
@Test void loadedCadExecutesTheStoredBulletWithoutSharingItsMutableState() throws Throwable {
    LegacyForgeFixtureLauncher.run("cad-magazine-round-trip", directory.toFile());
}
@Test void liveSocketCapacityPreservesBulletsHiddenBySmallerComponents() throws Throwable {
    LegacyForgeFixtureLauncher.run("cad-magazine-capacity", directory.toFile());
}
@Test void selectedSlotsAndAdmissionFollowTheLegacyContainerContract() throws Throwable {
    LegacyForgeFixtureLauncher.run("cad-magazine-selection", directory.toFile());
}
```

round-trip：用真实普通子弹保存Debug+Sum+Number1.5/2.5术式并装入CAD，
修改输入bullet和取出bullet不会改变仓内数据；CAD经原生压缩NBT
往返后选择该槽，取术式交给真实default registry编译执行，输出字面
`4.0`。确认其他CAD数据/扩展保留，栈copy不相互影响。
capacity：空CAD读不分配NBT且无可用槽；basic实际容量4、huge12；
在huge槽11存弹，换basic后不可见，写basic槽0后换回huge仍有槽11。
真实CADStatEvent测试容量0、-1、>12及负数的边界，非法写不改NBT。
selection：默认0，保存负/超范围int不归一化、取选中弹为null；
读取手工`bulletN`原生ItemStack NBT及selectedSlot；isItemValid允许
空术式普通子弹、拒绝drive/非容器/不可用槽，CAD-only容器用测试内
真实Provider物品验证。底层setter仍可保存非容器；null清空单槽，
其他槽保留。一个场景内用少数手工字面值，不写枚举压力矩阵。

- [x] **2. 运行聚焦RED。**
`./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*PsiCADMagazineTest'`；
使用JAVA_HOME与JAVA_TOOL_OPTIONS既定值，记录task-2-red.log及exit。
必须因未接入弹仓行为真实assertion失败，不把编译/环境错误当RED。

- [x] **3. 实现绑定栈弹仓。** API签名：

```java
public interface ISocketable {
    int MAX_ASSEMBLER_SLOTS = 12;
    static boolean isSocketable(ItemStack stack);
    static ISocketable socketable(ItemStack stack);
    boolean isSocketSlotAvailable(int slot);
    ItemStack getBulletInSocket(int slot);
    void setBulletInSocket(int slot, ItemStack bullet);
    int getSelectedSlot();
    void setSelectedSlot(int slot);
    int getLastSlot();
    default ItemStack getSelectedBullet() { return getBulletInSocket(getSelectedSlot()); }
    boolean isItemValid(int slot, ItemStack bullet);
}
```

socketable仅识别非空ICAD栈，返回new LegacyCADMagazine(stack)，不合法
抛异常。adapter构造验证非空CAD。容量调用栈物品ICAD.getStatValue
并将-1或>12映射12，其他值保留；末槽capacity-1。
getBullet仅对可用槽读`bullet`+slot compound，先copy该compound再使用
原生loadItemStackFromNBT；空或count<=0返回null，不分配NBT。
1.7原生readFromNBT会直接引用tag，不能仅凭反序列化假定隔离。
setter仅修改可用槽，null/空栈移除该键，非空先writeToNBT到独立compound
再写根键；必须使用`bullet.copy().writeToNBT(new NBTTagCompound())`，
因为原生writeToNBT也直接引用输入栈的tag。保留其他键/隐藏槽，
不自行减少count或校验物品类型。
selectedSlot按int原样存取；合法弹药检查可用槽和
ISpellAcceptor.isContainer，CAD允许CAD-only容器。
不把CAD注册为ISpellAcceptor，不添加未实现的编程冷却。

- [x] **4. 格式化并运行GREEN。**
`./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*PsiCADMagazineTest' --tests '*PsiSpellItemsTest'`。
确认六场景0失败，保存task-2-green.log及简短报告。

- [x] **5. 自审并提交。**
`git commit -m "feat: port CAD bullet sockets and persistent selection (task 2)"`，
仅stage任务文件；报告task-2-report.md给RED/GREEN、源参考、能力边界。
随后独立规格/质量审查；控制者结束时执行一次
`./gradlew.bat --offline --no-daemon --max-workers=1 test --rerun build`，
核对总测试数、实际jar内容/Java8基础类、依赖与资源未误改。
控制者更新README、progress、parity-status和本阶段validation文档，
整体审查后保留分支及workspace，不push/merge/release。

## 阶段验收

- [x] 设计核实发现的潜行清空侧别反馈缺口已修复；复用单个既有场景完成
  RED/GREEN，独立定向复审通过，提交 `5e2f528`。
- [x] 原始弹仓 RED 的异常型失败已如实更正并保留；既有断言顺序修正及
  单场景补充重建完成，独立定向复审通过，不冒充首次合规 TDD。
- [x] 控制者统一执行 219 个测试，零失败/错误/跳过；Checkstyle 锁定依赖
  补缓存后离线 build 成功，没有重复整包测试。实际 JAR、89 个 Java8
  基础类、52 个原生 fixture 类、资源和受保护文件检查通过。
- [x] 本阶段整体代码审查及最终记账。整体审查接受 `5c2d15c..90af8ff`，
  无未解决 Critical/Important；一项既有构建维护 Minor 延期处理。见
  [审查记录](../../reviews/spell-items-magazine-review.md)。保留分支与 workspace。
