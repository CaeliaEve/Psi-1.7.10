# CAD 静态组件、属性事件与电池：整体架构/代码审查

审查结论：**本阶段规格与最终代码质量通过，可以接受本阶段并进入下一 CAD/player 实现及运行验证阶段。** 发现数为 **Critical 0、Important 0、Minor 1**；Minor 是已保留的工具链告警，不阻断继续工作。这个结论不构成真实游戏、完整 CAD、173 项内容或 Angelica 适配验收。

## 范围与依据

- Base：`6600d09feae539874526c8d39296316b701bf399`；Head：`89b46160ba203da0d2d4b3bb4e03da06f4ac57af`。
- 完整差异依据 [cad-review-package.md](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/cad-review-package.md:1)，按段完整读取，未重新推导 Git 范围。
- 需求依据 [实现计划](E:/codex/Psi-1.7.10/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md:1)，审查标准依据 [code-reviewer.md](C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md:1)。完成前验证规范已读取；遵守本次只读审查、不要重复运行已记录测试的任务约束，明确区分归档验证和本次新执行的只读核对。
- 已读取同 workspace 的 `progress.md` 全部 deferred/boundaries、两份 task report、两份 task review、`validation-draft.md` 和 `next-stage-notes.md`。各独立审查通过只作为输入，整体结论来自完整实现、跨任务调用和实际记录核对。
- 未修改 production、index、HEAD、公开 progress/parity；未派子代理；唯一新增文件是本报告。未重新运行 Gradle 测试或游戏。

## 优点

1. **数据与游戏边界职责清楚，替换拥有原子发布语义。** 不可变 `CADComponentDefinition` 在构造时验证 stat 所属类型并复制 map，访问者不能改写内部数据；独立 registry 在完整验证私有快照后才发布 volatile 表，错误输入保留旧表。Minecraft 的 ItemStack/注册身份查询放在 lookup，未把 Gson 解析、Forge 注册与 NBT 迁移混在一起。证据：[CADComponentDefinition.java:15](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java:15)、[CADComponentRegistry.java:28](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java:28)、[CADComponentRegistryTest.java:321](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java:321)。

2. **两项任务的注册和查询链连贯。** 同一稳定清单驱动 36 定义与实际静态物品注册，preInit 按 components → CAD → creative subscriber → 原玩家 lifecycle 执行。CAD 安装和 stat 查询都使用同一 `CADComponentLookup`，保留定义优先、无条目才接口回退；generic 注册物品和真实 addon 的 77→14 覆盖通过实际 Forge 场景断言。证据：[Psi.java:27](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/Psi.java:27)、[ModCADComponents.java:22](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/base/ModCADComponents.java:22)、[CADComponentLookup.java:24](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/api/cad/CADComponentLookup.java:24)、[LegacyCADScenarios.java:75](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java:75)。

3. **NBT 兼容没有偷换数据所有权。** 新槽只保存稳定物品 ID，canonical typed string 优先；旧 ItemStack compound 读取后仍转换为新 count1/damage0/no-tag 身份 stack。未知 canonical ID 不回落到旧槽，也不删除标签；错误类型可按规定回退旧 typed compound。测试实际覆盖 copy 隔离和压缩字节序列化 roundtrip，避开 vanilla write/load 可能共享原 compound 的 fixture 假设。证据：[ItemCAD.java:38](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:38)、[ItemCAD.java:50](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:50)、[LegacyCADItemScenarios.java:62](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:62)、[LegacyCADItemScenarios.java:154](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:154)。

4. **事件和电池测试检查可观察行为。** 查询每次发布真实 Event；默认创造监听器保持 addon 后续修改能力。重复查询、事件身份/初始值、独立 listenerList、非取消属性和 LOWEST 修改 80 后的实际 regen/consume 都有断言。`BatteryWrite` 监听器把 raw 值改为 40，验证 stat 查询发生在 raw 读取之前；负输入、int 溢出、无限分支、无变化不写入也有实际断言。证据：[ItemCAD.java:67](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:67)、[ItemCAD.java:75](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/ItemCAD.java:75)、[DefaultStats.java:23](E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/item/component/DefaultStats.java:23)、[LegacyCADItemScenarios.java:176](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:176)、[LegacyCADItemScenarios.java:199](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java:199)。

5. **Java8/Forge 验证路径覆盖了真正的加载风险。** release8 fixture 在 URL 顺序中先于 native fixtures，fresh downgrade production 先于原编译目录/MR/JAR，test 具有显式任务依赖；全部 Psi transformer exclusions 移除。测试核对 CAD event 和 subscriber major52、fresh CodeSource 与官方 transformer，finally 恢复 Launch globals/context loader。现有 14 个 suite 的 145 项计数仍完全保留。证据：[build.gradle.kts:35](E:/codex/Psi-1.7.10/build.gradle.kts:35)、[LegacyForgeFixtureLauncher.java:22](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:22)、[LegacyForgeFixtureLauncher.java:74](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:74)、[LegacyForgeFixtureRuntime.java:27](E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:27)。

## 问题

### Critical（必须修复）

无。未发现本阶段范围内的数据丢失、注册/查询功能损坏或事件加载绕过。

### Important（应该修复）

无。未发现两项实现整合后的规格缺失、架构阻断或需要补跑测试才能判断的未解决功能风险。

### Minor（锦上添花）

**M1：继承的构建工具链告警仍然存在。**

- File:line：[task2-clean-start-full.log:8](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-clean-start-full.log:8) 建议 Eclipse JDT 版本 `4.19.0` 改为 `4.19`；[同文件:9](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-clean-start-full.log:9) 和下一行提示 `indentWithSpaces` 弃用；[同文件:57](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-clean-start-full.log:57)、`:59` 是生成 Minecraft 源码的 deprecated/unchecked 提示。
- 影响：没有造成本次失败，但输出不能声称 warning-free；配置弃用会给后续插件升级增加维护成本。
- 建议：在独立工具链维护改动中修复配置表示/弃用接口，明确归类生成 Minecraft 提示，不在 CAD 功能变更中关闭检查。两个任务保留的 deferred Minor 归并为这一项，不重复计数。它不阻断本阶段接受或下一阶段。

## 规格与整合评估

| 契约 | 整体核对结果 |
| --- | --- |
| 36 静态定义/物品、稳定 ID、单件上限 | manifest、字面量期待、实际 preInit 注册和产物资源记录一致；Rainbow/Psi 两项保持未注册。 |
| 固定 stat 来源、颜色/model 与严格旧平台解码 | 八 stat 来源准确；signed int、缺省0、opaque dye、可选 assembly model、跨类型拒绝均实现。没有要求或声称现代 Codec 全异常输入等价。 |
| immutable/replaceAll/lookup 扩展 | constructor 验证与 map 隔离、完整快照原子发布、失败保留表、定义优先/接口回退实现连贯。 |
| CAD canonical/legacy 槽 | typed canonical 优先；只存物品身份；旧 compound 只读兼容；fresh stack、未知 ID 保留、无读创建 NBT、copy/byte roundtrip 隔离满足范围。 |
| Forge stat/creative/addon | 非取消事件、六个 source accessor、所有查询重新发布、9/12/-1 默认值和后续 addon 修改链一致。 |
| raw battery/source signed 算术 | `storedPsi`、先 stat 后 raw、min、有限 regen 两次查询、无变化不写入、consume 两个短路和返回余量均吻合源。没有自行 clamp 负数或溢出。 |
| Java8 fixture 与既有玩家 fixture | release8 fixtures/fresh production 优先，无 Psi transformer exclusions，真正 FML/vanilla bootstrap 和全局恢复保留；原玩家/能量/编译器源码没有被重写，原 suite 数量保持。 |
| ICAD 与后续能力 | API 只公开本阶段六项能力；未以默认值占位 time/memory/magazine/casting 等未移植内容。 |

聚焦补读仅用于完整 diff 未展示的 launcher finally/runtime bootstrap 上下文、既有 `PsiPlayerLifecycle` 的 EventBus 接口，以及原 `Xplat/common/item/ItemCAD.java` 的 stat/battery 公式。源 [ItemCAD.java:553](E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/item/ItemCAD.java:553)、`:560`、`:576` 与本阶段 signed 电池算法和发布顺序一致；没有因常见直觉改写源行为。没有扩大扫描全项目。

## 实际验证证据与独立核对

1. **任务1 RED/GREEN。** 本次读取归档 XML：最终 assertion RED 为 registry 5 项加实际注册 1 项，共 6 个 `AssertionFailedError`、零 error/skip；targeted GREEN 为同 6 项零 failure/error/skip。此前 missing RED 的两个 `AssertionError` 有明确 ClassNotFoundException，未把最初 skeleton NPE 当作 assertion-only RED。最终 full XML 为 151 项，实际 final-head build/exit 为成功/0。详见 [task-1-report.md:38](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/task-1-report.md:38) 与 `evidence/task-1-red-assertions-xml/`、`task-1-green-xml/`、`task-1-full-final-xml/`。

2. **任务2有效行为 RED。** [task2-red-skeleton-assertions.xml:2](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-red-skeleton-assertions.xml:2) 记录 3 项真实 AssertionFailedError：battery100→0、EFFICIENCY70→0、槽应有 tag true→false；[task2-red-order.xml:5](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-red-order.xml:5) 记录副作用顺序40→10。最终 [task2-final-cad.xml:2](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-final-cad.xml:2) 三项零失败，并保留 major52/fresh CodeSource/独立 listenerList/probePosts=2 输出。编译失败和 fixture 假设错误独立记录，不计入行为 RED。

3. **Fresh clean-start build。** [task2-clean-start-full.log:1](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-clean-start-full.log:1) 记录配置前 main/downgrade 输出均不存在；`:83` 先执行 fixture compile、`:85` 执行 downgradeMainClasses、`:90` 执行 test；`:122` 为 BUILD SUCCESSFUL、`:124` 为 GRADLE_EXIT=0。这与任务依赖、launcher URL 顺序和实际 event CodeSource 相互印证，未依赖陈旧 JAR 假定事件成功。

4. **本次新执行的只读核对。** PowerShell 读取当前 `build/test-results/test/TEST-*.xml` 并统计，得到 **17 suites、154 tests、0 failures、0 errors、0 skipped**；每个 suite 的测试数与控制者 inspection 相同。再对比 task1-final XML 中排除 CAD 新增 suite 后的原 suite，得到 **14→14 suites、145→145 tests，每个原 suite 数量完全一致**。这些是对现有实际报告的新检查，没有宣称本次重新执行了测试。控制者的更早 baseline 对照亦记录一致：[controller-baseline-suite-check.json:2](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/controller-baseline-suite-check.json:2)。

5. **产物核对。** 本次 `Get-FileHash -Algorithm SHA256` 的当前 runtime JAR 为 `e0f72828b1937b3a9ef5f4add34067acb28b064737173ec4f740a458366cc1db`，与实现者和控制者两份记录相同。归档 inspection 记录 50 个 runtime base classes 全 major52、36 个资源 SHA 一致；其已读取脚本确实对 base Psi classes 检查直接 client/LWJGL/Angelica GLSM 字节引用，并对资源核对 inventory 与磁盘。[controller-task-2-inspection.json:114](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/controller-task-2-inspection.json:114)、[inspect-delivery.py:24](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/inspect-delivery.py:24)、[task2-artifact.json:3](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/evidence/task2-artifact.json:3)。本次未重算全部 resource/committed blob hashes 或重新做 checkout；任务1已保留36/36 checkout转换 RED、0/36 GREEN和 source/copy/blob/JAR 检查。

本次一个归档 XML 汇总 PowerShell helper 首次因 `foreach ... |` 管道语法错误退出1；改为数组收集后重执行退出0并检查全部行。该错误只属于审查读取命令，不是 production/test RED，不影响任何既有证据文件。

## TDD 过程与验证边界

任务2首次循环**违反测试先行要求**：只有缺类编译失败就写完整实现，不能事后称为合规行为 RED。报告承认这一点，控制者账本保留该偏差和重启说明：[task-2-report.md:18](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/task-2-report.md:18)、[progress.md:12](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/progress.md:12)。

重启 XML 独立证明三项功能断言确实失败，独立顺序 RED 与最终 GREEN/build/artifact 也可核对；**最终 diff/XML 不独立证明删除后重写的全过程或认知独立性**。删除/重写属于实现者过程报告与控制者账本声明，应保留归属，不能包装为产物直接证明的事实。这条边界已经明确保留在 [progress.md:14](E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-08-psi-legacy-cad-stats/progress.md:14)。据此认可最终规格/代码质量与可见行为证据，不抹去原始违规，也不单凭该历史过程先行降低最终代码评级。

本阶段 fixture 在 JDK25 中加载 Java8 production/fixture 字节码并经正式 Forge transformer；major52 和静态引用检查不是实际 Java8 game launch。当前不存在客户端、专服、联机或 Angelica 渲染验收证据。

所有 parked 边界继续保留：Rainbow/Psi dynamic colorizers，外部定义文件覆盖/重载/同步，time/向量 memory/弹仓与 selected slot、crafting、实际 spell container/cost modifiers/casting、玩家 tick/hurt/取消 regen 及执行顺序、网络同步、材质/模型、CAD Assembler/Programmer GUI、Angelica HUD/render。**静态组件36/38与 spell behavior5/173没有扩张为完整移植。** `next-stage-notes.md` 中的源研究只为下一规格提供风险线索，不算已运行行为。

## 建议与最终评估

- 控制者可按本结论接受并归档本阶段，更新公开 validation/progress/parity 的具体实现范围；原始失败记录、TDD偏差和所有边界继续保留。
- `validation-draft.md:30` 的 pending 文本应按最终状态更新；`:60` 的删除/重写叙述建议明确为实现者报告，另说 XML 独立核实到 RED/GREEN，保持与账本证据边界一致。这是正式公开说明的收尾建议，不是 production 功能阻断。
- 下一 CAD/player 规格应明确 sole-CAD inventory 身份规则、实际电池与能量 helper 的桥接、cancellable regen/tick/hurt/sync 的阶段顺序，并分别建立行为测试和真实客户端/专服/联机/Angelica 运行关卡；不得直接从本阶段154项测试推出这些行为。

**可以合并/接受本阶段吗：是。**

**整体规格：通过。整体最终代码质量：通过。可以进入下一 CAD/player 阶段：是。** 注册、lookup、identity NBT、源电池算法、Forge事件与 fresh Java8加载形成一致链路；实际报告与产物记录支持本阶段接受，未发现 Critical/Important 缺陷。Minor工具链告警和明确的历史/运行验证边界继续保留，完整173内容/Angelica任务仍未完成。
