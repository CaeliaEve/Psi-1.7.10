# 列表六组件正式设计

状态：本批实现、独立审查与实际末包均已完成；完整移植与游戏验收继续。日期 2026-11-11。工作根 `E:/codex/Psi-1.7.10`；Source 根 `E:/codex/Psi-master/Xplat/src/main` 只读。目标生产/测试只查固定对象 `d0f48c45e1f5b96a9f14bd85cff7f4362fc4e8ee`。该对象 Catalog 实有 63 项，不能称当前已经完成 69 项。

本批只能在 catch → memory 两项 → entity-readers 三项各自整体审查、实际末包、关闭收口文档之后启动。root 届时交接包含正式设计/计划的完整 40 位 BASE、真实 production head、Catalog/Panel XML 与对应源码 bytes/hash。当前三个文件只供准备，不替换上述交接。用户已批准完整 Psi110→1.7.10 路线 A、旧版替代与 Angelica 必需，不重复要求批准。

## 方案与推荐

| 方案 | 代价与判断 |
|---|---|
| 推荐：真实 wrapper + 一个 ListSpellPieces family + 六个注册项 | 保留 Source 算法与引用语义；复用任意 Class 的 SpellParameter，无新增执行能力；只补两个现有 UI 入口 |
| 在 behavior 内传裸 List/Set | 少一个公开类型，却失去真实 required/evaluation type，Set 会破坏重复项与同 ID 引用选择；拒绝 |
| 完整搬运现代 Param/类型框架和六个独立 Piece 类 | 扩大旧端架构与依赖，六项不需要；拒绝 |

不混入 vector piecewise 两项、不补 list_remove、不新增 Execution/world mutation/eidos/loop 能力。保留现有 Compiler、Context、Vector3、CAD 与共享 fixture。

```mermaid
flowchart LR
  C[真实 caster 或 focal_point] --> A[operator_list_add<br/>list OFF → EMPTY]
  A --> S[operator_list_size<br/>声明 Double / raw Integer]
  A --> I[operator_list_index<br/>number 先读 / complexity 2]
  N[constant_number] --> I
  S --> D[trick_debug]
  I --> D
```

## 六个精确契约

所有完整 ID 加 `psi:`；参数名加 `psi.spellparam.`。kind 全为 OPERATOR，evaluate 继承 null；所有参数箭头 IN、默认 OFF、requiresConstant=false。复杂度之外不加 cost/potency/projection 等。

| ID 后缀 | 参数声明顺序（类型、颜色、canDisable） | 声明返回 / raw 返回 | complexity |
|---|---|---|---|
| operator_list_add | target(Entity, BLUE, false), list(Wrapper, YELLOW, true) | Wrapper / 新 wrapper | 1 |
| operator_list_union | list1(Wrapper, BLUE, false), list2(Wrapper, RED, false) | Wrapper / 新 wrapper | 1 |
| operator_list_intersection | 同上 | Wrapper / 新 wrapper | 1 |
| operator_list_exclusion | 同上 | Wrapper / 新 wrapper | 1 |
| operator_list_size | list(Wrapper, RED, false) | Double / Integer | 1 |
| operator_list_index | list(Wrapper, CYAN, false), number(Number, PURPLE, false) | Entity / 原引用 | 2 |

BLUE=0x2A55D2，YELLOW=0xD2CC2A，RED=0xD22A2A，CYAN=0x2AD0D2，PURPLE=0x752AD2。

add 先取 target，再取可选 list，之后才检查 target null。仅该 list 读取局部捕获 SpellRuntimeException，null/该异常回落 EMPTY；不吞其他 RuntimeException，也不吞 target 的异常。union/intersection/exclusion 先 list1 后 list2，读取每个参数后立即 null 检查。size 同样要求非 null。index 声明 list 在前，但执行先读取 number 并 intValue()，再读 list；小数向零截断，-0.5→0。NULL_TARGET=`psi.spellerror.nulltarget`；越界 OUT_OF_BOUNDS=`psi.spellerror.out_of_bounds`，不可换 memoryoutofbounds。复用现有 parameter finite gate，不新增 NaN/Infinity 矩阵。

Source 定位：LibPieceNames:77,98–102，ModSpellPieces:124–125,422–431；Add:32–51；Union/Intersection/Exclusion:29–44；Size:28–40；Index:31–56；PieceOperator:15–32；SpellPiece:196–227；SpellRuntimeException:22,34。

## 最小 wrapper 与接点

新增 `src/main/java/vazkii/psi/api/spell/wrapper/EntityListWrapper.java`，使用 `net.minecraft.entity.Entity`。保留 private List 构造器、EMPTY、make(List<Entity>)、union、intersection、exclusion、withAdded、compareEntities、size、get、toString、iterator。六项不需要 withRemoved，不移植其无调用 API。仅把现代 getId() 改为旧端 getEntityId()；不加 JetBrains 注解/现代库。

- make 复制容器、滤 null、稳定按整数 ID 升序，保留重复和实体引用。
- withAdded 复制容器；binarySearch 同 ID 命中不插入且不替换已有引用；否则按插入点添加。
- union 两路归并，相等时前进左游标，保留右引用；同一输入内部重复仍可保留。
- intersection/exclusion 按左侧迭代顺序和重复输出，成员判断用 ID 比较的 binarySearch。
- 每次集合操作返回新 wrapper，不改输入容器；实体本身不克隆。
- iterator 直接返回内部 iterator；make/运算所得可修改 ArrayList 的 iterator.remove() 能改变该 wrapper。EMPTY 保留 Collections.emptyList 行为。不可包 unmodifiableList，也不可改 Set。

新增 `common/spell/base/ListSpellPieces.java`，一个私有通用 Operator descriptor 装六个行为，调用现有 PieceBehavior、SpellParameter 与 SpellMetadata；BasicSpellPieces.registry() 加一次 register。SpellParameter:62 的 isAssignableFrom 已支持 wrapper，不改参数框架。SpellRuntimeException 仅加 OUT_OF_BOUNDS；未来 entity 批应已交付 NULL_TARGET，正式化时重核其值，缺失则先修交接而非在本批扩大范围。

GUI 有两个明确必要修改：`client/programmer/ProgrammerPieceCatalog.create()` 增六行、PURPLE 常量，返回 key `psi.datatype.entity_list_wrapper`；`client/gui/ProgrammerPiecePanel.inputTypeKey(SpellParameter)` 加 wrapper 精确 Class 分支。后者同时服务搜索排名与 GuiProgrammer.pieceTooltip；固定 GuiProgrammer 已调用它，因此无需改 GuiProgrammer。entity 批的 Entity 分支复用，不改为泛用类型框架。

## 资源与双语增量

六 PNG 按原 bytes 复制。目标两份 `.lang` 原 bytes 必须是变更后完整前缀；只追加实际缺 key，不重写、排序、全目录快照。以下每行均为 EN / CN 原值：

| key 后缀 | EN | CN |
|---|---|---|
| spellpiece.operator_list_add | Operator: Add To List | 运算符:加入列表 |
| spellpiece.operator_list_add.desc | Adds target entity to a list | 将指定实体加入列表 |
| spellpiece.operator_list_union | Operator: List Concatenation | 运算符:合并列表 |
| spellpiece.operator_list_union.desc | Makes a list with all items from either list | 将两个列表合并为一个 |
| spellpiece.operator_list_intersection | Operator: List Intersection | 运算符:列表求交 |
| spellpiece.operator_list_intersection.desc | Makes a list with all items that are in both lists | 求两个列表的交集 |
| spellpiece.operator_list_exclusion | Operator: List Exclusion | 运算符:列表求差 |
| spellpiece.operator_list_exclusion.desc | Makes a list with all items that are in the first list but not the second | 返回从第一个列表中除去第二个列表中的元素的结果 |
| spellpiece.operator_list_size | Operator: List Size | 运算符:列表大小 |
| spellpiece.operator_list_size.desc | Gets the number of entities in a list | 获取列表中元素的数量 |
| spellpiece.operator_list_index | Selector: Indexed Element | 选择符:元素索引 |
| spellpiece.operator_list_index.desc | Selects an entity from an entity list with a given index | 从实体列表中获取指定索引的实体 |
| spellparam.list | List | 列表 |
| spellparam.list1 | List A | 列表A |
| spellparam.list2 | List B | 列表B |
| datatype.entity_list_wrapper | Entity List | 实体列表 |
| spellerror.out_of_bounds | ERROR: The provided index is not within the range of the list | 错误：提供的索引不在列表范围内 |

表中均加 `psi.`；每语言最多17个新增 key。target、number、entity、double 已存在不重复追加；nulltarget 由 entity 批先交付且届时核对 EN=`ERROR: Spell Entity target is non existent.`、CN=`错误:术式目标实体不存在.`。

## 静态排序与未来投影

按固定真实 Panel 算法计算：四 connector presets 按 TOP/BOTTOM/LEFT/RIGHT 稳定插入，cross_connector 同 sortingName `00000000000`，error_suppressor=`00000000001`，其余用 identity translation 的 nameKey；PAGE_SIZE=25。实际译名排序可不同，下面只对应旧测试的 `key -> key` oracle。

前置六 ID 精确为 error_catch、selector_saved_vector、trick_save_vector、operator_entity_position、operator_entity_height、operator_entity_health。固定63/66是已读取事实；加前置六得到69/72、再加本六得到75/78全部是候选投影，不能写成实际交付。

| 状态 | 页（零起） | 个数 | 首项 | 末项 |
|---|---|---:|---|---|
| 固定 blob | 0 | 25 | connector | operator_max |
| 固定 blob | 1 | 25 | operator_min | operator_vector_negate |
| 固定 blob | 2 | 16 | operator_vector_normalize | trick_evaluate |
| future 前置全交付 | 0 | 25 | connector | operator_gamma_function |
| future 前置全交付 | 1 | 25 | operator_integer_divide | operator_vector_extract_y |
| future 前置全交付 | 2 | 22 | operator_vector_extract_z | trick_save_vector |
| future 加本批 | 0 | 25 | connector | operator_gamma_function |
| future 加本批 | 1 | 25 | operator_integer_divide | operator_vector_construct |
| future 加本批 | 2 | 25 | operator_vector_cross_product | trick_delay |
| future 加本批 | 3 | 3 | trick_die | trick_save_vector |

future 加本批 list 在第1页可见索引：add=2、exclusion=3、index=4、intersection=5、size=6、union=7；全局索引分别27–32。debug/delay 在第2页23/24；die/evaluate/save_vector 在第3页0/1/2；constant_number 仍第0页7。前置全交付时 debug/delay/die/evaluate/save_vector 原在第2页17/18/19/20/21。正式化必须从新 BASE 重算，只更新旧 Panel 相关常数和第四页导航，不建立全目录断言。

## 验证边界

两顺序任务：Task1 wrapper/六行为/注册/错误 + 最多两个普通 @Test 和一个原生 @Test；Task2资源/窄UI + 旧 Catalog 文件新增一个方法，旧 Panel 方法原位扩展。native 只 bootstrap 一次、建同一 player/server，最多三份必要 EntityItem 产生不同/同 ID 引用；无付款、Delay、旧场景矩阵复制。核心场景与精确命令见 plan-draft。

Angelica 仍是最终集成必要条件；本准备未启动 Java/Gradle/游戏，未证明游戏或 Angelica 可运行。末包由 root 一次执行与审计，子任务不自行 reobfJar、push、merge、commit 本草案。


## 实际正式交接

2026-11-11：Entity已由docs 194d23c50227b8f7176995145d12994c775f5852整体关闭；原production/artifact HEAD保持 0edb675870e1af408d24d899f7969ebd8e3627dd。真实69/173common、69Catalog/72choices、25/25/22；最后实际Catalog6/Panel2 XML全0，四份最后GREEN原bytes已path-aware绑定原production HEAD。原JAR152base52/127commonAPIentry/97MR65/84资源，SHA AD15A698DA2D87ACF8B2957AE1394E0688A8B386A14CFE1F3684EFA9E52D5D91。NULL_TARGET及Entity输入分支已核实；六listID仍缺，现有Execution/参数/真实MP接口足够。以下原准备期固定d0f48c4保留历史语境，不代替正式BASE；正式BASE是包含本设计/计划的新commit，root随后唯一capture。既有成功测试/末包不重跑。独立设计审计C0/I0/M2已接受，两Minor已采用；本次独立来源/API交接未发现阻塞。用户持续授权、单一生产写者/Gradle执行者和root唯一末包保持。


## 实际实施与验收记录

2026-11-11：正式BASE为07fb81876c42f0b5585efec1132b2cf4b691753e；Task1为fa9eba7e82c14750ffbde0a4a1415d8b5b5eeb1b；Task2及原artifact生产HEAD为842173c7bd2796ec3fe900b27e1467f50df2dad7。以上准备期投影由实际75/173common、75Catalog/78choices、25/25/25/3页确认。两个真实RED各exit1/12s；四份GREEN实际2/1/7/2，12不同方法全0。Task2测试143新增行，Panel原2方法保持；in:entity因Entity List译名自然匹配增至9，未改搜索算法。两任务及整批独立审查新C0/I0/M0；root逐份阅读接受。

唯一reobfJar exit0/10s，实际155 Java8 base52、130 common/API/entry、99 Java21 MR65、90 Source/live/JAR资源；19 GREEN路径、22 Source引用、7436 protected均核通过。JAR SHA256 ABF7F6594046C195607A73F1955FFD5FEB7987D58C593A34604F0E2933912CD4。原产物HEAD保持842173c，不随docs提交改写。实际证据在.superpowers/sdd/2026-11-11-list-pieces/；详见docs/list-pieces-validation.md与docs/reviews/list-pieces-review.md。未重跑历史套件/成功同源码，未开游戏。继承M1/M2及游戏/持续server/多人/GL/字体/Angelica、Source registry tie、Die prediction、client/modded pose几何仍open；完整移植继续。
