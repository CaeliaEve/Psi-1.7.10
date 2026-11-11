# Entity Look / Axial Look 实施计划

> 使用既有 TDD、subagent-driven-development 独立审查与 verification-before-completion；
> 已获完整路线授权，继续执行，不重复确认。Root 写者，代理只读。

目标：两个真实视线术式、服务端与本地客户端朝向差异、Programmer原资源。
行为契约以同名设计为准，12个交付路径见本批 baseline.json。

## Task 1：实体方向与编辑器接入

- [x] 核当前HEAD/上批关闭账本、Source、现代精确方法体和旧MC同构方法。
- [x] 保存12路径旧字节、其他tracked/Source/untracked指纹和分页期望。
- [x] 独立核对设计。先扩原 sourceEntityReadersCompileWithExactContracts 并添加
  一个 entityLookOperatorsExposeSourceResourcesAndTypes；两方法先跑缺失真实ID的RED。
- [x] 原 nativeReadersObserveLiveServerEntities 局部扩充：
  已有玩家/item + 六类实际运动实体，复用世界/编译器/连接图/cleanup。
  static float预期：yaw0 pitch0=(0,-0,1)，yaw90=(-1,-0,0)，
  yaw-45=(0.70710677F,-0,0.70710677F)，pitch±45对应Y∓0.70710677F/Z+0.70710677F。
  验证活读、不变输入、新结果、未乘骑/乘骑本地玩家、远端/服务端头yaw、
  弹射物motion和视线不同、NaN角度产生零视线时NORTH回退。
  用非空fixture名Session的局部匿名子类覆盖func_148256_e，返回有效UUID与空名的
  真实GameProfile，再构造EntityPlayerSP，避开Forge空名改写和皮肤管理器；不启动客户端。
  局部切换真实ClientProxy并finally还原，原玩家/item姿态和速度也还原。
- [x] 实现已有EntitySpellPieces注册/私有视线和轴向helper；
  CommonProxy/ClientProxy各新增entityViewYaw方法，无新增公共service或mixin。
  显式六类运动映射，逐次返回独立向量。
- [x] Catalog两行/两PNG/两语各四键；更新Catalog总数89→91及原Panel两方法受影响期望。
- [x] 一次独立spotlessApply；GREEN只跑六个方法：
  EntitySpellPiecesTest.sourceEntityReadersCompileWithExactContracts、
  LegacyEntitySpellPiecesTest.nativeReadersObserveLiveServerEntities、
  ProgrammerPieceCatalogTest.entityLookOperatorsExposeSourceResourcesAndTypes、
  ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority、
  ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch、
  ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices。
  只在失败、修复或新变更时补必要验证，不跑全量。
  实际初轮5/6通过；图标SHA预期字符交换修正后，仅资源方法重跑通过。
- [x] 保存命令/环境/exit/log/XML/源快照；固定diff独立规格与质量审查，再本地提交。
- [x] 一次reobfJar并检查真实JAR的Java8/MR/common隔离、原资源、语言和源快照。
- [x] 更新README/progress/parity/validation，独立核文档并提交，关闭本批账本。

Gradle固定JDK25.0.2、JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC、
GRADLE_USER_HOME=C:/Users/Caelia/.gradle、
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches，
参数 --offline --no-daemon --max-workers=1。
完整PsiProjectile实体家族、实际游戏/多人/GL/fonts/Angelica、Sable/Eidos、
继承M1/M2仍开放，本批不冒充上述验收。
