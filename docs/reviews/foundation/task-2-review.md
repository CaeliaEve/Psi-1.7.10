### 规格合规性

- ❌ 发现问题：`SpellDocumentCodec.java:127-128` 将每条 `modsRequired` 的 `modVersion` 当作必填；批准的 Psi 源码 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/Spell.java:143-146` 在找不到模组时会只写 `modName`。因此本任务的读取器拒绝真实来源可产生的记录，未满足保留 mod 记录与未知组件数据的要求（`task-2-brief.md:62`）。
- ✅ `SpellDocument.java:20-46`、`PieceDocument.java:16-33` 提供约定的文档接口与深拷贝；`SpellDocumentCodec.java:24-66`、`SpellDocumentCodec.java:69-106` 实现历史/当前坐标标签、格式版本、UUID 与未知根/条目标签的读取和写入。
- ✅ `SpellDocumentCodec.java:43-59`、`SpellDocumentCodec.java:167-186` 对超过 81 条、重复/超界位置和列表类型给出带字段的拒绝；`SpellDocumentCodecTest.java:115-213` 有对应的真实 Minecraft NBT 测试。
- ✅ `NOTICE:14-17` 记录来源与修改说明；新增生产类位于 `common/legacy/spell`，且 `PieceDocument.java:1-5`、`SpellDocument.java:1-6`、`SpellDocumentCodec.java:1-6` 只依赖 common/JDK/NBT 类型。
- ⚠️ `task-2-brief.md:14-15` 的 Java 8 字节码、JDK 25 构建与 Angelica 强依赖属于未改动的构建配置，无法从本任务 diff 独立核实；控制者可沿用任务 1 的构建核验。

### 优点

- `SpellDocumentCodecTest.java:18-112` 用真实 `NBTTagCompound`/`NBTTagList` 覆盖未知组件 ID、嵌套与列表扩展、历史字段及 UUID 保持；`SpellDocumentCodecTest.java:215-290` 检查输入、输出、组件取值和文档副本的别名隔离。
- `SpellDocumentCodec.java:167-175` 检查列表原始元素类型，避免旧版 `getTagList` 在元素类型不符时静默返回空列表；`SpellDocumentCodecTest.java:143-153` 覆盖了该行为。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- `SpellDocumentCodec.java:127-128`：拒绝缺少 `modVersion` 的记录。来源检查针对“真实 Psi 法术是否会缺少此字段”这一风险，查看了 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/Spell.java:137-148`，确认原版只在 `findMod` 成功时写版本。将 `modName` 保持必填，对存在的 `modVersion` 检查字符串类型，并增加无版本记录的往返测试。
- `SpellDocumentCodec.java:95-102`：`write` 原样输出由公开的 `PieceDocument(NBTTagCompound)` 构造的组件，却不执行 `read` 中的结构校验（`SpellDocumentCodec.java:132-155`）。例如 `params` 为字符串或 `key` 为整数时，`write` 成功，但随后 `read(write(spell))` 抛错；`SpellDocumentCodecTest.java:155-194` 仅检查读端。让写端在输出前复用组件校验，并增加写端错误类型测试，以兑现 `task-2-brief.md:61` 的拒绝契约。

#### 次要（锦上添花）

- 无。

### 评估

**任务质量：** 需要修复。

**理由：** `SpellDocumentCodec.java:127-128` 会拒绝原版实际可写出的法术 NBT；`SpellDocumentCodec.java:95-102` 还允许公开构造的无效文档写成不可再读的结果。实现报告记录定向测试 10 项、完整构建共 12 项均零失败（`task-2-report.md:58-68`）；按审查要求未重跑同代码测试。

**问题数量：** 关键 0，重要 2，次要 0。
