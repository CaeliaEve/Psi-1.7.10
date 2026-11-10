# Programmer 独立草稿与历史实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 执行本任务，
> 按既有授权持续推进；步骤使用复选框跟踪。

**目标：** 为真实 Programmer GUI 提供保留扩展 NBT 的草稿、历史和源数字编辑规则。

**架构：** 深拷贝文档通过单一 replace 入口验证和提交；复用现有 Codec/Transforms。
数字按键处理与 GL/窗口状态无关。权威 tile 和服务端编辑协议不变。

**技术栈：** Forge1.7.10 原生 NBT、既有编译器、JDK25→Java8、JUnit5。

## 全局约束

- 工作目录 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`。
  `E:/codex/Psi-master`、`E:/codex/ae2/GTNH/Angelica-master` 只读。
  规格为 `docs/superpowers/specs/2026-11-11-programmer-editor-design.md`。
- 子代理使用 `gpt-6.1-sol`，不用5.6；一个生产实现者、一个Gradle。
  所有 exec 使用 login:false；不重复询问路线或持续执行批准。
- 不改构建/锁/校验/heap/fork/native hooks、既有测试或共享 fixture；只新增两个顶层测试。
  不写 mock、文本扫描、变异或组合矩阵；不重新运行235项完整服务端验收。
- 固定环境 JAVA_HOME=`E:/codex/.tools/java/jdk-25.0.2`，
  JAVA_TOOL_OPTIONS=`-Xms8m -Xmx64m -XX:+UseSerialGC`，
  GRADLE_USER_HOME=`C:/Users/Caelia/.gradle`，
  GRADLE_RO_DEP_CACHE=`E:/codex/Thalia/Thalia/.gradle-run/caches`。
- 不 push/merge/release；保留证据/二进制/workspace/`.mixin.out/`。
  本任务不接客户端单例、渲染、网络或 tile 写入，不提高内容覆盖数字。

## 文件职责

| 文件 | 职责 |
| --- | --- |
| common/legacy/spell/SpellDocument.java | 保留扩展的 withName |
| common/legacy/spell/PieceDocument.java | 保留 entry 扩展的 withData |
| client/programmer/ProgrammerEditor.java | 独立草稿、原子替换、25步历史 |
| client/programmer/ProgrammerNumberInput.java | 源字符/Backspace 规则 |
| test/.../client/programmer/ProgrammerEditorTest.java | 两个真实行为测试 |

## Task 1: 无 GL 的 Programmer 草稿与历史

读取同目录global-constraints.md与source-handoff.md；本地源
`Xplat/src/main/java/vazkii/psi/common/spell/constant/PieceConstantNumber.java:42–122`。
使用已准备测试草稿，正式执行前确认它仍符合以下契约。

- [x] **1. 写两个测试和最少无行为声明。**

```java
@Test void draftEditsAndHistoryPreserveNativeExtensionsAndIsolation();
@Test void numberKeystrokesAndGridCommandsRemainUndoableAndCompilable();
```

第一个用真实 Codec 读带 root/entry/piece addon 的固定未知组件文档，
改名、注释和参数后验证独立性；方向6/null被原子拒绝，redo仍可用。
顺序执行26次真实改名，每次再提交相同文档，证明相同值不占历史、
只剩25步undo；分支修改清空redo，UUID保留。
第二个核对源数字输入，编辑 Debug+Number4 到7并实际编译得到7.0，
undo恢复4.0；复制/shift/rotate/mirror只测试本入口历史，不复制既有矩阵。

- [x] **2. 运行真实 RED 并保存当前证据。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerEditorTest'
```

预期是缺失编辑/数字处理的 assertion failure；编译/环境错误不算RED。
保存task-1-red.log、实际新鲜XML和当时完整src，不在之后重建历史。

- [x] **3. 实现最小编辑核心。**

```java
public SpellDocument withName(String name);
public PieceDocument withData(NBTTagCompound data);
public final class ProgrammerEditor {
    public ProgrammerEditor(SpellDocument initial);
    public SpellDocument document();
    public boolean replace(SpellDocument next);
    public boolean undo();
    public boolean redo();
}
public final class ProgrammerNumberInput {
    public static String type(String current, char character);
    public static String backspace(String current);
}
```

null初始创建有效空文档；replace(null/invalid)抛IllegalArgumentException且原状态/历史不变。
Codec write→read后用完整NBT相等判断；实际替换才push深拷贝/清redo，undo上限25。
返回文档独立；不新增公共可变栈、通用命令框架或仅测试用getter。
数字helper无效/无变化返回current，完整复刻源Double.parseDouble与五字符规则。

- [x] **4. 聚焦 GREEN、打包、自审和任务提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerEditorTest' --tests '*SpellDocumentCodecTest' --tests '*SpellGridTransformsTest' reobfJar
```

保存task-1-green.log、新鲜XML/源码/hash；核对实际分发JAR含两个新类且基础字节码Java8。
git diff --check后只stage五个任务文件，提交
`feat: add independent Programmer drafts and edit history`。
task-1-report.md给命令、exit、真实数量、RED/GREEN和未验收边界。

## 审查和继续

- [x] 对本次单任务全部diff做独立规格/质量及整体集成审查，解决承重问题。
- [x] 更新进度与验证记录，保留已通过服务端验收及全部新证据。
- [ ] 接实际客户端快照会话、源目录/屏幕和 Angelica 共享绘制；完整目标保持active。

验收点 `e861a41`：真实RED2/2，定向GREEN24/24及reobfJar成功，
106个Java8基础class。独立规格/质量及增量整体审查无Critical/Important；
继承构建提示保留维护账本。后续会话与目录已有独立计划，不重复235项服务端验收。
