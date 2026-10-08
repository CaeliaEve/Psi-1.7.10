### 规格合规性

- ✅ 任务 1 可从 diff 核实的实现符合规格；未发现缺失、多余或理解偏差。审查范围为 `1219566e1a359ec47dc8ec678d6d3e53c6ca96df..cee402519d29bd2143dfc0c2258f0a345ef4c551`，以 `task-1-review-package.md:1` 指定的完整 diff 为输入。
- ✅ 固定八个 stat 来源及 DYE 与要求一致：`src/main/java/vazkii/psi/api/cad/EnumCADStat.java:5`、`src/main/java/vazkii/psi/api/cad/EnumCADComponent.java:5`。
- ✅ 不可变定义、缺省 stat=0、颜色 opaque alpha、可选 assembly model 得到实现；构造和访问不共享可变 map：`src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java:15`、`:32`、`:40`；可变性与非法构造测试位于 `src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:321`、`:354`。
- ✅ 解码严格匹配 type/stat 名，拒绝跨类型 stat、非法 dye color、非整数/超 int 值，接受 signed int；该实现注释明确是 legacy adapter：`src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java:24`、`:87`、`:103`、`:111`、`:134`；对应真实解析测试在 `src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:283`、`:296`。
- ✅ `replaceAll` 先验证私有快照再通过 volatile map 单次发布，失败不动旧表；定义为 final 且构造已验证，无可变子类绕过入口：`src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java:28`、`:35`、`:44`、`src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java:8`；有效后非法输入保留 iron=70 的测试在 `src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:340`。
- ✅ 显式 36 项清单同时驱动加载与生产物品注册；注册幂等、固定 psi 域、单件 stack；动态 Rainbow/Psi 未注册：`src/main/resources/data/psi/psi/cad_component/builtin.txt:1`、`src/main/java/vazkii/psi/common/item/base/ModCADComponents.java:22`、`src/main/java/vazkii/psi/common/item/component/ItemCADComponent.java:15`、`src/main/java/vazkii/psi/Psi.java:27`；真实 preInit、36 稳定 ID/stack limit、动态项空值测试在 `src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java:24`、`:44`、`:51`。
- ✅ 查找按稳定物品 ID 定义优先，无定义才回退 ICADComponent，空 stack 为 null/零值，读取无 NBT 写操作：`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:14`、`:18`、`:25`、`:33`；NBT roundtrip、空/普通物品、真实 addon 77→14 和 generic item 获得定义的断言在 `src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java:53`、`:63`、`:75`、`:88`。
- ✅ 复用现有 Forge bootstrap，active container 改为 psi，并增加 CAD 路由；未复制 bootstrap：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:52`、`:57`。全包 Psi transformer exclusion 被移除，CADStatEvent 不在新增前缀内：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:55`。
- ✅ 36 静态数据的期待是测试字面量而非生产 parser 计算，覆盖每项 type/stat/color/model：`src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:19`、`:272`；资源专用 `-text` 防止 Windows 换行转换：`.gitattributes:2`。
- ✅ 变更清单没有依赖锁、verification、build.gradle.kts、玩家/能量/编译器 production 模块或客户端源码修改：`task-1-review-package.md:8`；未把后续 CAD/event/battery、动态染色器或游戏运行算作完成：`task-1-report.md:61`。
- ⚠️ 历史 missing RED/behavior RED 是否确实先于实现，不能从最终 diff 独立核实；报告给出归档的 `evidence/task-1-red-missing.log` 和 `evidence/task-1-red-assertions-xml/`，不应仅把当前测试存在当作 TDD 顺序证据：`task-1-report.md:38`、`:40`。控制者已另行告知其读取 contemporaneous RED log 及两套 assertions XML，核实 5+1 项真实 AssertionFailedError；本审查保留自身证据边界，并由控制者账本记录该核实。
- ⚠️ 真 Java8 production CADStatEvent 经官方 transformer 的行为属于后续任务，任务 1 没有事件实现或验收，不能从本 diff 宣称满足；此处排除列表仅确保没有重新全包排除 Psi：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:55`、`task-1-report.md:61`。客户端、专服、联机和 Angelica 渲染也没有本任务运行证据。

### 优点

- 不可变定义与 registry 发布边界清楚，替换失败不会暴露部分表，测试实际断言旧表保留及输入 map 隔离：`src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java:35`、`src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:321`。
- Fixture 调用真正 production preInit，并使用真实 GameRegistry、ItemStack 与 NBT 验证跨边界行为，避免 fixture 自行注册 CAD 物品形成假阳性：`src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java:24`、`:31`、`:58`。
- 文件职责与简报一致，新增 production 单元保持紧凑；独立 decoder 不引用 Minecraft，ItemStack lookup 单独承接游戏边界：`src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java:1`、`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:3`。

### 问题

#### Critical（必须修复）

- 无。

#### Important（应当修复）

- 无。

#### Minor（锦上添花）

- **最终构建输出仍有配置告警。** `evidence/task-1-final-head-build.log:7` 提示 Eclipse JDT `4.19.0` 应改为 `4.19`，`:8`、`:9` 提示 Spotless `indentWithSpaces` 已弃用。根据审查模板，测试/构建噪声也须记录；这些输出让最终验证并非完全干净，并增加后续工具升级维护负担。建议在独立构建维护改动中按当前插件要求调整版本表示和格式配置，再确认告警消失。它们没有导致本次构建或测试失败，diff 也未修改其配置来源，因此不构成本任务功能阻断。

### 检查与证据边界

- 检查：完整 diff 分段读取是为了避免工具输出截断；未重新导出 git diff，未读取全项目，未重跑任何测试，未修改 production、索引或分支。
- 聚焦检查理由：报告声称最终 HEAD 构建通过且明确保留继承告警，需排除版本/产物声明不匹配与告警被隐藏的具体风险；仅补读 `evidence/task-1-final-head-build.log`、`.exit`、`task-1-final-head.txt` 与 `task-1-artifact-source-check.json`。未额外读取 changed production 文件。
- 检查结果：`evidence/task-1-final-head.txt:1` 为审查 HEAD，`evidence/task-1-final-head-build.exit:1` 为 0，`evidence/task-1-final-head-build.log:54` 显示实际 test 执行，`:84` 为 BUILD SUCCESSFUL。记录中的 151 tests/0 failure/error/skip、36 资源跨 source/copy/blob/三种 JAR SHA 相同、runtime/dev 44 base classes 全 major52 与报告一致；这是归档证据核对，未独立重新计算产物哈希或实际启动 Java8 游戏。

### 评估

**任务质量：通过。** 发现数：Critical 0，Important 0，Minor 1；另有 2 项明确的验证边界，均不作为任务 1 规格缺陷。

**理由：** 生产实现满足任务 1 的注册、解码、可扩展查找与数据所有权契约，测试验证真实边界且最终构建记录通过。保留配置告警应记录和维护；后续事件/gameplay 验收与历史 TDD 顺序仍应由各自证据关卡核实。
