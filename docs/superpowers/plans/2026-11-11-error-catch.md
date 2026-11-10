# error_catch 单 ID 实现计划

> **面向 AI 代理的工作者：** 正式派发后使用 superpowers:subagent-driven-development 或 superpowers:executing-plans 逐任务实施；本文件为正式实施计划；具体生产与Gradle权限由root逐任务独占派发。步骤使用复选框跟踪。

**目标：** 以一个独立 ID 批次移植来源 error_catch 的编译 handler 绑定、raw fallback 和当前 Action 局部恢复，随后交付实际 Programmer 目录图文。

**架构：** 采用窄声明式 PieceErrorCatcher；Compiler 在全图可用性之后预扫描 handled target，再按 source reachable/DFS 次序绑定选中 handler；CompiledSpell 把只读绑定放进原 owner，在现有执行会话的当前 Action 内恢复 SpellRuntimeException。原 END 队列、付款、numeric、Flow 不变。

**技术栈：** Forge1.7.10、Java8发行字节码、现有 PieceDocument/NBT codec、JUnit5、既有真实 Legacy fixture/官方 Forge transformer、offline Gradle。Angelica 必需依赖保持。

---

2026-11-11，Asia/Hong_Kong。工作根 `E:/codex/Psi-1.7.10`；source `E:/codex/Psi-master/Xplat/src` 只读；所有exec `login:false`。正式设计为 `docs/superpowers/specs/2026-11-11-error-catch-design.md`。root已接受独立设计/计划审计C0/I0/M0，持续实施授权覆盖本批；不重复请求批准。

## 正式派发前由 root 完成的门限

- [x] execution-control已于收口文档 `f95f1caf13526c53fce0b4648651231e43b226a1` 整体关闭，实际产物HEAD `054e1434af2507c42e4de89905ff1f6a5ea4f15f`，真实63common/63entries/66choices和来源sortingName已交付。单次末包142Java8基础类/78资源匹配。Wrapper/Delay和本前置成功测试不重跑。
- [x] root把包含本设计/计划的完整40位commit写入派发账本作为Task1 BASE，捕获13allowed/10Java与其余保护文件、继承.mixin.out和原语言bytes。
- [x] root交接最后实际Catalog3/Panel2的XML、hash及四份最终GREEN源码副本。XML为5/0/0/0，两个hash详见正式设计；本批Task2只增加一个Catalog方法，必须读新的实际XML而非填预计6。
- [x] root检查原artifact JSON保持054e143身份、live旧JAR匹配原hash、prepared源码按path-aware Git clean/EOL规则绑定固定commit，再逐任务派发。一个生产实现者、一个Gradle执行者；root独占最终末包。

## 共用限制与证据

一个生产实现者、一个Gradle执行者；Task1固定增量审查通过后才派Task2。每任务仅显式allowed路径；不得改build/依赖/verification/lock/heap/fork/nativehooks、共享fixture/dispatcher/launcher、新world/player模型、线程/端口、游戏、下载、缓存/证据删除、push/merge/release。

不得改 SpellParameter、PieceBehavior/Execution、SpellExecutionContext、SpellContext、DelayedSpellHandler/queue、Psi、ItemCAD/LegacySpellCasting、NumberSpellPieces、FlowControlSpellPieces或Panel生产。禁止给全局增加rawParameter、绕finite gate、假Execution/编译Evaluation求fallback、catch所有RuntimeException、全会话suppression伪恢复。Task2不改Task1文件。

每任务保存BASE、允许路径、来源hash、RED/GREEN源码hash、精确命令、完整log、exit、原告警和真实JUnit XML；RED XML在GREEN前复制到各自ignored证据目录，不能被后次覆盖。实施授权后证据分别放`.superpowers/sdd/2026-11-11-error-catch/task1/{red,green}`与`task2/{red,green}`；root末包放`root-final`。证据目录由获派发的实现者创建；原失败/成功尝试不得覆盖或删除。Spotless若触allowed外文件先诊断交root，不能重置用户/其他代理改动。

环境沿正式前阶段，不改变配置：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

以下Gradle命令仅由获得root对应任务独占权限的实现者执行。成功同源码不重跑；新变更/失败才允许有理由地重试。实现者不打包、不跑历史Compiler/Context/CAD/Number/Wrapper/Delay/ExecutionControl/server套件。

## Task1：真实编译 handler 与当前 Action 恢复

恰 **5生产+2新测试=7文件**：

1. 修改 `src/main/java/vazkii/psi/common/spell/SpellCompiler.java`：全图可用性后target预扫描、选中handler局部build、动态类型、handled-target DFS、封装runtime map。
2. 修改 `src/main/java/vazkii/psi/common/spell/CompiledSpell.java`：owner只读binding和当前Action内部恢复。
3. 创建 `src/main/java/vazkii/psi/common/spell/PieceErrorCatcher.java`：两个声明式参数名。
4. 创建 `src/main/java/vazkii/psi/common/spell/base/ErrorHandlingSpellPieces.java`：仅error_catch真实behavior。
5. 修改 `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`：仅新增`ErrorHandlingSpellPieces.register(registry)`一次，保留前阶段注册。
6. 创建 `src/test/java/vazkii/psi/common/spell/ErrorCatchTest.java`：最多两个@Test、类内小文档builder及必要typed-null/unchecked观察件。
7. 创建 `src/test/java/vazkii/psi/common/legacy/player/LegacyErrorCatchTest.java`：唯一一个@Test、同文件public嵌套Runtime/listener、一次bootstrap最多一个业务helper。

- [x] **1.1 核来源和交接。** 只定点读source Compiler、CompiledSpell、PieceErrorCatch、PieceErrorHandler、IErrorCatcher、SpellPiece raw/finite路径与对应注册常量；核预检/设计hash。按root新BASE阅读目标，不读取并行未审工作区。确认目标registry63，ERROR_HANDLER仍非entry、当前Action finally与owner外层RuntimeException终结存在。核前阶段Number/Flow/Modifier注册各一次；本批不复制它们。

- [x] **1.2 写两个新测试类，先得到唯一真实缺ID assertion RED。** 普通第一方法必须先做下列断言；只使用现有API，不能先引用不存在的PieceErrorCatcher类型而编译失败。Legacy入口可同样先断言后入loader，但不为它另跑RED。

```java
@Test
void compilerBindsOnlySelectedReachableCatchers() {
    PieceRegistry registry = BasicSpellPieces.registry();
    PieceBehavior catcher = registry.resolve("psi:error_catch");
    assertNotNull(catcher, "missing source error_catch behavior");
    // Subsequent assertions use the real component and existing PieceBehavior API.
}
```

精确唯一RED：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.common.spell.ErrorCatchTest.compilerBindsOnlySelectedReachableCatchers'
```

实际结果应是缺真实error_catch注册的assertion失败；编译错误、fixture启动错误、旧计数失败不算。保留本次源码hash/log/exit/XML，再写生产；不为“得到RED”先加空stub。

- [x] **1.3 新声明与behavior。** 新接口完整形状：

```java
package vazkii.psi.common.spell;

public interface PieceErrorCatcher extends PieceBehavior {
    String handledParameter();
    String replacementParameter();
}
```

ErrorHandlingSpellPieces中定义完整参数名TARGET/FALLBACK，`static void register(PieceRegistry registry)`只注册`psi:error_catch`到私有ErrorCatch。核心实现固定为：

```java
private static final class ErrorCatch implements PieceErrorCatcher {
    private final List<SpellParameter> parameters = Collections.unmodifiableList(Arrays.asList(
        new SpellParameter(TARGET, SpellParameter.Any.class, false, false),
        new SpellParameter(FALLBACK, SpellParameter.Any.class, false, false)));
    public Kind kind() { return Kind.ERROR_HANDLER; }
    public Class<?> evaluationType() { return Void.class; }
    public List<SpellParameter> parameters() { return parameters; }
    public String handledParameter() { return TARGET; }
    public String replacementParameter() { return FALLBACK; }
    public void addToMetadata(PieceDocument piece, SpellMetadata metadata) { metadata.addComplexity(1); }
    public Object execute(PieceDocument piece, Execution execution) { return null; }
}
```

沿默认evaluate=null，不能新增编译Evaluation接口或执行fallback。Basic只追加一次新的register调用。

- [x] **1.4 Compiler预扫描与局部build。** 全图Action建成后创建局部`Map<Action,Action> handlerPieces`、既有redirections/evaluating集合；在notricks判断前按逆y/x枚举ERROR_HANDLER+PieceErrorCatcher，只对handledParameter执行现有checkSideDisabled/resolveRedirects/null/canAccept，`handlerPieces.put(actualTarget, handlerAction)`。此时不绑定action.parameters、不检查fallback、不加handler metadata。ActionEvaluation新增对同一局部handlerPieces的引用，`at()`保持共享，现有Evaluation API不改。

build保持visited→move/first-metadata顺序，随后在原参数循环前：

```java
CompiledSpell.Action handler = evaluation.handlerPieces.get(action);
if (handler != null) build(evaluation.at(handler), new HashSet<>(visited), redirections);
```

参数循环新增局部`Set<Action> handledErrors`与本Action的`PieceErrorCatcher catcher`（非此接口为null），保留原静态参数校验后、put绑定前加入：

```java
if (catcher != null && parameter.name().equals(catcher.replacementParameter())) {
    CompiledSpell.Action handled = action.parameters.get(catcher.handledParameter());
    if (!handled.behavior.evaluationType().isAssignableFrom(target.behavior.evaluationType()))
        throw error("invalidparam", action.x, action.y);
}
action.parameters.put(parameter.name(), target);
if (catcher != null && parameter.name().equals(catcher.handledParameter())) handledErrors.add(target);
else dependencies.add(target);
```

递归每个依赖前`Set<Action> next = new HashSet<>(visited); next.addAll(handledErrors); build(evaluation.at(dependency),next,redirections)`。target仍绑定并校验，不能作为普通依赖；fallback的深层依赖必须带handled target visited。保持已有redirect walker/metadata去重、无坐标redirect环、共享Action移栈与兄弟HashSet。handler target-first由实际参数List保证，不提前塞目标来掩盖顺序错误。

stats overflow/noname通过后，只对`compiled.actions.contains(target)`的已选target创建CatchHandler(handlerAction, handlerAction.parameters.get(replacementName))，复制为`Collections.unmodifiableMap`赋到compiled.errorHandlers，再返回compiled。原handlerPieces仅编译用，不向外暴露，不全局缓存，不强制build未reachable handler的fallback。没有新public图/调试API。

- [x] **1.5 CompiledSpell当前Action局部恢复。** 添加包内map字段，初始化空只读map；Compiler发布前用只读副本替换。内部`static final class CatchHandler`只含final `Action handler`、`Action fallback`，不得存mutable每session result。将以下catch嵌入现有Action execute/结果保存try与current-finally之间：

```java
} catch (SpellRuntimeException error) {
    CatchHandler handler = errorHandlers.get(action);
    if (handler == null) throw error;
    Class<?> type = action.behavior.evaluationType();
    if (type != null && type != Void.class) {
        Action fallback = handler.fallback;
        context.results[action.x][action.y] = context.results[fallback.x][fallback.y];
    }
} finally {
    context.current = null;
}
```

其他现有while/stop/delay/finish/owner约束保留。不要catch RuntimeException为handled，不调用context.parameter、不改current为handler、不重执行target或fallback；新异常从catch体向外传播，不递归恢复。context.owner与map同图，public cspell重赋不能改恢复owner。

- [x] **1.6 完成两个普通@Test的实际oracle。** 第一方法用真实component核ERROR_HANDLER/Void/两个Any必选非constant参数顺序、reachable complexity1（直接调用metadata以隔离组件增量；另用真实编译确认只计选中handler一次）。所有图经`SpellDocumentCodec.read(SpellDocumentCodec.write(doc))`后真实编译。类内builder沿原NBT；示意完全定义如下，不扩SpellFixtures：

```java
private static PieceDocument piece(String id, Object... parameters) {
    NBTTagCompound data = new NBTTagCompound();
    data.setString("key", id.contains(":") ? id : "psi:" + id);
    NBTTagCompound params = new NBTTagCompound();
    for (int i = 0; i < parameters.length; i += 2)
        params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
    data.setTag("params", params);
    return new PieceDocument(data);
}
private static PieceDocument number(String text) {
    NBTTagCompound data = piece("constant_number").data();
    data.setString("constantValue", text);
    return new PieceDocument(data);
}
private static CompiledSpell compile(PieceRegistry registry, SpellDocument doc) {
    return new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
}
```

Side序号沿既有OFF0/TOP1/BOTTOM2/LEFT3/RIGHT4。普通基本catch图明确为：debug(0,2) targetRIGHT；divide(1,2) number1TOP/number2BOTTOM/number3OFF；number1(1,1)、number0(1,3)；catch(2,2) targetLEFT/fallbackRIGHT；number7(3,2)。number长度≤5。断言表只按这些区别点，不扩方向矩阵：

| 图/修改 | 唯一有意义的oracle |
| --- | --- |
| 基本图移除debug，catch保持targetLEFT而fallback改OFF | notricks(-1,-1)，先于坏fallback校验；catch不成为入口 |
| 上图catch target OFF、fallback OFF | unsetparam(2,2)先于notricks |
| 有debug、fallback改为真实vector_construct | invalidparam(2,2)，先于该vector的未设参数 |
| 基本图(1,2)改focal_point(Entity)、(3,2)改caster(Player)，原debug仍读取(1,2) | 接受；调换两者则invalidparam在handler，证明assignable方向 |
| debug(0,2)→inverse(1,2)，inverse targetTOP→number0(1,1)；catch(2,2) targetLEFT/fallbackBOTTOM→absolute(2,3) targetLEFT→connector(1,3) targetTOP→inverse | loop(1,2)，handled-target限制传到fallback的深层依赖 |
| inverse(3,3) targetBOTTOM→0(3,4)；debug(3,2) targetBOTTOM；左catch(2,3) targetRIGHT/fallbackTOP→7(2,2)；右catch(4,3) targetLEFT/fallbackOFF | 左较小x胜出、输出7；右loser坏fallback不验证，complexity只inverse1+catch1 |

第二方法`actionRecoveryPreservesRawValuesAndFailureOwnership`按短顺序：

1. 基本图真实divide报错由catch变7，debug输出一次7.0，target result7D；同compiled再开session得到不同context且同样7D，并用包内`assertNotSame(first.results, second.results)`确认raw格不共享；不能只比较重新编译的同NBT。Action栈中target仅一次，成功继续而不重试故障源。
2. 基本图改outer(1,2)=absolute targetTOP→inverse(1,1) targetTOP→0(1,0)，catch只挂outer：原dividebyzero退出，无7输出，证明只认当前throwing Action。
3. 基本图fallback数字NaN。包内`begin(SpellCastContext.EMPTY,output::add)`取得同session，再`assertThrows(SpellRuntimeException.class,()->compiled.resume(execution))`：失败target result已是NaN，但后续Debug读取报psi.spellerror.nan；当前Debug没有handler，不可用旧target的catch再接住。清remaining/terminal由原外层处理。
4. fallback替换类内一个声明Double且execute返回null的最小测试behavior：真实catch+divide后Debug输出null，失败target raw result为null。它只造合法typed-null，不伪造catch实现。
5. target替换类内Double且execute抛同一个IllegalStateException实例的最小观察behavior；真实handler仍挂它，assertSame原异常退出、不转成SpellRuntimeException、不输出fallback。
6. Void路径：debug(0,2) targetTOP→NaN(0,1)；catch(1,2) targetLEFT/fallbackRIGHT→trick_evaluate(2,2) targetBOTTOM→NaN(2,3)；后debug(0,4) targetRIGHT→9(1,4)。目标与fallback声明Void兼容；只输出9.0，handler不为Void写replacement格。该Evaluate属于前置63真实组件，不新增生产替代件。

不得新增普通第三方法；不做Infinity同型、额外统计/方向/坏值组合，不为原numeric或Flow补回归矩阵。

- [x] **1.7 唯一Legacy@Test：一次真实bootstrap、一个paidCatch业务helper。** `registeredEndTicksUseOriginalCatchOwnerWithoutRepayment`parent入口先assertNotNull真实ID，然后沿固定对象LegacyWrapperDelayTest的URL/code-source、JUnit exclusions、official EventSubscriptionTransformer、Launch恢复样板建一次fresh loader；只File跨loader。child恰一次`LegacyForgeFixtureRuntime.run("environment",directory)`、一次`new Psi().preInit(...)`，只调用`paidCatch(directory)`；不再调用第二scenario/environment/preInit。

业务图精确照design的14格带宽5图：pre-debug(0,1)→old energy(1,1)，connector(2,1)LEFT、(2,2)/(2,3)TOP；Delay(0,2)RIGHT→1(1,2)；divide分子1(1,3)；saved-debug(0,4)RIGHT→divide(1,4) TOP/BOTTOM；catch(2,4)LEFT/TOP；new-debug(3,4)RIGHT→fresh energy(4,4)；分母0(1,5)。全部真实codec+BasicCompiler，不假Action或反射queue。

一个真实LegacyEnergyServerFixture.player；attach Psi data、basic铁assembly/core/socket CAD、真实spell bullet、socket slot1、真实transport及本类public listener。Pre设置cost125/cooldown40/sound0并计数，Post保存context并计数。初始1000 cast后875；实际付款packet payload按前阶段格式断1/1000/875/40/false/无剩余字节并finally release；chat875.0后channel空。确认Pre/Post各1，真实player energy改800；只直接赋`events.context.cspell`为另一个无handler真实compiled图（例如debug9图），不能调用setter。

```java
FMLCommonHandler.instance().bus().post(new TickEvent.ServerTickEvent(TickEvent.Phase.START));
// assert channel empty
FMLCommonHandler.instance().bus().post(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
// chat 875.0, then 800.0; channel empty; no second payment or translated error
```

随后再END与同context.safeExecute均无输出/付款，Pre/Post仍1/1、energy800、waiting=false（若需仅用原allowed定点waiting反射，不反射队列）。这证明原owner handler/raw格跨真实END，且catch继续执行但不重付、不重发事件。保留一行实际可审核`ERROR_CATCH_PAID payment=1000->875 START=[] END=[saved:875,fresh:800] pre/post=1/1`证据，不把println当断言。

finally沿已有模式：clear延时会话、恢复isRemote=false、unregister本地listener、排空释放channel所有FMLProxyPacket/ByteBuf、finish后再drain、RegionFileCache清引用、fixture.cleanup；child最外clear兜底，parent close loader并恢复Launch静态字段/context loader。私有loader/packet/chat/cleanup小utility允许，不能伪装第二业务helper或共享fixture扩展。现有fixture若失败，保留诊断交root，不改build/heap/native，不降级fake resume。

- [x] **1.8 一次聚焦GREEN与7路径交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.ErrorCatchTest' --tests 'vazkii.psi.common.legacy.player.LegacyErrorCatchTest'
git diff --check
```

真实XML应普通≤2、Legacy恰1且全通过，但必须读取XML、记录实际tests/failures/errors/skipped。核source/GREEN7文件hash、原告警、真实付款与END断言证据、Spotless范围；不跑旧套件、不打包。建议commit `feat: port source error catcher with action-local recovery`，仅显式stage本Task7路径。root独立审固定增量、完整语义和证据后再派Task2。此时未来common64、目录仍63，不能整阶段收口。

## Task2：单目录、两语、原PNG与两个直接旧测试

恰 **6文件**：

1. 修改 `src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java`。
2. 修改 `src/main/resources/assets/psi/lang/en_US.lang`。
3. 修改 `src/main/resources/assets/psi/lang/zh_CN.lang`。
4. 创建 `src/main/resources/assets/psi/textures/spell/error_catch.png`。
5. 修改 `src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java`。
6. 修改 `src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java`。

Task1审查通过commit为BASE；原Panel生产已由前阶段接source sortingName，本Task不再修改它，不增Panel方法或新目录测试类。

- [x] **2.1 只加一个Catalog方法得到缺目录RED。** 方法名`errorCatcherExposesActualBehaviorAndSourceResources`；第一条实际`assertNotNull(ProgrammerPieceCatalog.create().byId("psi:error_catch"))`。暂不改旧63计数/66choice，暂不加Catalog生产条目或图文。唯一RED：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.errorCatcherExposesActualBehaviorAndSourceResources'
```

读真实assertion failure与XML并保存，不以总数、编译错误冒充缺目录RED；不跑Panel额外RED。

- [x] **2.2 实际目录和source原图文。** Catalog新增BROWN常量0x664000（若前置已存在则复用），只加`add(entries, registry, "error_catch", "void", BROWN, GRAY)`。真实两参数Any/required/nonconstant、Void、ERROR_HANDLER、两个IN箭头，default OFF、不写constantValue、numberInput=false，sortingName按前阶段默认translate(nameKey)即可。

```powershell
Copy-Item -LiteralPath 'E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/error_catch.png' -Destination 'E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/error_catch.png'
Get-FileHash -Algorithm SHA256 -LiteralPath 'E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/error_catch.png','E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/error_catch.png'
```

均应`b7ecd16c303c63363ad906ae53ee183964d1a89497c6d9cc358b9e2dba40037e`；保留原字节不重编码。每语只追加下三键，保存source JSON hash/六值逐字对照与前63旧语言行hash，无重复key：

```properties
# en_US.lang
psi.spellpiece.error_catch=Error catcher
psi.spellpiece.error_catch.desc=Replaces errors with another value
psi.spellparam.fallback=Fallback
```

```properties
# zh_CN.lang
psi.spellpiece.error_catch=错误捕获符
psi.spellpiece.error_catch.desc=用指定值替换错误
psi.spellparam.fallback=后退
```

- [x] **2.3 最小目录测试与分页更新。** 新Catalog方法只核本ID及PNG/source三键双语，沿旧resource/language utility，不扩全目录快照。真实Entry造catch/defaultOFF，withParameter接前述divide1/0+fallback7图，经codec/compiler执行出7；不复制Task1 Legacy/全部handler语义。旧Catalog方法总数63→64，其余NBT/extension/key-priority职责保留。

旧Panel方法仅受影响常数：choices66→67，25/25/16→25/25/17；第二页首operator_min→operator_max，第三页首operator_vector_normalize→operator_vector_negate；第三页debug12→13、delay13→14、die14→15、evaluate15→16；末evaluate→首negate→末evaluate回绕。前六仍四connector/cross/suppressor，e6、number7、pi8、tau9、wrapper10；catch全局11，不用旧预检catch10/suppressor11/number5。numeric2.5独立choice仍index0，空查询number默认0仍get(7)。保留原numeric-only全页搜索、sum存在/vector_sum排除、freshNBT/default/reset与debug/delay选择，不加Panel方法或全67快照。

- [x] **2.4 两个直接旧类唯一GREEN与6路径交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
git diff --check
```

不运行Task1或其他旧类。对照root交接的前置真实XML，本Task只多一个Catalog方法；读取新的XML实际计数，前置已实际5，本阶段预计6仍须以新XML为准。保留6文件hash、RED/GREEN/XML/log/exit、原告警、图文旧行比对及Spotless范围。建议commit `feat: expose source error catcher in the Programmer`，只显式stage6路径，交root独立审固定增量；成功同源码不重跑。

## Root唯一末包、静态审计与正式记录

- [x] 确认两任务固定commit/allowed7+6/审查与GREEN源码hash完全对应，源码未变不重跑成功测试。只允许root末次打包一次：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

- [x] 保存完整log/exit、JAR副本/hash；ZIP/class静态审计Compiler/CompiledSpell/new PieceErrorCatcher/new ErrorHandlingSpellPieces与nested类发行major52，无测试类；common无新增客户端符号；前阶段Wrapper/Delay/handler、numeric/Gamma/Flow/Modifier、所有63旧目录/图文/TESR条目保留。PNG source/live/JAR三方hash一致、六语言原值逐字匹配source、旧63语言行保留。
- [x] root据实际产物更新validation/review/ledger进度为64/173common、目录64/choices67，注明真实ordinary/Legacy/目录XML及来源图文证据；不能因静态类存在替代真实END一付款证据。实机游戏/持续服务器/GL/字体/Angelica联调及die客户端prediction仍开放，64不是全端或整模组完成。

## 计划自检结论

设计每个关键需求分别落在1.3声明组件、1.4预扫描/局部build/类型/DFS/竞争、1.5当前Action/raw/owner、1.6普通边界、1.7真实END付款、2.2原图双语、2.3未来67分页。没有新增rawParameter/可变参数/共享fixture/框架；Task1恰7、Task2恰6。Task1完整BASE及prepared实际XML按派发账本锁定；只有获root派发的任务才可实施，后续实际RED/GREEN和最终JAR均须独立取证。

## 实际收口记录

全部任务与整体审查通过C0/I0/M0/⚠️0。真实production HEAD5863fe0adbc810558a21a1c946ae3d6eb2e2cbc9；唯一reobfJar exit0/in10s。首个MR静态检查误把本mod的Java21变体冻结；原脚本/失败/guard保留，最窄ignored工具修正后同JAR完整只读审计exit0，无重建/同源码测试重跑。实际146base major52、121common/API/entry、91MR major65、79resources，13GREEN/16source/7408protected核验；九个distinct方法全0。产物SHA与边界见docs/error-catch-validation.md。
