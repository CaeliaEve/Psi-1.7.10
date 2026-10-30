- **Important：“server”场景实际投递 CLIENT tick，遗漏原生服务端 CAD 时钟与恢复顺序验证** —— **ADDRESSED**。`src/test/java/vazkii/psi/common/legacy/player/LegacyCADMemoryScenarios.java:236`、`:343` 改用真实 `EntityPlayerMP` fixture；`:248`、`:253`、`:359`、`:365` 均调用原生 FML PRE/POST 入口。`:250`、`:255`、`:361`、`:367` 由 bus listener 实际观察 SERVER side 及各阶段一次事件；`:252`、`:257` 验证 PRE 为 0、END 恰为 1，`:364`、`:370`、`:371` 验证 PRE 不恢复、恢复 listener 看到已 +1、取消后时间保留。`:288`、`:293` 保留并显式验证 CLIENT side。`:239`、`:346` 复用原生 owner transport，`:259`、`:376` 分别验证未取消恢复发包与取消后无同步包；`:270`、`:296`、`:377` 的 finally 反注册 listener 并清理资源。
- **Minor 1：存量构建维护提示** —— **NOT ADDRESSED（按已批准边界延后，非阻塞）**。`whole-stage-fix-report.md:24` 如实登记后续构建维护；原始 `evidence/controller/full/output.txt:7`、`:8`、`:9`、`:57`、`:59` 仍保留 JDT、indentWithSpaces、deprecation/unchecked 提示。修复 diff 未改构建配置，最终运行的 build 配置快照与当前文件 SHA-256 一致，没有通过扩 heap 或改平台消噪。
- **Minor 2：原生 fixture 的 Mixin heuristic ERROR** —— **NOT ADDRESSED（按已批准边界延后，非阻塞）**。`whole-stage-fix-report.md:26` 明确保留原生启动和日志 hooks、不把本波聚焦 CAD 结果扩称游戏启动验收；原始 `evidence/controller/full/xml/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:53`、`TEST-vazkii.psi.common.legacy.player.ManifestPsiDamageHookTest.xml:49` 仍有诊断，两份 XML 各在 `:87` 应用生产 damage Mixin，且各 `:2` 为 1 test、0 failures/errors。修复 diff 未触及启动路径或 hooks。

### 修复 diff 里的新破坏

- 无；未发现修复引入的新 Critical、Important 或 Minor。

### 实际检查

- 完整读取定向复审模板、修复 brief、修复报告、固定 `whole-stage-fix.diff` 与控制者 `evidence/controller/whole-stage-fix-audit.json`，核对原审查发现；受审范围为 `8ef792e9ff0d738269a799ccebf8a7d0eab4a83c..109276b055ab7e28bc7436290215bc4a45076f70`，唯一源码改动为 `LegacyCADMemoryScenarios.java`。只为核对新调用读取既有 MP fixture 与 transport 实现，没有重新整体审查或重取 Git diff。
- 独立解析四次原始 CAD XML，核对 command/environment、exit、output、BASE 与 runner：RED 为 2/1/0/0，失败为真实 SERVER-versus-CLIENT `AssertionFailedError`（`evidence/whole-stage-fix/red-native-side-20261030-181329-438/xml/TEST-vazkii.psi.common.legacy.player.PsiCADMemoryTest.xml:6`）；首次 GREEN 为 2/0/0/0；SERVER-only skip 变异为 1/1/0/0，失败为期望 1 实际 0（`evidence/whole-stage-fix/mutation-skip-server-clock-20261030-181753-035/xml/TEST-vazkii.psi.common.legacy.player.PsiCADMemoryTest.xml:5`）；最终恢复并格式化后为 2/0/0/0（`evidence/whole-stage-fix/final-green-formatted-restored-20261030-181956-462/xml/TEST-vazkii.psi.common.legacy.player.PsiCADMemoryTest.xml:2`）。四项统计顺序均为 tests/failures/errors/skipped，原两个测试名称保留。
- 核对变异当次生产快照确实只在 CAD 递增条件加入 `event.side != Side.SERVER`，仍执行能量 tick；核算当前生产源码与保留原始字节 SHA-256 均为 `DD2793347F2F6CDD7172EB8890AEBC0B27DB1A62DE5EDB8D6E73D59F4E974407`。核算当前 scenario 与最终运行源快照 SHA-256 均为 `B58B33CEFC71DB9397A0055ECCAF0C193366A1F7AFD240251D44BB01DD1B7057`，与恢复/身份记录相符。
- 本复审未运行测试或构建，未改源码、docs、索引、HEAD 或分支；唯一写入为本报告。控制者另行执行的新 clean/full 和最终文档同步不由本复审替代。

### 范围外的观察

- 无。

### 结论

- **本轮修复：原 Important 已解决，无新的 Critical/Important 破坏；两项 Minor 依约保留为后续维护，不阻塞本轮修复接受。** 此结论限本次定向复审，不声称完整移植或真实游戏启动验收完成。
