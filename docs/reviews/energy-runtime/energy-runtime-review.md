# 玩家能量运行时阶段整体独立审查

范围：`43c5e43fcc8dbeddcecf30e7652a20ee661911be..dfef1e2c635edb24ffa1b3da238e1818f946f2de`，四个提交、31 个差异文件。依据本阶段计划、`docs/approved-design.md`、`global-constraints.md`、完整 review package、三份任务报告及独立审查、当前文档草稿和保存的构建证据。只读检查生产源码、聚焦测试、Forge/现代来源、实际 XML 与分发 JAR；未修改源文件、索引或 HEAD，未重跑已在相同代码通过的测试。

## 优点

- 唯一 CAD 查询共用一条全库存槽位扫描；过滤 null、非正数量及非 ICAD，重复槽位即使引用同一对象也返回歧义，成功时保留原 ItemStack：`src/main/java/vazkii/psi/api/PsiAPI.java:13`、`:18`、`:21`。`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergySelectionScenarios.java:36` 的真实库存场景覆盖主库存、护甲、空栈和别名。
- 扣款 `prepare` 只提前应用玩家能量、冷却和实际电池消费；public `deduct` 继续提交原有 overflow 标记：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:10`、`:20`、`:27`、`:40`。运行时在原生 `attackEntityFrom` 返回后才标记、发 overflow、以监听器修改后的实时 state 发 deduction，最后保存：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:62`、`:72`、`:80`、`:85`、`:89`、`:91`。真实 LivingHurtEvent 场景同时检查伤害时旧标记及 energy/cooldown/battery 新值、live 3/9 载荷和存储：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:223`、`:269`、`:294`。
- `RegenPsiEvent` 在 CAD 查询前快照玩家数值，委托已验收的 `PsiRegeneration`；tick 的 cap、无限 CAD、可取消事件、battery/player/heal/cooldown 与条件同步顺序和现代来源一致：`src/main/java/vazkii/psi/api/cad/RegenPsiEvent.java:20`、`:39`，`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:33`、`:39`、`:43`、`:45`、`:49`。客户端也执行同一能量 tick；现代来源的恢复路径同样只在 anyChange 时发 deduction，不因 overflow heal 另发 overflow 包。取消、无限容量、电池单独恢复和非零 cooldown modifier 有原生场景覆盖：`src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyRuntimeScenarios.java:96`、`:134`、`:165`。
- 显式服务端 `PlayerPersisted/PsiData` 快照与既有 IEEP 序列化并存，弱 owner 丢失时不重新绑定旧实体，查询仍只查已注册属性：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:27`、`:40`、`:66`、`:103`。实际 `PlayerPsiState.write()` 拷贝 NBT；`damage` 沿用 double `0.02`、玩家能量上限与 shatter 路径：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:24`，`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:59`，`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:94`。
- 网络是实际 `SimpleNetworkWrapper` 注册的三个 CLIENT 消息，使用不同 handler 类避免 FML pipeline 名冲突；发包限服务器到所属 MP：`src/main/java/vazkii/psi/common/network/PsiNetwork.java:20`、`:23`，`src/main/java/vazkii/psi/common/legacy/player/NetworkPlayerPsiSync.java:17`、`:27`、`:32`。full NBT 与三种消息入队前均复制，截断 decode 无可应用载荷：`src/main/java/vazkii/psi/common/network/message/MessageDataSync.java:16`、`:21`，`src/main/java/vazkii/psi/client/ClientEnergyInbox.java:30`。队列保留同连接初始 full，旧 handler 不能清掉新连接队列；FML START 客户端 drain、END 玩家恢复和 login/respawn/dimension full 均有生产接线：`src/main/java/vazkii/psi/client/ClientEnergyInbox.java:34`、`:39`，`src/main/java/vazkii/psi/client/ClientProxy.java:33`、`:43`，`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java:27`、`:33`。Forge `FMLNetworkEvent` 的 handler、`MessageContext.netHandler` 和 `Minecraft.getNetHandler()` 的实际 play-handler 身份与该比较方式相符。
- `@SidedProxy` 将客户端单例隔在 client 包；公共侧误收包明确抛错：`src/main/java/vazkii/psi/Psi.java:30`，`src/main/java/vazkii/psi/common/CommonProxy.java:12`。拒绝客户端类加载的测试与最终 JAR 检查都支持公共侧边界：`src/test/java/vazkii/psi/ModContractTest.java:34`、`:105`。

## 问题

### Critical（必须修复）

无。

### Important（应该修复）

无。

### Minor（可延期）

1. **继承的构建诊断仍有噪声。** `build.gradle.kts:62`、`:66` 保留有依据的测试进程隔离；最终日志 `workspace/evidence/task-3/final-full-2/log.txt:7` 至 `:9` 仍报告 Eclipse JDT 版本建议和 `indentWithSpaces` 弃用，原生 Netty fallback 也见测试 XML。这些并非本阶段编译或行为失败。后续整理工具配置时消除，勿把当前构建描述为 warning-free。
2. **预期截断包异常写出较长堆栈。** `src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java:195` 至 `:201` 经真实 codec 验证截断失败，但 `workspace/evidence/task-3/final-full-2/xml/TEST-vazkii.psi.common.legacy.player.PsiEnergyNetworkTest.xml:14` 起有三段 `DecoderException` 日志。断言正确且本阶段不阻断；维护时可在该 fixture 局部截获并检查预期日志，同时保留原生 codec 路径。
3. **网络 fixture 较集中。** `src/test/java/vazkii/psi/common/legacy/player/LegacyEnergyNetworkScenarios.java:42` 至 `:793` 把 codec、应用、inbox、MP transport 和生命周期场景放在一个文件。当前七个入口可独立运行，未发现由长度造成的行为错误；后续扩充剩余消息时按职责拆分，避免测试维护负担继续增大。

## 延期项与证据裁定

- Task 2 历史 OOM 是原生 Forge/Log4j 引导的进程级引用问题：`evidence/task-2-diagnosis/heap-roots.txt:4`、`:9`、`:87` 展示 15 个 LaunchClassLoader 经 shutdown hook / FML print stream 的强根。`build.gradle.kts:66` 的 `forkEvery=1` 保持 16m/128m heap、`maxParallelForks=1`、全部测试及断言。历史 OOM 和 `full4` 的 AnvilChunkLoader cast 运行不能当成功证据；最终独立 clean/full 已通过，因此不阻断本阶段。堆转储仍本地忽略；文本诊断可归档。
- Task 2 保存的恢复、伤害和 damage 断言 RED 可检，但缺少每个历史步骤的精确源码快照，严格 TDD 时间线无法独立重建；hurt RED 另含 suppressed fixture 清理错误。`task-2-report.md` 和 `docs/energy-runtime-validation.md:96` 如实限定此点。它是历史过程证据限制，不推翻最终实现和验证，也不能被报告成完整可重建的 TDD。
- Task 3 的早期 INetHandler 编译失败、旧 XML、首次 Checkstyle 失败均未计入最终通过；连接失配问题有独立 expected20/actual321 RED 和修复后 GREEN，源快照可查。`task-3-report.md` 和 `docs/energy-runtime-validation.md:62` 对此区分准确。
- 当前 `docs/energy-runtime-validation.md:34`、`docs/parity-status.md:88`、`docs/progress.md:130` 把三项任务审查写为通过、整体审查写为 pending，并保持 5/173 术式行为、36/38 CAD、3/16 消息及未启动游戏的边界；与审查开始时实际状态一致。`controller-docs-review.patch` 对应的文档仍未提交，归档和本整体审查结论需由控制者在此报告后更新，不能把这份报告当作全内容或游戏验收。

## 验证与未核实边界

- 独立重新汇总最终 XML：20 suites、172 tests、0 failures/errors/skips；保存命令为 `./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`，exit 0，日志含 `spotlessCheck`、`checkstyleMain/Test`、`build` 和 `BUILD SUCCESSFUL`。其前 `spotlessApply clean` exit 0，生产/降级输出缺失记录可查：`workspace/evidence/task-3/final-format-clean-2/exit.txt:1`、`workspace/evidence/task-3/final-2-outputs-absent-before-configuration.txt:1`。
- 独立读取实际 `build/libs/psi-1.7.10-0.1.0-foundation.jar`：SHA-256 为 `6a58ec553999ce1e48fed413d5b1fadb35e3db1227ad0817955e93eef481ad2f`；69 个基础 Psi class 全为 major 52，67 个 common/API/entry class 无直接 client/LWJGL/GLSM 符号。控制者的 `evidence/controller-final-inspection.json` 另记录前序用例、资源与生产 Git 身份核对；本审查未逐字节重算所有 36 个资源及 16 个现代参考源 hash。
- `git diff --check BASE HEAD` 无输出。未在实际客户端、专服、两客户端联机、重连竞争、Angelica 渲染或 Java8 游戏进程中运行。精确的普通 incoming-damage hook、CAD 时间/记忆/弹仓/施法、其余消息与完整内容按计划后续验收；不能把当前 headless 原生 fixture 当这些场景的通过证明。

## 评估

**本阶段可以继续：是。** Critical 0 / Important 0 / Minor 3。实现和跨任务行为符合本阶段批准的边界，最终同一 HEAD 的构建/XML/JAR 证据成立；三项 Minor 与历史过程限制均不要求回改本阶段代码。完成本阶段记录时应归档证据并把文档的“整体审查 pending”更新为本结论。此判断只覆盖能量运行时阶段，不是 Psi 全内容移植或真实游戏验收。
