# Psi 1.7.10 基础编译器整体审查

日期：2026-10-08。依据：C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md 及 subagent-driven-development/SKILL.md 的最终宽范围审查规则。

**审查范围：** Base 24583b2cd510b7ea76354eb548c82d8da998593e → Head cf4ba3b7e4dbf5761b1e30f9311d4aa18c244c0c。唯一聚合包 compiler-review-package.md 列出的 9 个提交、25 个文件；采用基础编译器计划及 docs/approved-design.md，接受此前存储/构建底座的验收。仅写本报告，未修改源码、构建配置、索引、HEAD 或分支。

**结论：规格合规性通过，代码质量通过，可以进入独立玩家能量计划。** Critical 0 / Important 0 / Minor 3，其中 2 项是继承的构建维护事项，1 项是账本中的源码描述精度问题；均不阻塞下一数值/持久化子计划。没有发现新增承重代码缺陷。本结论接受基础编译器子计划，不代表第一阶段游戏闭环或完整 173 组件及全部内容已经交付。

## 优点

- **存储、身份解析与编译快照职责清楚。** PieceDocument.data() 返回深副本，SpellDocument.copy() 复制全部网格，编译器消费快照；解析 spellKey/key 和全名/缩写参数不反写原 NBT。未知、禁用、锁定检查覆盖未引用格，而且可用性策略收到规范化稳定 ID。证据：src/main/java/vazkii/psi/common/legacy/spell/PieceDocument.java:20、:27；SpellDocument.java:49；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:48、:55；PieceRegistry.java:31；SpellParameter.java:68。
- **当前 Action 算法与可观察测试对应。** 反向行列扫描产生入口，共享 Action 从原位置移到栈顶并重新遍历依赖，执行从顶弹出，metadata 只在首次可达时贡献。入口/共享链断言精确输出；修复后的独立兄弟测试验证两来源均先于消费者以及参数结果对应，不只断言内部结构。证据：SpellCompiler.java:51、:80、:90、:100；CompiledSpell.java:33；src/test/java/vazkii/psi/common/spell/SpellCompilerTest.java:158、:198、:206、:218。
- **执行状态真正属于每次调用。** 每次执行新建 context 和剩余动作副本，结果、stop、Debug sink 不跨执行共享；finally 清理当前 Action；Void 不写结果格。Number 的有限性检查统一在参数消费边界，Any 同样不能绕过。证据：CompiledSpell.java:31、:38、:41；SpellExecutionContext.java:20；src/test/java/vazkii/psi/common/spell/SpellExecutionTest.java:19、:46、:90、:132、:154。
- **连接器既保留来源顺序，也避开通道误判。** walker 先校验全部参数，再 remap；每次 lookup 的环检测记录 Action 与 incoming side，跨 lookup 的 metadata 集单独去重；最终目标才做类型检查和建立执行依赖。真实普通/交叉连接器不成为占位执行 Action。证据：SpellCompiler.java:94、:107、:115、:121、:128；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:107、:136、:158、:171、:197、:252。
- **五个真实组件和 common 边界扎实。** Number 的五字符/解析规则、Sum 的可选第三项、Debug 的原 Number 字符串与 int 范围判断、两种重定向方向均有真实 NBT codec 往返后的字面输出断言。行为实现独立，参数列表不可变，没有现代 Minecraft 仿真层、客户端依赖或未实现组件的假注册。证据：src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:25、:87、:125、:139、:190；src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java:22、:100、:147、:167、:191、:236；SpellConnectorTest.java:282。
- **文档没有扩大完成声明。** README.md:7、:36，docs/parity-status.md:43、:49 和能量计划:7、:13 保留游戏/客户端缺口、完整内容范围、raw/canonical 排列验收及下一阶段门控。ERROR_HANDLER 等类型枚举没有被当成对应功能已完成。

## 跨任务规格核对

| 审查轴 | 结果与关键证据 |
| --- | --- |
| ID / 参数兼容 / unknown | spellKey 存在即优先（包括空字符串），key 为后备；仅实现计划指定的下划线别名，第三方规范 ID 保持原值；完整参数名优先，缺失为 OFF。重复规范 ID 不替换行为。编译先检查全网格未知/可用性，存储仍独立保留未知数据。PieceRegistry.java:16、:31、:41；SpellParameter.java:68；SpellCompiler.java:55；PieceRegistryTest.java:82、:122；SpellCompilerTest.java:121、:134、:142。 |
| 编译校验与入口 | TRICK/MODIFIER 为入口；nospell/notricks/noname 和 unset/null/sameside/invalid 参数错误保留键与坐标；结构检查先于名称；visited 为当前路径副本，可达普通环终止而共享 DAG 不被误判。SpellCompiler.java:46、:62、:67、:75、:82、:101、:133；SpellCompilerTest.java:43、:112、:182。 |
| metadata | 五项 checked add 在溢出前保留旧值；bandwidth 独立覆盖全网格占用包围框；可达动作和被经过的 redirector 各去重贡献；负 cost/potency 在构建后拒绝。SpellMetadata.java:54、:63；SpellCompiler.java:72、:83、:121；SpellMetadataTest.java:68；SpellCompilerTest.java:256、:269、:285。 |
| 执行与异常 | 参数读已解析的最终依赖结果，无运行期邻格再解析；可选 OFF 为 null；所有 Number 子类型都做有限性检查；异常向外传播，下一次执行可复用；stop 只影响当前调用。CompiledSpell.java:31；SpellExecutionContext.java:20；SpellExecutionTest.java:46、:70、:90、:132。 |
| 真实 Number/Sum/Debug | Number 0D fallback 与五字符限制、NaN/1e309 的消费错误正确；Sum 返回 Double、complexity 1；Debug 先读 number 后读 target，String.valueOf 和 doubleValue()-intValue()==0 条件正确。BasicSpellPieces.java:125、:157、:161、:190。来源对照：Psi-master/.../constant/PieceConstantNumber.java:148；operator/number/PieceOperatorSum.java:36；trick/PieceTrickDebug.java:43。聊天颜色/玩家投递明确属于后续适配。 |
| redirector | 普通 target 与交叉 out.opposite → in 映射正确；OFF 必填先报连接器 unsetparam，空/越界/未匹配通道报消费者 nullparam；同一格不同 incoming 允许再次经过；同一对重复报无坐标 loop；最终依赖和 complexity 去重正确。SpellCompiler.java:105；BasicSpellPieces.java:60、:94、:98；来源 SpellGrid.java:224、SpellCompiler.java:179、PieceCrossConnector.java:65。 |
| 扩展与下一阶段 | PieceBehavior、Availability、PieceRedirector 把类型/执行、配置进度策略及重定向分开；不需要为能量计算引入现代 Player/World 类型。默认全部可用只是可注入策略的默认值，不是实际进度系统。PieceBehavior.java:7；SpellCompiler.java:18；PieceRedirector.java:6；docs/parity-status.md:45；能量计划:22。 |

以上未发现基础编译器计划的缺失功能或无记录偏离。task-2-review.md 的独立兄弟测试 Important 已由 task-2-fix1-review.md 关闭，并在当前 SpellCompilerTest.java:218 保留。

## 问题

### Critical（必须修复）

无。

### Important（应该修复）

无。

### Minor（非阻断）

1. **账本把来源的 equality 与 hash 混在同一句描述中。新发现，文档精度。**
   - File:line：.superpowers/sdd/2026-10-06-psi-legacy-compiler/progress.md:13；E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellPiece.java:437、:445。
   - 账本称源 SpellPiece hash 包含 class；实际 hashCode 是 Objects.hash(x, y, toNBT())，class 相等性限制只出现在 equals。现行 CompiledSpell.java:64 的 Action hash 没有加入 class 因子，docs/parity-status.md:49 也没有这个错误，当前执行不受影响。
   - 后续恢复 canonical sibling hash 时若照账本加入 class 因子，会引入额外排列差异。建议追加精确纠正：equals 要求同 class、同坐标、相同 canonical NBT；hashCode 仅用坐标和 canonical NBT。无需改当前生产代码或阻塞独立能量计划。

2. **固定工具链仍有 JDT/Spotless 弃用提示。继承，非本次引入。**
   - File:line：.superpowers/sdd/2026-10-06-psi-legacy-compiler/evidence/task4-18-full-test-build-final.log:7、:8、:9；docs/reviews/foundation/foundation-review.md:34。
   - 最终成功构建仍输出 indentWithSpaces 弃用及 Eclipse JDT 4.19.0 → 4.19 建议，不能把输出描述成无警告。各任务已在账本记录，task 3 报告披露不完整的事项也被后续汇总补足。
   - 延至独立工具链维护任务，随 GTNH conventions/格式器更新重验锁、测试发现与降级产物；当前无需为此变更依赖或配置。

3. **LWJGL timestamp/SNAPSHOT 身份与全配置 verification writer 限制仍存在。继承，非本次引入。**
   - File:line：gradle.lockfile:115；build.gradle.kts:27；gradle/verification-metadata.xml:2072；docs/build-baseline.md:66；docs/reviews/foundation/foundation-review.md:28。
   - lock 保留 SNAPSHOT 标识，请求被收敛到既定 timestamp；具体构件 SHA-256 已保存，普通严格构建通过，但 writer 不能安全地一次重生成全配置 metadata。
   - 独立能量计划不需要升级这些依赖，延期合理。后续依赖/渲染接口更新须检查实际锁定 JAR 与精确校验值，不能把本地 Angelica-master 的接口存在性当成锁定构件/运行后端的证据，也不能因 writer 失败关闭 strict verification。docs/angelica-hud-backport-notes.md:15、:24 已正确记录该边界。

## 延后验收与控制者需核实事项

- **canonical sibling 排列是已知语义差异，不能仅由 HashSet 类型相同推出等价。** CompiledSpell.java:63 当前使用 raw snapshot NBT；源 SpellPiece.java:426、:445 使用行为对象 canonical toNBT，可能补默认值、规范化 ID/参数并忽略扩展标签。当前入口/共享链和依赖先行已验证，完整独立兄弟排列未验证。docs/parity-status.md:49 的延期描述准确，当前五组件的数值输出及独立能量计算不依赖完整排列等价，因此不阻塞本门控。控制者须把 canonical 序列化、别名/扩展标签、可观察副作用兄弟顺序纳入后续真实组件/世界接入验收，不允许此项在宣称完整语义等价前消失。
- **真实 Codec 是不可信 NBT 结构与方向的边界。** SpellDocumentCodec.java:136 校验 ID 字段、params 类型和 0..4 方向；SpellParameter.java:75 直接索引 Side.values。公开构造的原始 PieceDocument 不能因此被视作已经通过 Codec 验证。后续 Programmer/服务端包适配器须验证入参后再编译，保留未知组件数据与根/条目扩展；不能让包数据绕过该前置契约。这是明确的接入依赖，当前真实 Codec fixture 已满足。
- **下一能量计划与当前编译器无承重耦合。** 能量计划:7、:33、:37 的状态、恢复分配和扣能结果使用独立 NBT/数值输入，无需当前编译器先具备玩家世界上下文。进入它是合理顺序；后续 CAD 接入仍须把 metadata 基础 cost 与 CAD 效率、子弹倍率、-1 哨兵及实际服务端扣能区分验证，不能依据这五组件 cost=0 的 fixture 宣称已完成能量/施法。
- **common 扩展必须保持服务端边界。** 当前只读源码没有客户端/GLSM/LWJGL 引用，控制者产物检查接受 Java 8/common 隔离。后续 IExtendedEntityProperties、事件总线、取消恢复、死亡/维度复制及服务端同步需要真实适配与运行证据；默认 Availability 不能当作最终配置/解锁实现。
- **完整范围继续为 173 个组件及全部当前内容。** README.md:11，docs/parity-status.md:43 和能量计划:98、:100 清楚保留 CAD、Programmer、世界、预测、delay、handlers、permissions、客户端/专服/多人和 Angelica 组合运行验收。此次不判断完整移植完成，也不评价尚未开始的能量实现是否完成。

## 审查与验证证据

- 读取聚合包，确认所给 base/head、9 提交及 25 文件范围；首轮合并工具回传被截断，随后只补包头并按具体风险读取 Head 的生产/测试/文档文件，没有重新运行 git diff 取得同份聚合 diff。读取四任务报告/审查、task-2-fix1-review.md、progress.md 的 deferred/source clarification、前置 foundation 验收，以及必要来源方法；没有重扫来源项目。
- 只读 git rev-parse HEAD 确认为 cf4ba3b7e4dbf5761b1e30f9311d4aa18c244c0c，写报告前 git status --short 为空。控制者另确认产物与 XML 对应该 Head 的代码，能量实现尚未启动。
- 最终保存的 offline test --rerun build 日志在 task4-18-full-test-build-final.log:54 表明 :test 实际执行，:84 为 BUILD SUCCESSFUL，对应 .exit 为 0；编译/JAR/格式/Checkstyle在该次 invocation 为 UP-TO-DATE，未称强制重新执行全部任务。task-4-report.md 记录实际格式与 Checkstyle执行及缓存恢复过程，没有关闭依赖验证或改变锁定配置。
- 本审查新运行的只读 PowerShell XML 汇总命令 exit 0：task4-18-full-test-build-final-xml 为 9 suites、100 tests、failures/errors/skipped 均为 0，和 evidence/controller-task-4-inspection.json:3 完全一致。没有重复执行全套测试、build 或历史 mutation。
- controller-task-4-inspection.json:64 保存 29 个 Psi runtime base classes，均为 major 52；:95、:96 记录实际 runtime JAR 和 SHA-256 15dba9bba5b871dfb86c131defe7a38f8a6d8d27dde5cfc408e08bd4525d308a；common 隔离按已接受控制者检查及本次源码核对，不声称专服启动。测试执行 JDK 25 编译输出，降级发行 JAR 另经产物检查，两者没有混为同一运行验证。
- task-2-fix1-review.md 确认独立兄弟测试有实际调度 mutation RED 和恢复 GREEN；task-3-report.md、task-4-report.md 记录 Debug 格式、通道环检测与 walker 顺序 mutation 红绿，最终代码保持恢复状态。初次 task4 离线缺依赖的配置失败未被算作 TDD RED。

## 最终评估

**可以接受本地基础编译器交付吗？是。**

**可以进入玩家能量计算与持久状态计划吗？是。**

编译器、真实 NBT 与五组件之间的类型、参数、方向、metadata 和执行契约一致；当前测试有真实输出及边界证据。Minor 不需要改动承重代码，完整排列及平台/内容运行缺口有明确的后续验收位置。建议控制者纠正账本的 hash 描述并继续下一已批准子计划，维持原工具链和完整范围。

**问题数量：Critical 0；Important 0；Minor 3（新文档问题 1、继承维护项 2）。未解决规格缺陷 0。**
