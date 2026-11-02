### 规格合规性

- ✅ 符合规格：`SpellCastContext` 按简报给出的值对象契约实现 `EMPTY`、三字段、单参/三参构造和 getter，没有读取或缓存实体实时状态（`src/main/java/vazkii/psi/common/spell/SpellCastContext.java:8`、`src/main/java/vazkii/psi/common/spell/SpellCastContext.java:14`、`src/main/java/vazkii/psi/common/spell/SpellCastContext.java:18`、`src/main/java/vazkii/psi/common/spell/SpellCastContext.java:24`）。
- ✅ 符合规格：公共 `Execution` 扩展契约默认返回 `EMPTY`，真实执行上下文保存非空输入并原样返回；旧入口保留且显式委托 `EMPTY`，新入口每次创建新的 `SpellExecutionContext`（`src/main/java/vazkii/psi/common/spell/PieceBehavior.java:31`、`src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:17`、`src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:23`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:31`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:35`）。
- ✅ 符合规格：测试用字面值 `7`、`-3` 和旧入口 `0` 验证结果与 debug；嵌套执行验证内外输入、结果和 debug 隔离；重复执行验证 context identity、stop、result 和 debug 隔离；显式 null 输入有有效异常断言（`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:28`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:32`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:55`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:68`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:98`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:101`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:114`）。
- ✅ 符合规格：测试不是 mock 执行路径；fixture 调用真实 `SpellCompiler.compile`，任务测试在此之前执行 `SpellDocumentCodec.write/read` round trip（`src/test/java/vazkii/psi/common/spell/SpellFixtures.java:20`、`src/test/java/vazkii/psi/common/spell/SpellFixtures.java:21`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:140`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:141`）。
- ✅ TDD 证据有效：RED 保存了 4 tests / 4 assertion failures / 0 errors，其中输入传播实际为 `0`、null 未抛异常，随后 GREEN 为 4 tests / 0 failures / 0 errors（`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-red-assertion/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:2`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-red-assertion/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:5`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-red-assertion/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:19`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-green/xml/TEST-vazkii.psi.common.spell.SpellCastContextTest.xml:2`）。
- ✅ 控制者审计支持范围与回归约束：208 tests 全通过，旧 204 名称保留、43 个旧测试源未改、36 个资源及 6 个受保护文件保留（`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-1-audit.json:3`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-1-audit.json:9`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-1-audit.json:10`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-1-audit.json:20`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/controller/task-1-audit.json:22`）。
- ⚠️ 无法从本任务 diff 核实最终七个源选择器语义、registry `23 -> 30` 和最终部件/消息计数；Task 1 只提供后续选择器所需的施法输入通道，控制者应在对应后续任务及整体审查中核实这些跨任务约束（`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/global-constraints.md:4`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/global-constraints.md:7`）。

### 优点

- 输入对象保持为窄而不可变的引用/数值容器，执行状态继续归属于每次调用创建的 `SpellExecutionContext`，没有引入全局 current player 或客户端 singleton（`src/main/java/vazkii/psi/common/spell/SpellCastContext.java:10`、`src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:11`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:36`）。
- 新入口只改变上下文构造，Action 队列、行为执行、结果写入和异常传播路径保持原样；因 diff hunk 在函数中途结束，本审查仅定点查看了该函数余下的未改代码，确认 `current` 仍在 `finally` 清除、stop 仍在每个 Action 后中断且 context 原样返回（`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:37`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:45`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:47`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:48`、`src/main/java/vazkii/psi/common/spell/CompiledSpell.java:50`）。
- 隔离测试同时观察结果格、停止位和不同 debug sink，嵌套测试在内层返回后再次读取外层输入，能够抓住共享/全局上下文覆盖，而不只是验证两个独立顺序调用（`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:49`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:57`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:73`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:102`、`src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java:106`）。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- 无。

#### 次要（锦上添花）

- 完整验证输出仍含 Eclipse JDT 版本建议、Spotless `indentWithSpaces` 弃用告警，以及每个测试 JVM 重复打印的 `JAVA_TOOL_OPTIONS`，所以验证输出并非完全干净（`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-full/output.txt:1`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-full/output.txt:7`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-full/output.txt:8`、`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/evidence/task-1-full/output.txt:56`）。这些噪声不是 Task 1 引入的，且本任务全局约束要求平台/原生日志不改；可在允许调整构建配置的独立维护任务中更新 JDT 版本写法和 Spotless 选项，JVM 环境行则应继续按受控环境事实保留（`.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/global-constraints.md:6`）。

### 评估

**任务质量：** 通过

**理由：** 实现逐项满足 Task 1 API、输入传播、null 拒绝及可重入隔离要求，真实 codec/编译/执行测试和有效 RED→GREEN 证据齐全；没有关键或重要问题，只有既有构建告警/环境噪声这一项非阻断的次要发现。
