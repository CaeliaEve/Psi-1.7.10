# Cast selectors 整阶段独立审查

审查日期：2026-10-31（Asia/Hong_Kong）。

**结论：本阶段可接受。Critical：0；Important：0；Minor：2，均为继承的、非阻断的输出维护事项。未发现需要实现修复或定向复审的新问题。**

## 范围与依据

- 工程：`E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`。
- 审查范围：`0a3426c3da9cac2abf3f089a99fd5a099997a8c5..28ac27588ab98d5fdbb6beb92cd09a18cf9e94d3`。生产构建身份为 `0ead755f488137b8c1ff0d0f2ffa04104cad4834`；其后提交只更新验证文档。
- 按 `C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md` 的规格、质量、架构、测试和生产边界标准审查；同时读取阶段完整规格、计划、全局约束、两任务报告/审查、账本及控制者审计。
- 使用指定的 `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/final-review.diff`，未重新推导整阶段 Git diff。对输入/执行状态、七选择器、原生场景及其既有 API 定点阅读源码，并直接对照只读 Psi110 参考。
- 源码、Git 索引、HEAD、分支和二进制保持只读；本审查仅写本报告。按照派遣要求没有重跑已完成的测试套件，而是读取原始命令、退出码、完整构建输出、XML，并执行不写文件的 XML/哈希/字节码/源码身份复核。以下测试成功结论指这些已留存的实际运行。

本阶段验收是显式施法输入与 **30/173 个隔离编译执行行为**。CAD 部件保持 **36/38**，网络消息保持 **3/16**。本结论不包含 Programmer GUI、世界施法入口、真实客户端/专服/多人启动或 Angelica 渲染；永久文本归档和 index/HEAD Git blob 验证仍由控制者在本审查后完成。

## 优点

1. **运行输入与运行状态分工清楚。** `SpellCastContext` 只保存三个 final 引用/数值，单参构造令焦点等于玩家、序号为零，没有缓存潜行、能量、CAD 或客户端当前玩家。真实结果、当前 Action、stop 和 debug 均在逐次创建的执行对象内。
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellCastContext.java:8`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellCastContext.java:10`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellCastContext.java:14`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:11`

2. **接口扩展保留兼容性，接线没有扰动既有执行算法。** `Execution.castContext()` 的默认值是 `EMPTY`，旧 `execute(Consumer)` 仍存在并委托新入口；显式 null 输入在分配运行前被拒绝。新入口继续使用独立 Action 队列，参数解析、Action hash、执行顺序和异常传播没有随选择器移植而扩张。
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/PieceBehavior.java:31`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:31`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:35`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:45`

3. **选择器实现容易核对源语义。** 共享包装只承担种类、类型、空参数、complexity 和委派，每项行为保持直接读取，没有通用 opcode 层、额外生命周期或隐式全局状态。容量明确使用 `OVERFLOW`，time 的缺失 CAD 错误和 battery 的零值分支分开保留。
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:27`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:66`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:74`
   - `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:85`

4. **测试观察真实行为和高风险差异。** 场景经过真实 codec、默认 registry、编译器与执行器；真实玩家、IEEP、CAD ItemStack、库存及 Forge stat 事件提供输入。字面值锁定潜行极性、容量 100 与余额 13 的区别、事件结果 137、time 37 和缺失错误，并有对应的有效变异失败。事件监听器使用 `finally` 注销。
   - `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:96`
   - `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:137`
   - `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:157`
   - `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:167`
   - `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:320`

## 规格、行为和集成核对

### 显式输入与可重入执行

`SpellExecutionContext.castContext()` 返回构造时保存的同一非空输入；`EMPTY` 允许实体为 null，保留旧执行入口和不依赖玩家的术式。需要玩家状态的调用者应满足规格中的真实玩家及已绑定 Psi 属性前提；本阶段没有擅自增加 singleton 回退、属性自动注册或世界施法入口。

- 输入引用和任意有符号 int 原样保存：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellCastContext.java:18`。
- 非空输入和 debug sink 的边界：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:17`。
- 同一输入接口返回：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:23`。
- 旧入口、显式输入和 null 拒绝的真实测试：`E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:21`、`E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:111`。

**跨任务事项：嵌套 current/stop/results/debug 完整隔离，已核实。** 每次调用在 `CompiledSpell.java:36` 新建执行对象、在第 37 行新建剩余队列。结果网格、current、debug 和 stopped 都是该对象的实例字段；inner 执行没有可写的全局/编译对象上下文槽。外层 current 在自己的对象上保持原值，内层的 `finally` 只清除内层 current；stop 也只由该次 context 检查。因此内层返回、停止或抛错不会清除外层 current、污染外层结果、替换外层 debug 或传播停止位。

- 状态所有权：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:11`。
- parameter 使用本对象 current 与结果：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:27`。
- debug/stop 使用本对象字段：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:39`、`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:43`。
- current 设置、清理与逐次 stop 检查：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:40`、`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:45`、`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/CompiledSpell.java:48`。

嵌套测试直接断言内外输入、结果和不同 debug sink；重复测试直接断言 context identity、stop、结果和 debug。需要准确区分：现有嵌套用例没有单独在内层 stop 后调用外层 parameter；上述嵌套 current/stop 判断来自实际字段所有权和控制流检查，并非把该用例描述成它未执行的场景。当前实现不存在相应共享状态缺陷，这一测试观察范围不构成本阶段阻断。

- `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:41`
- `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:68`
- `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:78`
- `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:101`

另以只读 `git show` 字节比较确认：Task 1 的四个生产文件和 `SpellCastContextTest` 在 `fe7b41fdd6cb4cfaa036eca07fa254ea2ffb24ea` 与本次 HEAD 均相同；Task 2 没有改写这些隔离保障。控制者最终 XML 中四个对应测试均实际执行，见 `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:2`。

### 七选择器与输入通道

**跨任务事项：Task 1 输入层与七选择器的衔接，已核实。** 七项均读取传入的 `Execution`；没有在注册或编译时求值，也不保存玩家或 CAD。默认 registry 在原有注册后调用 `ContextSpellPieces.register`，旧 ID 仍通过既有规范化解析，默认行为总数为 23 + 7 = 30。

- registry 接线：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:33`。
- 既有别名规则：`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/PieceRegistry.java:40`。
- 全七项类型/参数/metadata 和实际编译执行：`E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:218`。
- 真实玩家引用交替执行和独立 EntityItem 焦点：`E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:64`。

| 行为 | 审查结果与实现证据 |
| --- | --- |
| caster / focal point | 分别声明 `EntityPlayer` / `Entity` 并返回该次输入中的同一引用。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:28`、`:34`。 |
| loopcast index | 直接 int 转 Double，没有范围限制或绝对值处理。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:40`。 |
| sneak status | 每次调用玩家实时潜行状态，严格为潜行 0D、否则 1D。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:46`。 |
| time | 调用唯一 CAD 的 `ICAD.getTime`；无有效唯一 CAD 抛精确 `NO_CAD`。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:66`；错误键在 `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java:7`。 |
| caster energy | 每次 lookup 当前玩家已绑定 IEEP，并读取当前 `availablePsi`，没有扣能、保存或归一化。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:54`。 |
| caster battery | 读取 live `OVERFLOW` stat，保留 int 的有符号值；没有调用余额 API。无有效唯一 CAD 返回 0D。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:74`。 |
| 公共契约 | `Kind.SELECTOR`、空参数、complexity 1，无其他 metadata 增量。`E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:95`。 |

已直接对照只读源七个对应类的 execute/type，以及 `PieceSelector` 的 complexity、`LibPieceNames` 和 `ModSpellPieces` 的 ID/注册声明。特别是源潜行极性、容量而非余额、time 错误与 battery 零值都被保留：

- `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/piece/PieceSelector.java:17`
- `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/selector/PieceSelectorSneakStatus.java:27`
- `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/selector/PieceSelectorTime.java:32`
- `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/selector/entity/PieceSelectorCasterEnergy.java:24`
- `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/selector/entity/PieceSelectorCasterBattery.java:27`

复用既有 API 的省略检查是成立的：`PsiAPI.getPlayerCADSlot` 本身只接受正数量的 `ICAD`，扫描完整库存并在第二个 CAD 时返回无选择；返回栈仍是原库存对象。因此选择器不需要重复 item 类型校验，也不能改用 hotbar 更新门控。time 底层只在已有 NBT 中读取，battery 的 stat 事件链保留；选择器自身没有写 NBT、库存、时钟或玩家状态。

- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/api/PsiAPI.java:13`
- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/api/PsiAPI.java:18`
- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:75`
- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:113`
- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/legacy/cad/LegacyCADData.java:32`
- `E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:104`

类型集成不是只检查声明：caster 实际流入 Entity 消费者成功，focal 流入 EntityPlayer 与 Number 消费者均由真实编译器拒绝；别名也经过实际执行。见 `E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:253`。

### 测试、回归与证据可信度

读取实际 XML 后确认：

| 记录 | 实际结果 |
| --- | --- |
| Task 1 正式 RED | 4 tests / 4 `AssertionFailedError` / 0 errors，包含输入 7 实际为 0、null 未被拒绝。 |
| Task 1 GREEN / 恢复 GREEN | 各 4 tests，均无失败/错误/跳过。 |
| Task 1 忽略输入变异 | 4 tests / 4 真实断言失败，恢复后通过。 |
| Task 2 正式 RED | 5 tests / 5 `AssertionFailedError` / 0 errors；真实默认 registry 编译缺失行为或返回未注册。 |
| Task 2 三个独立变异 | 每次 1 test / 1 真实断言失败：潜行 1/0、容量 100/余额 13、缺失 time 错误未抛。 |
| Task 2 GREEN / 恢复 GREEN | 各 5 tests，均无失败/错误/跳过。 |
| 控制者最终 full | 29 suites / 213 tests / 0 failures / 0 errors / 0 skipped，213 个唯一 classname/name，各一次。 |

最初的 fixture 搭建失败、compileTestJava 错误及格式化 runner 参数错误均保留且排除在有效 RED/成功证据外；没有把旧 XML 或环境失败算作行为 RED。正式 RED、变异与最终原字节恢复后的源码/成功 XML 相互一致。

可复查的原始记录：

- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-red-assertion/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:2`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-mutation-ignore-input/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:5`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-red-assertion/xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml:2`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-mutation-sneak/xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml:5`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-mutation-battery/xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml:5`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-mutation-time-no-cad/xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml:5`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml:2`

### 构建、保全与文档边界

控制者的两条独立命令及完整输出已核对：`spotlessApply clean --offline --no-daemon --max-workers=1` 以 exit 0 在 14 秒完成；四个实际输出目录的 absent 记录在 full 之前存在。随后的 `test --rerun build --offline --no-daemon --max-workers=1` 以 exit 0 在 2 分 40 秒完成，包含实际 compile、fixture compile、test、downgrade、reobf、checkstyle、check/build。

- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-clean/output.txt:22`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-clean/absent-after-clean.json:2`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/absent-before-full.txt:1`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/output.txt:100`
- `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/output.txt:203`

审查中的只读复核独立得到以下结果，与两个控制者 JSON 一致：

- 原 204 个测试按 classname/name/次数保留；42 份未改的原测试源码保留原字节和 Git blob，既有 runtime 仅增加四行新路由。Task 1 的四个测试与 Task 2 的五个测试均在最终 XML 中。
- 105 项 production/protected 文件身份与当前工作树哈希、HEAD blob 相符；clean/full 各 11 个源码快照都等于当前源文件并与 HEAD 对应。由此覆盖生产构建 `0ead755` 到文档 HEAD 的源码身份衔接。
- 实际 JAR 与 controller-full 留存 JAR 原字节一致，SHA-256 为 `d5b59b13d33065d0e210435b4316bd13928ef83f05b57f38d5affdcbfb1f7d09`。
- 实际 JAR 的 81 个基础类均为 major 52；79 个 common 类没有直接 client、LWJGL 或 Angelica GLStateManager 符号。44 个实际 fixture 类均为 major 52。这里的 Java 8 结论限定基础类，不混同 multi-release 条目。
- 36 份 CAD JSON 的参考源、工作树、HEAD、JAR 字节一致；64 项源参考哈希和六个受保护构建/锁/verification 文件保持不变。审查包没有 CAD/network 实现改动，因此本阶段不增加此前的部件/消息覆盖。

证据定位：`E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/final-artifact.json:3`、`:1077`、`:1091`、`:1500`、`:1514`、`:1518`、`:2045`、`:2166`。原生回归的六个套件、两个 damage Mixin 加载顺序各一次应用，以及实际 manifest/config/refmap 的审计，见 `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/native-artifact-audit.json:4`、`:13`、`:56`、`:109`。

文档准确标为受控 fixture/隔离行为，没有把普通 FixturePlayer 读取场景算作 SERVER tick 或启动验收。README、parity 和 progress 更新了 30/173，保留历史及全 Psi110 的未完成目标；验证文档还准确注明整体审查和归档尚待收尾。这是审查时的正确状态，控制者应在收尾后同步该状态。

- `E:/codex/Psi-1.7.10/README.md:9`
- `E:/codex/Psi-1.7.10/docs/cast-selectors-validation.md:3`
- `E:/codex/Psi-1.7.10/docs/cast-selectors-validation.md:52`
- `E:/codex/Psi-1.7.10/docs/cast-selectors-validation.md:92`
- `E:/codex/Psi-1.7.10/docs/progress.md:15`
- `E:/codex/Psi-1.7.10/docs/parity-status.md:3`

## 问题与延期 Minor 裁定

### Critical（必须修复）

无。

### Important（应该修复）

无。

### Minor（非阻断）

1. **继承的 JDT/Spotless 维护告警继续延期。**
   - File:line：`E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/output.txt:7`、`:8`、`:9`。
   - 现象：JDT 建议将 `4.19.0` 写为 `4.19`；`indentWithSpaces` 已弃用，且建议重复输出。
   - 影响：降低构建输出可读性，并形成后续工具链升级的维护债务；原始输出显示格式化和构建成功，没有证据表明其影响这七项选择器或最终产物。
   - 裁定：维持账本的 deferred Minor，**不阻碍本阶段接受**。本阶段禁止修改受保护构建配置；应由后续获准的构建维护任务更新兼容的配置写法，并保留本次原始告警记录，不在本阶段扩大平台变更。

2. **重复 `JAVA_TOOL_OPTIONS` 属于受控 JVM 环境输出，保留为环境可读性 Minor。**
   - File:line：`E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/output.txt:1`、`:55`、`:101`；对应环境值见 `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller-full/command-environment.txt:3`。
   - 现象：不同 JVM 反复输出 `Picked up JAVA_TOOL_OPTIONS: -Xms8m -Xmx64m -XX:+UseSerialGC`。
   - 影响：增加输出体积；它记录实际 heap/GC 环境，并非选择器错误、重复执行失败或新增实现告警。
   - 裁定：**不阻碍本阶段接受，不要求通过修改 heap/fork、移除环境变量或关闭原生日志来修复。** 原始输出继续完整保存；若后续维护阅读界面，可在派生摘要中折叠重复行，同时保留原文。本项以说明性质继续留在延期账本，不作为未修复功能缺陷。

以上两项与 `E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/global-constraints.md:6` 的平台/heap/fork/原生日志保全要求相容。没有其他新增发现。

## 建议与最终评估

**本阶段可接受：是。** 输入契约、原生选择器精确行为、类型/registry 集成和逐调用状态隔离均符合规格；真实 RED/GREEN/变异与最终 clean/full 记录、源码及产物身份一致。没有 Critical 或 Important 修复门槛。

代码质量允许进入本阶段的归档收尾；本报告不执行或授权 push/merge/release。控制者应完成已经计划的原始文本按字节归档、实际 index/HEAD blob 校验及最终文档状态同步，保留 workspace 和唯一二进制证据。两项输出 Minor 按上述裁定保留；游戏入口、GUI、启动/多人及 Angelica 渲染继续是后续独立验收范围。
