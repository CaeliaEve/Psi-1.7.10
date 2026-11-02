### 规格合规性

- ✅ 符合规格：默认 registry 在既有 23 个行为之后只注册七个 context selector，错误键新增为精确的 `psi.spellerror.nocad`；七个 ID、返回类型、无参数、`Kind.SELECTOR`、complexity 1 与其余 metadata 零贡献均由实现和编译契约测试覆盖。`src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:31`；`src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java:7`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:28`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:89`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:258`
- ✅ 符合规格：caster、focal point 与有符号 loopcast index 都直接从本次 `Execution.castContext()` 读取，没有静态/实例缓存或客户端 singleton；同一 compiled spell 在交替玩家、独立焦点、`0/7/-3/MIN/MAX` 和旧入口 index 0 上有真实引用/字面断言。`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:31`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:39`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:66`
- ✅ 符合规格：潜行严格为潜行 `0D`、非潜行 `1D`；能量每次读取当前 `availablePsi` 并保留负数与 int 两端边界，测试同时核对属性和库存未被选择器写入。`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:46`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:54`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:92`
- ✅ 符合规格：time 使用唯一 CAD 的 `ICAD.getTime`，无有效唯一 CAD 抛 `NO_CAD`；battery 使用 `EnumCADStat.OVERFLOW` 而非 stored balance，无有效唯一 CAD 返回 `0D`。原生场景覆盖未标记零值、`37`、负数、溢出、容量 `100` 对余额 `13`、事件覆盖 `137`、替换容量 `200`、缺失/零数量/两个 CAD 及失败后恢复。`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:63`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:72`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:121`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:177`
- ✅ 符合规格：类型兼容性通过真实编译图验证，caster 的 `EntityPlayer` 可流入 `Entity`，focal 的 `Entity` 不能流入 `EntityPlayer` 或 `Number`；旧下划线 ID 也实际编译执行。`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:300`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:303`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:309`
- ✅ 符合规格：fixture runtime 只增加 `cast-selectors-*` 路由；五个 JUnit 入口均进入正式 launcher 场景。RED、三次保护性变异及最终 213 测试全绿均由原始 assertion/XML 审计核实，原 204 个基线测试、Task 1 后 208 个测试和 42 份既有测试源码均保留。`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:63`；`src/test/java/vazkii/psi/common/legacy/player/PsiCastSelectorsTest.java:13`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:3`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:10`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:27`
- ✅ 符合规格：文档将行为覆盖更新为 30/173，保持 CAD 36/38、消息 3/16，并明确 controlled fixture 不等于游戏、dedicated-server、世界施法或 Angelica 验收。`docs/cast-selectors-validation.md:3`；`docs/cast-selectors-validation.md:52`；`README.md:9`
- ✅ 保全约束有外部原始审计支持：实际 JAR 为 81 个 base class、79 个 common-safe class，36 份 CAD resource 保持原字节，JAR SHA-256 已记录；本任务 diff 未触及平台、依赖锁、strict verification、heap/fork 或原生日志/Mixin hook。`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:69`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:71`
- ⚠️ 无法从 Task 2 diff 中独立核实：嵌套执行时 `current`、`stop`、debug sink 以及不同 invocation 的完整隔离由未改动的 Task 1 execution 实现承担。本 diff 能核实七个新选择器只读传入的 `Execution`，也能核实同一 compiled spell 的顺序交替执行，但没有嵌套执行实现或相应测试变更；控制者应保留 Task 1 独立审查并在整阶段审查中复核该约束。`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:31`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:76`

### 优点

- `ContextSpellPieces` 的包装只共享 selector kind、空参数、metadata 和 dispatch，每个行为仍是可直接审查的 lambda/方法，没有引入 generic opcode 解释器或额外状态。`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:28`；`src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java:80`
- 测试用字面差异锁住三个最高风险分支：潜行极性、OVERFLOW 容量与 stored balance 的区别、time 无 CAD 错误；控制者审计记录的三次变异分别得到预期 assertion failure。`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:101`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:158`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:335`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-2-audit.json:50`
- CAD event listener 使用 `finally` 注销，同一 compiled time spell 在失败后恢复，避免测试污染并验证异常不会毒化后续执行。`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:166`；`src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java:197`

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- 无。

#### 次要（锦上添花）

- `.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-full/output.txt:7`：完整构建输出仍包含 Eclipse JDT 版本建议，并在第 8-9 行重复输出 `indentWithSpaces` deprecation。构建最终成功，但 reviewer 规则要求把测试/构建告警和噪声作为发现；应在后续获准的构建维护任务中更新对应插件配置或消除重复告警。本任务明确禁止修改平台/构建配置，因此不应在 Task 2 内为此扩展范围。`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-full/output.txt:8`；`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-2-full/output.txt:169`

### 评估

**任务质量：** 通过

**理由：** 七个选择器的精确行为、类型、metadata、实时状态边界、错误语义和 registry 集成都有直接实现与原生编译/执行证据，RED/GREEN/变异及保全审计相互一致。没有 Critical 或 Important 发现；仅有受本任务范围约束、不会影响功能可信度的既有构建告警噪声。
