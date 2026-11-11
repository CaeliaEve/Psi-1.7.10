# Nearby Rideables 实施计划

使用既有执行计划、精简TDD、独立审查与完成前验证流程；授权沿用路线A。
设计见../specs/2026-11-11-nearby-vehicles-design.md。

- [ ] 独立设计核对；保存报告，提交两docs，捕获实际BASE和九路径基线。
- [ ] 先扩充原metadata/resources行表、原native局部分类检查、Catalog总数和Panel受影响值。
- [ ] 运行前两个方法RED；核对缺失vehicles真实ID断言，不是编译错误。
- [ ] 增加分类注册、Catalog一行、原PNG和每语两键；独立格式化。
- [ ] 只运行六个相关现有方法GREEN，保存真实输出与源码；检查改动范围并本地提交。
- [ ] 独立规格/质量审查固定BASE→生产HEAD；原样保存报告。
- [ ] 唯一reobfJar及实际产物检查，保留前批产物；记录真正SHA/类与资源数量。
- [ ] 更新进度/验收文档，独立docs审查、提交、关闭ledger；完整Psi目标仍active。

六个现有成功方法：
1. vazkii.psi.common.spell.CompileConstantsTest.nearbySelectorsKeepSourceMetadataContract
2. vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest.nativeReadersObserveLiveServerEntities
3. vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.nearbySelectorsExposeSourceResourcesAndTypes
4. vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority
5. vazkii.psi.client.gui.ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch
6. vazkii.psi.client.gui.ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices

RED只运行1和3；GREEN六方法合并一次执行。原方法中未受影响断言保持。
继承Nearby共同几何无需新建测试。生产只增加分类，不改共享算法。
本阶段证据在.superpowers/sdd/2026-11-11-nearby-vehicles；失败尝试不覆盖。
