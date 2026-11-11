# Closest To Line 实施计划

> 沿用 subagent-driven-development 的独立审查、TDD 和 verification-before-completion；
> 用户已批准路线并要求持续推进，Root 写代码，子代理只读研究/审查。

目标：完成真实线段实体选择、Programmer 入口和原资源的一个可核验增量。
实现文件和资源十路径见本批 baseline.json，行为以同名 design 为准。

## Task 1：线段术式与 Programmer

- [x] 捕获真实 HEAD、十路径旧字节、其余 tracked/Source/untracked 指纹。
- [x] 核实现代 normalize 方法体及旧 API 差异；把设计和本计划保存并独立核对。
- [x] 先写 ListSpellPiecesTest.closestLineValidatesEndpointsBeforeListAndKeepsSourceContract
  和 ProgrammerPieceCatalogTest.closestLineExposesSourceResourcesAndTypes，运行两方法取得缺失 ID 的 RED。
- [x] 原 nativeReadersObserveLiveServerEntities 方法局部扩充，复用原玩家/item、列表和 cleanup。
  字面用例覆盖内部、起点外、终点外、反向、重合、首个等距、斜线、归一化阈值及 IEEE。
  通过已有 codec/compiler 执行真实连接图；输入和列表顺序不变，坐标在 finally 恢复。
- [x] ListSpellPieces 新增 ray 常量、注册和私有方法；最近点只抽出重载，保留原入口顺序。
  核心计算：len=sqrt(dx*dx+dy*dy+dz*dz)，len<1e-4 清零，否则逐分量除 len；
  dot<=minDot / dot>=maxDot / cross 三分支，distance<best 才替换引用。
- [x] SpellRuntimeException 加 NULL_VECTOR；Catalog 加一行 entity/RED/BLUE/GREEN；
  原 PNG 和两语各五键，更新受影响的 Catalog 总数和 Panel 现有搜索/分页断言。
- [x] 独立 spotlessApply；唯一常规 GREEN 过滤新普通方法、原 closestPointKeepsSourceContractAndReadOrder、
  原 native 方法、新资源方法、原 freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority、
  原 numericInputTypesDriveActualNumberSearch、原 visiblePageSelectionAndSearchKeepFreshNumericChoices。
  合计七方法，不运行全套；只在失败/修复或新变更时追加必要验证。
- [x] 保存实际命令/环境/exit/log/XML/源码；核对保护项，固定 diff 后独立规格与质量审查。
- [x] 审查通过后本地提交十路径；唯一 reobfJar，核实际 Java8/MR/common 隔离、原资源/语言及源码快照。
- [x] 简洁更新 README/progress/parity/validation，提交文档并记录关闭 HEAD。

每次 Gradle 固定 JDK25.0.2、JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC、
GRADLE_USER_HOME=C:/Users/Caelia/.gradle、GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches，
--offline --no-daemon --max-workers=1。保留原失败证据及 .mixin.out。
游戏、持续 server/多人、GL/fonts/Angelica、完整 Sable/Eidos 和继承 M1/M2 仍开放。

Actual implementation/artifact HEAD 93859ae18f4d833e1105ca118550fd6a27376b7e. Seven GREEN methods passed; one reobfJar and actual inspection passed. Documentation closure is recorded in the ignored ledger after its commit.
