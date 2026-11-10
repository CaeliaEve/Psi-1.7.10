# 运行时流程控制与值求值设计

2026-11-11，Asia/Hong_Kong。正式设计。完整移植、Angelica必需依赖和持续实施目标沿用此前授权。Wrapper/Delay已于`4db7501f9c47b20b644a1fbae2d69682e42d0c45`正式收口；其真实产物和审查见`docs/wrapper-delay-validation.md`。

## 起点、选择与完成口径

前置已满足：Wrapper/Delay生产HEAD为`7be553063b074517056d15a951f9e23c3df0ca5b`，收口文档HEAD为`4db7501f9c47b20b644a1fbae2d69682e42d0c45`；59个common真实行为、59个实际目录/62choices及138个Java8基础类已验证。最初预检固定使用`53efdb0`和前阶段正式设计；root正式化时已核实最终交付，未用并行未审工作区代替事实。Task1 BASE为包含本设计/计划的正式提交，由root派发记录固定。

选择是一个有限的四项批：`psi:error_suppressor`、`psi:trick_die`、`psi:trick_evaluate`、`psi:operator_random`。两项连接符已有，不重计；`psi:error_catch`需要独立的handler映射/fallback/编译环与局部恢复契约，留待后续。比较过的替代路线是逐项拆四任务（接线证据与目录成本重复），或连error_catch一起做（越过本批现有API范围）；本阶段采用四behavior共一次执行接线、随后一次目录交付。

完成后common真实行为从59增至**63/173**，目录63、choices66；行为与图文属于同四项，不另外计数。该计数表示本项目当前服务端权威执行契约的真实行为。来源die额外的IClientPredictable客户端预测仍属于后续**全端完成门限**，不得因63common就宣称die全端同等或整模组完整。世界效果、客户端预测、外层loop/break_loop、memory、error_catch继续后续；不是放弃此前完整目标。

只有两个顺序任务：Task1四个真实behavior与聚焦编译执行/真实CAD-END验证，Task2四个实际目录/原PNG/双语10键、来源sortingName规则与两个直接目录测试。一个生产者、一个Gradle执行者；前任务固定增量经root审查后才交后任务。此前成功同源码不重跑，root仅最终一次打包审计。

## 来源与既有API

来源根只读 `E:/codex/Psi-master/Xplat/src`。`prepared/flow-preflight.md`保留完整注册证据、source行、28个SHA-256及排除error_catch理由；`sorting-followup.md`补充来源GUI规则、12个hash、稳定tie边界与最窄接法，并取代预检原先“不改Panel生产”的候选建议。四ID来自 `common/spell/base/ModSpellPieces.java` 与 `common/lib/LibPieceNames.java` 成对核实，不按类名猜。目标根 `E:/codex/Psi-1.7.10`。

复用既有PieceBehavior.Kind、SpellParameter、Execution.parameter/stop、SpellMetadata.errorsSuppressed与真实SpellCompiler/Action/result；不新增编译Evaluation方法、raw读取/queue调试API、world/rng接口、事件类型或协议。Wrapper/Delay阶段应已交付的会话终结/owner/END注册是本批前置，不在本批重写。

生产落点固定：既有FlowControlSpellPieces追加die/evaluate并保留Delay；NumberSpellPieces只增加random注册/私有执行与本组件专用optional读取；新ModifierSpellPieces只注册suppressor；BasicSpellPieces仅增加ModifierSpellPieces.register一次。FlowControl和Number原有register调用不重复。不得为了本批改Compiler/SpellContext/CompiledSpell/SpellExecutionContext/DelayedSpellHandler/Psi/ItemCAD/LegacySpellCasting或旧数值operator。

## 四个真实行为

所有参数按来源顺序，name为完整 `psi.spellparam.*`；Side/NBT/codec/type/kind和方向结构错误直接复用现有实现，不新增方向矩阵。

| ID | kind/type | 参数顺序、色、可OFF、requiresConstant | metadata增量 |
| --- | --- | --- | --- |
| error_suppressor | MODIFIER/Void | 无 | errorsSuppressed=true；四项数值stat均0 |
| trick_die | TRICK/Void | target Number、BLUE 0x2A55D2、false、false | complexity+1；potency/cost/projection=0 |
| trick_evaluate | TRICK/Void | target Any、BLUE、false、false | 数值stat全0 |
| operator_random | OPERATOR/Double | max Number、BLUE、false、false；min Number、RED 0xD22A2A、true、false | complexity+1；potency/cost/projection=0 |

带宽仍由完整占用图的既有metadata规则决定，不是上表零增量的例外。四者编译evaluate均沿默认null；不让Random成为编译常量，不因Evaluate命名而调用编译Evaluation。

**Suppressor：** addToMetadata只置errorsSuppressed，execute=null，无参数。MODIFIER已是compiler入口，无需其他trick引用。效果仅为隐藏本会话运行时错误chat；仍终结失败会话、不恢复后段、不退费、不产生fallback、不吞编译错误。真实错误抑制必须由已完成Wrapper/Delay的owner绑定路径消费，不能测试里手动改metadata代替此组件。

**Die：** runtime先真实读取target.doubleValue，严格 `abs(value)<1`时调用Execution.stop；端点-1/+1继续。不是先intValue、不是闭区间，不杀实体、不取消另一个或未来bullet会话。NaN/Infinity仍由真实runtime参数读取报nan；不在compile期读取target。停止后既有会话处理清remaining/delay及排队引用，后续safeExecute/END不得重启。来源executePrediction调用execute，目标尚无预测前缀框架；本批服务端逻辑完整，客户端预测不伪造、不声称已覆盖。

**Evaluate：** metadata及execute均NO-OP、返回null。compile依赖DFS/Action栈已使target在入口前执行；本体**不得调用Execution.parameter(target)**。真实constantNaN作为target时，依赖执行并存NaN，Evaluate本体不额外读参报nan；添加所谓“确保求值”的读取会改变来源语义。没有debug/chat输出，没有强制compiler.evaluate，不能用空stub跳过依赖。

**Random：** 先真实读取max再Number.intValue；min用来源getParamValueOrDefault语义：null或**本次min参数读取**抛SpellRuntimeException时默认0，然后intValue。跨度严格为Java int减法 `maxInt-minInt`，<=0报 `psi.spellerror.negativenumber`；用Java8已有ThreadLocalRandom.current().nextInt(span)+minInt，结果转Double；在差值和加法均未溢出的正常区间中，结果位于[minInt,maxInt)。来源保留int wrap，wrapped span为正时可能接受逆序端点，所有其他情形仍以原int算式为准。保留先截断、负区间、int wrap；不改long/subtractExact/nextInt(origin,bound)、不钳min=0、不变随机小数。

min局部catch包括读取NaN/Infinity报nan；max的同型读取仍报nan。catch只围min读取，不吞依赖Action此前抛出的错误，也不包整个执行器。不修改NumberSpellPieces现有optional helper而影响旧operator，给random保持类内窄读取即可。不在compile缓存随机值、不注入伪rng/mock、不建立世界随机接口。

## 真实验证与确定性oracle

Task1新增普通ExecutionControlTest最多2个@Test，及LegacyExecutionControlTest唯一1个@Test。真实Basic registry、SpellDocument/NBT/codec、SpellCompiler和CompiledSpell执行为主；不扩SpellFixtures，不注册代替新增behavior的假件。最小TDD先用缺失真实注册ID的assertNotNull得到assertion RED；缺新API的编译失败不算RED。

普通第一项验证三个控制件metadata/type/参数、Evaluate→constantNaN依赖确实产生result且无nan异常、Die正负内区间停止/±1端点继续。用真实debug作后段marker；不枚举方向/所有坏值。普通第二项只保留下列区分来源实现的短顺序，不统计随机分布、不要求两次必须不同：

| 输入/触发 | 确定oracle |
| --- | --- |
| max=3.9、min=2.1 | 先intValue后单点区间，固定2D |
| max=-1.2、min=-2.8 | 负单点区间，固定-2D |
| max=1、min OFF | 默认0，固定0D |
| max=1、min=NaN | min读取局部异常回退0，固定0D |
| max=NaN | runtime nan；不能被min的catch吞掉 |
| max=2.9、min=2.1 | 截断后span0，negativenumber |
| max=1e9、min=-2e9 | int差溢出为负，negativenumber；两字面值符合现有number长度≤5 |

这是7个不同逻辑门限，不做其笛卡尔组合，不加Infinity同型/全部方向/随机采样矩阵。NaN-min与NaN-max不从一个整体catch得出；编译无执行副作用由前阶段接口契约约束，此处不重跑其套件。

Legacy唯一方法采用已有窄child loader、官方EventSubscriptionTransformer、一次environment及一次preInit，顺序两个私有helper：A真实paid Delay→marker→Die(.5)→后debug；B同一失败法术有无真实suppressor的两次paid cast。两helper各一个server/player，helper内多cast复用同player。复用LegacyEnergyServerFixture.player、LegacyEnergyNetworkScenarios.transport；跨loader只File，不改共享dispatcher/launcher/runtime/build。全类Java8。

A图可用(0,0)Delay/time RIGHT→(1,0)number1，(0,1)debug/target RIGHT→(1,1)number7，(0,2)Die/target RIGHT→(1,2)number.5，(0,3)debug/target RIGHT→(1,3)number9。entry逆序build、尾pop，严格Delay→debug7→Die→debug9，无HashSet兄弟顺序。宽2/高4，basic socket带宽足够。局部Forge listener设置cost125/sound0/cooldown40并计Pre/post，初始1000→875；首段只扣费无chat，START无chat，END只7.0，后续END与同context.safeExecute均无9.0、无第二包/事件，费用875保留。可仅按前阶段允许方式反射waiting()确认终结，不能反射handler队列或直接resume。

B的失败Action在Delay之后、最后另有debug9；用真实operator_divide(1,0)作为debug目标。先无suppressor：一扣费/一Pre/post，END一次psi.spellerror.dividebyzero chat；再END无重复且无9。然后同helper reset真实energy1000，图仅加source suppressor：同样扣到875/Pre/post一次，但END无错误chat、无9，后续END不重排。不能在configure或listener手动设errorsSuppressed代替真实modifier；不能把隐藏聊天误判为继续成功。

事件只发 `FMLCommonHandler.instance().bus().post(new TickEvent.ServerTickEvent(Phase.START/END))`；付款读取FMLProxyPacket真实payload，try/finally释放payload；chat读取S02PacketChat.func_148915_c。每helper finally清handler会话、恢复isRemote=false、unregister局部listener、排空并释放剩余payload/结束transport、RegionFileCache.clearRegionFileReferences、fixture.cleanup；下一helper才建server。child再clear兜底，parent恢复Launch静态字段/context loader。不重跑前阶段Delay/wrapper/CAD/Number旧测试。

## 四项实际目录与原图文

Catalog新增四条，void/无色、void/BLUE、void/BLUE、double/BLUE RED分别对应上表顺序；numberInput均false，default参数OFF、不写constantValue。Entry另提供很小的`sortingName(Function<String,String> translate)`显示方法：connector和cross_connector返回来源字面串`00000000000`，error_suppressor返回`00000000001`，其余返回`translate.apply(nameKey())`。Panel只将既有共用names comparator改为消费此方法，使空查询及评分相同的查询都用来源sortingName；特殊串不翻译，不缓存普通翻译。不改评分/过滤、choices原插入、分页布局、GuiProgrammer、GL/TESR/字体，不加rank或ID tie-breaker。

来源PiecePanelWidget使用稳定sort，tie来自event registry的keySet与getShownPieces插入。Xplat不保证keySet顺序，populate event还可换registry，不能将注册语句顺序推成来源实机tie。目标保留既有“四connector preset→其余entry”插入，因此相同key下四connector后接cross；这是明确的目标稳定插入选择，不是来源游戏首五项已验收。

PNG原字节来自source `main/resources/assets/psi/textures/spell/`：

| 文件 | SHA-256 |
| --- | --- |
| error_suppressor.png | 26fe0bee0ee14ed5167382e21d9fec4f517644e31a515dbb034929ee5fa66d14 |
| trick_die.png | 128dbf0d0fdc3a55f558c5af0646378180d2a828b186d34203b2405813566b49 |
| trick_evaluate.png | 0e9c2d989c6a21faba259c87f7c385984b4c741c64955dfface2798717f4afca |
| operator_random.png | fa9669bf351cdf327f14965bbc77a5daeb1ad5949d5cbb5d751edd8077267077 |

每语只追加10个source原值，不更改先前59项或已有target/negativenumber键；error_catch/fallback不加入。来源lang JSON SHA：en_us `c2f0b728c88323de900edbc882142bf761cf473bf7fa8881512c84cc8ea000e6`；zh_cn `55a25f61d7066f526fa56edade6192230f5412299cd95a4909f6ae3a50f4c0cc`。

| key | en_US | zh_CN |
| --- | --- | --- |
| psi.spellpiece.error_suppressor | Error Suppressor | 错误消除符 |
| psi.spellpiece.error_suppressor.desc | Suppresses errors thrown by the spell | 消除魔法式产生的错误 |
| psi.spellpiece.trick_die | Trick: Die | 启动式:终结 |
| psi.spellpiece.trick_die.desc | Stops spell execution if target is within (-1, 1) exclusive | 如果输入值处于(-1, 1)区间内则停止魔法式的执行 |
| psi.spellpiece.trick_evaluate | Trick: Evaluate | 启动式:求值 |
| psi.spellpiece.trick_evaluate.desc | Evaluates a value. Does nothing with it | 对指定目标求值，不作任何改变 |
| psi.spellpiece.operator_random | Operator: Random | 运算符:随机 |
| psi.spellpiece.operator_random.desc | Random between 0 and the given number (exclusive) | 返回在下限(默认为 0) 与给定上限(不包含) 之间随机生成的数值 |
| psi.spellparam.max | Max | 最大 |
| psi.spellparam.min | Min | 最小 |

英文Random.desc沿source保留，不用代码语义“润色”来源文案。静态以固定57 IDs加前阶段2/本阶段4，按上述sortingName和目标稳定插入，以nameKey identity翻译得到63entries/66choices，25/25/16三页。首6为四connector/cross/suppressor，e index6、number index7、pi8、tau9、wrapper10；第二页首operator_min，第三页首operator_vector_normalize，第三页debug index12、delay13、die14、evaluate15。数字查询的独立2.5 choice仍在index0。root已用前阶段已审59集合加本批4项及目标稳定插入复算这些投影；不据翻译真实语言下的不同排序修改生产布局。

## 门限、交接与尚未关闭事项

Task1交付时common63、目录仍59；不将整个阶段写完成。Task2交付并root唯一reobfJar/static audit后才记录目录63/choices66。保存每任务BASE、允许文件、source/RED/GREEN hashes、命令/log/exit/XML及原告警；成功同源码不重复运行。root独立审固定增量/源码与证据，最终仅一次打包并静态核Java8 major52、无测试类、原条目保留、四PNG source/live/JAR一致、20双语值与旧59语言行保留；common无新增客户端符号。

Wrapper/Delay前置已关闭，root已读取其实际最终XML：Catalog2、Panel2，合计4个方法，零失败/错误/跳过。本批只增加一个Catalog方法，Task2最终预计5个方法，仍必须核对实际XML。Task1 BASE由root正式派发记录锁定。四行为语义/允许范围固定，没有需要扩大API的已知阻碍。若发现前置实现偏差，交root定向处理，不扩大本批allowedfiles补洞。客户端预测继续是已明确排期的全端缺口，而非本轮模糊待定权限。实机游戏/持续服务器/字体渲染均未在此fixture门限内验收。
