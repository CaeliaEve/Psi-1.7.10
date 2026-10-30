# 整体审查唯一修复波报告：真实 SERVER CAD 时钟

状态：**DONE**

工程：`E:/codex/Psi-1.7.10`

BASE：`8ef792e9ff0d738269a799ccebf8a7d0eab4a83c`

修复提交：`109276b055ab7e28bc7436290215bc4a45076f70` — `test: verify CAD clocks on native server ticks`

日期：2026-10-30（Asia/Hong_Kong）

## 处理结果

**Important：原生 SERVER CAD 时钟验收缺口已补。** 只提交 `src/test/java/vazkii/psi/common/legacy/player/LegacyCADMemoryScenarios.java`。保留 `PsiCADMemoryTest` 的两个既有名称、数量及既有场景断言；本波没有新增或删除 JUnit 测试，未重复运行完整套件。

- 原“server”唯一 hotbar CAD 场景复用 `LegacyEnergyServerFixture.player(...)` 的真实 `EntityPlayerMP`。经真实 `FMLCommonHandler.onPlayerPreTick/onPlayerPostTick` 发送事件，新增 FML bus listener 按 player 身份观察 `event.side` 与 START/END 次数；明确断言 SERVER PRE 不递增，唯一 END 后恰为 1。
- 保留客户端场景，补 CLIENT PRE/END side 与次数观察，PRE 为 0、END 为 1。
- 恢复顺序场景同样换用真实 `EntityPlayerMP`，确认 SERVER PRE 不触发恢复、时钟仍为 0；SERVER END 只发生一次，既有 `RegenPsiEvent` listener 看到时间已经为 1，取消恢复后时钟仍为 1、可用 Psi 仍为 0。
- 复用 `LegacyEnergyNetworkScenarios.transport(...)` 的原生 owner dispatcher/channel。未取消的服务端恢复真实发出 deduction 包，取消恢复时无能量变更包。没有 mock、直接调用生产 handler、手工创建 tick event、伪造 side 或吞掉同步异常。
- 所有新增 FML bus listener 与既有恢复 listener 均在 finally 反注册，channel 在 finally finish；各 MP 场景清理 DimensionManager fixture，外层 finally 清理 RegionFileCache 与剩余 fixture。
- 未改其他测试 helper、生产实现、平台、构建、依赖锁、heap/fork、日志 hooks、36 个 CAD JSON 或参考工程。

**Minor 1：构建维护提示延后。** JDT 版本缩写建议、两个 indentWithSpaces 弃用提示、patched Minecraft deprecation/unchecked 说明继续归入单独构建维护任务。本波无平台或配置调整，也没有删除或改写既有控制者 clean/full 输出。当前聚焦/格式化输出保留实际出现的 JDT、JAVA_TOOL_OPTIONS 等提示。

**Minor 2：原生 Mixin heuristic ERROR 延后。** 不改原生启动、FML streams、Log4j hooks 或两种 damage Mixin 启动顺序；本波聚焦 CAD 测试，不以这次运行宣称重新验收 damage 或真实游戏启动。既有历史报告与原始 XML 保留，由控制者最终文档继续区分 heuristic 诊断与真实初始化失败。

**网络异常负例裁定保持。** 截断包 DecoderException 是原有 assertThrows 的预期负例，本波未改或压制，也未为它另跑完整网络套件。

## RED / GREEN / mutation

证据根目录：

`E:/codex/Psi-1.7.10/.superpowers/sdd/2026-10-28-psi-legacy-vector-cad/evidence/whole-stage-fix/`

| 独立目录 | 命令/用途 | Exit | XML tests / failures / errors / skipped |
|---|---|---:|---|
| `red-native-side-20261030-181329-438` | 首次聚焦两项，原 fixture 加原生 side 观察 | 1 | 2 / 1 / 0 / 0 |
| `green-native-server-20261030-181611-880` | MP 与 CLIENT 场景修复后聚焦两项 | 0 | 2 / 0 / 0 / 0 |
| `mutation-skip-server-clock-20261030-181753-035` | 仅运行真实 tick 测试，生产临时跳过 SERVER CAD 递增 | 1 | 1 / 1 / 0 / 0 |
| `format-20261030-181937-670` | `spotlessJavaApply` | 0 | 无测试、无 XML |
| `final-green-formatted-restored-20261030-181956-462` | 原样恢复生产、格式化后聚焦两项 | 0 | 2 / 0 / 0 / 0 |

首次 RED 是 `AssertionFailedError`：

`server PRE must be a native SERVER event ==> expected: <SERVER> but was: <CLIENT>`

不是编译/环境错误；`cadDataPersistsTimeBatteryAndIsolatedVectorMemory()` 仍通过。

唯一保护性 mutation 将 `PsiPlayerGameplay.tick` 中 CAD 递增条件临时加上 `event.side != Side.SERVER`，能量 tick 仍执行。新测试在真实 SERVER END 已被观察到后，`LegacyCADMemoryScenarios.java:258` 的时钟断言得到 `expected: <1> but was: <0>`，证明仅破坏服务端 CAD 递增会被捕获。此时 XML tests=1、failure=1、errors/skipped=0。

生产源码已从变异前保存的原始字节恢复。证据目录 `mutation-source-integrity` 保存原始源码、before/mutated/restored 哈希；`restored.json` 的 `exactRestoration=true`，before 与 restored SHA-256 均为：

`DD2793347F2F6CDD7172EB8890AEBC0B27DB1A62DE5EDB8D6E73D59F4E974407`

恢复后生产源码 `git diff --exit-code` 为 0；最终提交没有生产改动。

## 命令与证据完整性

首次 RED、第一次 GREEN、最终 GREEN 均执行：

```powershell
./gradlew.bat test --tests '*PsiCADMemoryTest' --rerun --offline --no-daemon --max-workers=1
```

mutation 执行：

```powershell
./gradlew.bat test --tests '*PsiCADMemoryTest.nativePlayerTicksGateAndOrderTheCadClockBeforeEnergy' --rerun --offline --no-daemon --max-workers=1
```

格式化执行：

```powershell
./gradlew.bat spotlessJavaApply --offline --no-daemon --max-workers=1
```

每次命令由本波独立 `run-whole-stage-fix.ps1` 执行，runner 副本保存在各运行目录。每次目录保存 BASE、运行时 HEAD、完整 command/environment、java-version、exit、output、当次 changed-files/source diff、修改源快照和构建配置快照；每次测试运行前安全清理唯一的 `build/test-results/test` 目录，再复制当次生成 XML，未混入旧 XML。

各次测试还保存目标 scenario / listener、JUnit 测试入口和 handler 的相关实际编译二进制，含 Java8 fixture 与 downgrade 输出。未改文件由 BASE 提供。格式化与最终 GREEN 额外保存 snapshot-after，区分命令执行前后源。

统一环境保持：

- `JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2`
- `JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC`
- `maxParallelForks=1`、`forkEvery=1`、test min/max heap `16m/128m`

最终 GREEN 的 `final-identity.json` 核对当前测试源与当次 snapshot 源 SHA-256 一致：

`B58B33CEFC71DB9397A0055ECCAF0C193366A1F7AFD240251D44BB01DD1B7057`

最终实际 `LegacyCADMemoryScenarios.class` major=52。`git diff --check` 无输出；提交后工作区 tracked source clean，提交只含一个目标测试文件。

## 交接与边界

没有新增实现疑虑。Important 的行为覆盖与保护性变异均已有真实原生运行证据；两个 Minor 按 brief 保留为后续维护。本报告与本波 runner/evidence 位于原有忽略的 `.superpowers/sdd` 下，供控制者读取，未强行加入提交。

本波未改 docs、控制者 progress/ledger/audit 脚本或历史审查报告，没有 push/merge/release。root `.mixin.out` 在最终检查时不存在，未移动任何输出目录。

完整 clean/full/artifact 验证、validation/progress/parity 同步以及一次定向复审由控制者在本修复提交后独立执行。本波不声称完整移植或真实游戏启动验收完成。
