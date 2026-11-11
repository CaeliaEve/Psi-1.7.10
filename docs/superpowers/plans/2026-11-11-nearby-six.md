# Nearby 六项选择器实现计划（formal）

> 使用既有executing-plans、TDD和verification-before-completion流程。Root唯一写者；三个既有子代理只读候选/审查。当前工作区是专用port/legacy-foundation分支，既定路线A授权继续有效。

**目标：**交付Items/Living/Players/FallingBlocks/Animals/Enemies六个真实Nearby选择器及Programmer原资源。
**架构：**一个NearbySpellPieces共享行为、私有旧世界L1/平方距离适配，Basic仅一行接入；其余接口不变。
**技术栈：**Forge1.7.10、现有Java8降级构建、真实World/Chunk和原native fixture。

## 前置

- [x] ClosestPoint实际关闭于1e58484129eb21f467c559c4b6d24b69569363da；原产物HEAD cccd142及9GREEN/4XML保留，不重跑。
- [x] 保存21份Source指纹及两份future研究完整原文，按当前Panel实际规则生成87/90/pages25/25/25/15候选；旧首稿保留。
- [x] 独立审查设计/计划，原样保存并全文回读；两docs显式提交后记录真实40位BASE。
- [x] Root捕获15allowed/7Java、其余tracked保护、旧lang/继承untracked与前批产物；root-only证据工具独立核准。

## Task1：六项共享查询

文件：新NearbySpellPieces.java、BasicSpellPieces.java、CompileConstantsTest.java、原LegacyEntitySpellPiecesTest.java；精确路径/契约/预算见设计。

- [x] 新普通方法nearbySelectorsKeepSourceMetadataContract及原native方法扩展先写完整测试；首句真实ID缺失：

```java
assertNotNull(BasicSpellPieces.registry().resolve("psi:selector_nearby_items"));
```

- [x] 只运行该普通方法RED，检查确为assertNotNull失败1/1/0/0，保存log/run/exit/XML/源码。
- [x] 实现共享参数和六谓词注册，Basic接入一行。metadata先complexity再读取radius/default64，仅<=0抛evaluation.error(nonpositivevalue)；运行先急切focal位置再默认position→radius。

```java
NearbySpellPieces.register(registry);
// 查询点拒绝NaN，64只限制AABB；过滤比较仍使用原radius。
if (!(distanceSquared <= 32 * 32)) throw new SpellRuntimeException("psi.spellerror.outsideradius");
```

- [x] 用真实selectEntitiesWithinAABB查询caster世界，按Source短路顺序分类/身份/L1/focal距离，返回EntityListWrapper.make。原native仅方法体/imports扩展，真实chunk登记与finally恢复按设计。
- [x] 独立spotlessApply保存输出，静态预算内后唯一GREEN只过滤：

```text
vazkii.psi.common.spell.CompileConstantsTest.nearbySelectorsKeepSourceMetadataContract
vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest.nativeReadersObserveLiveServerEntities
```

- [x] 实际两XML各1且全0、源码/命令/四环境留档；显式stage四paths/cached check/本地commit；root一次源码/XML保护审计、独立Task1规格/质量审查通过后进入Task2。

## Task2：Programmer及原资源

文件：Catalog/CatalogTest/PanelTest、两lang、六Source原PNG。Catalog末尾六行，不移动旧条目或数字区间；lang各14唯一原键，完整旧前缀不变。

- [x] 新资源方法nearbySelectorsExposeSourceResourcesAndTypes先断言缺失真实Catalog ID，仅运行此方法取得RED。
- [x] 追加六Catalog行、复制六PNG、追加双语14keys；资源表共同断言公开iconPath/原SHA、list结果、两参数BLUE/GREEN/IN/OFF/optional/constant及双语原值。

```java
add(entries, registry, "selector_nearby_items", "entity_list_wrapper", BLUE, GREEN);
```

- [x] 原总数81→87，原Panel两方法仅更新11项out:list完整ID、末页15/action10..14；in:entity/in:list和数字区间保持。页首与回绕目标以prepared/panel-expectation.json为准。
- [x] 独立spotlessApply留档后唯一GREEN只过滤：

```text
vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.nearbySelectorsExposeSourceResourcesAndTypes
vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority
vazkii.psi.client.gui.ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch
vazkii.psi.client.gui.ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices
```

- [x] 实际四方法2+2全0，输出/XML/源码留档；显式stage十一paths/cached check/本地commit；root一次审计及独立Task2审查。

## 整体收尾

- [x] 整批独立审查读取两个任务完整原报告后形成最终结论；root原样保存全文读取，不预签产物。
- [x] root唯一offline/no-daemon/max-workers1 reobfJar，记录真实BASE/生产HEAD/时间/四环境/log/exit/JAR副本/SHA，读取实际artifact JSON和字节检查，不再运行测试。
- [x] README/progress/parity、本批validation/review、正式spec/plan七docs收口；独立docs-only通过、显式提交及真实关闭ledger。历史81/80/79等检查点保留，当前动态值只按实际新覆盖更新，不当作整Mod完成率。

执行命令由本批root-tools/run-phase.ps1固定task/phase，verify.py只保存/检查真实证据，不调用Java或测试；失败重试使用新目录，原失败不覆盖。每次Gradle均按设计显式四环境，禁止扩大构建/依赖/fixture/游戏操作。完整Psi目标继续active。

实际Task1/Task2、整批审查及唯一末包证据见本批validation/review和root-final；生产HEAD固定ba245e376e0995b3a510437b4cb6a0afc211bd42。七docs独立审查通过C0/I0/M0；真实关闭HEAD见本批closure-ledger.md。
