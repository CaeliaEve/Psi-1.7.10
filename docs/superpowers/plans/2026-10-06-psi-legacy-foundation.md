# Psi 1.7.10 第一阶段：构建与存储底座实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [x]`）语法跟踪进度。

**目标：** 建立独立的 Forge 1.7.10 Psi 工程，锁定 Angelica 接口，交付真实旧版 NBT 法术存储和网格变换，为编辑、编译、施法闭环提供可测试的底座。

**架构：** 新工程位于 `E:/codex/Psi-1.7.10`，原工程保持为内容来源。先完成这一可独立测试的子系统，再继续第一阶段的编译器、玩家能量、CAD、Programmer、网络和客户端计划。存储层保留尚未迁移组件的数据，不能因组件未注册而删除原法术内容。

**技术栈：** Forge 10.13.4.1614、GTNHConvention 2.0.27、Gradle 9.4.0、隔离 OpenJDK 25、JVM Downgrader、Angelica、GTNHLib、JUnit 5。

## 全局约束

- 以已批准的 `2026-10-06-psi-1.7.10-angelica-design.md` 和 `psi-1.7.10-source-inventory.json` 为最终功能基准。此计划不把最终目标缩减为存储库或核心版本。
- Java 8 基础字节码；构建工具使用 JDK 25。工具路径只对当前进程设置，不能修改全局 Java/PATH。
- Angelica 是强依赖；common 类不引用客户端、GLSM 或 LWJGL 类型。第一版入口没有虚假注册或空法术实现。
- 使用真实 Forge/Minecraft NBT 类型；不能用自己实现的假 NBT 类替代集成测试。
- 本计划仅创建 `common/legacy/spell` 存储类型，不复制并修改原版 API 类。后续法术执行层消费这些文档类型。
- 每个功能先运行失败测试，保存失败原因，再实现并运行通过测试。源码缺失的编译错误不作为红灯证据；反射缺类的测试必须转为明确断言失败。
- 新工程初始化 Git 并使用 `port/legacy-foundation` 分支；不复制任何现有 `.git`。提交不发布到远端。
- 保留 Psi 作者署名、源码许可来源和修改说明；不更改原项目版权头。
- 每个任务保存命令、退出码与测试报告；构建失败不能记作代码测试失败。

## 文件职责

| 文件（相对新工程） | 职责 |
|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` | 旧版构建、测试、字节码降级 |
| `dependencies.gradle`, `gradle/wrapper/*`, `gradlew*` | 精确依赖与可复现入口 |
| `src/main/java/vazkii/psi/Psi.java` | Forge mod 身份和硬依赖声明 |
| `src/main/java/vazkii/psi/common/legacy/spell/SpellDocument.java` | 名称、UUID、9×9 网格、所需模组记录 |
| `src/main/java/vazkii/psi/common/legacy/spell/PieceDocument.java` | 未解释组件 NBT 的独立副本及参数方向 |
| `src/main/java/vazkii/psi/common/legacy/spell/SpellDocumentCodec.java` | 当前/历史法术标签读取、版本校验、格式边界 |
| `src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java` | 旋转、镜像、平移；同步坐标和参数方向 |
| `src/test/java/vazkii/psi/ModContractTest.java` | 真实 Forge annotation 和专服隔离契约 |
| `src/test/java/vazkii/psi/common/legacy/spell/*Test.java` | NBT 往返、异常输入、别名隔离、网格变换 |
| `docs/build-baseline.md`, `docs/progress.md` | 构件/校验值、实际进度及未验证项目 |
| `LICENSE`, `NOTICE`, `README.md` | 来源、修改归属、准确的可用范围与构建方法 |

## 任务 1：可构建的 Forge 身份与 Angelica 依赖

- [x] 复制 ExampleMod 的 Gradle wrapper，使用 Angelica 已使用的 Gradle 9.4.0；settings 插件锁定 2.0.27。不复制样例 Java 源码、发布配置或任何 Git 元数据。
- [x] 使用隔离 JDK 25 运行 `gradlew.bat --version`，记录实际版本。Foojay 不可达时从 OpenJDK 官方 archive 下载 Windows x64 包并核对官方 SHA-256。
- [x] 读取 GTNH Maven 元数据，下载明确版本的 Angelica dev JAR，检查 TESR API version 2 以及 GLSM 包是否存在，再写精确依赖；不能只依据 mod 版本号猜接口。
- [x] 写 `ModContractTest`，通过反射加载 `vazkii.psi.Psi`，缺类时用 `fail("Forge Psi entry point is not implemented")` 产生预期红灯。检查真实 `cpw.mods.fml.common.Mod` 的 modid、1.7.10 范围和硬依赖，并从入口及 common 代码验证服务端类可加载。

```java
Class<?> entry;
try { entry = Class.forName("vazkii.psi.Psi", false, getClass().getClassLoader()); }
catch (ClassNotFoundException absent) { fail("Forge Psi entry point is not implemented"); return; }
Mod mod = entry.getAnnotation(Mod.class);
assertNotNull(mod);
assertEquals("psi", mod.modid());
assertTrue(mod.dependencies().contains("required-after:angelica"));
assertEquals("[1.7.10]", mod.acceptedMinecraftVersions());
```

- [x] 运行 `gradlew.bat test --tests vazkii.psi.ModContractTest`，确认失败确实源于入口未实现。
- [x] 实现最小 `@Mod` 入口及必要元数据；不在入口初始化客户端渲染。
- [x] 运行定向测试、`gradlew.bat build`，核对产物 Java 8 基础字节码、mod 元数据和依赖版本。记录依赖 JAR SHA-256 与解析结果；使用 Gradle dependency locking/verification 固化成功解析的构件。
- [x] 自审、任务审查通过后提交：`build: establish Forge 1.7.10 and Angelica baseline`。

## 任务 2：可恢复全部组件数据的法术 NBT

存储契约：文档 `SpellDocument(String name, UUID uuid)`；`put(int x,int y,PieceDocument piece)`；`get(int x,int y)`；`name()`；`uuid()`。组件 `PieceDocument(NBTTagCompound data)` 与 `data()` 均深拷贝。编码器 `read(NBTTagCompound)` 和 `write(SpellDocument)` 返回新对象，不修改输入。

- [x] 先写基于真实 `NBTTagCompound`/`NBTTagList` 的 fixture：`validSpell`、`spellName`、`uuidMost`、`uuidLeast`、`modsRequired`、`spellList`；每个条目 `x/y/data`，组件 `key/params/comment` 并含额外数值、列表和嵌套 NBT。
- [x] 使用反射加载未实现的 codec，缺类转断言失败；运行定向测试取得红灯证据，再实现以下接口。类型存在后测试改为直接调用。

```java
UUID id = UUID.fromString("b01f49f1-f14f-4d93-aed7-823532a17204");
SpellDocument spell = new SpellDocument("向量测试", id);
NBTTagCompound piece = new NBTTagCompound();
piece.setString("key", "_constant_number");
piece.setString("comment", "参数与未知数据必须保留");
piece.setDouble("constantValue", 2.5);
spell.put(2, 7, new PieceDocument(piece));
SpellDocument restored = SpellDocumentCodec.read(SpellDocumentCodec.write(spell));
assertEquals(id, restored.uuid());
assertEquals(2.5, restored.get(2, 7).data().getDouble("constantValue"));
```

- [x] 读取兼容 `spellPosX/spellPosY/spellData` 和 `spellKey` 的历史标签；保留组件 key 原值以避免未知插件 ID 丢失。写出当前 `x/y/data` 格式，根写入 `psiLegacyFormat=1`。
- [x] `validSpell=false`/缺失时返回 `null`，保持原版行为；未来版本号、超界/重复位置、超过 81 条、错误 NBT 类型用 `IllegalArgumentException` 拒绝，并包含字段说明。未知组件 ID 合法且原样保存。
- [x] 名称、UUID、注释、方向、参数之外的组件数据、mod 记录均往返一致；无 UUID 的历史文件只在首次读取生成一个，后续写入保持它。未识别根标签也保留，防止升级丢失扩展内容。
- [x] 深拷贝测试分别修改原始输入、取出的组件数据、编码结果和复制文档，确认均不影响源文档。
- [x] 运行 `gradlew.bat test --tests '*SpellDocumentCodecTest'`，在输出中核实测试数和零失败；审查后提交 `feat: preserve Psi spells with legacy NBT`。

## 任务 3：网格编辑变换保持法术语义

侧序沿用当前源码：OFF=0, TOP=1, BOTTOM=2, LEFT=3, RIGHT=4。方法：`rotate(SpellDocument, boolean ccw)`、`mirrorVertical(SpellDocument)`、`shift(SpellDocument, int dx,int dy,boolean apply)`。原版 `rotate(false)` 为坐标 `(x,y)→(y,8-x)`，参数 TOP→LEFT、BOTTOM→RIGHT、LEFT→BOTTOM、RIGHT→TOP；不能按方法名擅自改变原行为。

- [x] 先写旋转测试：组件 `(2,7)`、参数值 TOP=1，`rotate(false)` 后在 `(7,6)` 且参数 LEFT=3；反向旋转恢复 `(2,7)` 和 TOP。先观察红灯。
- [x] 实现旋转并检查所有组件，包括未知 ID。对每个 `params` 的整数方向同步变换；OFF 保持 0，非法方向在读取时拒绝。
- [x] 先写镜像测试：`(2,7)→(2,1)`，TOP↔BOTTOM，LEFT/RIGHT 不变；镜像两次返回原文档。
- [x] 实现镜像，定向测试确认通过。
- [x] 先写平移测试：边界 `(8,2)` 右移失败且数据不变；可行的 dry-run 返回 true 且不改变网格；apply 移动位置但不改方向；空网格返回 false。
- [x] 实现平移，任一组件超界时保证整个文档不被部分修改。
- [x] 运行 `gradlew.bat test build`，核对 NBT 测试不回归；审查后提交 `feat: retain spell grid editing transforms`。

## 验收和继续顺序

- [ ] 本计划完成标准：真实 Forge 构建成功、硬依赖构件接口已检查、NBT 与变换测试通过、来源署名与依赖锁定可检查。
- [ ] 不把以上结果称为游戏可玩、施法已完成或完整移植。客户端/专服启动须另有实际日志；光影、SDL、多客户端未运行则明确记录未验证。
- [ ] 下一计划继续第一阶段：保留当前编译器依赖顺序/环检测/参数类型与元数据，接入真实基础组件和执行上下文；随后能量玩家存储、CAD/Programmer/网络、HUD/GUI。
