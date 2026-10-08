# Task 2 独立规格与质量审查

## 规格合规性

- ✅ 最终实现符合本任务功能规格；未发现需要修复的缺失、多余功能或理解偏差。审查范围为 `6fdb9c1be7608afa25b39bd041478aba1394671b..fb9dfa5cc415f001933dae11fcd51c5b5621ff73` 的完整审查包，需求唯一输入为 `task-2-brief.md`。证据：`task-2-review-package.md:1`、`task-2-brief.md:38`。
- ✅ 真实 `psi:cad` 注册、单件上限、每次新建 stack、preInit 顺序及注册幂等均有实现与实际 Forge 场景支撑：`src/main/java/vazkii/psi/common/item/base/ModCADItem.java:8`、`src/main/java/vazkii/psi/common/item/base/ModCADItem.java:13`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:21`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:26`、`src/main/java/vazkii/psi/Psi.java:27`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:54`。
- ✅ 槽只写稳定物品 ID；typed canonical string 优先，unknown canonical ID 返回 null；旧 ItemStack compound 兼容读取后转换为 fresh count1/damage0/no-NBT 身份 stack。读取不创建/删除/改写 NBT，copy 替换独立。证据：`src/main/java/vazkii/psi/common/item/ItemCAD.java:38`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:50`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:62`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:90`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:101`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:112`。
- ✅ null/非正 count 的输入组件通过既有 lookup 判空；槽读取也对 null/非正 count CAD 返回 null。为核实新增 setter 对既有 lookup 的契约依赖，进行了单次聚焦检查：`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:13`、`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:24`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:39`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:51`。
- ✅ `getStoredPsi` 先发布 OVERFLOW 查询，再读 raw `storedPsi`，随后 min；regen 保留有限路径二次查询、signed int 加法与仅变化时写入；consume 保留 zero/current=-1 短路及源分支公式。未加入 clamp 或改写无穷容量规则。证据：`src/main/java/vazkii/psi/common/item/ItemCAD.java:75`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:83`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:92`。容量100/raw150/no-op、短缺、零容量、负数、int 溢出、creative、copy 和字节序列化 roundtrip 均有实际断言：`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:132`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:151`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:167`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:176`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:185`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:199`。
- ✅ 每次 stat 查询构造并发布真实 Forge Event，API 保留源六个 accessor；creative 默认优先级给出9/12/-1，LOWEST addon 能改成80并即时改变 regen/consume，unregister 后恢复。证据：`src/main/java/vazkii/psi/api/cad/CADStatEvent.java:8`、`src/main/java/vazkii/psi/api/cad/CADStatEvent.java:22`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:67`、`src/main/java/vazkii/psi/common/item/component/DefaultStats.java:23`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:205`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:234`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:246`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:291`。
- ✅ fixture 以 release8 单独编译，test 依赖 fresh downgradeMainClasses，Launch URL 顺序优先 fixture8/降级 production，无 Psi transformer exclusions。实际 CAD Event 与自定义 listener major52、独立 listenerList、fresh CodeSource 均断言。证据：`build.gradle.kts:35`、`build.gradle.kts:43`、`build.gradle.kts:48`、`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:22`、`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:57`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:208`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:215`、`evidence/task2-final-cad.xml:7`。
- ✅ 无输出目录配置时的 build 确实执行 fresh 路径，并完成 test/build：`evidence/task2-clean-start-full.log:1`、`evidence/task2-clean-start-full.log:83`、`evidence/task2-clean-start-full.log:85`、`evidence/task2-clean-start-full.log:122`。控制者独立 inspection 与实现者 artifact evidence 均记录154 tests、零失败/错误/跳过、50个 base class major52 和相同 JAR hash：`evidence/controller-task-2-inspection.json:2`、`evidence/controller-task-2-inspection.json:114`、`evidence/controller-task-2-inspection.json:203`、`evidence/task2-artifact.json:3`。
- ✅ ICAD 只增加本任务六项能力，未用默认值占位剩余能力；入口/common 的客户端引用检查与36份 JSON 字节一致性有 artifact 证据：`src/main/java/vazkii/psi/api/cad/ICAD.java:5`、`evidence/task2-artifact.json:7`、`evidence/task2-artifact.json:8`。完整 diff 未改依赖锁、删除旧测试或重写既有玩家/能量/编译器模块：`task-2-review-package.md:8`。
- ⚠️ 初次 TDD 循环确实不满足先行为 RED 的要求；报告明确承认，不能追溯称为合规循环。重启后的 XML 确实证明槽、battery、stat 三项 AssertionFailedError；独立顺序 RED 也是真实40 vs10失败，最终三项均 GREEN：`task-2-report.md:18`、`evidence/task2-red-skeleton-assertions.xml:5`、`evidence/task2-red-skeleton-assertions.xml:25`、`evidence/task2-red-skeleton-assertions.xml:45`、`evidence/task2-red-order.xml:5`、`evidence/task2-final-cad.xml:2`。最终 diff/XML 不能独立证明删除后重写的全过程或其认知独立性；这些仍是 `task-2-report.md:18` 的过程声明。本审查认可可见的行为 RED/GREEN 证据与最终实现，不认可原始失败编译为有效行为 RED。
- ⚠️ 本任务 diff 不重新验证任务1全部解码/原子替换边界或全局5/173行为计数；这些属于既有验收范围。报告没有扩张客户端、专服、联机、Angelica 渲染验收：`task-2-brief.md:16`、`task-2-brief.md:18`、`task-2-brief.md:22`、`task-2-report.md:58`、`evidence/controller-task-2-inspection.json:204`。

## 优点

- 核心实现很小，职责明确：Event 为可修改查询结果，DefaultStats 为监听器，ModCADItem 为注册，ItemCAD 为身份槽和源电池算法；未为未移植能力增加占位 API。证据：`src/main/java/vazkii/psi/api/cad/CADStatEvent.java:8`、`src/main/java/vazkii/psi/common/item/component/DefaultStats.java:13`、`src/main/java/vazkii/psi/common/item/base/ModCADItem.java:6`、`src/main/java/vazkii/psi/common/item/ItemCAD.java:16`、`src/main/java/vazkii/psi/api/cad/ICAD.java:5`。
- 测试验证真实注册物品、NBT、正式 transformer 和 EventBus；battery side-effect listener 对读顺序作了可观察断言，signed arithmetic 与 byte roundtrip 避免只验证常见正数路径或 NBT 浅引用假象。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:56`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:154`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:183`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:199`、`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:27`。
- Unknown canonical NBT 与 malformed typed key 都有不改 tag 的断言；事件重复查询、creative/addon/unregister 链均有断言，而非仅凭类名或日志宣称事件成功。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:112`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:123`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:238`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:252`、`src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:259`。

## 问题

### Critical / 关键（必须修复）

- 无。

### Important / 重要（应当修复）

- 无。

### Minor / 次要（锦上添花）

- M1：最终 clean build 输出仍有既有工具链告警：`evidence/task2-clean-start-full.log:9`、`evidence/task2-clean-start-full.log:10` 是 `indentWithSpaces` 弃用提示；`:57`、`:59` 是 `compilePatchedMcJava` 的 deprecated/unchecked 编译提示。审查规范要求把告警/噪声记录为发现。它们并非新 CAD 代码编译失败，不阻断本任务；建议后续在工具链维护范围修复弃用配置，并明确归类生成 Minecraft 源码提示，避免笼统声称整个 build 输出无告警。证据：`evidence/task2-clean-start-full.log:55`、`evidence/task2-clean-start-full.log:122`。

## 聚焦检查与验证边界

- 已一次完整读取给定 diff，未重新导出 diff、运行 git 命令、扩大到全项目或重跑任何测试。审查原始 RED/GREEN XML、最终 clean build 日志与两份 artifact/inspection JSON；所依据的实际检查输出见 `evidence/task2-red-skeleton-assertions.xml:2`、`evidence/task2-final-cad.xml:2`、`evidence/task2-clean-start-full.log:122`、`evidence/controller-task-2-inspection.json:2`。
- 风险1：launcher hunk 在 try/catch 中途截断，无法凭包上下文确认资源/global恢复；单次查看未展示的尾段，确认 finally 恢复 Launch.classLoader、blackboard、context loader：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:74`。
- 风险2：事件成功是否经过正式 transformer 而非绕过；单次查看 runtime 初始化段，确认 transformer 与 fixture 同 loader、官方事件 listenerList 独立，以及真实 FML/vanilla bootstrap：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:27`、`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:38`、`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:46`。
- 风险3：新增 setter/查询依赖既有 lookup 对 empty stack、定义优先/接口回退的契约；单次读取该小型 API，确认其判空和分支与调用一致：`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:13`、`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:24`、`src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:32`。
- 未修改 production、index、HEAD，也未派子代理；唯一新增文件为本报告。

## 评估

**任务质量：通过。** Critical 0，Important 0，Minor 1。

**理由：** 最终实现、真实场景断言与 fresh clean build/artifact 证据相互一致，槽身份/NBT只读、源 signed 电池算术和事件链的核心风险均得到覆盖。初始 TDD 违规保留为历史过程约束，重启后的真实断言 RED/GREEN 与最终证据支持验收；剩余工具链告警不阻断本任务。
