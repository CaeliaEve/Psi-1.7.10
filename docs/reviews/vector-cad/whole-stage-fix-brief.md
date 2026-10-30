# 整体审查唯一修复波：真实服务器 CAD 时钟验证

工程 E:/codex/Psi-1.7.10；修复 BASE=8ef792e9ff0d738269a799ccebf8a7d0eab4a83c。
这是唯一整体审查修复波。先读本简报，它是需求；全局约束见同目录global-constraints.md。
完整发现（含两个Minor）逐字如下；报告同目录whole-stage-review.md。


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


## 修复边界与证据

只修Important的原生测试覆盖。现有生产实现不需要因本发现重写；保留所有既有测试名称/数量及断言，额外断言而不削弱。首选只改LegacyCADMemoryScenarios.java，复用现有LegacyEnergyServerFixture和实际owner transport工具；如需其他测试helper修改先解释理由。不要改编译器、数学、CAD生产、构建/锁/heap/forks/日志hooks或36资源。

TDD：先在现有player fixture上新增原生FML bus的event.side观察与SERVER断言，运行聚焦PsiCADMemoryTest取得预期CLIENT vsSERVER的真实assertion RED（不是编译/环境错误）；再换用真实EntityPlayerMP保证SERVER PRE不加、END只+1、RegenPsiEvent listener观察已+1且取消后时间仍+1。保留CLIENT场景并显式观察Side.CLIENT。不要直接调用production handler或手工创建event冒充原生onPlayerPre/PostTick。需要原生owner channel时复用LegacyEnergyNetworkScenarios.transport，不能mock同步或吞异常。所有bus listener finally反注册；MP fixture适时cleanup，保留既定内存约束。

GREEN后做一次有意义保护性变异：临时让生产handler只跳过event.side为SERVER时的CAD递增，新SERVER断言必须失败；原样恢复生产源码再GREEN。这是临时变异，不提交生产改动。保存原始源码哈希证明恢复。

每次独立evidence/whole-stage-fix/<unique>/，保存BASE、完整command/environment/exit/output/XML、当次changed src/config/build快照，runner和必要二进制。不覆盖旧记录；旧setup/runner失败不冒充行为RED。统一已批准JDK25和JAVA_TOOL_OPTIONS，maxParallelForks1/forkEvery1、16m/128m保持。

聚焦命令：./gradlew.bat test --tests '*PsiCADMemoryTest' --rerun --offline --no-daemon --max-workers=1。
只在首次RED/最终GREEN需要两项覆盖，其余mutation可只过滤真实tick测试。格式化后最终聚焦GREEN再提交本修复，**不重复完整套件**：控制者将在修复commit后独立clean/full，且最终审查做一次定向复审。完整报告写同目录whole-stage-fix-report.md，回传DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED、提交SHA、实际RED/GREEN/mutation统计和疑虑。

两个Minor记录为后续构建/输出维护，本波不改平台或原生启动。请在修复报告中给每项发现明确处理；控制者最终同步validation/progress/parity文档的修复后完整构建/审查事实，原始历史报告不改写。不要修改docs或控制者progress/audit脚本，以免并行冲突。不要push/merge/release，不删任何workspace，也不要移动root .mixin.out（如产生告知控制者）。
