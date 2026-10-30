# 向量 / CAD 阶段整体独立审查

审查日期：2026-10-30。工程：`E:/codex/Psi-1.7.10`。

- Base：`1131a406987aa13743c43546a8f9d6e56d572ee8`
- Head：`8ef792e9ff0d738269a799ccebf8a7d0eab4a83c`
- 对照：`docs/superpowers/specs/2026-10-28-vector-cad-design.md`、`docs/superpowers/plans/2026-10-28-psi-legacy-vector-cad.md`。
- 方法：使用 `C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md` 模板，评估本阶段检查点；不涉及实际 merge、push 或 release。

先完整阅读规格和计划，再完整阅读 141482 字节、2978 行的固定 `whole-stage-review.diff`，覆盖全部七个提交。工具首次输出中段截断后，已从同一文件补读遗漏区段；未重新提取阶段 diff。另读全局约束、账本、Task1 首审/复审/报告、Task2/3 独立审查及控制者证据。针对具体交互风险，只读对照现代数学与十八算子、参数消费/元数据辅助、CAD/时钟对应源，以及现有选择器、能量运行时、结果网格和原生 fixture/FML 入口。

### 优点

1. **数学移植保持源行为，旧版适配明确。** `src/main/java/vazkii/psi/api/internal/Vector3.java:96` 的窄开区间点积夹取、`:106` 的叉积临时值、`:202` 的零轴投影和 `:213` 的独立轴归一化旋转，与完整只读参考一致；`Quat.java:27`、`:37` 保留半角和共轭乘法，没有把非单位轴或零轴擅自改成 identity。`Vector3.java:56`、`:62`、`:74`、`:180` 使用 1.7 原生类型，负小数 floor 和复制隔离有真实原生对象断言（`LegacyVectorAdapterScenarios.java:19`、`:31`、`:52`、`:68`）。现代 Codec/StreamCodec 的缺口已如实说明。

2. **CAD 数据边界集中且无额外迁移。** `src/main/java/vazkii/psi/common/legacy/cad/LegacyCADData.java:38`、`:49` 同值不写，`:54`、`:65` 按 primitive 分量读写新对象；负槽和 null 校验先于 NBT 修改。`src/main/java/vazkii/psi/common/item/ItemCAD.java:124` 只将 -1 映射成 255，`:130`、`:138` 在公共入口限制容量并抛指定 key。既有电池方法体未改；stat 查询自身不写 NBT。原生测试观察 root 扩展/组件/电池/其他槽保留、输入与返回值修改、ItemStack.copy、压缩 NBT 往返及实际容量事件（`LegacyCADMemoryScenarios.java:64`、`:101`、`:137`、`:176`）。

3. **生产时序和门控实现正确，变更面小。** `src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java:31` 仅处理 END，先递增唯一且可更新的 CAD，再进入能量 tick；注册幂等仍在 `:22`。`src/main/java/vazkii/psi/api/PsiAPI.java:31` 保留 null/container/slot<9 契约；没有把 armor 当 offhand。无 CAD/重复 CAD 仍由实际唯一选择器排除。`PsiEnergyRuntime.java:37`、`:43` 的既有恢复事件与能量逻辑未改。现有新测试确实调用原生 onPlayerPreTick/onPlayerPostTick，且验证恢复取消不撤销时间；下述 Important 仅限其遗漏真正 SERVER 类型的验收覆盖。

4. **十八算子走真实编译执行链。** `BasicSpellPieces.java:32` 保留原五项并注册实际行为；`VectorSpellPieces.java:34` 至 `:143` 逐项对应十八份参考源，参数名/类型/optional、Vector3 或 Double、OPERATOR 与 complexity=1 均正确。复制或新建结果，没有全局有限向量限制。`VectorSpellPiecesTest.java:31` 的契约表是独立字面预期，`:153` 逐参数触发真实类型/空输入/OFF 错误，`:233` 检查可变对象隔离，`:276` 用真实 Number/Sum 构造 π/2，`:325` 区分向量溢出与下游 Number 消费。`:446` 的统一入口实际经过 SpellDocumentCodec → 默认 registry → SpellCompiler → CompiledSpell，没有 mock 执行值。

### 问题

#### Critical（必须修复）

无。未发现生产数据损坏、安全问题或已证实的阻断运行缺陷。

#### Important（应该修复）

1. **“server”时钟场景实际仍投递 CLIENT tick，遗漏计划要求的原生服务端 CAD 时钟/顺序验证。**

   - 位置：`src/test/java/vazkii/psi/common/legacy/player/LegacyCADMemoryScenarios.java:224`、`:283`、`:306`；关联 `src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java:26`、`:54`。
   - 事实：`player(..., false)` 只把 `world.isRemote` 设为 false，随后总是返回 `LegacyPlayerFixture.FixturePlayer`，其父类是 EntityPlayer，并非 EntityPlayerMP。官方 Forge 1.7.10 的 `TickEvent.PlayerTickEvent` 构造器按 **`player instanceof EntityPlayerMP ? Side.SERVER : Side.CLIENT`** 定义 side，而不是读取 world.isRemote；本机只读官方源为 `C:/Users/Caelia/.gradle/caches/minecraft/net/minecraftforge/forge/1.7.10-10.13.4.1614-1.7.10/unpacked/src/main/java/cpw/mods/fml/common/gameevent/TickEvent.java:54`。`FMLCommonHandler.java:343`、`:348` 的原生入口直接用该构造器发事件。因此本文件中的 server、ordered 及所有时钟断言实际都观察 CLIENT 事件。
   - 影响：world.isRemote=false 的逻辑分支确实被测到，生产 handler 当前也没有 side 过滤，故不能据此宣称生产服务端时钟已坏；但显式要求的真实 SERVER 时钟验收仍缺失。以后只跳过 SERVER 时钟的回归可绕过本批测试。旧 `LegacyEnergyNetworkScenarios.java:728`、`:760` 有真实 MP 能量 tick，但没有 CAD 或 time/恢复前置断言，不能补足此缺口。`docs/vector-cad-validation.md:30` 的 server/client 原生时钟覆盖声明因此超出当前证据。
   - 修复：复用现有 `LegacyEnergyServerFixture.player(...)` 的真实 EntityPlayerMP，为至少服务端唯一 hotbar CAD 的 PRE/END 及恢复 listener 观察到已 +1、取消后时间保留补断言；经原生 onPlayerPreTick/onPlayerPostTick 发事件，并由监听器显式确认收到 Side.SERVER。保留现有客户端场景，显式确认 Side.CLIENT。不要只把变量改名或手工传一个 side。补覆盖后以聚焦 `test --tests '*PsiCADMemoryTest' --rerun --offline --no-daemon --max-workers=1` 保存新 XML、当次快照和命令/退出证据，再同步修正文档/账本并定向复审。
   - 严重度：Important 验收测试缺口；不是已证实的生产算法缺陷。静态源已足以确定事件类型，无需为确认本发现重复全量测试。

#### Minor（锦上添花）

1. **存量构建维护提示继续保留，三个任务重复项合并处理。** `evidence/controller/full/output.txt:7`、`:8`、`:9` 的 JDT 版本建议和两条 indentWithSpaces 弃用提示，在 clean 输出中同样出现；`:56` 的 patched Minecraft deprecation/unchecked 编译说明也仍存在。它们没有导致构建失败，本阶段没有改平台/构建配置，应留给单独构建维护任务处理，并保留原始输出。Task1/2/3 账本中的相同延后 Minor 无需分别重复整改。

2. **原生启动 fixture 的 Mixin heuristic ERROR 仍降低输出辨识度，但不阻断本检查点。** 两份 final XML 分别为 `TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:53` 和 `TEST-vazkii.psi.common.legacy.player.ManifestPsiDamageHookTest.xml:49`，均保留 tweak-constructor ERROR；随后两者各在 `:87` 真实应用一次生产 damage Mixin，并完成原有断言。前阶段 `docs/damage-hook-validation.md:126` 已说明 fixture 缺少 Launch.launch 预期栈帧/行号导致 heuristic 诊断。应继续将其与真正初始化失败区分，保留 FML streams/Log4j hooks；不要为消掉 ERROR 改写原生启动路径。此处只接受受控 fixture 证据，不据此宣称真实游戏启动已验收。

Task1 延后项中的网络异常负例另作裁定：`evidence/controller/full/xml/TEST-vazkii.psi.common.legacy.player.PsiEnergyNetworkTest.xml:13`、`:134`、`:252` 对应真实截断包的 DecoderException；`LegacyEnergyNetworkScenarios.java:189` 至 `:201` 明确 assertThrows 并断言无默认消息流出。它们是保留的预期负面测试证据，不是本阶段产品缺陷，不要求压制。

### Task1 数学契约处置与跨任务交互

`Vector3.java:223` 的逐分量 == 与 `:232` 的 Double.hashCode 确实保留 signed-zero 等价/hash 不同及 NaN 非自反，底层 Java 契约缺陷没有消失。完整比对参考源、`task-1-review.md`、`task-1-rereview.md`、`task-1-report.md` 末节及账本后，接受当前已明确批准的源兼容性例外：公共 Javadoc `Vector3.java:25` 已直接禁止 hash-map key/hash-set 元素，并提示 public zero 可变。

本阶段新消费者仍满足该处置前提：CAD 在 `LegacyCADData.java:61`、`:69` 复制 primitive；算子 copy/new；`SpellExecutionContext.java:11`、`:23` 与 `CompiledSpell.java:40` 使用坐标网格存结果，未把 Vector3 放进哈希键或基于它去重。依赖表使用字符串键（`CompiledSpell.java:55`）。因此本阶段没有重开此 Important 的实际新触发路径；后续内容仍应保留这一消费者约束。未注册的 min/max 对 mutable zero 的共享写入、saved-vector selector/trick、raycast/世界施法不能由本批算子测试顺带算作完成。NaN/Infinity 的 Vector.toString NumberFormatException 同样是已披露的源边界，不建议在本阶段擅自全局 sanitize。

### 验证证据与限度

本审查未运行 Gradle、未改生产/测试/docs、index、HEAD 或分支；唯一写入为本报告。以下是对已有产物和原始记录的只读核对，不是新的一次 full run。

- 控制者 clean 的原始 exit=0，`clean/output.txt:22` 为 14s 成功；absent-after-clean.json 四项均为 true，full 前清单对应 main、release8 fixture、downgrade main 和 libs。full command/env 明确 JDK25、既定 JAVA_TOOL_OPTIONS、--rerun/offline，原始 full exit=0、2m53s，包含装配、reobf、Checkstyle 与 Spotless 检查。
- 独立解析 final `full/xml` 的全部 27 份 XML：204 tests，failures/errors/skipped 均 0；以 classname/name/count 对比 baseline 的 174 项，无丢失，新增 30 项。再分别对比三个已接受 task full 的 191、193、204 项，也无丢失；既有源文件审计 `predecessor-test-source-audit.json` 记录 35 份旧测试/helper 字节不变，唯一旧 runtime 文件仅增加八行路由，没有删弱旧断言。
- 独立核对 assertion RED 原始 XML：Task1 数学 16 failures/0 errors，adapter 1/0；Task2 有效 assertion RED 2/0（先前无 XML 的 setup 失败不计）；Task3 11/0。Task2 三项、Task3 六项有效变异各有一项 AssertionFailedError、0 errors；无 XML 的 runner/task-selection 失败不计行为证据。当前代码与最终快照均为恢复后的实现。
- 独立读取实际 runtime JAR：78 个 Psi 基础类，major 集合只有 52；76 个 common/API/entry/loading/mixin 类无直接 Minecraft client/LWJGL/Angelica GLStateManager 符号。release8 fixture 类 major 集合也只有 52（native-artifact-audit 列出 40 个）。36 份 CAD JSON 逐份比对 checkout、参考源和 JAR 哈希一致；55 份参考源哈希均与 baseline 一致。
- 独立核对 clean/full 各 19 份阶段源快照与当前源 SHA256，均一致；再对 19 份源执行只读 Git clean-filter hash/HEAD blob 比对，均与 final-run-identity.json 一致。当前 HEAD 精确为本报告受审 Head。构建平台、锁、strict verification、fork/heap 未在阶段 diff 中改变；当前 build.gradle.kts:66、:70 至 :72 仍为 1 fork、forkEvery=1、16m/128m。
- 实际 JAR SHA256 为 `1bf8e7a0955cda783b83e727a837554b9ff46cce772321e9c32264b6d0d67fba`，与 retained full-run JAR 字节相同。核对 final-artifact/native-artifact/final-run-identity 审计，manifest 的 early-loader/Tweaker/config、required PREINIT 配置与 refmap 的 damage/absorption SRG 目标仍指向既有路径；原始 XML 中两个 damage 启动顺序各应用生产 Mixin 恰好一次。

上述绿色结果不补足 Important 所指出的事件 side 缺口。文本/二进制原始证据归档及 staged/HEAD Git blob 核对仍按计划在审查和修复后执行；当前不能宣称这些后置门槛已经完成。当前能力范围仍为 23/173 孤立行为、36/38 CAD 组件、3/16 消息；没有 GUI、世界施法、真实客户端/专服/多人/混淆启动或 Angelica 渲染验收。

### 建议

优先只修复 Important 的原生 SERVER CAD 验证缺口，保留原有测试名/数量与断言，补充正确原生 MP 对象和 event.side 观察，再进行聚焦验证及定向复审。现有数学、NBT 和十八算子生产实现无需为本发现重写。两项 Minor 登记为后续输出/构建维护，继续保留日志与 hooks。最终归档应收录本报告、修复与复审、新旧有效/无效运行的区别和真实产物身份，不把本报告前的 204 全绿替代补充验收。

### 评估

**可以接受当前阶段检查点吗？修完再接受。**

**理由：** 数学、原生 CAD 存储、门控时序与十八算子的实现和主要回归证据扎实，未发现 Critical 或已证实的生产行为错误；但原生服务端 CAD 时钟/能量顺序是明确的阶段验收要求，当前测试对象实际只产生 CLIENT tick，须补齐这项 Important 并完成定向复审。此结论不授权任何 merge/push/release，也不表示完整移植或游戏验收完成。
