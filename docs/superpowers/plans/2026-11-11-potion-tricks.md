# Potion tricks 实施计划

已有TDD/subagent-driven-development/verification-before-completion流程；
完整路线授权已覆盖本批，无需重复确认。Root唯一写者，代理只读。
26个实现/测试/资源路径及保护指纹见本批baseline.json。

- [x] 核对上批关闭、当前状态、13子类与现代portal/能力及旧API；保存原文件。
- [x] 独立审查设计；先新建PotionSpellPiecesTest的metadata合同方法和Catalog资源方法，
  两方法RED证实缺失真实ID；无额外native测试入口。
- [x] 实现统一13项行为、免疫接口与上下文校验；保留精确数值/错误顺序。
- [x] 扩原nativeReaders局部免疫/范围与runtime窄化代表；
  扩原CAD success场景表驱动13项，复用原MP/channel/CAD。
- [x] Catalog/原图/双语、受影响分页/搜索期望；一次格式化。
- [x] GREEN仅PotionSpellPiecesTest的两个方法、nativeReadersObserveLiveServerEntities、
  PsiCADCastingTest.rightClickExecutesTheSelectedSpellAfterServerPayment、
  Catalog potion资源及freshSourceDefaults、Panel原两个方法，共8项。
  不跑全量，不重复成功项；若失败只修复并补必要项。
  实际初轮6/8通过；修复空值提前拆箱后仅两个metadata方法重跑通过。
- [x] 固定diff/源码快照与保护核对、独立实现审查、本地提交。
- [ ] 一次reobfJar；实际Java8/MR/公共隔离/源资源/快照核对。
- [ ] 更新当前进度/validation，独立核文档后关闭本批账本。

固定JDK25.0.2、JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC、
GRADLE_USER_HOME=C:/Users/Caelia/.gradle、
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches，
--offline --no-daemon --max-workers=1。共享fixtures/build/deps不变。
完整PsiProjectile、Sable/Eidos、游戏/多人/GL/fonts/Angelica及继承M1/M2仍开放。
