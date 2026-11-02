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
