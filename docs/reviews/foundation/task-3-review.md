### 规格合规性

- ❌ 发现问题：`shift` 在检查完当前组件的坐标后立即返回 `false`（`src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:68-75`），会跳过后续组件的非法 `params`。例如 `(0,0)` 的有效组件左移越界，而 `(8,0)` 的组件含非法方向时，调用返回 `false`，没有按简报要求给出字段错误（`.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-3-brief.md:57`）。
- ✅ 其余已核实的契约符合要求：静态原地 API 和旋转方向映射见 `src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:17-31`；镜像与方向变换见同文件 `:35-46,85-103`；平移的 `long` 边界检查、空网格和 dry-run 行为见同文件 `:49-84`；`NBTTagCompound` 是真实 Minecraft 类型（同文件 `:5`）。
- ⚠️ 无法仅从本次 diff 核实 Java 8 字节码、JDK 25 工具隔离和 Angelica 硬依赖；本次未改构建配置。控制者可沿用前序任务的构建和产物证据。源码许可与变更来源说明已补入 `NOTICE:18-20`。

### 优点

- 先准备新网格，再写回原文档，旋转和镜像在字段验证失败时不产生部分网格变更（`src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:19-33,37-47`）；聚焦检查了未改动的 `SpellDocument.put`：`src/main/java/vazkii/psi/common/legacy/spell/SpellDocument.java:39-42` 只检查固定范围并复制组件。
- 未知组件 ID、未知参数名、OFF 方向和 entry 扩展均有行为断言；往返测试使用真实 NBT 序列化（`src/test/java/vazkii/psi/common/legacy/spell/SpellGridTransformsTest.java:28-40,64-72,84-98,156-167`）。
- 红灯日志记录了断言失败，最终三份 JUnit XML 共 23 项、零失败/错误/跳过（`.superpowers/sdd/2026-10-06-psi-legacy-foundation/evidence/task-3-class-red.log:49-53`、`task-3-transform-results.xml:2`、`task-3-codec-results.xml:2`、`task-3-mod-results.xml:2`）；审查未重复运行测试。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- `src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:68-75`：`shift` 在扫描完整个文档的 `params` 前会因首个越界组件返回 `false`，掩盖随后组件的非法类型或方向，违反程序化创建文档时的字段错误契约。先完成所有组件的参数验证和边界扫描，再根据汇总的越界结果返回 `false`；增加“较早组件越界、较晚组件参数非法”的定向测试。

#### 次要（锦上添花）

- `.superpowers/sdd/2026-10-06-psi-legacy-foundation/evidence/task-3-build-final.log:5-7`：最终成功构建仍输出 Eclipse JDT 版本建议和两条 `indentWithSpaces` 弃用告警。它们来自本任务未修改的构建配置，可在构建配置任务中清理，使验证输出干净。

### 评估

**任务质量：** 需要修复。

**理由：** 坐标、方向、NBT 扩展保留及常规边界行为实现正确，测试证据充分；`shift` 的提前返回遗漏了简报明确要求的字段错误。问题数：关键 0、重要 1、次要 1。
