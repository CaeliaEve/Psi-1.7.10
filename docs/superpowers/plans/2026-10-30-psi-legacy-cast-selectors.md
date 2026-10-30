# 施法上下文与七个选择器实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 让真实玩家与 CAD 状态通过显式输入进入可重复执行的术式，新增七个源选择器。

**架构：** SpellCastContext 保存三项不可变的运行输入；每次执行仍分配自己的结果和控制状态。选择器按源行为读取原生实体、既有 Psi 属性及唯一 CAD API，不改变编译算法或增加客户端依赖。

**技术栈：** 既定 GTNH/Forge1.7.10、Java25 构建与 Java8 基础字节码、JUnit5、原生 Forge fixture。

## 全局约束

- 工程 E:/codex/Psi-1.7.10；源参考 E:/codex/Psi-master 与 Angelica 参考只读。保持 port/legacy-foundation，不 push/merge/release，不删除 workspace/原始证据。
- 严格匹配 Psi110 七个源选择器的参数、返回类型、complexity1 和有符号数值。潜行返回0，未潜行返回1；施法者电池读取 OVERFLOW 容量而非 storedPsi。
- 新入口不得缓存实时玩家状态、使用全局当前玩家或客户端 singleton。保留原 execute(Consumer)；不同/嵌套执行的结果、current、stop、debug 相互独立。
- 原有204测试逐名/次数/断言保留；36个CAD JSON原字节保留。平台、依赖锁、strict verification、heap/fork、原生日志/Mixin hooks 不改。
- 默认registry从23变30；36/38部件、3/16消息不变。受控原生fixture不是游戏启动或Angelica渲染验收。
- 先保存真实assertion RED，再实现、GREEN、聚焦变异与原字节恢复；每次运行保留命令/环境/exit/完整输出/XML/源码快照。不得覆盖原始失败。
- 每任务先独立规格/质量审查再进入下一任务，结束后整体审查。控制者最终分别执行 spotlessApply clean 和 test --rerun build，并审计实际JAR与归档文本Git blobs。

## 文件与职责

| 文件 | 职责 |
| --- | --- |
| common/spell/SpellCastContext.java | 三项不可变运行输入及 EMPTY |
| PieceBehavior.java、SpellExecutionContext.java、CompiledSpell.java | 传递输入，保留每次执行隔离及旧入口 |
| common/spell/base/ContextSpellPieces.java | 七个具体源选择器 |
| BasicSpellPieces.java、SpellRuntimeException.java | 默认注册、NO_CAD key |
| common/spell/SpellCastContextTest.java | 执行输入与运行状态隔离测试 |
| common/legacy/player/LegacyCastSelectorScenarios.java、PsiCastSelectorsTest.java | 原生实体/CAD/IEEP 的编译执行场景 |
| LegacyForgeFixtureRuntime.java | 只增加新场景路由 |
| docs/cast-selectors-validation.md、progress.md、parity-status.md、README.md | 准确记录当前能力及验收边界 |

## Task 1: 显式施法输入与可重入执行

**修改/新增：** src/main/java/vazkii/psi/common/spell/SpellCastContext.java、
PieceBehavior.java、SpellExecutionContext.java、CompiledSpell.java；
src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java。
工作目录 E:/codex/Psi-1.7.10；读取当前 workspace 的 global-constraints.md 和 run-evidence.ps1。
不读其他计划 workspace。不得改其他生产逻辑或已有测试断言。

- [ ] **1. 先写测试和最小 API 声明。** 新输入类只保存值与提供 getter，
执行器新 overload 在 RED 阶段只调用旧入口，不传入输入；默认 castContext() 先返回 EMPTY。
这些无行为接线的声明只为测试编译，报告中列明。真正的执行输入传递必须在 RED 后实现。

```java
public final class SpellCastContext {
    public static final SpellCastContext EMPTY = new SpellCastContext(null, null, 0);
    private final EntityPlayer caster;
    private final Entity focalPoint;
    private final int loopcastIndex;
    public SpellCastContext(EntityPlayer caster) { this(caster, caster, 0); }
    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex) {
        this.caster = caster;
        this.focalPoint = focalPoint;
        this.loopcastIndex = loopcastIndex;
    }
    public EntityPlayer caster() { return caster; }
    public Entity focalPoint() { return focalPoint; }
    public int loopcastIndex() { return loopcastIndex; }
}
// PieceBehavior.Execution:
default SpellCastContext castContext() { return SpellCastContext.EMPTY; }
// CompiledSpell: public SpellExecutionContext execute(SpellCastContext cast, Consumer<String> debug)
```

测试使用真实codec-round-trip文档和已编译 Action。可以在测试 registry 增加一个
读取 `execution.castContext().loopcastIndex()` 的行为，作为公共 Execution 扩展契约消费者，
不得增加生产测试专用术式。用字面序号7、-3分别执行同一CompiledSpell并核对结果/debug；
原入口随后仍是0。嵌套执行中用不同输入，外层继续读取仍为7，内层结果独立。
同一输入反复运行时 stop/result/debug 不共享；显式 null 输入拒绝。
编写测试前点名每项捕获的破坏（忽略输入、全局上下文覆盖、复用运行状态或吞掉null）。

- [ ] **2. 保存 assertion RED。**

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-red -Mode focused -Tests '*SpellCastContextTest'
```

必须读取XML确认失败由上下文未传递等实际断言引起，不能把编译/环境失败当RED。

- [ ] **3. 最小接线并 GREEN。** 每次创建新的 SpellExecutionContext 保存非null输入，
通过 castContext() 返回；旧入口传 EMPTY。不要改变执行栈、Action hash、参数和异常语义。

```java
public SpellExecutionContext execute(Consumer<String> debug) {
    return execute(SpellCastContext.EMPTY, debug);
}
// new overload starts with:
SpellExecutionContext context = new SpellExecutionContext(Objects.requireNonNull(cast, "cast"), debug);
```

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-green -Mode focused -Tests '*SpellCastContextTest'
```

- [ ] **4. 自审、验证和提交。** 聚焦修改：临时忽略传入输入，或使嵌套执行覆盖当前输入，
至少执行一个对应真实 assertion failure；按原字节恢复，记录恢复hash，再GREEN。
格式化后跑一次完整test/build，记录旧204名称/数量保留和告警。

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-format -Mode format
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-full -Mode full
git add src
git commit -m 'feat: pass native cast inputs into isolated executions (task 1)'
```

报告写 task-1-report.md：RED/GREEN命令、XML数、快照、变异与恢复、
新API/文件、完整构建和未修改旧断言证据。只回传状态、commit、一行测试摘要和疑虑。

## Task 2: 七个玩家与 CAD 选择器

**创建：** src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java；
src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java、PsiCastSelectorsTest.java。
**修改：** BasicSpellPieces.registry、SpellRuntimeException 增NO_CAD；
LegacyForgeFixtureRuntime只增加cast-selectors-*路由。文档见步骤5。
工作目录 E:/codex/Psi-1.7.10；读取当前 workspace global-constraints.md 和 run-evidence.ps1。

完整阅读源 Xplat/src/main/java/vazkii/psi 下 api/spell/SpellContext.java、
api/spell/piece/PieceSelector.java、common/spell/selector/PieceSelectorCaster.java、
PieceSelectorFocalPoint.java、PieceSelectorLoopcastIndex.java、PieceSelectorSneakStatus.java、
PieceSelectorTime.java、selector/entity/PieceSelectorCasterEnergy.java、
PieceSelectorCasterBattery.java，以及 LibPieceNames/ModSpellPieces对应声明。
读取Task1接口和既有PsiAPI/PsiPlayerProperties/ICAD实现后使用它们。

| ID（psi:前缀） | 类型 | 源行为 |
| --- | --- | --- |
| selector_caster | EntityPlayer | execution.castContext().caster() |
| selector_focal_point | Entity | execution.castContext().focalPoint() |
| selector_loopcast_index | Double | (double) loopcastIndex |
| selector_sneak_status | Double | caster.isSneaking() ? 0D : 1D |
| selector_time | Double | 唯一CAD的ICAD.getTime转double，无CAD抛psi.spellerror.nocad |
| selector_caster_energy | Double | PsiPlayerProperties.get(caster).state().availablePsi转double |
| selector_caster_battery | Double | 唯一CAD的ICAD.getStatValue(OVERFLOW)转double，无CAD为0D |

全部无参数、Kind.SELECTOR、complexity1，其余metadata0。不新增generic opcode解释器，
可以用一个小包装共享kind/空params/metadata，每个选择器保留直接执行lambda或方法。

- [ ] **1. 编写原生fixture测试，保存RED。**

使用既有正式Forge launcher、真实EntityPlayer/Entity/IEEP、preInit注册CAD、
原生CADStatEvent链；不Mock选择器/库存/ItemStack，不使用客户端 singleton。
普通FixturePlayer用于读取契约是合法的，本轮不宣称它是SERVER tick。
通过 SpellDocumentCodec.write/read → BasicSpellPieces.registry → SpellCompiler → CompiledSpell.execute(cast,debug)；
缺少注册时用assertDoesNotThrow包住真实编译获得assertion RED，不以只数注册项替代行为。

```java
// literal grid: Debug at(4,4), selector at(5,4), target RIGHT(4)
document.put(4, 4, piece("psi:trick_debug", "psi.spellparam.target", 4));
document.put(5, 4, piece("psi:selector_time"));
CompiledSpell compiled = assertDoesNotThrow(() -> new SpellCompiler(BasicSpellPieces.registry())
    .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document))));
// actual CAD root time=37, source snapshot remains unchanged after read
assertEquals(37D, compiled.execute(cast, output::add).result(5, 4));
assertEquals(Collections.singletonList("37.0"), output);
```

场景覆盖：
1. caster/focal返回真实相同引用；默认焦点玩家、独立EntityItem焦点、不同玩家交替执行；
loopcast的0/7/-3/Integer边界；同一compiled不同结果，旧入口index0。
2. sneak状态切换0/1；玩家availablePsi实时变化（包括有符号边界），选择器无扣能或属性写入。
3. time读取空CAD为0且无NBT分配、已有37、负int和溢出值；容量和余额取不同字面量；
事件修改OVERFLOW、移除/更换唯一CAD后重新读，检查NBT/库存不变。读取无hotbar更新门控。
4. 缺失/零数量/两个CAD时time为NO_CAD、battery为0；失败后同一compiled可以在有效CAD上执行。
5. 七个类型/空参数/metadata，通过实际执行和编译验证；casterEntityPlayer可接实体参数，
focal仅声明Entity不可接EntityPlayer参数；实体送入Number被拒绝；旧下划线ID可执行。

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-red -Mode focused -Tests '*PsiCastSelectorsTest'
```

- [ ] **2. 按表实现并注册，再GREEN。**

```java
// BasicSpellPieces.registry, after its existing registrations:
ContextSpellPieces.register(registry);
// Time:
ItemStack stack = PsiAPI.getPlayerCAD(execution.castContext().caster());
if (stack == null) throw new SpellRuntimeException(SpellRuntimeException.NO_CAD);
return (double) ((ICAD) stack.getItem()).getTime(stack);
```

不额外引入手别、循环调度、预测、常量求值、slot locks、权限或世界修改。
保存向量术式和GUI/世界施法入口仍在后续范围。

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-green -Mode focused -Tests '*PsiCastSelectorsTest'
```

- [ ] **3. 执行保护性变异。** 分别颠倒潜行0/1、用getStoredPsi替代OVERFLOW容量、
漏掉time无CAD错误，要求对应真实assertion failure。每次独立运行并按原字节恢复，
记录变异/恢复hash；最后聚焦GREEN。可以单测方法过滤，不重跑无关全量。

- [ ] **4. 自审、格式化与完整构建。**

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-format -Mode format
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-2-full -Mode full
```

核对旧204名称/次数、所有新增执行，真实JAR新class major52。

- [ ] **5. 文档和提交。** 创建docs/cast-selectors-validation.md，更新README、
docs/progress.md、docs/parity-status.md当前段落，保留前阶段历史。
写明30/173受控行为、输入边界、七个源ID/类型/行为、执行证据及游戏/Angelica未验收。
不得把本轮源码读取测试称为已完成世界施法。

```powershell
git add src README.md docs/cast-selectors-validation.md docs/progress.md docs/parity-status.md
git commit -m 'feat: execute native player and CAD selectors (task 2)'
```

报告写task-2-report.md：每项映射/字面结果、原生加载、RED/GREEN与变异证据、
格式化/full命令和输出、原测试保留、自审与疑虑。只回传状态、commit、一行测试摘要和疑虑。

## 控制者验收

- [ ] 两任务独立规格/质量审查、处理Critical/Important，保留Minor供整体审查。
- [ ] 单独spotlessApply clean，确认实际main/fixture/downgrade/libs目录均消失，再test --rerun build。
- [ ] 旧204测试逐名/次数保留、新增均执行、实际JARmajor52/common隔离、36JSON原字节、参考源和Git源码身份审计。
- [ ] 整阶段diff审查，检查输入隔离与原生读取边界；有发现时一波修复和一次定向复审。
- [ ] 同步最终验证文档；按字节归档原始文本和SHA256，验证实际index/HEAD blobs，保留唯一二进制证据及workspace。
- [ ] 保持分支、不push/merge/release；记录尚无游戏可玩闭环和Angelica渲染验收。
