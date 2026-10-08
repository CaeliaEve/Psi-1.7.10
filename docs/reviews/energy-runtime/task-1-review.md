### 规格合规性

- ✅ 符合任务 1 规格。审查范围为 BASE `4c40d2ccc0de262e4cb94817917287c70bf52272` → HEAD `514b6d1a440c7d498ea78947506cd5d67104bb8f` 的完整 task-1-review-package.md；没有发现缺失、多余或理解偏差。
- ✅ 唯一槽位查询共享一个扫描实现，遍历 `getSizeInventory()`，过滤 null/nonpositive/非 ICAD 栈；每个非空 CAD 槽位独立计数，两个槽位别名同一对象仍拒绝，唯一结果返回实际栈且没有写操作：`src/main/java/vazkii/psi/api/PsiAPI.java:13`、`:18`、`:21`、`:23`。
- ✅ package-private prepare 保留 signed-int 扣款、cooldown、infinite-storage 早退和 battery callback 顺序，只计算 overflow 分支结果；public deduct 在返回前提交 overflow 标记：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:10`、`:20`、`:23`、`:27`、`:40`、`:43`。
- ✅ 新测试保留字面 fixture 的 20→0、cooldown 7、battery request 80、remaining 70、damage 0.56F，以及原 false/true overflow、shatter 和 public deduct 兼容性；已有测试仅被后移，没有改写：`src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java:13`、`:26`、`:35`、`:44`。
- ✅ 真实 mainInventory[17]、armorInventory[3]/[0]、重复身份、ordinary Item、null player、zero/negative count 与 NBT/count 不变均有行为断言：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java:36`、`:47`、`:55`、`:67`。新路由复用既有 fixture：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:57`。
- ✅ 新增 API 仅两个要求的方法；依赖仅 common Minecraft/ICAD，无 client/LWJGL/Angelica 链接：`src/main/java/vazkii/psi/api/PsiAPI.java:3`、`:9`。本次差异未修改 dependency/lock/verification 配置，也没有加入运行时 tick/network/LivingHurt 内容。
- ⚠️ 既有 fixture launcher 的官方 transformer、release8 编译配置、fresh-main 构建依赖，以及既有 Battery/assertResult/assertState helper 内部断言不在 diff 中，未扩大读取范围来独立核实。新的 class major=52/source 断言和实际 XML 证明本次 PsiAPI 来源为 downgradeMainClasses；不能单凭本 diff 证明整个未修改 fixture 契约：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java:17`、`:23`；`evidence/task-1-green/TEST-vazkii.psi.common.legacy.player.PsiCADSelectionTest.xml:7`。控制者可沿用前序已验收的 fixture 证据。
- ⚠️ server attackEntityFrom、overflow/deduction sync、save、tick 恢复、客户端网络队列及实际启动属于后续任务，不能从任务 1 diff 核实；本任务仅提供其需要的 prepare 边界：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:19`。

### 优点

- API 直接共享槽位逻辑，保留栈身份；没有缓存、复制或 query-time NBT 初始化：`src/main/java/vazkii/psi/api/PsiAPI.java:13`、`:18`。
- prepare 抽取没有复制算法；旧 public adapter 的 overflow 提交位置清楚，非 shatter 且正剩余仍报告本次分支，不受已有 overflow 标记抑制：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:12`、`:43`。
- 场景覆盖 armor 最后槽位与重复对象别名，测试失败来自实际行为断言，而非编译或 fixture 环境失败：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java:47`、`:60`；`evidence/task-1-red/TEST-vazkii.psi.common.legacy.player.PsiCADSelectionTest.xml:5`。
- prepare 测试同时检查计算结果、最终玩家状态与实际 battery balance/request；场景代码明确注释对应破坏：`src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java:11`、`:16`；`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java:37`。

### 问题

#### Critical（必须修复）

- 无。

#### Important（应当修复）

- 无。

#### Minor（锦上添花）

- M1：格式/全量验证输出不完全干净。Spotless 配置仍输出 `indentWithSpaces` 弃用告警与 Eclipse JDT `4.19.0`→`4.19` 建议：`evidence/task-1-format/run.log:7`、`:8`、`:9`；`evidence/task-1-full/run.log:7`、`:8`、`:9`。实现报告称其为既有配置，本任务 diff 也未改该配置；不阻断任务 1。建议另行清理对应格式配置，以免持续噪声掩盖新告警；未将“BUILD SUCCESSFUL”表述为无告警。

### 证据核对与聚焦检查

- RED：保存的 command 使用指定两类 targeted test、`--rerun --offline --no-daemon --max-workers=1`，exit=1；XML 汇总 tests=21/failures=4/errors=0/skipped=0。三个 CAD case 均在 assertSame 得到 expected CAD / actual null，prepare case 得到 expected false / actual true，属于行为 RED：`evidence/task-1-red/command.txt:1`、`exit.txt:1`、`run.log:65`、`TEST-vazkii.psi.common.legacy.player.PsiCADSelectionTest.xml:5`、`:24`、`:43`、`TEST-vazkii.psi.common.legacy.player.PsiEnergyDeductionTest.xml:18`。
- GREEN：相同 command，exit=0；CAD XML tests=3、energy XML tests=18，全部 failures/errors/skipped=0；三条 fresh main provenance 输出均 major=52：`evidence/task-1-green/command.txt:1`、`exit.txt:1`、`TEST-vazkii.psi.common.legacy.player.PsiCADSelectionTest.xml:2`、`:7`、`:8`、`:9`、`TEST-vazkii.psi.common.legacy.player.PsiEnergyDeductionTest.xml:2`。
- 格式和全量：保存日志分别 BUILD SUCCESSFUL，exit=0；全量目录 XML 的独立求和为 tests=161/failures=0/errors=0/skipped=0，与新增 3+4 tests 以及前序 154 数量吻合。编译、downgrade、test、Spotless、Checkstyle、reobf/build 均在实际输出中：`evidence/task-1-format/run.log:21`；`evidence/task-1-full/exit.txt:1`、`run.log:42`、`:48`、`:50`、`:55`、`:60`、`:66`、`:78`、`:81`、`:85`。未重跑测试套件。
- 日志证实 `JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`：`evidence/task-1-full/run.log:1`。保存的 command/log 没有独立记录 JAVA_HOME/PATH 完整值；精确 JDK 路径是报告主张，不能仅靠这些证据确认。
- diff 在 prepare 的 Result 构造中途结束。为核对“将 overflow 标记设置移到 Result 构造后是否改变 public deduct 行为”的具体风险，仅补读该文件第 45 行至结尾；Result 构造/accessor 仅存取字段，无额外状态操作：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:48`、`:75`、`:111`。没有读取更广代码库或重跑 git 命令。

### 评估

**规格结论：** 通过（未修改 fixture 与后续运行时约束的核实边界如上）。

**任务质量：** 通过。

**发现数量：** Critical 0 / Important 0 / Minor 1。

**理由：** 生产差异小且共享实现清楚，唯一 CAD 选择与伤害前 prepare 边界均被真实行为测试覆盖，旧 deduct 算术与对外结果保持。保存的 RED/GREEN 与全量 XML 支撑验收，剩余事项为非阻断的构建告警和明确的审查范围限制。
