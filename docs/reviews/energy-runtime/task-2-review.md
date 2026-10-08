### 规格合规性

- ✅ 符合任务 2 规格。审查区间为 `514b6d1a440c7d498ea78947506cd5d67104bb8f..d006f973a0f37b3c9e12a6530232578755e3565c`，以 `task-2-review-package.md:2` 的完整任务差异为视图；未读取完整计划，未重跑 Git 或测试套件。
- ✅ `RegenPsiEvent` 是独立、真实的可取消 Forge Event；属性/玩家快照先于 CAD capacity/stored 查询，实际 player/properties/CAD 身份保留，数值与全部 modifier 委托已验收计算器：`src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java:12`、`:20`、`:47`、`:118`。与现代源 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java:53` 的查询顺序相符。
- ✅ tick 前置 cap、唯一 CAD 的 OVERFLOW=-1 直接填满、事件取消早退、battery→player→heal→cooldown→条件 sync/save 顺序成立；battery-only 不进入玩家 anyChange 分支：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:18`、`:26`、`:31`、`:32`、`:33`、`:36`、`:40`、`:42`。取消/infinite、实际100容量分配和 addon 重置 cooldown 的字面预期有真实事件场景：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:96`、`:134`、`:165`。
- ✅ deduct 捕获 previous、检查 bound owner、stored=-1 早退，使用 prepare 支付后才触发 server attackEntityFrom，伤害后设置 overflow、依次发送 overflow/live deduction，最后 save；不回滚取消 hurt 的标记：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:49`、`:57`、`:59`、`:67`、`:72`、`:74`、`:77`、`:78`。真实监听器验证新 energy/cooldown/battery、原 overflow、DamageSource bypass/absolute/零 exhaustion，以及 listener 后3/9同步和存储：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:223`、`:242`、`:269`、`:294`。
- ✅ damage 使用既有 double 0.02 计算、player 限额、cd20/sync/shatter 路径；无额外电池支付或递归伤害：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:81`；`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:59`；实际 damage 场景 `src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:322`。
- ✅ save 仅服务器/存在 owner 时写 PlayerPersisted/PsiData，保留其它模组键，使用独立深拷贝；IEEP/load 未改：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:62`；`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:24`；独立 customData/snapshot 与 client/null 验证 `src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:505`。
- ✅ 测试进程隔离是简报明确包含的改动，保留 maxParallelForks=1 和16m/128m heap，未改变依赖/锁或 verification：`build.gradle.kts:62`、`:66`、`:67`；文字强根证据 `evidence/task-2-diagnosis/heap-roots.txt:4`、`:9`、`:87` 与原生 stdout/stderr 安装代码 `build/rfg/minecraft-src/java/cpw/mods/fml/relauncher/FMLRelaunchLog.java:54` 相互支持。
- ⚠️ 真实网络注册/codec、客户端 FIFO/连接隔离、代理侧隔离和实际游戏/专服/多人/Angelica 启动无法由本任务 diff 核实；`PlayerPsiSync` 只定义边界，RecordingSync 不构成网络验收：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiSync.java:5`、`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:299`。简报 `task-2-brief.md:9`、`:62`、`:93` 将相应网络集成与精确 incoming damage hook 留给后续；控制者须在对应范围另验收。
- ⚠️ 历史 RED 的实际断言失败可核实，但每个历史步骤的精确源码快照及严格 RED→实现时间线不能独立重建：`task-2-report.md:99`；`evidence/task-2-red/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:5`、`evidence/task-2-hurt-red-3/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:6`、`evidence/task-2-damage-red/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:5`。中间 hurt RED 同时含清理失败，不能称干净失败运行：对应 hurt-red-3 XML `:22`。本项限制历史可复现性，不推翻当前实现/最终验收。

### 优点

- 生产运行时保持89行的应用边界，Event 包装器只委托计算器，未复制恢复算法；已有 public deduct 行为仍由原 prepare/mark 结构保持：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:13`；`src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java:39`；`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:10`。
- 原生 EntityPlayerMP、WorldServer、attackEntityFrom 和 LivingHurtEvent 都实际参与测试；fixture 只隔离 chunk disk IO、固定 spawn、结束 snooper、移除 login protection，没有替换伤害或事件机制：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyServerFixture.java:38`、`:44`、`:52`、`:60`、`:82`、`:119`；`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:223`、`:269`。既有 launcher 仍使用官方 EventSubscriptionTransformer，无 Psi exclusion：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:58`、`:61`、`:66`。
- loopcasting 与 initial overflow 分成独立真实 hurt 场景，分别验1.4F/0.56F及伤害前标记，避免把两个条件混为同一覆盖：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:31`、`:213`、`:225`、`:226`。
- live listener 场景既验同步顺序与 previous/current/cd，也验伤害时尚未 save 和最终保存 listener 后数据，能捕获缓存 Result 的实际回归：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:240`、`:242`、`:289`、`:294`。

### 问题

#### Critical（必须修复）

- 无。

#### Important（应当修复）

- 无。

#### Minor（锦上添花）

- **M1：最终验证输出有工具/环境噪声，不能称 warning-free。** `evidence/task-2-recovery-full/run.log:7`、`:8`、`:9` 仍有 indentWithSpaces deprecation 和 JDT version advice；`evidence/task-2-recovery-full/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:43`、`:45`、`:47` 有 Netty direct-buffer 平台 fallback 信息。它们不代表本次行为失败，也不要求本任务越界修改依赖或关闭校验；后续独立整理构建配置/测试日志时处理，当前报告必须继续保留这些诊断。

### 已执行检查与聚焦依赖检查

- 检查保存的最终日志与 XML，未重跑套件。独立解析全19个 suite XML 得164 tests、0 failure/error/skip；逐套件对比 task-1-full 的18套件/161 tests，名字/数量无差异；targeted XML 有3 outer tests、12个命名场景、0 failure/error/skip：`evidence/task-2-recovery-full/summary.json:2`、`:7`、`evidence/task-2-recovery-full/verify-output.txt:1`、`evidence/task-2-recovery-green/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:2`；完整结果的12场景位于 `evidence/task-2-recovery-full/TEST-vazkii.psi.common.legacy.player.PsiEnergyRuntimeTest.xml:9` 至`:40`。
- 保存的 full command exit0，日志包含 spotlessCheck/checkstyleMain/checkstyleTest/build 与 BUILD SUCCESSFUL：`evidence/task-2-recovery-full/command.txt:1`、`evidence/task-2-recovery-full/exit.txt:1`、`evidence/task-2-recovery-full/run.log:115`、`:120`、`:123`、`:127`；提交证据 SHA 与审查包一致：`evidence/task-2-self-review/commit-sha.txt:1`。
- **风险：数值查询与应用顺序被包装器改变。** 只补读现代源 RegenPsiEvent 构造、PlayerData 能量 tick/applyRegen/deduct/damage 段及已验收 PsiRegeneration/PsiEnergyDeduction，确认顺序、double 与 signed-int 语义；未泛搜其它模块：`E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/core/handler/PlayerData.java:124`、`:370`、`:428`、`:445`；`src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java:103`、`:133`；`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:20`、`:59`。
- **风险：save 快照别名。** 只补读 PlayerPsiState.write/copy，确认 root/customData 深拷贝：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:24`、`:35`、`:41`。
- **风险：测试只验证伪造伤害/事件。** 只补读既有 launcher，核对实际 EventSubscriptionTransformer、生产/fixture classpath、loader 恢复与 exclusion；新 fixture 的 native constructors/没有 damage override 可直接从完整 diff 判断：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:22`、`:58`、`:66`、`:74`。
- **风险：forkEvery 隐藏未定位的内存问题或削弱断言。** 核对保存的诊断/根路径、parser 强边排除规则和原生 FML printstream 安装源；保留基线数量的 XML 比对独立通过：`evidence/task-2-diagnosis/diagnosis.md:15`、`:21`、`:44`；`evidence/task-2-diagnosis/analyze_heap.py:76`；`evidence/task-2-diagnosis/heap-roots.txt:87`；`build/rfg/minecraft-src/java/cpw/mods/fml/relauncher/FMLRelaunchLog.java:54`。未读取/重新解析大型 HPROF，未重跑诊断实验；二进制身份按保存的 size/hash 记录引用。
- 检查均为只读；唯一新增文件是本审查报告，没有改 source/index/HEAD。完整 diff 首次输出被工具截断，仅补读审查包遗漏段恢复可见性，没有另读已改源码文件。

### 评估

- **任务质量：通过。** Critical=0，Important=0，Minor=1；⚠️=2（后续范围验收及历史源码时间线限制）。
- **理由：** 本任务的恢复、伤害、实时载荷和服务端快照实现与规格/现代源一致，原生事件测试覆盖关键顺序与边界；最终保存证据保留完整前序测试且全通过。当前唯一质量发现是已有验证输出噪声，不阻塞任务 2。
