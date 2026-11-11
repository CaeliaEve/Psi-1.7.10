# 三个 Entity 纯读取组件设计

2026-11-11，Asia/Hong_Kong。正式设计；root已全文接受独立设计/计划审计C0/I0/M0。完整Psi110→Forge1.7.10、路线A、Angelica必需和持续实施授权保持，不重复请求批准。

## 实际前置交接

memory已由docs收口 `affc4419cc1246fda33cdc0b6164a5704053cd91` 整体关闭；原production/artifact HEAD保持 `62fc1e8fb00a803580e298eb2ac2e703aa49835e`。实际common66/173、Catalog66/choices69，最后真实Catalog5/Panel2 XML全部0；四GREEN原bytes已逐一绑定原HEAD。实际JAR为150base52/125commonAPIentry/95MR65/81匹配资源，SHA256 `7D1F85D5A0CD6CE96AD0EF5B5BC684EE4A58FC72E030C183157CAAB0FE81EBC3`。既有memory成功测试/末包不重跑。九个所需API blob与原artifact相同，三新ID/NULL_TARGET和语言键仍缺失。以下准备期d0f48c4仅为历史静态阅读对象；正式BASE由含本设计/计划的新commit确定并捕获，原artifact身份不改为docsBASE。

## 前置与证据边界

工作根 `E:/codex/Psi-1.7.10`；source 根 `E:/codex/Psi-master/Xplat/src` 只读。目标生产、测试与 build 证据仅经 `git show d0f48c45e1f5b96a9f14bd85cff7f4362fc4e8ee:<path>` 阅读，不依赖并行 live 修改。旧 MC 证据来自已有 `build/rfg/minecraft-src/java`，其 hash 单列，不冒充 target blob。

memory 必须先整体关闭。此前 execution-control、error_catch 的阶段收口亦由 root 负责；本设计不把 future 草稿当已交付。正式派发前 root 交接新的完整 BASE、真实 common/目录/choices、最后 Catalog/Panel 的实际 XML 计数与 hash，并定向核对本计划。若前置按已审契约交付，候选才是 common66→69/173、entries66→69、choices69→72；这些均为集合投影，不是当前完成数或测试结果。

## 方案与范围

采用 A：小型 `EntitySpellPieces` 注册器，只注册 `psi:operator_entity_position`、`psi:operator_entity_height`、`psi:operator_entity_health`；Basic 仅追加一次注册；RuntimeException 增加真实 `NULL_TARGET` 常量。三个行为共用不可变的唯一 target 参数声明和 operator metadata 形状，不新增 Execution API。

B 是把它们并入 VectorSpellPieces：文件略少，但 height/health 与向量职责不一致，还会触及已交付行为文件。C 是建立 entity adapter/service 或扩展 Execution：没有本批需要的能力缺口，扩大接口和迁移风险。均不采用。

Task1 恰 5 路径：3 生产 Java（新注册器、Basic、异常常量），2 新测试 Java（普通 1 个 @Test、Legacy 1 个 @Test）。Task2 恰 9 路径：Catalog、Panel类型映射、两 lang、三 PNG、两个旧目录测试。总计 14 路径、9 Java、5 资源。Task2 仅给旧 Catalog 新增一个方法，旧 Panel 测试在原方法内补窄entity搜索断言并改受影响的常数和条目，不新增方法。

不改其他已交付 behavior、Compiler、CompiledSpell、SpellCastContext、SpellContext、SpellExecutionContext、CAD/PsiAPI、Vector3、共享 fixture/launcher、build/依赖/verification/locks/heap/fork/nativehooks。Panel生产只允许本设计所述Entity输入类型分支，不重构搜索或分页。look/motion/axial_look 与所有 mutation 不入本批。

## 精确来源合同

三个真实 ID 均由 source `LibPieceNames` 与 `ModSpellPieces` 注册；三个源类均继承 PieceOperator。共同契约：

- Kind.OPERATOR；唯一 index0 `psi.spellparam.target`，Entity.class，required、非 constant，YELLOW `0xD2CC2A`，箭头 IN。
- 新 piece 仍默认 OFF；未设 target 由现有编译器报 unsetparam；Number 上游报 invalidparam。不自动接 caster、不改变短键 `_target` 和全键优先。
- reachable metadata 每组件只 complexity+1，potency/cost/projection+0；bandwidth 由实际 grid 算，不赋组件固定值。默认 compile-time evaluate=null。
- null 一律 `psi.spellerror.nulltarget`。health 的非 EntityLivingBase 同错；不新增世界/维度/距离/死亡过滤，不 clamp，不把错误换成 NO_CAD/NPE。

| ID suffix | 声明类型 | 运行读取 |
| --- | --- | --- |
| operator_entity_position | Vector3.class | `Vector3.fromEntity(target)` 新副本；仅 EntityPlayer 时 `add(0D,target.getEyeHeight(),0D)` |
| operator_entity_height | Double.class | `return target.height;`；float→Float 原值 |
| operator_entity_health | Double.class | EntityLivingBase 的 `getHealth()/getMaxHealth()`；float÷float→Float 比例 |

Double 声明不等于 raw Double。现代 1.21.1 官方 mappings 已由 `../2026-11-11-entity-preflight/modern-type-and-y-followup.md` 固定证明相关返回类型为 float；本批不得插入 double cast、乘100、舍入或有限性清洗。源 height/health 可返回非有限 raw 值；下游 `Execution.parameter` 消费 Number 时保留现有 nan 门限。

## 位置迁移的准确界线

全局 Vector3.fromEntity 已明确复制 raw posX/Y/Z，本批不改该合同。源公式只对玩家额外加原生 getEyeHeight。真实服务器 EntityPlayerMP 普通初始 yOffset=0、eyeHeight=1.62F，组件结果为 raw posY+该 float 扩展值；基础 LegacyPlayerFixture 的 EntityPlayer 是 yOffset=1.62F、eyeHeight=0.12F，不能替代 MP 证据。

不一律减 yOffset、不硬编码1.62、不换 AABB.minY、不把全局 adapter 改成眼点。API 操作顺序和真实 MP 服务器语义可在此小批验证；任意客户端、base/modded player 与所有 pose 的现代几何等价仍 open，须保留游戏验收风险。height 使用实体尺寸 height，绝不以眼高或 AABB 高度替代。

## 最少验证

普通 `EntitySpellPiecesTest.sourceEntityReadersCompileWithExactContracts` 恰 1 个 @Test。RED 源码只引用已有 registry API，首个 position 缺 ID assertion 是唯一 RED；其余结构/codec/compiler 断言在实现步补齐。对三 ID 核本批参数和类型、真实最小图的 metadata；一幅 unset、一个 Number 错接即可，不做旧参数 getter/方向矩阵。

真实最小图：Debug(0,1) targetRIGHT→reader(1,1) targetRIGHT→focal_point(2,1)。三个 reader 分别复用该形状，经 NBT codec roundtrip 与真实 Compiler；全图 complexity2（selector1+reader1）、bandwidth3、potency/cost/projection0。普通测试只编译，不伪造实体或 Execution。

Legacy `LegacyEntitySpellPiecesTest.nativeReadersObserveLiveServerEntities` 恰 1 个 @Test、一次 fresh 官方 LaunchClassLoader/transformer、一次现有 environment、一次 preInit、一个 `nativeEntityReaders(File)` 业务 helper。原生全部断言在 child，只让 File 跨 loader。沿现有最小 loader utility，不改共享 launcher；同一个 `LegacyEnergyServerFixture.player(directory)` 真实 MP/server 和一个其 world 的 EntityItem 完成：

1. 同一 position compiled 先读 MP、移动 MP 后重读，再读并移动 EntityItem；MP 恰加原生眼高，item 只 raw 坐标。每次返回独立 Vector3；修改先前向量不改实体或新结果。
2. 同一 height compiled 分别读 MP/item，结果是 Float 且等于各自真实 height。MP health 先7/20再11/20，raw Float 必须等于 float 表达式的精确值；同 compiled 读取 live 新值。
3. 三个 reader 的 focal=null 各报 nulltarget；health 对同一 EntityItem 报 nulltarget。
4. 仅一个必要有限性消费边界：同 MP 的 maxHealth 属性临时设0、health设0；真实 Debug→absolute→health→focal 图抛 nan，finally 恢复 maxHealth/health。这证明原组件结果进入既有 Number 消费门限，不新增组件 clamp 或独立数值框架。正常 Float 结果另从成功会话 result(1,1) 观察。

不复制付款/Delay/owner/catch 场景，不造 transport/channel/listener，不新增第二玩家/server、不用基础 EntityPlayer fixture、不 mock/Unsafe、不造测试 Execution或生产 getter。finally 清 RegionFileCache 并 `LegacyEnergyServerFixture.cleanup()`；parent 恢复 Launch/线程 context loader 并关闭 child。已有构造会停止原生 snooper，本批不启动服务器线程/端口。

## 目录、原资源与两语

Catalog 只追加三项，type 分别 vector3/double/double，各唯一 YELLOW。原图直接按字节复制，不重画/转码：

| PNG | SHA-256 |
| --- | --- |
| operator_entity_position.png | 57ae8adba5dd01b99e408c07465a738f5647369dfd20d9142b52cd5fa00746ba |
| operator_entity_height.png | 6198eba06aab532eb336c612a66f50b57d2ae03f50acff3d49f304ffe4693826 |
| operator_entity_health.png | 9594dd47718b0081f37d84a48f510d7183d9ed75684c440cf1eaebd73d655596 |

三图均16×16。每语新增下面七个原值；既有 target/type 键复用，不改旧行：

| key（spellpiece 前缀为 psi.spellpiece.） | en_US | zh_CN |
| --- | --- | --- |
| operator_entity_position | Operator: Entity Position | 运算符:实体位置 |
| operator_entity_position.desc | Gets an Entity's position | 获取一个实体的位置 |
| operator_entity_height | Operator: Entity Height | 运算符:实体高度 |
| operator_entity_height.desc | Gets an entity's height | 获取指定实体的高度 |
| operator_entity_health | Operator: Entity Health | 运算符:实体生命值 |
| operator_entity_health.desc | Gets an entity's current health percentage | 获取指定实体当前生命值百分比 |
| psi.spellerror.nulltarget（完整 key） | ERROR: Spell Entity target is non existent. | 错误:术式目标实体不存在. |

旧 Catalog 仅新增 `entityReadersExposeActualBehaviorAndSourceResources`，核三真实 ID/kind/declared type/唯一参数及颜色、默认 OFF、无 constantValue/numberInput、三图 hash、十四个两语值，并经 Entry.withParameter 连接上述三种图，仅编译。唯一缺目录 assertion RED 后，两个直接旧目录类一次 GREEN。

固定Panel.inputTypeKey把非Number/Any全部回退为vector3，GuiProgrammer:882也复用它显示参数tooltip；新Entity target若保留此回退会显示、搜索为错误类型。root已明确窄调整原Panel禁改约束：Panel只加Entity import及 `Entity.class.isAssignableFrom(parameter.requiredType())`→`psi.datatype.entity` 分支；原两语 `Entity`/`实体` 已存在并与source一致，不新增语言键。GuiProgrammer本身不改。

旧 `numericInputTypesDriveActualNumberSearch` 方法保留numeric-only全页搜索及sum/vector_sum区分，补entity翻译、真实target映射和一次`in:entity`三ID正结果（同时排除数值/矢量组件）；不增方法/矩阵。另一旧方法仍保留fresh NBT/default/reset/debug-delay选择与回绕，只改受影响常数。后续futurelist再在此entity分支之后加其wrapper类型，本批不预写该行为。

## 已实算的未来排序投影

固定63，加 future error_catch、selector_saved_vector、trick_save_vector，再加本批3，沿四 connector presets、sortingName 与 identity(nameKey) oracle 稳定排序。实际静态输出：69 entries/72 choices，25/25/22：

| 全局 index | 页（0基）/页内 index | 条目 |
| ---: | --- | --- |
| 7 | 0/7 | constant_number |
| 19、20、21 | 0/19、20、21 | entity_health、entity_height、entity_position |
| 25 | 1/0 | operator_integer_divide |
| 28、29 | 1/3、4 | operator_max、operator_min |
| 50 | 2/0 | operator_vector_extract_z |
| 53、54 | 2/3、4 | operator_vector_negate、operator_vector_normalize |
| 64 | 2/14 | selector_saved_vector |
| 67、68、69、70、71 | 2/17、18、19、20、21 | debug、delay、die、evaluate、save_vector |

前三页页首为 connector/integer_divide/vector_extract_z；末页 save→extract_z→save 回绕。0..11 保留 connector×4/cross/suppressor/e/number/pi/tau/wrapper/catch；数字查询2.5额外 choice 仍 index0。memory 前置投影为66/69、25/25/19，页2首max、页3首negate、末页debug14/delay15/die16/evaluate17/save18；本批按上表更新受影响常数，不能照搬memory分页。

未来 BASE 必须重新提取实数与排序；旧 Catalog 总数基于真实前置加3，实际 XML 只读届时结果，不预写方法总数。成功同源码不重跑，root 最后仅一次 reobfJar 与静态 class/resource 审计。游戏、持续server、GL/字体/Angelica联调和全客户端/pose几何继续开放。

## 实际阶段收口

2026-11-11：正式BASE3733ea5f8b6b587717938d19f2ebd9956293f13d；Task1 0a1795c6bbe9124d69388edaccbefe73b641aa3e，Task2/实际artifact HEAD 0edb675870e1af408d24d899f7969ebd8e3627dd。三份独立审查均新增C0/I0/M0，原始报告保留。真实两GREEN为普通1/native1/Catalog6/Panel2全0，共10不同方法；成功同源码和历史套件未重跑。唯一末包exit0/10s，实际152base52/127commonAPIentry/97MR65/84资源，14GREEN/7426保护/15Source门限通过。SHA256 AD15A698DA2D87ACF8B2957AE1394E0688A8B386A14CFE1F3684EFA9E52D5D91。当前实际common69/173、Catalog69/choices72、25/25/22；CAD36/38、消息4/16。证据见docs/entity-readers-validation.md和docs/reviews/entity-readers-review.md。继承M1/M2、全客户端/pose几何及游戏/持续server/GL/字体/Angelica/registrytie/Dieprediction保持open。以下未来表述保留原设计语境；本收口以实际结果为准。
