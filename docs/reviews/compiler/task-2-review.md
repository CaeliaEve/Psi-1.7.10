### 规格合规性

- ❌ 发现问题：缺少简报明确要求的“独立兄弟分支均先于消费者”的执行输出测试。现有 `SpellCompilerTest.java:198` 测两个 Trick 共享一个值，`SpellCompilerTest.java:206` 测单条共享链；两者均未让一个消费者读取两个独立依赖。编译器确实以 `SpellCompiler.java:102` 递归构建依赖，但要求的行为断言仍未交付。
- ✅ `SpellCompiler.java:44`、`SpellCompiler.java:52`、`SpellCompiler.java:61`、`SpellCompiler.java:70`：空 Spell、全网格 ID/可用性检查、Trick/Modifier 入口和名称后置校验与任务范围一致。`SpellCompilerTest.java:121`、`SpellCompilerTest.java:134`、`SpellCompilerTest.java:142` 分别覆盖未引用未知、禁用和锁定组件。
- ✅ `SpellCompiler.java:81`、`SpellCompiler.java:95`、`SpellCompiler.java:102` 与旧版 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/SpellCompiler.java:95`、`:100`、`:119`、`:143` 相符：使用路径 visited、共享 Action 回顶、HashSet 依赖遍历和递归构建；`CompiledSpell.java:34` 从栈顶弹出。`SpellCompilerTest.java:158`、`:198`、`:206` 对入口和共享链验证实际输出。
- ✅ `SpellExecutionContext.java:20` 从已解析依赖结果取参数并检查所有 Number 的非有限值；`CompiledSpell.java:31` 每次运行复制 Action 栈并建立新上下文。`SpellExecutionTest.java:19`、`:90`、`:132` 覆盖独立结果、NaN/Infinity、异常后复用。
- ✅ `CompiledSpell.java:64` 按简报使用固定坐标与原始 NBT 快照计算 HashSet 内容哈希；旧版 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellPiece.java:426`、`:445` 使用规范化 `toNBT()`。实现报告明确将差异留给最终内容验收，没有把当前兄弟排列宣称为全面等价。
- ⚠️ 无法仅凭 diff 核实：`task-2-report.md` 所列红灯/绿灯日志、29/29 定向测试、71/71 全套测试、构建/格式/Checkstyle、Java 8 字节码和 common 隔离，均属外部运行证据；控制者应以已保存日志及独立检查 JSON 核对。diff 只显示测试内容及六个新增文件，不能证明运行结果。
- ⚠️ 无法仅凭本任务 diff 核实：最终 173 个组件及全部内容、存储层对其他 ID 的往返保留、规范化 ID/参数/序列化和扩展标签对兄弟排序的影响、游戏/预测/延迟/异常处理器/权限接入。`CompiledSpell.java:64` 与 `SpellCompiler.java:102` 仅建立了当前阶段的顺序机制；这些是后续任务和最终验收项。`docs/parity-status.md` 的既有记录也不在本次 diff 中，控制者应单独核对其状态。

### 优点

- `SpellCompiler.java:49` 至 `:59` 在入口选择前扫描全部占用格，未引用组件也会报未知、禁用或锁定；`SpellCompilerTest.java:121` 至 `:150` 验证了键、坐标和扫描先后。
- `SpellCompiler.java:77` 至 `:81` 复用 Action 且元数据只加一次；`SpellCompilerTest.java:218` 对五项元数据和未引用格带宽给出具体断言。
- `SpellExecutionContext.java:11` 至 `:29` 把结果网格和参数读取限制在单次运行；`SpellExecutionTest.java:19` 与 `:154` 验证跨执行及原文档后续修改不会污染已编译输出。
- `SpellCompilerTest.java:43` 至 `:112` 对必填方向、空目标、同侧、类型和循环检查翻译键及坐标，测试的是可观察失败行为。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- `SpellCompilerTest.java:198`、`:206`：计划强制的独立兄弟分支测试缺失。共享单值与共享链无法暴露 HashSet 兄弟遍历后某个依赖落在消费者之后的回归；这是本阶段特意保留旧版遍历方式的关键边界。新增一个有两个不同参数、分别连接两个独立值的消费者，通过 `execute` 的 Debug 输出断言两个值均先于消费者；不固定两个兄弟之间的顺序。

#### 次要（锦上添花）

- 无。

### 评估

**任务质量：** 需要修复。

**理由：** 核心编译和执行结构与旧版 Action 栈一致，测试覆盖错误键、共享依赖和运行隔离；但一个简报明确指定的兄弟分支行为测试未交付，当前顺序边界尚缺直接回归证据。

**检查范围：** 一次性审阅 `task-2-brief.md`、`task-2-report.md` 与 `task-2-review-package.md` 的六文件完整 diff；未重新运行 Git 或测试，未读取新增文件的独立副本。针对两个可点名风险进行了聚焦只读核对：旧版顺序/哈希语义查 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/SpellCompiler.java:45`、`api/spell/CompiledSpell.java:42`、`api/spell/SpellPiece.java:426`、`api/spell/SpellParam.java:130`、`api/spell/EnumPieceType.java:24`；本地 NBT/参数契约查 `src/main/java/vazkii/psi/common/spell/SpellParameter.java:62`、`PieceRegistry.java:30`、`src/main/java/vazkii/psi/common/legacy/spell/PieceDocument.java:16`、`SpellDocument.java:49`。
