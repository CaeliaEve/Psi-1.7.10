# 列表六组件实现计划

> **面向 AI 代理的工作者：** 正式化后使用 executing-plans 按两项顺序执行；需要使用 test-driven-development 与 verification-before-completion。此文件已正式化；root为唯一生产写者、Gradle/HEAD/index执行者，独立子代理只读协作。

**目标：** 以原 wrapper 语义移植六个真实 list ID，接入现有术式编译执行与列表类型显示。

**架构：** 最小 EntityListWrapper 值类型与一个 ListSpellPieces family；复用现有任意 Class 参数、caster/focal_point、codec/compiler。资源和窄 UI 在第二任务交付。

**技术栈：** 旧端 Minecraft 1.7.10 Entity、现有 Java/Gradle/RFG、JUnit Jupiter、LaunchClassLoader 原生 fixture；不新增依赖。

## 启动与证据规则

- [x] root 先确认 catch、memory、entity-readers 已逐批整体关闭，提供完整40位正式 BASE；原 artifact JSON 保留真实 production head，不得改写成 docs BASE。prepared 保存最后真实 Catalog/Panel GREEN XML 及四份 GREEN 源码原 bytes/hash。
- [x] 从新 BASE 定点核对 registry/Catalog/Panel/error/lang/相关测试，重算实际 common、entries、choices、方法数与 identity 排序。候选69→75、69→75、72→78不能当实测值。若 NULL_TARGET 或 Entity 输入显示分支未交付，交回 root 修前置交接。
- [x] Task1 BASE=该正式 commit；Task2 BASE=已审 Task1 HEAD。每任务只触碰下列 allowed 路径；所有 exec `login:false`。不改 build/deps/verification/lock/heap/fork/nativehooks、共享 fixture/launcher、Execution/Compiler/Context/Vector3/CAD。
- [x] 每次执行均重新显式设置以下四 env。命令保留精确文本、cwd、env、开始结束时间、日志与退出码；每失败 attempt 新建独立证据位置，不覆盖失败。RED/GREEN 各保存 sourceRoot、每 allowed 路径 sourceHashes（RED 尚无文件用 null）、源码原 bytes 与 path-aware Git clean/EOL 绑定。XML 保存原 bytes/hash，解析实际整数 tests/failures/errors/skipped；不拿预计3或方法数当实际测试数。

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME='C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE='E:/codex/Thalia/Thalia/.gradle-run/caches'
```

下列命令全部 cwd=`E:/codex/Psi-1.7.10`，每次加上述完整四 env。保存命令调用结果的 exit path+SHA256、log path+SHA256、XML路径+SHA256与源码 hash。证据目录由 root 统一交接，不在生产树造 runner/fixture。

## Task1：真实 wrapper 与六个生产行为

精确 allowed 7 路径（4 production、3 test）：

| 操作 | 路径（相对工作根） | 上限 |
|---|---|---|
| 新增 | src/main/java/vazkii/psi/api/spell/wrapper/EntityListWrapper.java | 115行 |
| 新增 | src/main/java/vazkii/psi/common/spell/base/ListSpellPieces.java | 150行 |
| 修改 | src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java | 1次register调用 |
| 修改 | src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java | 仅OUT_OF_BOUNDS常量 |
| 新增 | src/test/java/vazkii/psi/common/spell/ListSpellPiecesTest.java | ≤2 @Test，115行 |
| 新增 | src/test/java/vazkii/psi/common/legacy/player/LegacyListPiecesTest.java | 唯一1 @Test，110行 |
| 新增 | src/test/java/vazkii/psi/common/legacy/player/LegacyListPieceScenarios.java | 唯一业务helper，180行 |

最多新建5文件、修改2文件；总新增不超过675行。配额是审查边界，超过时精简或交回 root 调整正式计划，不自行拆新 framework。

- [x] **1. 只用已有 API 写首个 RED**

先只创建普通测试的以下方法，不引用尚不存在的 wrapper/family；避免编译缺类代替真实缺ID断言。

```java
@Test
void registeredListOperatorsKeepSourceContracts() {
    assertNotNull(BasicSpellPieces.registry().resolve("psi:operator_list_add"));
}
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.common.spell.ListSpellPiecesTest.registeredListOperatorsKeepSourceContracts'
```

预期仅所选方法执行，缺真实 ID 的 assertNotNull 失败。记录实际原因；环境/编译失败不能称行为 RED。该任务仅此一次行为 RED，不逐ID跑六次。

- [x] **2. 实现 wrapper 的原算法**

从设计来源表指定 Source wrapper 搬运需要的方法与 license，使用旧 Entity/import/getEntityId；去掉注解依赖与未用 withRemoved。保留 `List<Entity>`、private 构造器、EMPTY 的原容器，以及 `iterator(){return list.iterator();}`。核心分支不得归一成 Set：

```java
public static int compareEntities(Entity l, Entity r) {
    return Integer.compare(l.getEntityId(), r.getEntityId());
}
// union 相等时：
if (cmp == 0) { i++; continue; }
// withAdded：
List<Entity> list = new ArrayList<>(base.list);
int index = Collections.binarySearch(list, toAdd, EntityListWrapper::compareEntities);
if (index < 0) list.add(~index, toAdd);
return new EntityListWrapper(list);
```

- [x] **3. 实现 family 与注册**

`ListSpellPieces.register(PieceRegistry)` 按 add/union/intersection/exclusion/size/index 注册精确六ID。内部 `Operator` 保存 `Class<?> type`、`List<SpellParameter> parameters`、`int complexity`、`Function<PieceBehavior.Execution,Object> execute`；实现 `kind=OPERATOR/evaluationType/parameters/addToMetadata/execute`，不覆盖 evaluate。参数用现有 `new SpellParameter(fullName, requiredType, canDisable, false)`；声明顺序按设计表，颜色仅在 Task2 Catalog。

```java
private static final String LIST = "psi.spellparam.list";
private static Object required(PieceBehavior.Execution execution, String name) {
    Object value = execution.parameter(name);
    if (value == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
    return value;
}
private static EntityListWrapper optionalList(PieceBehavior.Execution execution) {
    try {
        EntityListWrapper value = (EntityListWrapper) execution.parameter("psi.spellparam.list");
        return value == null ? EntityListWrapper.EMPTY : value;
    } catch (SpellRuntimeException error) {
        return EntityListWrapper.EMPTY;
    }
}
private static Object add(PieceBehavior.Execution execution) {
    Entity target = (Entity) execution.parameter("psi.spellparam.target");
    EntityListWrapper list = optionalList(execution);
    if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
    return EntityListWrapper.withAdded(list, target);
}
private static Object index(PieceBehavior.Execution execution) {
    int number = ((Number) required(execution, "psi.spellparam.number")).intValue();
    EntityListWrapper list = (EntityListWrapper) required(execution, "psi.spellparam.list");
    if (number < 0 || number >= list.size())
        throw new SpellRuntimeException(SpellRuntimeException.OUT_OF_BOUNDS);
    return list.get(number);
}
```

size lambda 直接 `return ((EntityListWrapper) required(e, LIST)).size();`，声明 Double.class，保留 Integer raw。二元 lambda 先单独赋 left=required(list1)、再 right=required(list2)，后调用 wrapper 静态方法，保证 null 检查顺序。

- [x] **4. 扩展两个普通方法，原生一次覆盖真实值**

普通首方法改成六行紧凑契约表：kind、evaluationType、参数顺序/requiredType/canDisable/requiresConstant、complexity（index2其余1）、evaluate null；校验 wrapper Class 可被现有 SpellParameter 接受。第二方法 `listErrorsKeepParameterReadOrderAndOptionalFallback` 用局部 Execution 记录参数名/抛异常：add null target 仍读取 list；list的 SpellRuntimeException 被吞，普通 IllegalStateException 原样传播，target 异常不吞；index number null先停、不读list；number正常后list null报NULL_TARGET；size/二元各一个必要null见证。不新增 finite gate 矩阵。

Legacy 唯一方法 `nativeListsKeepReferencesAndCompileThroughRealSelectors(@TempDir File directory)`，首句仍 assertNotNull 真实list ID，再运行自身私有 bootstrap。采用参数式TempDir和最少imports，不复制旧字段或无关imports；只复制固定 LegacyExecutionControlTest.run 的59行 classloader/environment 桥，替换为自己的 `Runtime.run(File)`，不复制付款/Delay方法。Runtime 调用既有 `LegacyForgeFixtureRuntime.run("environment", directory)` 与 Psi.preInit，一次 `LegacyEnergyServerFixture.player(directory)`，调用唯一 helper `LegacyListPieceScenarios.run(player)`；finally 清 RegionFileCache 并 LegacyEnergyServerFixture.cleanup。不修改共享 launcher/runtime/fixture，不启动服务器线程/端口。110行上限以格式化后完整文件为准，超额交root调整分配，保留桥的全部校验/恢复，不拆第二helper。

helper 使用同一个 player.worldObj，必要三份 EntityItem 设 ID：low=10、left=20、right=20，player=30；旧原生API setEntityId(int)已定点确认。小集合集中证明：

```java
EntityListWrapper leftList = EntityListWrapper.make(Arrays.asList(left, null, low, left));
EntityListWrapper rightList = EntityListWrapper.make(Arrays.asList(right, player));
assertSame(low, leftList.get(0)); // 排序、过滤、重复
assertEquals(3, leftList.size());
assertSame(left, EntityListWrapper.withAdded(leftList, right).get(1));
EntityListWrapper union = EntityListWrapper.union(leftList, rightList);
assertEquals(3, union.size());
assertSame(right, union.get(1)); // 同 ID 保留右引用
assertEquals(2, EntityListWrapper.intersection(leftList, rightList).size());
assertSame(low, EntityListWrapper.exclusion(leftList, rightList).get(0));
Iterator<Entity> iterator = union.iterator();
iterator.next(); iterator.remove();
assertEquals(2, union.size());
assertEquals(3, leftList.size()); assertEquals(2, rightList.size());
```

另用 mutable input list 在 make 后 clear，确认复制容器而非别名。不要额外创建第二 world/player；同ID实体不注册world实体表，避免替换已注册条目。

真实 production 链只用默认 registry、SpellDocumentCodec.write/read、SpellCompiler.compile、CompiledSpell.execute(new SpellCastContext(player), output::add)。两张小图：

```text
size图：(0,0)debug target RIGHT → (1,0)size list RIGHT
       → (2,0)add target RIGHT,list OFF → (3,0)selector_caster
index图：(0,0)debug target RIGHT → (1,0)index list RIGHT,number BOTTOM
        → (2,0)add target RIGHT,list OFF → (3,0)selector_caster
        (1,1)constant_number=".9"
```

size result(1,0)为Integer(1)，输出["1"]；index result(1,0) assertSame player，复杂度图合计caster1+add1+index2=4。复用该小图以 "-.5"仍选player、"-1"和"1"各抛SpellRuntimeException且key精确为psi.spellerror.out_of_bounds，focal_point替换caster并用显式null focal产生nulltarget；再成功执行确认无残留。两个越界值沿同图/同方法复用，不新增实体或构造器。native add可选list异常fallback用同player和局部Execution单次见证。wrapper二元生产behavior直接使用真实wrapper执行各一次，与wrapper结果引用对照，不造新的术式能力或测试矩阵。

- [x] **5. 聚焦 GREEN 与审查**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ListSpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyListPiecesTest'
```

保存实际两份 `build/test-results/test/TEST-vazkii.psi.common.spell.ListSpellPiecesTest.xml`、`TEST-vazkii.psi.common.legacy.player.LegacyListPiecesTest.xml`。审查 allowed diff、原语义、实际XML和source绑定后才形成Task1 HEAD。不为成功同源码重跑、不跑历史 suite、不自行末包。

## Task2：六原PNG、双语、真实类型显示

精确 allowed 12 路径：production 2、resources 8、test 2：

```text
src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java
src/main/java/vazkii/psi/client/gui/ProgrammerPiecePanel.java
src/main/resources/assets/psi/lang/en_US.lang
src/main/resources/assets/psi/lang/zh_CN.lang
src/main/resources/assets/psi/textures/spell/operator_list_add.png
src/main/resources/assets/psi/textures/spell/operator_list_union.png
src/main/resources/assets/psi/textures/spell/operator_list_intersection.png
src/main/resources/assets/psi/textures/spell/operator_list_exclusion.png
src/main/resources/assets/psi/textures/spell/operator_list_size.png
src/main/resources/assets/psi/textures/spell/operator_list_index.png
src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java
src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java
```

不创建第十三路径。

Catalog生产最多新增PURPLE常量+六add行；Panel生产只一个wrapper import+inputTypeKey精确分支。双语各最多17新增keys，原bytes保留完整前缀；PNG六份原bytes。测试最多新增150行：旧Catalog文件新增唯一1 @Test（真实方法数只+1）；旧Panel两个方法原位修改，不新增 @Test/helper方法；不追加全目录快照。

- [x] **1. 用旧API写唯一 RED 方法**

```java
@Test
void listPiecesExposeSourceResourcesAndWrapperTypes() throws Exception {
    assertNotNull(ProgrammerPieceCatalog.create().byId("psi:operator_list_add"));
}
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.listPiecesExposeSourceResourcesAndWrapperTypes'
```

缺Catalog真实ID断言为RED；不先用缺PNG/翻译或新增类型编译失败代替它。

- [x] **2. 补最窄 display 与资源**

```java
// ProgrammerPieceCatalog.create：四个集合结果均用 entity_list_wrapper
add(entries, registry, "operator_list_add", "entity_list_wrapper", BLUE, YELLOW);
add(entries, registry, "operator_list_union", "entity_list_wrapper", BLUE, RED);
add(entries, registry, "operator_list_intersection", "entity_list_wrapper", BLUE, RED);
add(entries, registry, "operator_list_exclusion", "entity_list_wrapper", BLUE, RED);
add(entries, registry, "operator_list_size", "double", RED);
add(entries, registry, "operator_list_index", "entity", CYAN, PURPLE);
// ProgrammerPiecePanel.inputTypeKey，在现有fallback之前：
if (parameter.requiredType() == EntityListWrapper.class) return "psi.datatype.entity_list_wrapper";
```

复制六PNG并逐一比对设计报告Source SHA256。追加设计17行key的实际缺项；既有target/number/type/NULL key只检查原值，不重复写。

- [x] **3. 仅扩大一个Catalog方法与旧Panel行为**

Catalog新方法六行表核真实kind/type/displayType、name/desc、参数名/requiredType/颜色/flags/IN/OFF；复用原assertIconHash检查六指纹、原language读取器检查17key两种实际值。复用Task1链语义，不再复制完整compiler矩阵。旧总数断言仅按新BASE实际值+6更新。

旧Panel `numericInputTypesDriveActualNumberSearch` 原位加wrapper key断言与 `in:`真实类型文本搜索：映射entity_list_wrapper→"entity list"，搜 `in:list` 得六项（add、union、intersection、exclusion、size、index）且每项确有Wrapper参数；`out:list`仅四wrapper结果。复用该方法，不新建Panel方法；保留entity批既有Entity搜索行为。

旧 `visiblePageSelectionAndSearchKeepFreshNumericChoices` 依正式新BASE静态重算修改页面常数；候选4页，页1首integer_divide，页2首vector_cross_product、末delay，页3 die/evaluate/save_vector；选择debug=页2索引23、delay24、die/evaluate=页3索引0/1，页3向前后循环是die/save_vector。总览页0的constant_number索引7不变。必须显式翻第四页再验证旧选择，不把第三页末项硬当evaluate。只保留原方法必要断言，不列出75项。

- [x] **4. 聚焦 GREEN 与审查**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

保存实际两份 `build/test-results/test/TEST-vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.xml`、`TEST-vazkii.psi.client.gui.ProgrammerPiecePanelTest.xml`，与prepared XML方法计数对比：Catalog真实+1，Panel不变；tests整数取XML。保存六PNG/双语/源码hash并审查 allowed diff 后形成Task2 HEAD。

## root 统一收口

- [x] root 独占一次 `./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar`，同四env；执行前再次核实际production HEAD和审查完成。子任务不得提前末包。
- [x] root保存实际jar path/hash、日志exit、静态bytecode/resources审计（wrapper旧Entity API/六behavior注册/真实key/六PNG/双语），查Angelica必要集成约束。只在这些事实与真实XML成立后更新counts和关闭文档。
- [x] 任一失败保存新attempt完整证据；只针对实际失败最窄修复后运行所需命令。不得改heap/fork/依赖、删除失败、复制历史成功、改JSONproduction head来凑通过。


## 实际正式交接

2026-11-11：Entity已由docs 194d23c50227b8f7176995145d12994c775f5852整体关闭；原production/artifact HEAD保持 0edb675870e1af408d24d899f7969ebd8e3627dd。真实69/173common、69Catalog/72choices、25/25/22；最后实际Catalog6/Panel2 XML全0，四份最后GREEN原bytes已path-aware绑定原production HEAD。原JAR152base52/127commonAPIentry/97MR65/84资源，SHA AD15A698DA2D87ACF8B2957AE1394E0688A8B386A14CFE1F3684EFA9E52D5D91。NULL_TARGET及Entity输入分支已核实；六listID仍缺，现有Execution/参数/真实MP接口足够。以下原准备期固定d0f48c4保留历史语境，不代替正式BASE；正式BASE是包含本设计/计划的新commit，root随后唯一capture。既有成功测试/末包不重跑。独立设计审计C0/I0/M2已接受，两Minor已采用；本次独立来源/API交接未发现阻塞。用户持续授权、单一生产写者/Gradle执行者和root唯一末包保持。


## 实际实施与验收记录

2026-11-11：正式BASE为07fb81876c42f0b5585efec1132b2cf4b691753e；Task1为fa9eba7e82c14750ffbde0a4a1415d8b5b5eeb1b；Task2及原artifact生产HEAD为842173c7bd2796ec3fe900b27e1467f50df2dad7。以上准备期投影由实际75/173common、75Catalog/78choices、25/25/25/3页确认。两个真实RED各exit1/12s；四份GREEN实际2/1/7/2，12不同方法全0。Task2测试143新增行，Panel原2方法保持；in:entity因Entity List译名自然匹配增至9，未改搜索算法。两任务及整批独立审查新C0/I0/M0；root逐份阅读接受。

唯一reobfJar exit0/10s，实际155 Java8 base52、130 common/API/entry、99 Java21 MR65、90 Source/live/JAR资源；19 GREEN路径、22 Source引用、7436 protected均核通过。JAR SHA256 ABF7F6594046C195607A73F1955FFD5FEB7987D58C593A34604F0E2933912CD4。原产物HEAD保持842173c，不随docs提交改写。实际证据在.superpowers/sdd/2026-11-11-list-pieces/；详见docs/list-pieces-validation.md与docs/reviews/list-pieces-review.md。未重跑历史套件/成功同源码，未开游戏。继承M1/M2及游戏/持续server/多人/GL/字体/Angelica、Source registry tie、Die prediction、client/modded pose几何仍open；完整移植继续。
