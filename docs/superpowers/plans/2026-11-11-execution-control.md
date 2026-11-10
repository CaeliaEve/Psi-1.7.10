# 运行时流程控制与值求值实现计划

执行状态：本阶段两任务、独立审查及单次末包已完成，实际产物 HEAD 为
`054e1434af2507c42e4de89905ff1f6a5ea4f15f`。见
`docs/execution-control-validation.md` 与 `docs/reviews/execution-control-review.md`。

2026-11-11。正式实施计划。Wrapper/Delay已于`4db7501f9c47b20b644a1fbae2d69682e42d0c45`收口，59/173、目录59/choices62、八个聚焦方法与实际JAR均验证。root接受独立草稿最终审计C0/I0及来源排序方案B。此前完整移植与持续实施授权保留；本阶段按正式设计顺序执行。

目标：新增error_suppressor/trick_die/trick_evaluate/operator_random四个真实common行为，59→63/173；两顺序任务完成behavior/真实执行接线，再四实际目录图文。63是服务端权威common行为，不宣称来源die客户端prediction全端同等；该预测、error_catch、世界/loop/memory仍在完整目标后续门限。

工作根 `E:/codex/Psi-1.7.10`；来源根 `E:/codex/Psi-master/Xplat/src`只读；exec全login:false。来源预检依据目标稳定`53efdb0`、正式Wrapper/Delay设计及ignored工作区`prepared/flow-preflight.md`与`sorting-followup.md`。前置最终交付已核实；实际Task1 BASE为包含本spec/plan的正式提交，由root派发记录固定，保留Wrapper/Delay全部实现。正式设计为`docs/superpowers/specs/2026-11-11-execution-control-design.md`。

## 共用限制与证据

- 一个生产实现者、一个Gradle执行者；Task1独立审完固定增量才交Task2。按前阶段已批准SDD方式顺序派发新的实现者，不并行写同生产文件。实现者不得自行扩大正式计划范围。
- 不改build/依赖/lock/verification/heap/fork/nativehooks，不下载、不启动游戏/线程/端口，不删证据/缓存/.mixin.out，不push/merge/release。不扩共享fixture、launcher、runtime dispatcher或测试框架。
- 不跑旧Compiler/Context/Number/Wrapper/Delay/CAD/server套件，Task2只跑两个直接受目录变化影响的旧类。成功且源码未变不重跑；新变更/失败才正当化针对性重试。root仅末一次reobfJar，不让Task1/2自行打包。
- 每任务先记录BASE、允许路径与来源hash；RED/GREEN分别保存精确源码hash、完整命令/log/exit及真实XML计数、原告警。Spotless若碰allowed外文件先检查，不能恢复用户/别任务修改；记录并交root，不扩大范围。
- 以下环境值沿项目既有环境，不改配置：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

## Task1：四个真实behavior与服务端执行接线

只允许以下**4个生产文件 + 2个新测试文件 = 6文件**：

1. `src/main/java/vazkii/psi/common/spell/base/FlowControlSpellPieces.java`：前阶段已存在；只追加die/evaluate，保留Delay实现及其register。
2. `src/main/java/vazkii/psi/common/spell/base/NumberSpellPieces.java`：只增random注册及本组件私有执行/optional读取，不改变旧operator及通用optional语义。
3. 新 `src/main/java/vazkii/psi/common/spell/base/ModifierSpellPieces.java`：只注册error_suppressor。
4. `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`：仅新增ModifierSpellPieces.register一次；不重复FlowControl/Number已有调用。
5. 新 `src/test/java/vazkii/psi/common/spell/ExecutionControlTest.java`：最多2个@Test，类内小文档builder/helper即可。
6. 新 `src/test/java/vazkii/psi/common/legacy/player/LegacyExecutionControlTest.java`：唯一1个@Test，必要public嵌套Runtime/listener与类内私有loader入口同文件。

明确不改PieceBehavior/SpellCompiler/CompiledSpell/SpellExecutionContext/SpellContext/SpellMetadata/DelayedSpellHandler/Psi/ItemCAD/LegacySpellCasting/ConstantSpellPieces及任何共享fixture。若前阶段交付与正式spec有偏差，不擅自在这批补API；保存诊断交root处理前置问题。

- [x] **1.1 来源和前置交接。** root填入已关闭Wrapper/Delay最终BASE并确认现有FlowControl/Number调用各一次、Execution.stop与会话终结/owner/END链符合前阶段正式spec。只定点阅读所需source：PieceErrorSuppressor、PieceTrickDie、PieceTrickEvaluate、PieceOperatorRandom及基类/SpellPiece.optional；核对prepared中的hash。不要把error_catch补入本批，也不新做完整前阶段审计或重跑前阶段测试。

- [x] **1.2 先写真实测试并得到首要RED。** 普通类首方法 `flowControlsMatchSourceThroughRealCompiler` 首先断言Basic真实registry中error_suppressor/die/evaluate存在，随后真实NBT/codec/compiler执行与metadata/参数oracle。第二方法 `randomUsesIntegerBoundsAndLocalOptionalFallback` 覆盖design短序列。Legacy唯一方法 `registeredEndTicksTerminateStoppedAndSuppressedPaidCasts` 的parent入口先断言新增真实ID存在，child环境仅在该断言通过后进入；没有缺新API的代码编译失败。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.common.spell.ExecutionControlTest.flowControlsMatchSourceThroughRealCompiler'
```

  记录实际缺ID assertion RED及源码hash；不以编译错误/新handler不存在/fixture启动失败当本项RED。只需这一个聚焦RED命令，不能为了RED注册行为空stub。

- [x] **1.3 实现四来源behavior。** 参数/type/kind/stat逐项按design表：suppressor MODIFIER/Void/无参数/只errorsSuppressed；die TRICK/Void/target Number BLUE必选非constant/complexity1，真实读target后仅abs<1调用stop；evaluate TRICK/Void/target Any BLUE必选、metadata/execute NO-OP，绝不为“确保求值”额外读Execution.parameter；random OPERATOR/Double/max BLUE必选/min RED可OFF、均非constant/complexity1，先intValue再int跨度，<=0 negativenumber，真正ThreadLocalRandom.nextInt。

  random optional异常只catch min读取的SpellRuntimeException；maxNaN仍nan，minNaN回0，上游Action错误不能吞。保留int wrap，不改long、subtractExact、origin-bound重载、世界rng或compile缓存。已有编译Evaluation默认null足够，不增加任何接口。

- [x] **1.4 完成两个普通@Test的真实oracle。** 第一个：真实codec/compiler/CompiledSpell使Evaluate的NaN依赖执行并可从其result格读到NaN，且本体不抛nan；查看真实metadata（不把带宽也断为0）。Die用真实后段debug marker验证一个正/负内区间停止及±1端点继续，确认complexity1/projection0；suppressor真piece置flag且零数值stat。不得用假Execution、mock compiler或人为metadata代替生产件。

  第二个只按design的7条必要区分点顺序执行：3.9/2.1→2D；-1.2/-2.8→-2D；max1/min OFF→0D；max1/minNaN→0D；maxNaN→nan；2.9/2.1截断同值→negativenumber；1e9/-2e9 int差wrap→negativenumber。保留真实number文本≤5门限，避免用长整数字符串使parser先变0。只用单点区间确定输出，不统计分布、不要求随机值变化，不加Infinity同型或方向组合。局部小helper不升级测试框架。

- [x] **1.5 唯一Legacy@Test一次bootstrap，顺序两个helper。** 沿稳定53efdb0已有LegacyForgeFixtureLauncher的普通URL/code-source/official transformer/restore样板，在本类保留所需极小入口；不用damage/native分支，全文件Java8，不改共享launcher。仅1 fresh loader→1次LegacyForgeFixtureRuntime.run("environment",directory)→1次Psi.preInit；只有File跨loader，全部业务对象/断言留同child。Runtime/listener和监听方法public，旧JUnit exclusions保持。

  helper A每次只创建一个LegacyEnergyServerFixture.player及transport，真实CAD/bullet/socket/codec/Forge事件/付款。按design的宽2高4单依赖图Delay1→debug7→Die(.5)→debug9，局部listener初次cost125/sound0/cooldown40；assert1000→875，Pre/post各1、首段只有一次真实付款包；START无输出，END只7.0，之后END及同context.safeExecute无9/无第二包/事件且energy875。这样marker确认END已恢复到Die前，不用“全程没输出”假装证明stop。只发registered FML bus ServerTickEvent；可定点反射waiting方法，但不反射队列、不直接handler.tick/resume。

  helper B只创建自己的一个player/server，多cast复用；同一个Delay1→故障debug(divide1/0)→后debug9图，先无suppressor，再仅增加真实error_suppressor piece，各次初始1000、付到875、Pre/post恰好各一次。无suppressor END翻译dividebyzero一次，再END无重复；有suppressor END无错误chat，二者均无后debug9、后续END无重排、费用及post保留。监听器只能设置现有cost/sound/cooldown，不手设errorsSuppressed/失败结果。runtime错误不是成功继续，不额外测旧错误矩阵。

  沿现有FMLProxyPacket/S02PacketChat读取小函数；每个payload在finally释放。A/B分别finally先clear自身延时会话、isRemote=false、unregister局部listener、排空/释放transport包payload再finish、关闭RegionFileCache引用并fixture.cleanup；前helper结束后才建后helper的server。child最外clear兜底，parent finally close loader/恢复Launch.classLoader、minecraftHome、blackboard、线程context loader。无新world/player模型、线程或端口。

  若现有fixture在不改build/heap/fork/nativehooks条件下失败，保存完整诊断交root，不能降级fake execution或手动resume并报告GREEN。

- [x] **1.6 一次聚焦GREEN、自审及交接。** 两新类一起执行，无其他旧类过滤：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ExecutionControlTest' --tests 'vazkii.psi.common.legacy.player.LegacyExecutionControlTest'
```

  普通类最多2项，Legacy严格1项；实际XML/log必须核实并保存，不能以预计3代替读取。保存所有6文件GREEN hash、source hash、原告警和真实packet/event/END证据。运行 `git diff --check` 并核Spotless未触allowed外文件；不追加旧suite或打包。提交建议 `feat: port runtime flow controls and random operator`，仅显式stage这6路径。root独立审语义/差分/证据；源码未变不再跑成功命令。Task1后common63但目录59，整阶段未完；把固定commit+hash+XML交Task2。

## Task2：四实际目录、来源排序、原PNG、双语10键和两个直接旧类

只允许以下**10文件**：

1. `src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java`
2. `src/main/java/vazkii/psi/client/gui/ProgrammerPiecePanel.java`（只改共用names comparator）
3. `src/main/resources/assets/psi/lang/en_US.lang`
4. `src/main/resources/assets/psi/lang/zh_CN.lang`
5. 新 `src/main/resources/assets/psi/textures/spell/error_suppressor.png`
6. 新 `src/main/resources/assets/psi/textures/spell/trick_die.png`
7. 新 `src/main/resources/assets/psi/textures/spell/trick_evaluate.png`
8. 新 `src/main/resources/assets/psi/textures/spell/operator_random.png`
9. `src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java`
10. `src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java`

不改Panel评分/过滤/choices原插入/数字快捷选择、GuiProgrammer/GL/TESR/布局，不改Task1源码或测试，不跑Task1/前阶段旧suite。以Task1审查通过commit为BASE，保留Wrapper/Delay阶段最后的59项目录/62choice断言与旧测试职责。精确来源规则及tie边界见sorting-followup.md。

- [x] **2.1 真实目录缺项与排序RED。** 在旧CatalogTest只加一个小@Test `executionControlsExposeActualBehaviorAndSourceResources`；首要assertNotNull(catalog.byId("psi:error_suppressor"))，随后其他三项。在既有Panel方法`visiblePageSelectionAndSearchKeepFreshNumericChoices`的旧首六项列表断言之前，加只用已有API的index4应为cross_connector断言；实际仍是constant_e。此时保留旧59/62数量/分页，不提前加入四条目/资源/排序生产；不新增Panel @Test。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.executionControlsExposeActualBehaviorAndSourceResources' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices'
```

  同一命令两项分别为缺目录与真实排序assertion RED，实际XML须核实，不能以旧总数错误或编译错误冒充；不引入新测试类。

- [x] **2.2 四目录与来源图文。** Catalog只加error_suppressor void/无色、die void/BLUE、evaluate void/BLUE、random double/BLUE RED，顺序/类型/可OFF/constant标记直接来自实际registry；numberInput=false、default OFF、不写constantValue。原字节复制design四PNG，逐一核source/live hash；每语只追加design的10个key原值，无重复键，保存source JSON/hash/20值逐字对照与此前59项目录相关旧语言行hash。已有target/negativenumber不改；不加error_catch/fallback、不改旧译文或source英文random描述。

  Catalog Entry增加design的source sortingName显示方法；Panel仅改既有names comparator消费它。connector/cross为00000000000，suppressor为00000000001，其余实时翻译nameKey；空查询/同评分均使用，不加rank、ID tie-breaker或翻译缓存。保留目标四connector预设先插入、其余entry随后插入的稳定tie，不声称来源registry实际tie已验证。

- [x] **2.3 最小受影响断言与唯一GREEN。** Catalog59→63，保留既有Entry/真实参数/NBT/codec契约；新增小方法仅核4项与4图/20值，不扩全目录快照/全方向。新Entry能连真实constant/selector/consumer并由真实compiler执行必要路径；suppressor/error语义由Task1已验证，不再复制Legacy链。

  Panel62→66choices，三页25/25/16；identity/key翻译场景首6为四connector/cross/suppressor，e index6、number index7（原默认0观察由get(5)改get(7)），第二页首operator_min，第三页首operator_vector_normalize；第三页debug12、delay13、die14、evaluate15。首要RED的index4断言可合入首6列表，避免冗余。保留原debug/delay选择及numeric search的全分页sum存在/每页numeric-only/vector_sum排除、NBT/独立2.5choice/default/reset断言，只更新实际受影响页首/计数/索引并选择新增末项evaluate验证末→首normalize→末evaluate回绕。不要因真实语言翻译顺序不同改变布局；执行前以已审59集合加四ID及source sortingName核实投影，不全66快照。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
```

  仅这两个直接受影响旧类GREEN；root已读前阶段实际XML：Catalog2、Panel2、合计4；本批只增加一个Catalog方法，最终预计5，仍须读真实XML。保存10文件GREEN hash、图文对照/log/exit/XML、原告警；`git diff --check`与Spotless范围检查。提交建议 `feat: expose execution controls in the Programmer`，仅显式stage10路径。root独立审固定增量，不重跑成功同源码。

## Root末次打包与正式收口（只有root执行）

- [x] 确认Task1/2审查通过、GREEN hash对应最终源码、两次提交只含允许文件。若无新变更，不重跑任何成功suite。
- [x] 仅一次最终打包，保存完整log/exit、JAR副本与hash：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

- [x] 静态ZIP/class核四生产落点及nested class发行major52，无测试类；common常量池无新增客户端引用；前阶段Wrapper/Delay/handler及已交付数值/Gamma/目录/TESR条目保留。四新PNG source/live/JAR三方hash一致；双语20原值逐字匹配source，原59项语言行保留。静态类存在不能替代已保存的真实END付款/stop/suppression证据。
- [x] root最后才更新正式validation/review/ledger/进度：63/173common、目录63/choices66。CAD/消息计数不因本批变化；不把客户端prediction/error_catch/world/loop/memory计已完成。披露真实fixture不是实机持续服务器/字体渲染验收，die仍未达到来源客户端prediction全端门限。

## 已完成的前置交接

Wrapper/Delay实际产物HEAD`7be5530`、收口文档HEAD`4db7501`，原产物报告/独立副本及旧目录GREEN XML均保留；原artifact.head不伪改为后来的文档HEAD。旧XML合计4/0/0/0。root已审已关闭59项集合的排序投影、独立审计及最终草稿修订，正式化后固定BASE才派发Task1。没有已知需要新接口/扩allowedfile的组件阻碍。两个任务仍顺序实施，root保持唯一最终打包权限。
