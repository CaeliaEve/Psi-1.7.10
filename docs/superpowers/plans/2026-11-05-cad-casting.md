# CAD 费用、施法与编程实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务实现，
> 每任务规格与质量审查，最后阶段整体审查；持续推进，不重复请求既有授权。

**目标：** 将已有普通子弹、编译器和能量接入 CAD 服务端右键施法，
并补齐 CAD 接受编程与十 tick 冷却。

**架构：** 扩展已有元数据，ItemCAD 费用 helper 保留源分支。
common 施法协调器处理准入/事件/费用，容器执行接口负责具体子弹。
CAD 编程使用栈绑定适配器和玩家瞬时冷却。

**技术栈：** Forge 1.7.10、已锁定 GTNH/Angelica、JDK25→Java8。

## 全局约束

- 工作目录 E:/codex/Psi-1.7.10，分支 port/legacy-foundation；阶段基线 daf5739。
  E:/codex/Psi-master 和 E:/codex/ae2/GTNH/Angelica-master 只读。
- 规格 docs/superpowers/specs/2026-11-05-cad-casting-design.md；
  以 Psi 110 本地源码的实际行为为依据，完整移植范围不缩减。
- 不改 build.gradle.kts、settings.gradle.kts、gradle.properties、
  dependencies.gradle、gradle/、锁、strict verification、heap/fork 和既有原生 hooks。
  不删改既有测试断言，不删除证据/二进制/.mixin.out/。
- 不 push/merge/release；保留当前分支和 workspace。
- JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2；
  JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC。
- 聚焦 RED/GREEN，控制者最后仅一次 test --rerun build；不重跑已归档阶段审计。
  本段最多十个新增顶层测试；复用真实 Forge/NBT/玩家/库存，禁用文本扫描、
  通用 mock 框架、变异矩阵及为 getter/常量逐项增设测试。
- 先写测试与仅供编译的无行为声明，执行缺失行为的 AssertionFailedError，
  再实现；不能将编译失败、环境错误或未捕获异常冒充 RED。
- 所有任务日志/报告放 .superpowers/sdd/2026-11-05-cad-casting/；
  每任务只 stage 自己的文件并提交，不修改本计划或控制者账本。
- API/common 不能直接引用客户端类。服务端是施法、扣能与编程权威。

## 文件职责

| 文件 | 职责 |
| --- | --- |
| api/spell/EnumSpellStat.java、common/spell/SpellMetadata.java | 源统计、倍率、flag 和 CAD 比较 |
| common/item/ItemCAD.java | 费用 helper、右键与 acceptor 接线 |
| common/spell/SpellContext.java | 每次施法编译与执行输入、安全错误反馈 |
| common/legacy/spell/LegacySpellCasting.java | 服务端准入、事件、费用、容器分派 |
| api/spell/{PreSpellCastEvent,SpellCastEvent,ISpellAcceptor}.java | Forge 事件及容器 API |
| common/item/ItemSpellBullet.java | 普通子弹真实执行 |
| common/legacy/cad/LegacyCADSpellAcceptor.java | 当前弹仓子弹编程 |
| common/legacy/player/{PsiPlayerProperties,PsiPlayerGameplay}.java | 瞬时编程冷却与 END tick |
| test/.../SpellMetadataScalingTest.java | 倍率与整数溢出行为 |
| test/.../player/{PsiCADCostTest,LegacyCADCostScenarios}.java | 真实 CAD 属性与费用 |
| test/.../player/{PsiCADCastingTest,LegacyCADCastingScenarios}.java | 服务端施法真实链路 |
| test/.../player/{PsiCADProgrammingTest,LegacyCADProgrammingScenarios}.java | 编程及冷却 |
| LegacyForgeFixtureRuntime.java | 新场景分派置于通用 cad-* 分派前 |
| assets/psi/{sounds.json,sounds/cad_shoot.ogg,lang/*.lang} | 源声音、反馈翻译 |

## Task 1: 元数据倍率、CAD 准入与实际费用

工作目录及全局约束如上。读取现有 SpellMetadata/SpellCompiler、
源 api/spell/SpellMetadata.java、EnumSpellStat.java 与源 ItemCAD.getRealCost。
本任务最多五个新测试：两个普通元数据测试、三个以内真实 CAD 场景。

- [x] **1. 先写测试和必要 API 声明。** 在
  src/test/java/vazkii/psi/common/spell/SpellMetadataScalingTest.java
  和 common/legacy/player/PsiCADCostTest.java、LegacyCADCostScenarios.java
  定义行为，fixture Runtime 新 cost 路由放通用 cad 路由之前。

```java
@Test void scaledStatsKeepRawAdditionAndCheckedOverflow() { /* literal expectations below */ }
@Test void scaledBandwidthRetainsTheActualOccupiedGrid() { /* real SpellDocument */ }
// Native launcher scenarios: cad-cost-limits, cad-cost-efficiency.
```

实际测试体需直接调用真实 API：COMPLEXITY 原值3、倍率0.5时 getStat=1，
再加1得到2；再 compound2/add0.25 得1.25倍率，结果5（原值4*1.25），
注意按实际顺序手工推导，不复用被测公式求期望。
独立 stats 的原始 Integer.MAX_VALUE +1 必须抛既有 statoverflow，
倍率不能先作用于整数加法。带离散两点的真实网格验证 bandwidth
仍由占用范围设定，倍率只在读取/比较处应用。
原始3*0.5=1.5 的 getStat=1 但 CAD 限制1必须拒绝；限制2允许。
四个有 target 的 stat 都参与比较，COST 即使极大也不参加；
真实 CADStatEvent 的 -1 无限/较小有限值必须实际改变准入。
费用字面值：100/150%截断66；自定义真实 Provider 的倍率0.75得50；
EFFICIENCY=0返回100且不乘0.75；-1返回-1；无 CAD 返回100。
Native 场景使用实际 preInit、CAD 物品、真实 Forge stat 事件，
不构造假的 ICAD/库存；Provider 测试物品可用作 API 扩展契约。

- [x] **2. 执行 RED。** 命令
  `./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*SpellMetadataScalingTest' --tests '*PsiCADCostTest'`。
  保存 task-1-red.log 和新鲜 XML 的结果，确认真实断言缺失行为。

- [x] **3. 实现。** 新建 src/main/java/vazkii/psi/api/spell/EnumSpellStat.java，
  五项按源 target/name/desc。扩展 common/spell/SpellMetadata.java：

```java
public void addStat(EnumSpellStat stat, int value);
public void setStat(EnumSpellStat stat, int value);
public int getStat(EnumSpellStat stat);
public void compoundStatMultiplier(EnumSpellStat stat, double value);
public void addStatMultiplier(EnumSpellStat stat, double value);
public void setStatMultiplier(EnumSpellStat stat, double value);
public double getStatMultiplier(EnumSpellStat stat);
public Set<EnumSpellStat> getStatSet();
public void setFlag(String flag, boolean value);
public boolean getFlag(String flag);
public boolean errorsSuppressed;
public boolean evaluateAgainst(ItemStack cad);
public static int ItemCAD.getRealCost(ItemStack cad, ItemStack bullet, int cost);
```

  使用同一份 raw stats 和 double multiplier map；保留全部已有简便方法，
  不复制统计状态。add 使用 Math.addExact 原始整数；setBandwidth 覆盖原始
  BANDWIDTH。evaluate 使用 `(int)Math.ceil(raw * multiplier)`，
  比较 COMPLEXITY/POTENCY/PROJECTION/BANDWIDTH；-1无限，COST无 target。
  getRealCost 严格保留效率 -1/0/普通分支和 bullet modifier 条件。
  原行为失败用既有异常，不在此任务修改编译器算法。

- [x] **4. GREEN、自审与提交。** 运行 spotlessApply 和同一聚焦测试，
  验证新鲜 XML，保存 task-1-green.log；仅提交上述任务文件。
  `feat: port spell metadata scaling and CAD casting costs (task 1)`。
  写 task-1-report.md，给出源参考、真实 RED/GREEN 命令/输出/exit、
  测试数、提交、文件与疑虑；后续独立任务审查，不跑全套 build。
  实际提交 `dd7221a`，4 项真实断言 RED → 4 项 GREEN；
  独立任务审查通过，无 Critical/Important，既有输出维护 Minor 留存账本。

## Task 2: 普通子弹服务端施法与可取消事件

读取同目录 global-constraints.md；使用 Task1 的 metadata.evaluateAgainst、
ItemCAD.getRealCost。参考源 ItemCAD.cast/use、PreSpellCastEvent、
SpellCastEvent、ItemSpellBullet.castSpell、SpellContext 和 SpellCache。
本任务新增三个 native 顶层场景，复用原生 MP/网络 fixture；
不改 Task1 测试或玩家 fixture 通用边界。

- [x] **1. 写三场景和必要 API 声明。**
  新增 test/.../player/PsiCADCastingTest.java、LegacyCADCastingScenarios.java，
  Runtime 分派 cad-casting-* 放通用 cad 分派前。

```java
@Test void rightClickExecutesTheSelectedSpellAfterServerPayment() throws Throwable;
@Test void deniedOrCanceledCastsHaveNoPaymentOrExecution() throws Throwable;
@Test void runtimeErrorsKeepPaymentAndRespectSuppression() throws Throwable;
```

  真实 preInit 与玩家。普通子弹的 Debug + selector_caster_energy 文档，
  当前能量1000；Pre 事件把费用设125、cd40、sound0；
  右键后真实聊天输出875.0，IEEP=875、regenCd=40，后事件看到这些状态；
  弹仓/选择/子弹数量不变，事件只发一次。复用现有原生 MP transport
  验证 owner 扣能包，邻近玩家不收到（如已有完整 transport 覆盖则只核对 owner）。
  取消事件同时断言能量/冷却/NBT/聊天执行/后事件无变化；
  同场景用少数字面分支核对多CAD、client isRemote、overflow、
  无能量、空弹仓、弱CAD、FakePlayer/非法名称，不做组合矩阵。
  费用事件可换 spell/context；同一场景核对最终执行的替换术式。
  一份有效可编译但除零的 vector_divide 文档使执行期错误反馈，
  已付费用保留、后事件按源仍发出；errorsSuppressed 阻止错误聊天。
  编译无效文档安全拒绝，不扣能。给客户端场景记录“仅受控逻辑侧”。

- [x] **2. RED。**
  `./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*PsiCADCastingTest'`
  保存 task-2-red.log，必须真实 AssertionFailedError，不能以编译/环境错误代替。

- [x] **3. 实现协调器、上下文与真实分派。**

```java
// common/spell/SpellContext: mutable cast session, no global spell cache.
public EntityPlayer caster;
public Entity focalPoint;
public int loopcastIndex;
public CompiledSpell cspell;
public SpellContext setPlayer(EntityPlayer player);
public SpellContext setSpell(SpellDocument spell); // compile default registry, invalid => cspell=null
public SpellContext setCompiledSpell(CompiledSpell spell);
public boolean isValid();
public boolean shouldSuppressErrors();
public void safeExecute(); // server only, real execute, player chat, known runtime exception handling
// ISpellAcceptor default source extension:
default ArrayList<Entity> castSpell(SpellContext context) { return null; }
// ItemSpellBullet delegates stack-bound adapter to its actual item implementation.
public ArrayList<Entity> castSpell(ItemStack stack, SpellContext context);
// ItemCAD static entry delegates to LegacySpellCasting:
public static Optional<ArrayList<Entity>> cast(
    World world, EntityPlayer player, PsiPlayerProperties data, ItemStack bullet,
    ItemStack cad, int cooldown, int particles, float sound,
    Consumer<SpellContext> configure);
// Same overload with final int reservoir.
public static boolean isTruePlayer(Entity entity);
```

  PreSpellCastEvent extends Forge @Cancelable Event，签名按源字段，用
  SpellDocument/本段 SpellContext/PsiPlayerProperties 替代现代类型；
  完整 getters/setters，默认 cancellationMessage=psimisc.canceled_spell；
  setSpell 同步重编译 event.context。SpellCastEvent 为不可取消后事件，
  保留 source public final spell/context/player/playerData/cad/bullet。
  LegacySpellCasting 按规格顺序处理；source cost-reservoir 后 Math.max0，
  只在 cost>0 调用 PsiEnergyRuntime.deduct(data,cost,cd,true,false,false,
  NetworkPlayerPsiSync.INSTANCE)。取消红色翻译反馈，弱CAD为psimisc.weak_cad。
  known SpellCompilationException => cspell=null；不吞其他未知运行异常。
  safeExecute 捕获 SpellRuntimeException 并红色翻译 getMessage，除非抑制；
  Debug 使用真实 addChatMessage(ChatComponentText)，标签颜色保持后续待验边界。
  普通子弹返回实际空 ArrayList（源没有产生实体）；不添加其他子弹占位。
  fake 判定 Forge FakePlayer 或名称匹配 `^\\[.*]|ComputerCraft$`。
  ItemCAD.onItemRightClick identity 比较 PsiAPI.getPlayerCAD，返回同栈，
  多CAD键psimisc.multiple_cads；选中弹取真实 ISocketable。
  拷贝源 cad_shoot.ogg、增加旧版 sounds.json 与 en_US/zh_CN 反馈翻译；
  仅 server且cost非零/sound正播放，当前不伪造粒子实现。

- [x] **4. GREEN、自审与提交。** spotlessApply 后运行 PsiCADCastingTest、
  PsiCADCostTest、SpellMetadataScalingTest 聚焦集合，保存 task-2-green.log。
  `feat: connect authoritative CAD casting and spell events (task 2)`。
  写 task-2-report.md，明确无预测/游戏启动/Angelica 实机验收，
  引用原始日志与新鲜 XML；等待独立任务审查，不跑全套。
  实际提交 `4754588`，3 项真实断言 RED → 7 项聚焦 GREEN；
  独立任务规格及质量审查通过，无 Critical/Important。

## Task 3: CAD 当前子弹编程与十 tick 冷却

读取同目录 global-constraints.md；参考源 CADData.setSpell 和
requiresSneakForSpellSet、ItemCAD use 的 cooldown 平台门控。
本任务新增两个 native 场景，无 GUI/方块/网络协议扩展。

- [x] **1. 写测试和必要声明。** 新增 test/.../player/PsiCADProgrammingTest.java、
  LegacyCADProgrammingScenarios.java；Runtime 分派 cad-programming-*。

```java
@Test void programmingTargetsTheSelectedBulletAndPreservesOtherCadData() throws Throwable;
@Test void onlyTenEndTicksReleaseTheProgrammingCastCooldown() throws Throwable;
```

  真实 CAD+basesocket，槽0/2不同术式；选2，经
  ISpellAcceptor.acceptor(cad).setSpell(player,newSpell)后，仅2改变；
  输入文档、返回子弹和 CAD 副本互不影响，时间/电池/扩展键保留；
  CAD是acceptor但非container且requiresSneak=true，getSpell/hasSpell按源空。
  无选中子弹/无效槽/非acceptor不得写或设冷却，非法文档编码失败保留NBT。
  成功编程后立即右键无执行，9个END仍不执行，第10个END后恢复；
  START不递减，使用真实 FML bus。可在同场景取消 RegenPsiEvent，
  固定能量以便辨认施法；真实 SERVER tick 使用 MP player。
  client逻辑侧不能编程；瞬时冷却不进入序列化/Clone。

- [x] **2. RED。**
  `./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*PsiCADProgrammingTest'`，
  保存 task-3-red.log，先断言CAD接受端存在再lookup。

- [x] **3. 实现。** 新建 common/legacy/cad/LegacyCADSpellAcceptor.java，
  ItemCAD implements ISpellAcceptor.Provider 并返回栈绑定适配器。
  ISpellAcceptor 增加 `default boolean requiresSneakForSpellSet(){return false;}`；
  CAD override返回true，getSpell返回null，不转为弹药。
  adapter server侧取得 selectedBullet，调用其真实 acceptor.setSpell，
  再 setBulletInSocket(selectedSlot,bullet)，成功设置owner瞬时10 tick。
  PsiPlayerProperties增加私有 int cadProgrammingCooldown，
  `getCADProgrammingCooldown()`、`setCADProgrammingCooldown(int)`、
  `tickCADProgrammingCooldown()`，不加入state/serialization/copyFrom。
  PsiPlayerGameplay 的 END handler每个有效tick递减一次（server权威），
  ItemCAD右键server施法前检查该值>0就返回同栈。
  更新ICAD/ItemCAD职责注释，禁止把程序写入CAD根spell键。

- [x] **4. GREEN、自审与提交。** spotlessApply + PsiCADProgrammingTest、
  PsiCADCastingTest、PsiCADMagazineTest、PsiSpellItemsTest，
  保存 task-3-green.log，确认既有场景计数保留。
  `feat: program selected CAD bullets with legacy cooldown (task 3)`。
  task-3-report.md记录命令、真实结果、语义与能力边界，独立任务审查。
  实际提交 `a1fc423`，2 项真实断言 RED → 11 项聚焦 GREEN；
  独立任务规格及质量审查通过，无 Critical/Important。

## 阶段验收与后续

- [x] 三任务规格/质量审查通过，无未解决 Critical/Important。
- [x] 控制者一次 `./gradlew.bat --offline --no-daemon --max-workers=1 test --rerun build`，
  核对测试总数与旧219项保留、Java8产物、实际资源、受保护文件无差异。
  实际 `a1fc423` 验证 exit0，35 suites/228 tests/0 fail/error/skip；
  原31 suites/219项保留，95个运行时基础类、60个原生fixture类均为Java8。
- [x] docs/cad-casting-validation.md、progress.md、parity-status.md 与 README.md
  如实记录新功能及仍缺 Programmer/配方/预测/实机验收等边界。
- [x] 本阶段整体审查，归档紧凑审查记录与最终账本，保留分支和 workspace。
  唯一 Important 为当前非有限数反馈裸键；`674bfd5` 补两语言并在既有场景
  完成真实 RED→3项GREEN、独立运行时打包与定向复审，无新增顶层测试，
  无未解决 Critical/Important，继承输出维护 Minor 保留。
- [ ] 继续完整计划的 Programmer/编辑网络与 GUI，随后其余173组件及全部内容。
