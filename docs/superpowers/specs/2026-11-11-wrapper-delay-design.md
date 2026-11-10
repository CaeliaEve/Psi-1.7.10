# 编译常量、Wrapper 与真实 Delay 设计

2026-11-11。沿用已批准的完整移植、Angelica必需依赖和持续实施授权。数值阶段已在`de2ac81`关闭，最终产物及独立审查已验证。本阶段以前一阶段57个真实行为为基础，新增 `psi:constant_wrapper`、`psi:trick_delay` 两项，最终59/173。两项目录、原图、双语文本属于这两项行为，不另计数。

来源依据：`.superpowers/sdd/2026-11-11-wrapper-delay/prepared/compile-constants-preflight.md`，含精确源路径/行及23个源码SHA-256；同目录`plan-audit.md`与`root-decisions.md`记录起飞前审计和裁定。来源根 `E:/codex/Psi-master/Xplat/src` 只读；目标根 `E:/codex/Psi-1.7.10`。这些准备只定点复核源码，没有运行本阶段Gradle/Java/游戏。旧预检末尾的广泛回归建议由本规格的严格聚焦验证取代。

## 三项顺序交付与完成门限

1. 编译Evaluation、number/Pi/E/Tau四个真常量的evaluate、完整wrapper。
2. 每次施法会话、Delay metadata/执行、真实FML服务端END续执行及停服清理。
3. 两组件实际目录、两张来源PNG、两语必要键与直接受影响目录断言。

每项由新的gpt-6.1-sol/high实现者顺序执行；全阶段只有一个生产实现者、一个Gradle执行者。Task1不能以clamp完成wrapper，Task2不能以手动resume或delay字段完成Delay。正式计划为`docs/superpowers/plans/2026-11-11-wrapper-delay.md`。

## 最小编译接口：兼容现有行为

目标 `src/main/java/vazkii/psi/common/spell/PieceBehavior.java` 保留现有抽象 `addToMetadata(PieceDocument, SpellMetadata)` 与 `execute(PieceDocument, Execution)`，增加默认重载：

```java
default Object evaluate(PieceDocument piece, Evaluation evaluation) {
    return null;
}

default void addToMetadata(PieceDocument piece, SpellMetadata metadata, Evaluation evaluation) {
    addToMetadata(piece, metadata);
}

interface Evaluation {
    Object parameter(String name);
    Object withReentryFallback(Object fallback, java.util.function.Supplier<Object> body);
    SpellCompilationException error(String fullKey);
}
```

Evaluation只存在于单次compile，绑定当前Action。`parameter`按当前behavior的参数名找到真实SpellParameter，从已复制的compiled.source/grid读取方向，沿真实PieceRedirector解析终点，检查parameter.canAccept后调用终点evaluate。OFF、空、越界、类型/kind不接受→null；redirect异常传播。它不读取runtime结果、不获得cast/world/debug能力、不调用execute，不伪造Execution。未知参数名应视为实现错误，抛IllegalArgumentException，不能静默接受拼错键。

在SpellCompiler中使用私有小类实现Evaluation，单次compile共享一个`Set<CompiledSpell.Action>`作为重入范围；键为格点Action而非共享behavior。`withReentryFallback`尝试加入当前Action：已存在立即返fallback；否则执行body并finally移除。只有wrapper明确调用此方法，不能把普通图环或redirect环统一回退0。无需结果缓存或自动折叠operator，非constant行为默认evaluate=null。

`build`首次到达Action时仍先metadata，再校验/绑定参数、递归依赖，保持现有移栈及每Action一次metadata。改为调用三参metadata重载。redirector正式遍历也调用三参metadata重载，仍校验所有参数方向一次。

现有私有`resolveRedirects(compiled,x,y,side,Set<Action> redirections)`可保留形状：`redirections==null`明确表示仅路由，不记metadata/不校验其他频道；非null执行现有walker效果。编译Evaluation使用null，正常build传真实set。这里不造fake walker/假参数目标，也不在metadata求值时提前填action.parameters。若实现者改成两个私有重载也可，但两者必须共用真实路径与同一redirect环判定。

## 四个常量与Wrapper

`BasicSpellPieces.ConstantNumber`把现有execute内文本解析提为私有纯函数，evaluate与execute共用：空或长度>5→0D，parse异常→0D，其余Double.parseDouble；不写回用户NBT。`NumberSpellPieces.Constant`新增evaluate返回已有final double值，execute共用该纯值，正好覆盖Pi/E/Tau，不改24个operator。

新增 `src/main/java/vazkii/psi/common/spell/base/ConstantSpellPieces.java`，只注册wrapper；由BasicSpellPieces.registry新增一次调用。参数顺序：

| 完整名 | 类型 | 可OFF | requiresConstant | 目录颜色 |
| --- | --- | --- | --- | --- |
| psi.spellparam.target | Number.class | false | false | RED 0xD22A2A |
| psi.spellparam.constant | Number.class | false | true | GREEN 0x3ED22A |

wrapper kind=CONSTANT，evaluationType=Double.class，metadata complexity+1。evaluate为`evaluation.withReentryFallback(0D, () -> evaluation.parameter(CONSTANT))`，只走constant边；不读target。

execute严格先通过现有runtime.parameter读取target，再读取constant。m>0→`min(m,abs(v))`；m<0→`max(m,-abs(v))`；否则0D。即使m==0仍先读取target；NaN/Infinity仍由既有runtime读取报nan，不能为0上界短路跳过target。compile值与runtime输出允许不同，嵌套wrapper的runtime constant值也可能不同于其compile值。

来源wrapper的evaluating字段异常退出未finally复位；本地会话guard的finally清理是明确的健壮性选择，不声称复制该源实例残留问题。

## 错误优先级与门限

源`SpellPiece.getParamEvaluation`不预先抛结构异常，返回null让metadata消费者决定。保持：

| 场景 | 首个错误 |
| --- | --- |
| Delay.time OFF、缺失、接非constant Number operator | psi.spellerror.nonpositiveinteger，Delay坐标 |
| Delay.time Pi、0、负数、小数、NaN、Infinity | 同上 |
| wrapper.constant成环，经Delay请求evaluate得到0 | 同上，先于依赖DFS环 |
| 同一个wrapper环仅被debug引用 | psi.spellerror.loop，依赖节点坐标 |
| metadata路由遇redirect环 | psi.spellerror.loop，无坐标 |
| 有效metadata后，普通必选OFF/同侧/类型错 | 现有unsetparam/samesideparams/invalidparam与坐标 |

requiresConstant仍由现有SpellParameter.canAccept判断终点CONSTANT kind和类型；不把sum(1,2)自动折叠为可接受常量。编译期没有统一finite gate，Delay依自己的正整数条件拒绝NaN/Infinity，runtime仍在参数读取时拒绝非有限数。

## Delay与每次施法会话

新增 `src/main/java/vazkii/psi/common/spell/base/FlowControlSpellPieces.java`，只注册Delay，由BasicSpellPieces.registry新增一次调用。time：Number.class、必选、requiresConstant=true；kind=TRICK、Void.class，目录BLUE 0x2A55D2。

三参addToMetadata先complexity+1，读`Double timeVal=(Double)evaluation.parameter(TIME)`；`timeVal==null || timeVal<=0 || timeVal!=timeVal.intValue()`抛nonpositiveinteger+当前piece坐标；potency+=timeVal.intValue()，projection/cost均不增加。PieceDocument本身没有坐标，Evaluation需要提供消费者坐标错误能力，见下面接口补足。旧二参metadata只加静态complexity，不可被编译器绕过新重载来编译Delay；正式入口必须使用三参重载。

为避免把坐标塞入PieceDocument/NBT，前述Evaluation.error由绑定当前Action的实现构造`new SpellCompilationException(fullKey,x,y)`；无需公开整个Action或坐标图。Task1先一次性加入上述三个Evaluation方法，Task2直接消费，不再改编译契约。测试用metadata消费者同样使用此真实错误入口。

Execution新增兼容默认方法：

```java
default void delay(int ticks) {
    throw new UnsupportedOperationException("This execution cannot delay");
}
```

真实SpellExecutionContext必须覆盖并记录原始int值；默认不是no-op，防止其他旧实现默默吞Delay。Delay.execute读取实际time.intValue后调用execution.delay，返回null。不得运行时重新要求正整数或强制min1：wrapper(2.9,5)编译potency5、运行延时2；wrapper(0.9,5)实际0，同次继续。

SpellExecutionContext保持原public result/stopped API，新增final owner与remaining deque、delayTicks、terminal标志。构造器可改为包内`SpellExecutionContext(CompiledSpell owner, SpellCastContext cast, Consumer<String> debug)`，把compiled.actions复制一次。结果/current/stop均属于该会话，CompiledSpell只持可复用只读图。

CompiledSpell保留两个现有public execute签名，开始新会话并执行首段。增加包内：

```java
SpellExecutionContext begin(SpellCastContext cast, Consumer<String> debug);
void resume(SpellExecutionContext context);
```

begin只创建并返回会话，供SpellContext**在首段执行前持有它**，避免首段抛异常而无法清理。execute内部begin后resume，保留旧“一调用新施法”的行为。resume只消费owner相同的会话，已terminal或delay>0时直接返回，不能被重复safeExecute跳过等待；随后pop→execute→保存结果→finally清current，接着先stopped，再delay>0。stop清remaining/delay并终结；delay>0暂停即使已无remaining；正常空栈终结。恢复先由tick清delay到0，不能在resume内自行倒计时。RuntimeException终结当前会话/清remaining并重抛，旧context的错误回显路径继续处理。

SpellContext新增私有execution；首次safeExecute用cspell.begin记录会话再resume；后续只用execution.owner恢复，不再创建结果网格或remaining。setter setSpell/setCompiledSpell取消旧排队会话再清execution；不将可变cspell重新解释为旧会话的owner；已有会话的错误抑制也依据其owner.metadata。停止/完成/失败均移除排队引用；终结后的同一个SpellContext.safeExecute不重新施法，新的cast由既有LegacySpellCasting创建新的SpellContext。这与源context.actions只在null时克隆相符。

## 真实FML接线

新增 `src/main/java/vazkii/psi/common/spell/DelayedSpellHandler.java`，建议API：

```java
public static void register();
static void schedule(SpellContext context);
static void remove(SpellContext context);
public static void clear();
@SubscribeEvent
public void tick(TickEvent.ServerTickEvent event);
```

singleton在FMLCommonHandler.instance().bus()注册且幂等。LinkedHashSet保存真实SpellContext，服务端才schedule；START直接返回，END遍历快照，已terminal/stopped或不再waiting的条目先移除跳过，其余每会话减一次，<=0先remove、置0再safeExecute。恢复后第二个Delay可重新入队，本次快照不重复减。SpellContext提供同包窄`boolean advanceDelay()`/`boolean waiting()`及取消方法，handler不反射字段；不要将调度注入所有pieces。clear取消仍排队的会话后清set。

在Psi.preInit注册，在Psi.serverStopped清理。不要复用每玩家PlayerTick，避免在线人数改变延时。给定来源Xplat未包含DelayedSpellHandler.tick加载器调用点，因此旧版END是按项目现有ServerTick模式选择，不声称与未知现代加载器phase完全一致。没有登录恢复、存档continuation、断线重放或客户端预测扩展。

延时续执行只走SpellContext安全执行，不重走LegacySpellCasting.cast；CAD准入、扣费、PreSpellCastEvent和SpellCastEvent都只发生首次。恢复保留前段结果；后段selector恢复时才读取真实caster/focalPoint，不能预执行整个图。真实既有ItemSpellBullet.castSpell→safeExecute接线保持。

## 两项实际目录图文

Task3在已完成的57项Catalog上仅增加：

```java
add(entries, registry, "constant_wrapper", "double", RED, GREEN);
add(entries, registry, "trick_delay", "void", BLUE);
```

两者numberInput=false，不写constantValue。新默认参数OFF及参数编辑继续由既有Entry/behavior消费；不改Panel生产、GuiProgrammer、布局、GL或TESR。

按源JSON逐字追加两语各7键（4个piece名称/desc、constant/time、nonpositiveinteger），已冻结的57项语言不改：

| key | en_US | zh_CN |
| --- | --- | --- |
| psi.spellpiece.constant_wrapper | Constant: Wrapper | 常量:封装 |
| psi.spellpiece.constant_wrapper.desc | A wrapper for a constant for stat calculation | 将一个变量封装为常量以用于属性计算 |
| psi.spellpiece.trick_delay | Trick: Sleep | 启动式:休眠 |
| psi.spellpiece.trick_delay.desc | Delays the spell for the amount of ticks passed in | 延迟术式指定tick时间 |
| psi.spellparam.constant | Constant | 常量 |
| psi.spellparam.time | Time | 时间 |
| psi.spellerror.nonpositiveinteger | A Number Parameter that needs to be a positive integer isn't | 指定的参数必须是一个正整数 |

来源`Xplat/src/main/resources/assets/psi/lang/en_us.json` SHA256 `c2f0b728c88323de900edbc882142bf761cf473bf7fa8881512c84cc8ea000e6`；zh_cn.json `55a25f61d7066f526fa56edade6192230f5412299cd95a4909f6ae3a50f4c0cc`。

两PNG从相同assets/psi/textures/spell前缀原字节复制：

- constant_wrapper.png：`cc4ddfc757cb87ead34d19d65f6f153aa9df7d24727440ba51c519188b646ac3`
- trick_delay.png：`9484a1f43b8ad12737637d0f6dfd1227b6a5a58bf4576f877c86b126fdfbc5a8`

59项catalog→62choices，25/25/12三页。以key原样翻译的既有Panel场景：首6仍connector四次/e/number，number仍index5；第二页首operator_modulus，第三页首operator_vector_rotate，debug在第三页index10，新delay在index11末项。仅据冻结57集合加两个ID排序推导，不依据数字Task2中的未稳定文件。两项图文真实可选且实际执行后才记录59；正式docs由root最后更新。

## 聚焦验证与测试入口裁定

Task1只新增 `common/spell/CompileConstantsTest.java`，最多3个@Test；Task2只新增 `common/legacy/player/LegacyWrapperDelayTest.java`，仅1个@Test，同文件嵌套runtime/listener并顺序执行A/B/C私有场景；Task3不新增测试类，只更新两个直接受目录数量影响的既有CatalogTest/PanelTest，并只跑两类GREEN。不扩共享SpellFixtures或LegacyForgeFixtureRuntime/Launcher，不跑Compiler/Vector/Context/Number等广泛回归，不将通过同源码反复重跑。

Task1真实NBT/codec/compiler中的私有测试metadata消费者仅用来观察新Evaluation，不计行为。Task2必须实际发FML START/END事件，经注册handler、真实server player/CAD/bullet/payment/Forge cast事件链；直接调用resume只作补充，不能替代。

现有build.gradle.kts已将`**/Legacy*.java`编为Java8 fixture，root批准一个新LegacyWrapperDelayTest文件内的私有LaunchClassLoader入口和public嵌套Runtime；入口沿现有launcher的classpath/transformer/restore普通模式，所有新代码使用Java8语法/API，不带damage/native分支。child只调用一次现有`LegacyForgeFixtureRuntime.run("environment", directory)`和preInit，再复用`LegacyEnergyServerFixture.player`和`LegacyEnergyNetworkScenarios.transport`顺序运行A/B/C。不加scenario到共享dispatcher，不复制world/server/player模型、不启动线程/端口/游戏。每个场景finally清队列/listener/transport/world引用后再创建下一个player；同场景独立cast复用同player，不同时构造两个server。只保留此类所需的加载样板，不抽新框架。

Task1以共用behavior的嵌套wrapper证明guard按格点隔离；以同一compile内捕获一次求值错误后再次求值同一wrapper证明finally清理，不能仅用下次compile新set的结果。Task2一个测试只bootstrap一次，避免按类fork隔离下重复FML/Log4j初始化的驻留风险；同compiled的两次真实cast、暂停时重复safeExecute以及前段结果保留直接在已有场景序列检查，不扩成矩阵。

实机游戏验收本阶段不运行；真实fixture事件链通过仍不代表实际网络服务器持续运行、编辑器字体/Angelica渲染已验收。其余世界效果、memory锁、break_loop继续后续。root只在末尾一次reobfJar并做静态产物验证；不改build/依赖/锁/verification/heap/fork/nativehooks，不删证据/缓存/.mixin.out，不push/merge/release。
