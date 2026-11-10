# error_catch 单 ID 设计

2026-11-11，Asia/Hong_Kong。正式设计。完整 Psi110→Forge1.7.10、路线 A、Angelica 必需依赖及持续实施授权保持。root已完整审读两草稿及独立计划审计，静态审计C0/I0/M0；本设计不代替后续真实RED/GREEN和产物验证。

## 基线与前置

目标仓库 `E:/codex/Psi-1.7.10`；来源根 `E:/codex/Psi-master/Xplat/src` 只读。execution-control四组件已整体关闭：生产/实际产物HEAD为 `054e1434af2507c42e4de89905ff1f6a5ea4f15f`，收口文档HEAD为 `f95f1caf13526c53fce0b4648651231e43b226a1`。真实63common、63entries/66choices、来源sortingName、142个Java8基础类与78份匹配资源见 `docs/execution-control-validation.md`。原artifact HEAD不改写为文档HEAD。

root已核最终固定对象的Compiler/CompiledSpell/SpellExecutionContext/SpellContext：owner、remaining/results、当前Action finally、registered END及public cspell直接重赋保留owner均仍满足草稿预检契约。最初只读准备依据d30810a对象；本设计以已关闭的054e143交付核实前置，不依赖并行未审工作区。

前阶段最后真实目录XML为Catalog3、Panel2，合计5/0/0/0；hash分别为 `486B9291C3AC1C2F6968602E39EC4D053C0CD7840337CAAC2BFF408B9BD76FB0` 和 `DF76B589797120D79070FEC8EE9BB002E1EC1725A336735FB87B1571D51885B9`。root将原artifact JSON、实际XML及四份最终GREEN源码副本交接到本阶段prepared/，保留原始身份。Task1 BASE为包含本设计/计划的正式提交，由root派发记录固定。

本批目标仅为common63→64/173、目录63→64/choices66→67。64是common覆盖，不表示整模组、游戏或客户端预测已完成。Wrapper/Delay和四组件的成功测试不重复运行。

## 选择与范围

采用预检推荐 A：声明式 `PieceErrorCatcher` 仅声明 handled target 与 replacement 参数名；编译器建立实际 Action 身份绑定，执行器在当前 Action 局部恢复。新 `ErrorHandlingSpellPieces` 只注册 `psi:error_catch`。此选择在不可变 compiled snapshot 下等价于 source PieceErrorCatch 的 identity-match/raw replacement，无需预建未来 handler 回调框架。

备选 B 是复刻 catchParam/catchException/supplyReplacementValue 三回调；它能表达未来条件 handler，却要求额外 raw 视图和回调失败契约，本单 ID 不需要。全会话 suppress、全局 safeExecute catch 后继续、把 handler 当普通入口、重试失败 Action、遍历多个 handler 都改变 source，不能采用。

Task1 恰 7 文件：Compiler、CompiledSpell、新 PieceErrorCatcher、新 ErrorHandlingSpellPieces、Basic 仅 register 一次，加 ErrorCatchTest 与 LegacyErrorCatchTest 两新类。Task2 恰 6 文件：Catalog、两 lang、一 PNG、两个直接旧目录测试。不得改 SpellParameter.final、PieceBehavior/Execution.rawParameter、SpellExecutionContext、SpellContext、DelayedSpellHandler/queue、ItemCAD、已交付 Number 或 Flow；本阶段不再改 Panel 生产，前阶段应已接入来源排序。缺前置能力时交 root 定向处理，不扩 allowed files。

## 来源组件契约

source `common/spell/base/ModSpellPieces.java` 的 ERROR_CATCH 注册对应 `common/lib/LibPieceNames.java` 的 `error_catch`；实现为 `common/spell/other/PieceErrorCatch.java`，父类 `api/spell/piece/PieceErrorHandler.java`。

| 字段 | 精确行为 |
| --- | --- |
| ID / kind / type | psi:error_catch / ERROR_HANDLER / Void.class；不是 TRICK/MODIFIER 入口 |
| 参数顺序 | psi.spellparam.target，再 psi.spellparam.fallback |
| 两参数语义 | SpellParameter.Any、canDisable=false、requiresConstant=false |
| 参数颜色 | target BROWN 0x664000；fallback GRAY 0x767676 |
| metadata | reachable handler complexity+1；cost/potency/projection 无增量；全图带宽保留 |
| evaluate / execute | null / null；不能在编译时执行 fallback |

PieceErrorCatcher 形状固定为 `extends PieceBehavior` 的声明接口：`String handledParameter()`、`String replacementParameter()`。ErrorCatch 实现返回上述两个完整参数名；参数 List 保持 target-first 且不可变。不按 ID 字符串或所有 ERROR_HANDLER kind 硬套语义。

## 编译阶段、顺序与绑定

1. 先照旧反向 y、反向 x 构造全部 snapshot Action、检查 unknown/enabled/unlocked；全图检查完成后才扫描 handlers。任何未触达 disabled/locked 仍先报它自己的坐标。
2. handler 预扫描按同一逆格序，仅处理 kind=ERROR_HANDLER 且实现 PieceErrorCatcher 的对象。仅路由 handledParameter：检查必选 OFF/同侧，再经真实 resolveRedirects walker，检查空/静态类型，把 actual target Action→handler Action 普通 put。**不检查 fallback、不计 handler 自身 metadata、不把 target 加入口**。redirect walker 已有首次 metadata/参数结构检查仍发生。
3. 然后判断 TRICK/MODIFIER entries 是否为空。只有 handler 与常量仍 notricks，即便 fallback OFF。handler target OFF 则预扫描 unsetparam 先于 notricks。
4. build 每个 reachable Action 先 visited.add，失败时该 Action 坐标 loop；共享 Action 照旧移到 actions 尾，首次才 metadata。该 Action 有静态选中 handler 时，先以 visited 副本 build handler，再绑定当前 Action 的普通参数。这保留 target metadata 错误早于 handler 错误、handler fallback 错误早于 target 普通依赖错误。
5. handler 仍按 target→fallback 逐参数检查 side、redirect、null、静态 canAccept，并绑定 action.parameters。target 放 handledErrors 集合而不加入普通 dependencies；fallback 加 dependencies。每个 dependency 递归用 visited 副本并 addAll(handledErrors)。因此 fallback 直接或间接回到 handled target 都报重入 Action 坐标 loop；redirect 自身循环仍是无坐标 loop(-1,-1)。不能跳过 target 校验或在图中删除它。
6. handler fallback 绑定时，先原静态 canAccept，再取同一 handler Action 已绑定 target，要求 `target.behavior.evaluationType().isAssignableFrom(fallback.behavior.evaluationType())`。失配 invalidparam 在 handler 坐标。方向不能反转，不能只判等、只看 Any，不能额外要求 CONSTANT 或禁止 Void。target=Entity/fallback=Player 接受；反向拒绝。source 的路由异常退回 Any 不构成坏 target 的豁免，预扫描和 target-first 已让正常路径先定位原错误。raw null 值与 evaluationType=null 是不同问题，不新增 eval-type null 特例。
7. 最后保留 stats overflow/noname 检查；将 reachable target 的选中 handler 与已绑定 fallback 变成 owner 内只读 map 快照。pre-scan 所有竞争 handler 的 target 仍验证；只 build 胜者的 fallback/metadata。未执行的 target 不需要 runtime binding，不为它强行 build。map 无每会话值，无全局或 player 状态。

一个 target 多 handler 的 source 顺序是高 y→低 y、同 y 高 x→低 x，每次 Map.put 覆盖，最终较小 y、同 y 较小 x 胜出。不是 first-wins 或链式重试。未选中 handler 的 fallback 即使 OFF 也可不报错，除非该 handler 被另一真实路径触达。普通 dependencies 保留 HashSet，不承诺兄弟执行顺序；测试不得依赖它产生特定输出。

## 执行恢复与延时 owner

CompiledSpell 保留当前 owner、remaining 栈与本会话 raw results。将 `catch (SpellRuntimeException error)` 放在当前 Action 的 execute/结果保存边界内、现有 current-finally 和外层 RuntimeException→finish 之间。只查 owner.errorHandlers.get(current action)。未映射则原异常重抛；映射命中后，type 非 null 且非 Void 才从本会话 `results[fallback.x][fallback.y]` 原样取值写入失败 Action 格。Void 只恢复控制流，不能读取 replacement 或写结果。handler/fallback 自身 Action 已在失败 target 前准备；恢复不执行 handler 回调，不换 current，不 fake Execution，不重算 fallback、不重新执行 target。

原样包括 NaN、Infinity、null、甚至来源声明类型与实际对象不一致；不默认 0、不 requireNonNull、不运行时 Class.isInstance，不经 finite `parameter()`。普通后续 Action 读取 NaN/Infinity 仍报 nan，错误属于那个新 Action，只查它自己的 handler，不能再次套旧 target 的 handler。null 经 Debug 得到字符串 null；consumer 自己解引用产生 NPE 则照常退出。

仅 SpellRuntimeException 可恢复；依赖 Action 的异常不能由上层 consumer 的 handler 捕获，IllegalStateException/NPE 等 RuntimeException 继续走外层 finish。声明式恢复内不引入可抛 callback；若内部恢复发生新异常，它直接出当前 catch，外层终结，不能递归恢复或误计 handled。

已处理错误后 while 继续，其他 result 保留；不 finish、不清 remaining、不泄漏错误 chat。后续 stop/delay/current-finally 沿原语义。未处理错误仍 finish、出队并依 owner 原有 suppress 策略回显。真实 END 后即使 public context.cspell 被直接重赋别图，执行仍走 execution.owner 的旧 handler map 与旧 raw results；不用 setter（setter 依法取消旧会话）。不得重 compile、扣第二次费、重发 Pre/Post 或建立新会话。

## 最窄验证

普通 ErrorCatchTest 至多 2 个 @Test：`compilerBindsOnlySelectedReachableCatchers` 和 `actionRecoveryPreservesRawValuesAndFailureOwnership`。首方法第一条为真实 Basic registry.resolve("psi:error_catch") 的 assertNotNull，作为唯一指定 RED。仅真实 NBT/codec/registry/compiler/actions；测试内极小 typed-null/unchecked 行为只观察现有接口边界，不替代 error_catch，也不扩共享 fixture。

第一方法覆盖声明契约与 reachability metadata、坏 target 优先/valid target 无 entry→notricks、fallback 动态类型方向、fallback 经 operator+connector 回 target 的 DFS loop 坐标，以及同 target 多 handler 格序覆盖和 loser OFF fallback 不被全局验证。两 handler 同行时较小 x 的有效 handler 胜出；逆 y/x 预扫源码审查补足 y 规则，不做方向/坏值组合矩阵。

第二方法用真实 divide1/0→fallback7→debug7 完成并继续，复用同一个 compiled 开两次 session 确认不同 context/result 隔离；另证上层 handler 不捕依赖错误、raw NaN 已写失败 target 后由 Debug 当前 Action 报 nan、raw null 输出 null、非 SpellRuntimeException 原对象退出及 Void target 只恢复控制流。不增加 Infinity 同型矩阵、随机采样或历史 suite。

LegacyErrorCatchTest 唯一 @Test `registeredEndTicksUseOriginalCatchOwnerWithoutRepayment`，一次 fresh loader、一次 environment、一次 Psi.preInit、最多一个业务场景 helper。使用真实旧 server/player/CAD/bullet/socket/transport、官方 EventSubscriptionTransformer、registered FML bus START/END；不改共享 fixture/launcher/build，不反射 queue、不直接 tick/resume。此新增 map 跨真实 END 的 owner 与付款边界不能由普通 execute 或前阶段没有 catch 的 Delay 测试替代。

| 坐标 | 唯一 Legacy 场景 |
| --- | --- |
| (0,1) | pre-debug target RIGHT |
| (1,1) | old selector_caster_energy |
| (2,1) | connector target LEFT，连 old energy |
| (0,2) / (1,2) | Delay time RIGHT / number1 |
| (2,2)、(2,3) | connector target TOP，串向 old energy |
| (1,3) | number1（divide 分子） |
| (0,4) | saved-debug target RIGHT |
| (1,4) | divide number1 TOP、number2 BOTTOM、number3 OFF |
| (2,4) | catch target LEFT、fallback TOP |
| (3,4) / (4,4) | new-debug target RIGHT / new selector_caster_energy |
| (1,5) | number0（divide 分母） |

entry build new-debug→saved-debug→Delay→pre-debug，共享 old energy 最后被 pre-debug 移到栈尾；先保存已付款 875，Delay1 暂停，END 后故障 divide 用保存的 875 恢复，saved-debug875/new-debug800。独立常量兄弟次序不影响结果。宽高均 5，basic socket 带宽足够。真实 cast 初始 energy1000→875，cost125、cooldown40、sound0，Pre/Post 各1，首段一付款包+chat875.0；排空后把真实 energy 设800，直接重赋 cspell 为无 handler 的其他 compiled。START 无输出；一个 END 按序 chat875.0/chat800.0，无 dividebyzero chat、无第二付款包/事件，后续 END 不重复。保留前阶段终结/current 语义。

只有 File 跨 loader；child 完成全部业务断言。finally 清会话、恢复 isRemote=false、unregister 本地 listener、排空并释放 payload/transport、清 RegionFileCache、fixture.cleanup；parent 关闭 loader 并恢复 Launch.classLoader/minecraftHome/blackboard/线程 context loader。utility/loader 小函数不算额外业务 helper；不得建第二场景或第二 bootstrap。

## 目录、原图与翻译

Task2 Catalog 仅加一条 `add(entries, registry, "error_catch", "void", BROWN, GRAY)`（若无 BROWN，仅新增 0x664000 常量）。行为参数来自真实 registry；numberInput=false，默认两参数 OFF，无 constantValue，两箭头 IN。不碰前阶段 sortingName 或 Panel 生产。

PNG 原字节复制 `main/resources/assets/psi/textures/spell/error_catch.png`，SHA-256 `b7ecd16c303c63363ad906ae53ee183964d1a89497c6d9cc358b9e2dba40037e`。

| key | en_US | zh_CN |
| --- | --- | --- |
| psi.spellpiece.error_catch | Error catcher | 错误捕获符 |
| psi.spellpiece.error_catch.desc | Replaces errors with another value | 用指定值替换错误 |
| psi.spellparam.fallback | Fallback | 后退 |

每语只追加 3 个来源原值；已有 target/type/error 键与前 63 项旧语言行保留。英文小写 catcher、中文后退均不润色。

## 已重算的未来排序投影

已从固定对象 59 个 Catalog ID，加前阶段四 ID，再加 catch；Panel choices 沿原四 connector preset 插入、其余 entry 插入，并使用正式 execution-control 的来源 sortingName：connector/cross=`00000000000`，suppressor=`00000000001`，其余在此 oracle 中 identity(nameKey)。复算得到 **64 entries / 67 choices、25/25/17**。这是集合投影，不是已交付计数或真实语言/GL截图。

| 位置（0-based） | 精确值 |
| --- | --- |
| 全局 0..5 | 四个 connector、cross_connector、error_suppressor |
| 全局 6..11 | constant_e、constant_number、constant_pi、constant_tau、constant_wrapper、error_catch |
| 第 2 页首 / 全局25 | operator_max |
| 第 3 页首 / 全局50 | operator_vector_negate |
| 第 3 页 local13..16 | trick_debug、trick_delay、trick_die、trick_evaluate |
| numeric search 的独立 2.5 choice | 仍 index0；default number 的空查询全局 index7 |

预检旧投影 number5/catch10/suppressor11 已被正式来源排序方案 B 取代，不能沿用。本批 PanelTest 不加方法；只更新受影响页首/末页长度/调试项局部索引并保留 debug/delay、末→首→末、数字选择/NBT/default/reset 和 numeric-only 搜索职责。

## 阶段门限与保留缺口

Task1 一次缺真实 ID assertion RED，两新类一次 GREEN；普通最多2、Legacy唯一1，读实际 XML，不以预计3替代。Task2 在旧 CatalogTest 只加一个缺目录 RED 方法，两个直接旧类一次 GREEN，不新增 Panel 方法。前置目录 XML 的真实数量与本批加1后的实际数量由 root 交接/读取；没有交接时不填伪结果。两任务依次固定增量审查，不跑历史大套件、不重复成功同源码。

root 单独执行末次 reobfJar 和静态审计，核 source/live/JAR PNG、双语六值/旧63语言行、Java8 major52、无测试类/common新增客户端符号、旧条目保留。root 此后才更新正式 ledger/review/validation 与64/173进度。实机游戏、持续服务器/网络、GL/字体/编辑器渲染、Angelica联调与 die 客户端 prediction 仍开放；本阶段 common 验证不能代替它们。
