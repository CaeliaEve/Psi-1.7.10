# 编译常量、Wrapper 与真实 Delay 实现计划

> **面向 AI 代理的工作者：** 使用subagent-driven-development严格顺序执行三任务；每任务新gpt-6.1-sol/high实现者，单生产者、单Gradle。复选框跟踪进度。沿用已批准的完整移植与持续实施授权。

**目标：** 57→59/173，两真实行为constant_wrapper/trick_delay及实际目录图文。

**架构：** 单次compile的纯常量求值扩展既有behavior/compiler；每次施法持有剩余动作与结果，FML全服END恢复同一会话。目录复用真实behavior与原图文。

**技术栈：** Forge1.7.10、原生NBT、JDK25构建/Java8发行、Angelica2.2.29。

---

正式规格`docs/superpowers/specs/2026-11-11-wrapper-delay-design.md`。工作区`.superpowers/sdd/2026-11-11-wrapper-delay/`的prepared含来源预检、起飞前审计和root裁定。数值阶段已在`de2ac81`关闭。旧预检“广泛回归”不进入本计划。

## 通用边界与证据

仓库`E:/codex/Psi-1.7.10`；来源`E:/codex/Psi-master/Xplat/src`只读；exec全部login:false。不改build/依赖/锁/verification/heap/fork/nativehooks，不下载、不启动游戏，不删证据/产物/缓存/.mixin.out，不push/merge/release。不扩共享fixture；仅Task3可改两个直接受数量影响的旧目录测试。每任务保存BASE、允许文件清单、RED/GREEN源码hash、完整命令/log/exit/XML；已通过的同源码不重跑。

沿用既有构建环境值，不修改项目配置：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

所有相对路径均相对目标仓库。实现者只读自己的task brief、正式规格和prepared；root独立审查固定增量，完成一个才交给新实现者下一个。按各任务给定标题显式提交允许文件，不夹带root文档。

## Task 1：Evaluation与完整Wrapper

允许生产文件（5）：

- `src/main/java/vazkii/psi/common/spell/PieceBehavior.java`
- `src/main/java/vazkii/psi/common/spell/SpellCompiler.java`
- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`
- `src/main/java/vazkii/psi/common/spell/base/NumberSpellPieces.java`
- 新`src/main/java/vazkii/psi/common/spell/base/ConstantSpellPieces.java`

允许测试仅新`src/test/java/vazkii/psi/common/spell/CompileConstantsTest.java`，最多3个@Test。不改执行器、Delay、目录、语言、资源或共享fixture。

- [x] **1.1 来源与首要RED。** 读prepared指向的SpellPiece.getParamEvaluation、SpellGrid两种路由、源compiler顺序、四常量和wrapper；保存hash。先写唯一新测试类的首个方法`wrapperCompilesAndExecutesWithDifferentValues`，通过真实Basic registry断言wrapper已注册，再真实NBT/codec/compiler/debug执行。先只运行此方法，缺失ID的assertNotNull应是实际RED；不能用缺失新API编译失败代替RED。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*CompileConstantsTest.wrapperCompilesAndExecutesWithDifferentValues'
```

- [x] **1.2 一次性实现窄编译契约。** PieceBehavior加默认evaluate与三参metadata重载；Evaluation精确三方法`parameter(String)`、`withReentryFallback(Object,Supplier<Object>)`、`error(String)`，最后一项产生当前action坐标异常，供Task2消费。编译器的求值范围按Action且per-compile，finally清理。metadata仍先于参数结构验证；真实路由无副作用模式不能触发redirect metadata/其他频道校验，正常build维持一次真实walker效果。默认非constant evaluate=null；不调用execute、不自动折叠operator、不伪造cast/runtime/目标或walker。

  number/Pi/E/Tau共用现有纯解析/值的evaluate与execute；不改数值operator。ConstantSpellPieces只注册wrapper一次，参数顺序target R/constant G、均必选、后者requiresConstant；Double/CONSTANT/complexity1。运行时先读target再constant，保留正/负/0三分支；编译只读constant且wrapper重入回0。

- [x] **1.3 补完同类的另两项聚焦断言。** 以真实SpellDocumentCodec往返和SpellCompiler为主，不改SpellFixtures。

  `metadataEvaluationRespectsRawConstantsRoutingAndErrorOrder`：类内一个很小真实PieceBehavior metadata消费者，三参metadata调用Evaluation.parameter并用Evaluation.error产生与Delay相同正整数门限，旧二参保持无贡献；它只是接口观察点，不注册到正式Basic，不算组件。

  通过短表观察number/Pi/E/Tau compile值；NaN编译读取不提前nan；一个constant-requiring参数接sum得到null且门限错，而不是折叠3；OFF/空同样门限错。最有区别力的无walker例：time经cross_connector指向constant0，cross另一个无用频道OFF；应先consumer.nonpositiveinteger，而非cross.unsetparam；改终点为2后正式build应cross.unsetparam。补一条合法connector/cross链，metadata只计一次；redirect环应无坐标loop。无需所有方向矩阵。

  `wrapperReentryIsLocalAndCompileDoesNotRunTarget`：同一compiled文档内嵌套W1.constant→W2.constant→number，W1/W2共用behavior，证明guard按格点隔离；wrapper编译只读constant，动态target由真实运行依赖产生（类内计数测试行为可用来观察执行次数，不代替wrapper）。负constant/0分支、小量runtime与compile上界不同；constant0且target输出NaN由runtime先报nan，不能短路target。wrapper环经metadata观察点→nonpositiveinteger，debug引用同环→依赖loop。finally场景必须在同一compile内捕获第一次evaluate异常，再evaluate同一wrapper：可重复同一redirect环，两个求值都应抛loop而非guard泄漏返回0；也可用局部极小常量行为仅首次抛错，第二次应成功。不能只用下次compile证明清理。不全排列所有分支。

  首个方法也添加类内metadata观察点断言wrapper target=-9/bound5时compile5/runtime5，bound负时compile/runtime分别按来源，避免仅证明clamp。三个@Test可以用私有小表/文档builder，不新建测试解释器或大框架。

- [x] **1.4 唯一聚焦GREEN并交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*CompileConstantsTest'
```

  检查真实XML最多3项、所有允许源码hash及Spotless没有碰允许列表外文件；`git diff --check`。保存source/RED/GREEN及自审，说明本地finally清理选择。root审查源码与错误顺序，不重跑已通过同源码；显式stage6文件，提交`feat: evaluate compile-time constants and port constant wrapper`。Task2前58个真实behavior但玩家目录仍57，不提前把阶段记59。

## Task 2：真实Delay、会话和FML续执行

允许生产文件（以下7项及Psi共8项）：

- `src/main/java/vazkii/psi/common/spell/PieceBehavior.java`（只加兼容默认Execution.delay）
- `src/main/java/vazkii/psi/common/spell/CompiledSpell.java`
- `src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java`
- `src/main/java/vazkii/psi/common/spell/SpellContext.java`
- 新`src/main/java/vazkii/psi/common/spell/DelayedSpellHandler.java`
- 新`src/main/java/vazkii/psi/common/spell/base/FlowControlSpellPieces.java`
- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`

另允许`src/main/java/vazkii/psi/Psi.java`的注册/停服clear，共8生产文件。测试仅新`src/test/java/vazkii/psi/common/legacy/player/LegacyWrapperDelayTest.java`（一个类/文件，1个@Test，必要嵌套runtime/listener同文件）。不改Task1测试、共享fixture/launcher/runtime、build、目录。

**root已裁定测试入口：** 新Legacy文件自动被现有`compileLegacyForgeFixtures`匹配并release8，不改build。单类私有LaunchClassLoader入口仅含普通URL/runtime/transformer/restore样板，不复制damage/native分支，全文件使用Java8语法/API。仅1个@Test→1个fresh loader→1次`LegacyForgeFixtureRuntime.run("environment",dir)`→1次preInit→同public嵌套Runtime的A/B/C私有顺序helper。复用既有真实`LegacyEnergyServerFixture.player`、`LegacyEnergyNetworkScenarios.transport`；只传File跨loader，其余对象/断言都在child内。不扩共享scenario dispatcher、不克隆server/world/player、不引入框架。不降级为fake execution/手动resume。

- [x] **2.1 首要RED。** 首个方法`registeredEndTicksResumePaidCastExactlyOnce`先断言真实Basic registry.resolve("psi:trick_delay")非null，然后才进入本类实际Forge环境。只运行此方法：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*LegacyWrapperDelayTest.registeredEndTicksResumePaidCastExactlyOnce'
```

  此时以缺失Delay的assertNotNull为真实RED，测试不能提前引用不存在的API导致compile失败。保存证据后实施。整个Task2只新增这一测试类，不跑旧服务端类或Task1 GREEN。

- [x] **2.2 实现Delay metadata与运行请求。** FlowControlSpellPieces只注册trick_delay一次；time Number/B/必选/constant，Void/TRICK。旧二参metadata加静态complexity1；新三参按design的Double正整数条件与Evaluation.error报nonpositiveinteger坐标，再potency+=time.intValue，projection0。runtime实际time.intValue调用Execution.delay，无clamp/min1/二次正整数限制。

  PieceBehavior.Execution.default delay抛UnsupportedOperationException，真实SpellExecutionContext覆盖。只让旧不涉及Delay的实现默认兼容，不能默认no-op。

- [x] **2.3 续执行会话。** 按design增加CompiledSpell.begin和resume包内入口，保留两public execute始终新会话。owner/remaining/results/current/stopped/delay/terminal属于SpellExecutionContext；动作pop一次，输出保存后stop优先，delay>0暂停（含尾部Delay）；finally清current，RuntimeException终结会话。停止清remaining/delay。

  SpellContext在首段前持有begin结果，safeExecute首次和恢复共用一会话及错误处理；终结不重启，新的施法由新的SpellContext承担。setSpell/setCompiledSpell取消旧排队并清会话；恢复绑定原owner，不把重新赋值的cspell当作旧remaining的图。会话间无共享状态，不保留behavior布尔开关。

- [x] **2.4 真实服务端END与清理。** DelayedSpellHandler singleton幂等注册FML总线，LinkedHashSet去重、END快照、减1到0先remove再safeExecute、嵌套延时仅入下次tick；START不减，客户端不入队。Psi.preInit注册，serverStopped取消并清队列。不得使用PlayerTick或再次调用LegacySpellCasting.cast。

- [x] **2.5 完成单测试内三个聚焦场景。** 保留首要RED的一个@Test，将A/B/C写为同一child Runtime里的私有顺序helper，同类listener已Java8且经官方event transformer；无共享fixture改动、不重复environment/preInit。

  **A paidCast**：唯一environment/preInit后，真实EntityPlayerMP/CAD/bullet/transport。法术NBT往返，入口按源码顺序布置“前debug读取caster_energy→Delay2→后debug读取另一个caster_energy格点”，后段另引用前段已求值结果来证明保存；真实`ItemCAD.cast`，局部Forge监听器将初次cost设125/sound0并计Pre/SpellCastEvent，只调整现有事件输入，不伪造施法结果。

  energy1000→875，首次输出875，pre/post各1；然后仅在测试改变真实data.availablePsi为800，FML START无后输出、END1无后输出、END2输出800，前段依赖仍保留875。由真实FML bus.post(ServerTickEvent)触发，不直接handler.tick/resume；assert最终energy800、pre/post仍1、没有第二扣费包，证明未重走cast。扣费/聊天读取沿既有FMLProxyPacket/S02PacketChat模式，局部最小读取函数，不复制整历史场景。用局部CADStatEvent将POTENCY设1再施法Delay2，应weak_cad且无pre/扣费/执行。同player上两个真实cast使用同一个CompiledSpell实例且不交叉污染；不以相同NBT重新compile替代此断言。

  **B runtimeBound**：真实编译/同一注册END链的小表：wrapper(2.9,5) metadata potency5、complexity2/projection0，等待2END；wrapper(.9,5)同metadata，立即继续，不入队。暂停期间重复safeExecute不减等待/重跑；两public execute签名各产生独立新会话。time直接0/负/1.5/Pi/NaN/Infinity及OFF/空/接sum→nonpositiveinteger+Delay坐标（少数表行，不所有方向）；two consecutive Delay1→第一次END只到第二暂停，第二次END才后输出；尾部Delay1仍waiting到下一END结束。不要加公开调试队列接口；尾delay无输出时可在测试内定点反射同包waiting方法，不能反射队列来伪造接线。

  **C discardedWork**：类内小测试行为通过真实registry/compiler同次请求delay与stop，确认stop优先后段不执行且后续END无恢复；不注册die、不扩本阶段计数。真实法术Delay1后debug消费NaN：END恢复沿原SpellRuntimeException翻译路径反馈一次，第二END无重复；抑制只用一次同型代表可并在同序列，不扩历史错误矩阵。setter取消旧会话的后段不能恢复；直接赋值public cspell不改旧会话owner及错误抑制。客户端逻辑侧代表一次不执行/不入队。另一个暂停法术在序列最后调用真实`new Psi().serverStopped(...)`，随后END无后输出。

  A/B/C各自finally先clear自身延时会话、恢复world.isRemote=false、unregister局部listener、按既有方式释放transport/包payload/RegionFileCache引用并fixture.cleanup，然后下一helper新建player。单helper只建一个server/player，多cast共用它；不删除磁盘证据/缓存。child入口最终再兜底clear，parent finally恢复Launch静态字段/context loader。

  端到端环境若无法在不改build/fixture条件下运行，不把“源码接线看似正确”当GREEN；明确诊断并交root，不能加入heap/fork/nativehooks变化，也不能用手动resume替代。

- [x] **2.6 唯一聚焦GREEN并交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*LegacyWrapperDelayTest'
```

  仅此类1项；保留事件/扣费/输出时序证据、真实XML、源码hash、原告警。`git diff --check`、Spotless范围检查。root审增量及跨tick真实链，不重复成功同源码；显式stage9文件，提交`feat: resume delayed spell sessions on server ticks`。此时59真实behavior但目录仍57，待Task3一起完成本阶段。

## Task 3：两项真实目录、原图文及直接断言

允许7文件：

- `src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java`
- `src/main/resources/assets/psi/lang/en_US.lang`
- `src/main/resources/assets/psi/lang/zh_CN.lang`
- 新`src/main/resources/assets/psi/textures/spell/constant_wrapper.png`
- 新`src/main/resources/assets/psi/textures/spell/trick_delay.png`
- `src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java`
- `src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java`

不改Panel生产/GUI/TESR/共享fixture，也不重跑Task1/2或数字阶段测试。Task3以本阶段Task2审查通过后的HEAD为BASE；两个旧目录测试内容沿用数值阶段已验证的版本。

- [x] **3.1 真实目录缺项RED。** 在CatalogTest新增一个很小@Test `wrapperAndDelayExposeActualBehaviorAndSourceResources`：首个assertNotNull(catalog.byId("psi:constant_wrapper"))，随后Delay；暂不改原数量/分页断言，只跑新方法，得到目录缺项assertion RED：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerPieceCatalogTest.wrapperAndDelayExposeActualBehaviorAndSourceResources'
```

  不靠旧数量测试RED、不提前复制资源让首要失败混杂。新方法最终只覆盖两项，避免重复全目录契约。

- [x] **3.2 实际目录及来源资源。** Catalog加design两行，wrapper double RED/GREEN，delay void BLUE，numberInput均false、默认OFF、不写constantValue。原样复制两PNG；从源JSON逐字合并design的7键/语，保护已完成57项全部旧行与其哈希，不重排不润色旧译文。保存source/live hash和14键来源对照，无重复键。

- [x] **3.3 直接影响断言与唯一GREEN。** 原CatalogTest数量57→59，保留所有旧Entry/NBT/codec契约；新方法核两项参数类型/constant标记/顺序/颜色/无numeric输入、两原图和两语7键可用，与实际behavior一致。可用Entry新Piece连真实constant_number及debug/Delay进行必要真实编译，不能把fixture消费者当生产behavior。

  原PanelTest保持3页、首6和number index5；第二页仍25但首项变modulus；第三页10→12、首项vector_rotate、debug index10、新delay index11末项。先保留原debug选择检查，再选delay(index11)验证末项→首项rotate→末项delay回绕；原搜索/独立2.5 choice/NBT往返/default/重置等断言保留。新numeric输入搜索方法保留，不额外测试全方向/全62快照。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerPiecePanelTest'
```

  只跑这两个直接受影响旧类，实际XML数量按数值Task2交付加本次一个小@Test，不能以预期数代替读取XML。保存GREEN源hash、原图/语言对照和日志；`git diff --check`、Spotless范围检查，显式stage7文件，提交`feat: expose wrapper and delay in the Programmer`。

## Root收口：单次包与静态验证

- [x] 独立审Task3及三个固定增量，确认同一最终源码已对应各GREEN hash；源码未变不重跑。
- [x] 单次运行，保留log/exit/JAR副本/hash：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

- [x] ZIP/class header核新ConstantSpellPieces/FlowControlSpellPieces/DelayedSpellHandler及编译/会话相关class均发行Java8 major52，无测试类；common class常量池无新增客户端符号；原27数字/Gamma与既有Programmer/TESR条目保留；两新PNG source/live/JAR三方hash一致，两语14键逐字匹配来源且原57语言行保留。验证新FML注册/清理符号与实际源码一致，不以仅类存在证明事件执行。
- [x] root最后更新正式进度/validation/review/ledger和阶段复选框；行为59/173，目录59、choices62。CAD/消息阶段计数不因本阶段变化。引用三任务实际证据，披露现代source tickphase未知、旧版END选择、fixture并非实机游戏、来源wrapper异常guard本地清理选择。不宣称其他世界/实体/memory/break_loop完整。

类内窄入口及一次bootstrap已裁定；若Task2真实链有技术障碍，须保留完整诊断并明确未完成，不能通过扩配置或降级行为绕过。
