# List Selection Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: 正式化后使用 executing-plans 顺序执行，并使用 test-driven-development / verification-before-completion。本计划已正式化；root顺序实施、独占生产与构建；独立子代理只读协作。

**Goal:** 在前批真实列表family上补齐psi:operator_random_entity和psi:operator_list_remove。

**Architecture:** 复用已有ListSpellPieces注册入口与EntityListWrapper；wrapper只补withRemoved，两个行为复杂度均1。第二Task追加两条Catalog记录、四个双语key和两原PNG，Panel生产不改。

**Tech Stack:** Minecraft 1.7.10 Entity、现有Java/Gradle/RFG、JUnit Jupiter与现有native测试桥；不增依赖。

**Spec:** E:/codex/Psi-1.7.10/docs/superpowers/specs/2026-11-11-list-selection-design.md（本future设计与本计划成对移交）。

## Global Constraints

- memory → entity-readers → list三批必须实际整体关闭；root提供新真实40位正式BASE、真实production HEAD/artifact、实际Catalog/Panel GREEN XML、四GREEN源码原bytes/hash之后才能正式化。
- 完整移植、路线A、旧版替代与Angelica必需授权沿用；不重复问用户。本轮只写ignored三草稿，不创建prepared/BASE/XML/results。
- 全部exec login:false，cwd E:/codex/Psi-1.7.10。source E:/codex/Psi-master/Xplat/src/main只读。Task2 BASE为已审Task1 HEAD；不得重用历史HEAD冒充新BASE。
- 不改Basic、Compiler、Execution、Context、CAD、Panel生产、build/deps/lock/heap/fork/nativehooks、shared fixture/loader/launcher；不造新familywrapper、Legacy壳、业务helper、服务器、实体或支付/Delay/历史场景。
- 配额按格式化后actual diff新增/删除计；超过先精简或交root修正式计划，不能加文件绕开额度。草稿不给不存在的未来文件捏造blob/hash。

## root启动与证据编排

- [x] root核实三前批关闭事实，交接新正式BASE与上述真实证据；定点核对ListSpellPieces、wrapper、两个普通方法、LegacyListPieceScenarios.run、旧Catalog/Panel测试原方法仍符合前批设计。若签名/结构不同，先修草稿适配，不新建替代壳。
- [x] 从新BASE核两ID确实缺失、原NULL_TARGET值/type显示已交付、Catalog新增数/原方法数/四页边界。75/78→77/80仅静态投影，实际方法数和XML tests由新证据决定。
- [x] root分配证据目录与工具/schema；本草稿不预建runner。每attempt记录精确命令、cwd、四env、开始/结束时间、退出码、log原bytes/hash及原告警；失败独立保存不覆盖。RED/GREEN保存sourceRoot、allowed sourceHashes及原源码bytes，做path-aware Git clean/EOL绑定；XML原bytes/hash与实际整数tests/failures/errors/skipped。artifact JSON保留真实production head，不改为docs BASE。

每条下列未来命令执行前都显式设置同四env：

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME='C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE='E:/codex/Thalia/Thalia/.gradle-run/caches'
```

## Task1：复用wrapper/family补两行为

精确allowed 4路径，均是未来前批应已交付的现有文件；不新建Java文件：

| 路径（相对工作根） | 新增上限 |
|---|---:|
| src/main/java/vazkii/psi/api/spell/wrapper/EntityListWrapper.java | 10行 |
| src/main/java/vazkii/psi/common/spell/base/ListSpellPieces.java | 45行 |
| src/test/java/vazkii/psi/common/spell/ListSpellPiecesTest.java | 50行 |
| src/test/java/vazkii/psi/common/legacy/player/LegacyListPieceScenarios.java | 75行 |

Task1新增≤180、删除≤15行；普通@Test数不变，native业务helper数不变。LegacyListPiecesTest只列测试运行入口，绝不修改。wrapper唯一新API是 `public static EntityListWrapper withRemoved(EntityListWrapper base, Entity toRemove)`；两个行为只消费原Execution.parameter、原metadata与wrapper.size/get。

- [x] **1. 在原普通方法首句增加真实缺ID RED**

扩展既有 `registeredListOperatorsKeepSourceContracts`，生产未改前只加下句；不引用尚未补的withRemoved，保留原契约断言。

```java
assertNotNull(BasicSpellPieces.registry().resolve("psi:operator_random_entity"));
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.common.spell.ListSpellPiecesTest.registeredListOperatorsKeepSourceContracts'
```

预期所选原方法在缺真实ID处assertNotNull失败。必须检查真实输出；编译/环境失败不是行为RED。唯一Task1 RED，不逐ID重复跑、不先写完整测试代码填计划。

- [x] **2. 只补source withRemoved与原register两项**

原wrapper内追加以下原算法（无新wrapper/注解依赖）：

```java
public static EntityListWrapper withRemoved(EntityListWrapper base, Entity toRemove) {
    List<Entity> list = new ArrayList<>(base.list);
    list.remove(toRemove);
    return new EntityListWrapper(list);
}
```

ListSpellPieces复用原Operator descriptor、参数构造与register，不改Basic。注册两ID均OPERATOR、complexity1、evaluate继承null。random参数target:Wrapper(false,false)，raw Entity.class；remove声明target:Entity(false,false)、list:Wrapper(false,false)，raw Wrapper.class。将以下两段作为原descriptor的execute lambda body；接口仍是PieceBehavior.Execution，不增加包装层：

```java
// operator_random_entity
EntityListWrapper list = (EntityListWrapper) execution.parameter("psi.spellparam.target");
if (list.size() == 0) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
return list.get(ThreadLocalRandom.current().nextInt(list.size()));
// operator_list_remove
Entity target = (Entity) execution.parameter("psi.spellparam.target");
EntityListWrapper list = (EntityListWrapper) execution.parameter("psi.spellparam.list");
if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
return EntityListWrapper.withRemoved(list, target);
```

ThreadLocalRandom为java.util.concurrent.ThreadLocalRandom。不能把random改成required参数helper（会新增source没有的null语义），不能把remove target改成required提前抛异常，不能optionalList吞异常；不得用exclusion代替withRemoved。

- [x] **3. 原方法内补最小断言与唯一native短链**

普通契约原方法仅加两行case，核kind/raw type/声明顺序/false flags、complexity1、evaluate null。原 `listErrorsKeepParameterReadOrderAndOptionalFallback` 复用现有Execution记录能力：remove target返回null、list读取抛同一个既有异常，断言顺序target→list且异常原样先传播；list正常时target null为精确nulltarget。合并小断言，不新建测试方法/helper/finite矩阵。

`LegacyListPieceScenarios.run(player)` 原位扩展，同一native player、已存在low/left/right实体与既有图/执行入口：

```text
原生caster → list_add（list OFF）=singleton
singleton → random_entity =原caster引用
原caster + singleton → list_remove =empty；singleton仍size1且get(0)同引用
empty → random_entity =SpellRuntimeException key psi.spellerror.nulltarget
```

沿现有codec→compiler→execute实际生产入口串联/复用小图，保留原结果对象做sameRef与原列表断言；只末一步预期失败，之前三段观察不被末错误吞掉。可复用已有debug/execute触达节点，不改Compiler或增加业务helper；不因单元素random确定性另建RNG种子/统计测试。

在同一run复用前批left/right同ID和已有重复left列表，以withRemoved(leftList,right)证明只删首个equals、剩余low/left引用与顺序、原leftList大小/引用不变；新wrapper不是旧wrapper。无需新实体或第二world/player；不复制classloader、LegacyTest、cleanup或启动server。继续使用原native测试 `nativeListsKeepReferencesAndCompileThroughRealSelectors` 调用同一run。

- [x] **4. 仅既有普通/原生类GREEN并审查**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ListSpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyListPiecesTest'
```

保存实际 `build/test-results/test/TEST-vazkii.psi.common.spell.ListSpellPiecesTest.xml` 与 `TEST-vazkii.psi.common.legacy.player.LegacyListPiecesTest.xml` 原bytes/hash；@Test方法计数不变，实际tests整数仍取XML，不写预计通过数。审查四allowed diff/配额、source顺序/引用与真实源码绑定，完成后交root形成Task1 HEAD。成功同源码不重复GREEN、不跑历史类、不自行末包。

## Task2：两Catalog项、双语、原PNG与旧测试

精确allowed 7路径，不含Panel生产：

```text
src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java
src/main/resources/assets/psi/lang/en_US.lang
src/main/resources/assets/psi/lang/zh_CN.lang
src/main/resources/assets/psi/textures/spell/operator_random_entity.png
src/main/resources/assets/psi/textures/spell/operator_list_remove.png
src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java
src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java
```

Catalog最多两add行；两lang各最多4新增key、原bytes完整前缀保留；两PNG逐原bytes复制。测试新增≤80行（Catalog≤60、Panel≤20）、删除≤15行；Catalog唯一新增1@Test，不新增测试helper；Panel原两方法内改，不新增方法。

- [x] **1. 唯一Catalog新方法形成真实缺显示ID RED**

在旧CatalogTest新增 `listSelectionPiecesExposeSourceResourcesAndTypes`，先仅用原API：

```java
@Test
void listSelectionPiecesExposeSourceResourcesAndTypes() throws Exception {
    assertNotNull(ProgrammerPieceCatalog.create().byId("psi:operator_random_entity"));
}
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.listSelectionPiecesExposeSourceResourcesAndTypes'
```

Task1已交付common但Catalog没有该项，真实缺ID应assertNotNull失败；不以缺资源/类型编译失败替代RED。

- [x] **2. 加两条Catalog记录与精确source资源**

```java
add(entries, registry, "operator_random_entity", "entity", YELLOW);
add(entries, registry, "operator_list_remove", "entity_list_wrapper", BLUE, YELLOW);
```

原type显示分支由entity/list前批交付；不改Panel生产或新增颜色常量。复制source `resources/assets/psi/textures/spell/operator_random_entity.png` 与 `operator_list_remove.png` 到同相对assets路径，逐bytes/hash核对报告；两lang仅追加设计表4key各自原值，不重写、不排序。

- [x] **3. 扩展同一Catalog方法、只改Panel旧方法相关断言**

新Catalog方法用两行case断言metadata/type、参数名称顺序/requiredType/颜色/false flags/IN/OFF、新piece真实ID；调用原assertIconHash和原language读取器核两PNG及四双语key，不加helper/全目录snapshot。旧计数断言依正式BASE实际值+2。

旧Panel `visiblePageSelectionAndSearchKeepFreshNumericChoices` 原位更新候选总80、4页；页1末sum、页2首vector_absolute末selector_time、页3首debug末save_vector。debug/delay/die/evaluate在页3/0,1,2,3，页3前后循环debug↔save_vector；constant_number页0/7不变。只改该方法实际受影响断言，勿复制完整80项表。

旧 `numericInputTypesDriveActualNumberSearch` 保留既有number/entity断言，在原list搜索断言更新两新项成员：in:list=8、out:list=5；random有Wrapper输入/Entity输出，remove有Entity+Wrapper输入/Wrapper输出。两结果断言内合并成员核验，不新增@Test/helper或Panel生产分支。正式化时从新BASE重算design候选75/78→77/80，未来其他locale无固定索引假设。

- [x] **4. 仅两个旧客户端类GREEN并审查**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

保存实际 `build/test-results/test/TEST-vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.xml` 与 `TEST-vazkii.psi.client.gui.ProgrammerPiecePanelTest.xml` 原bytes/hash；对prepared真实源码方法计数仅Catalog+1、Panel不变，XML tests只解析实际值。保存两PNG/双语/源码hash并核七allowed diff配额，交root形成Task2 HEAD；同源码成功不重复跑。

## root唯一收口

- [x] root在两任务审查通过且artifact/source/XML绑定真实后，独占一次末包：`./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar`，同四env/cwd；子任务不得提前末包。
- [x] 保存实际jar path/hash、完整log/exit/原告警，静态审计两行为注册、wrapper原生Entity API、两PNG及双语；核Angelica必要集成。根据信息事实更新关闭文档/common进度，不扩写整mod完成结论。
- [x] 仅真实失败引发必要修复与相应重跑，新attempt保留失败；不重复成功同源码、不修改heap/fork/依赖、不改artifact production head、不删除原失败。


## 2026-11-11 实际正式交接

memory、entity和六list均已实际整体关闭。六list docs关闭HEAD为7781ba322ef14828d008f7ba25a749991e2eee30；原production/artifact HEAD为842173c7bd2796ec3fe900b27e1467f50df2dad7。原artifact JSON逐bytes继承，JAR SHA ABF7F6594046C195607A73F1955FFD5FEB7987D58C593A34604F0E2933912CD4；155 base52/130commonAPIentry/99MR65/90resources。最后真实Catalog7/Panel2 XML均全0，对应四份GREEN原bytes已逐路径hash及无-w Git blob绑定原production HEAD；prepared不改原身份。

实际75/173common、75Catalog/78choices、25/25/25/3，两个selection ID尚缺。现有wrapper/family、两个普通方法和native helper已按原签名复核，可原位扩展。候选实施后77/80、25/25/25/5；in:list8/out:list5，in:entity因译名匹配从9至11；这是新行为预期，真实结果由实际GREEN证明。native复用原low/left/right，新增容器[low,left,right,left]删除right后必须[low,right,left]，可区分首个equals与identity/全删，保持原容器。root为唯一生产/Gradle/HEAD/index执行者，子代理只读协作；不重跑前批成功测试/末包。正式BASE为本spec/plan提交后的真实40位HEAD，随后仅一次capture。

## 实际执行收口

全部计划步骤已有实际证据。正式BASE e80219da1d3c63b0a98918c39b3836ca6cbdf916；Task1 dbd27bb6485ced1839cb826c54aa1bac2a429954；Task2与原artifact HEAD 6580ef11ecd0c8a843bfecbd1fc3caef7b45c203。两RED真实缺ID；Task1首次GREEN局部重名编译失败保留，green-2 exit0/18s（2+1方法）；Task2唯一GREEN exit0/29s（8+2方法），总13不同方法。两task与整批审查新C0/I0/M0。唯一reobfJar exit0/10s；实际155base52/130commonAPIentry/99MR65/92resources和11GREEN路径、7450protected/16Source检查通过。SHA与完整限制见docs/list-selection-validation.md。后续docs提交不改变原artifact HEAD，不重跑本批成功测试或末包。
