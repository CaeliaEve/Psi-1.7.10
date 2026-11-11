# CAD 向量记忆两组件设计

2026-11-11，Asia/Hong_Kong。正式设计；root已全文接受独立设计/计划审计C0/I0/M0。完整Psi110→Forge1.7.10、路线A、Angelica必需与持续实施授权保持，不重复请求批准。

已按正式BASE `ac4b6538a7b9debdc6906752dc7a4f675d70f620` 实施并收口：
Task1 `f8c2698`、Task2/实际artifact HEAD `62fc1e8`。两任务及整批独立
审查无新增C/I/M，保留既有M1；实际10个聚焦方法全0。唯一末包及静态检查通过，
真实common66/173、目录66/choices69。详见[memory validation](../../memory-validation.md)。
下列基线与目标保留原设计时点，不替代实际验证记录。

## 基线与前置

目标根 `E:/codex/Psi-1.7.10`，只读来源 `E:/codex/Psi-master/Xplat/src`。前期静态准备读取45b941b对象；正式实施以包含本设计/计划的完整commit为BASE，由root写入本计划账本后捕获，不以旧准备对象代替。

error_catch已由收口文档 `1def67fca12d679c34399fed39d68b98773d596a` 整体关闭，实际production/artifact HEAD为`5863fe0adbc810558a21a1c946ae3d6eb2e2cbc9`。实际common64/173、Catalog64/choices67；最后目录XML为Catalog4/Panel2且全部0。唯一末包146Java8基础类/91Java21变体/79匹配资源，JAR SHA256 `C5A203EAC90A04B855270224E05E5CB444D9CB036A5AE637AD7C56D3640F1FD9`。原artifact JSON保留真实5863fe0身份，不改写为docsBASE。root交接这些实际XML与四份GREEN原bytes、固定接口后才派发。该前置不重跑成功测试。

本批目标为common64→66/173、entries64→66、choices67→69；是本批交付门限，尚非结果。未来BASE/API/XML若与交接不符，先定向重核。

## 选择与最窄边界

采用 A：独立 `MemorySpellPieces` 两项真实 behavior，`PieceBehavior.Execution` 只增加两个 int 槽锁方法，由 `SpellExecutionContext` 的每 session 集合实现。真实内存仍由唯一 inventory CAD 的 `ItemCAD`→`LegacyCADData` 读写；不给 Execution 增加内存 map、不暴露 general customData、不改 ICAD/存储/NBT格式。

B 是暴露 string→Object customData：可模拟 source 扩展面，但本批只需要槽锁，会引入无必要的类型/生命周期污染。C 是把锁放在 SpellCastContext、compiled/behavior，或向下转型 Execution：前者会让同一 invocation 输入的不同 cast 共锁，后者破坏现有边界。均不采用。

Task1 恰7文件：PieceBehavior、SpellExecutionContext、SpellRuntimeException、新 MemorySpellPieces、BasicSpellPieces 仅注册一次、新普通 MemorySpellPiecesTest、新 LegacyMemorySpellPiecesTest。Task2 恰7文件：Catalog、两 lang、两原PNG、两个直接旧目录测试。Task1不碰Compiler/CompiledSpell/SpellContext/DelayedSpellHandler/已交付catch；Task2不碰Panel生产。CAD、PsiAPI、共享fixture、build/依赖、其他已交付behavior均不改。

## 精确来源组件契约

source `main/java/vazkii/psi/common/lib/LibPieceNames.java:32,174` 与 `common/spell/base/ModSpellPieces.java:47-52` 注册仅这两个ID，不发明 select_memory/write_memory 别名：

| ID | kind / 返回类型 | 参数顺序、类型、颜色、约束 | reachable metadata 增量 |
| --- | --- | --- | --- |
| `psi:selector_saved_vector` | SELECTOR / Vector3.class | `psi.spellparam.number`，Number.class，BLUE `0x2A55D2`，不可OFF、requiresConstant=true、IN箭头 | complexity+1；potency+`number.intValue()*6`；cost/projection+0 |
| `psi:trick_save_vector` | TRICK / Void.class | number同上；随后 `psi.spellparam.target`，Vector3.class，RED `0xD22A2A`，不可OFF、requiresConstant=false、IN箭头 | complexity+1；potency+`number.intValue()*8`；cost/projection+0 |

两者 compile-time `evaluate()` 沿默认 null。三参 metadata先加complexity1，再取 `Double value=(Double)evaluation.parameter(NUMBER)`；`value==null || value<=0 || value!=value.intValue()` 抛 `evaluation.error("psi.spellerror.nonpositiveinteger")`，坐标归本组件；通过后才加potency。参数常量性沿现有 `SpellParameter.canAccept`。Save构造显示label2不代表实际complexity2；source覆盖父metadata且不调PieceTrick父实现，所以不能加projection1。保留Java `intValue()*6/8` 与目标现有metadata策略，不借本批新建安全乘法/数值框架。

## 槽锁接口、归属与执行次序

精确新 API：

```java
// PieceBehavior.Execution
default boolean isMemorySlotLocked(int memorySlot) {
    throw new UnsupportedOperationException("This execution cannot query memory slot locks");
}
default void lockMemorySlot(int memorySlot) {
    throw new UnsupportedOperationException("This execution cannot lock memory slots");
}
```

`SpellExecutionContext` 私有 `final Set<Integer> lockedMemorySlots=new HashSet<>()`；两个override分别contains/add。不在锁接口验证CAD范围，不清除delay间的锁，不把集合挂到可复用cast/compiled/behavior。每次begin的构造器独立创建集合，同一个SpellCastContext与CompiledSpell可复用。`finish()`不需要清锁：terminal session不再执行，保留它便于实际状态取证；新会话天然空集合。默认明确抛UOE，沿delay已有缺能力模式，不能默认false/no-op使第三方Execution静默失去锁合同。

增加 `SpellRuntimeException.LOCKED_MEMORY="psi.spellerror.lockedmemory"`；复用NO_CAD/MEMORY_OUT_OF_BOUNDS。

运行顺序严格为：

1. reader先 `((Number)execution.parameter(NUMBER)).intValue()`，减1得零基槽；查锁，有锁抛LOCKED_MEMORY；再 `PsiAPI.getPlayerCAD(execution.castContext().caster())`，null报NO_CAD；最后真实`((ICAD)cad.getItem()).getStoredVector(cad,slot)`，由CAD报范围错误或返回副本。
2. writer先取number的doubleValue并box成Number，**然后取target Vector3**，再用这个Number.intValue()-1；已锁静默return null；随后唯一CAD/NO_CAD；真实setStoredVector；**成功返回后才lockMemorySlot**；return null。不能在锁检查前查CAD/范围，也不能锁后才读target。
3. `SpellExecutionContext.parameter` 现有所有Number有限性检查仍在。普通编译已要求正整数常量；运行不追加正整数关卡，不用round/floor替代intValue，不跳过已锁writer的参数读取。直接API/Wrapper的运行数值与编译常量可不同，仍按来源截断和顺序。

CAD选择复用PsiAPI全inventory唯一ICAD、原ItemStack身份；0把/多把/null caster均无可用CAD，stackSize<=0不算。ItemCAD先按SAVED_VECTORS检查零基`[0,size)`，-1容量转255，再走LegacyCADData。未存合法槽返回新zero；NBT为`storedVector`+零基槽compound `{x,y,z}`。输入与读出Vector3都不暴露存储引用。结果格缓存与NBT、锁三者不同：绝不能再次读取已经缓存的同一reader格，冒充“写后读”。

## 与delay、owner和已交付 catch相容

现有CompiledSpell.begin创建session，resume沿同一session；锁跨Delay/真实registered END保留。SpellContext.safeExecute沿`execution.owner`续跑，即使public cspell直接重赋别图，槽锁与remaining/results同归原session；setSpell/setCompiledSpell依法取消旧会话，不在本批改变。

已交付 error_catch只恢复当前Action的SpellRuntimeException并保留会话；lockedmemory/nocad/bounds自然可被其真实目标handler处理。catch不重试reader/writer、不清槽锁；setStoredVector失败前无锁，成功写后锁不因未来另Action错误撤销。UOE不属于SpellRuntimeException，应沿既有unchecked终结策略传播。本批不改已交付owner map或raw fallback机制，也不增加一轮catch回归。

## 最少测试及真实caster可行性

固定快照 `SpellCastContextTest` 全用null caster；`SpellFixtures`只是文档/behavior/编译辅助。真实 `LegacyPlayerFixture` 和 `LegacyEnergyServerFixture` 都是legacy.player包私有；前者构造World/EntityPlayer，后者构造真实MinecraftServer/WorldServer/EntityPlayerMP，均不是普通spell包可直接使用的免bootstrap入口。`LegacyForgeFixtureRuntime.run("environment",...)`才建立原生Bootstrap/FML环境。故不在普通测试虚构`realCaster()`、复制fixture、Unsafe/mock player或假Execution。

普通新类最多2个@Test：

* `sourceMemoryPiecesCompileWithExactParametersAndStats`：第一条真实registry缺ID断言为唯一RED；真实codec/compiler验证两ID/kind/type/number常量性及顺序、正整数0/1.5拒绝与1/2的6/12、8/16 potency、两项complexity1和save无projection。只编译，不拿null caster执行CAD。
* `actualSessionsKeepOnlyTheirOwnMemoryLocksAcrossDelay`：只用真实CompiledSpell.begin/resume和SpellExecutionContext，EMPTY输入；一幅Delay1→Debug9图，lock(0)不锁(1)，delay前后锁保留，原图/同输入的第二session为空锁。包内可设置原delayTicks为0再resume；真实scheduler由唯一Legacy场景覆盖。不手写Execution实现，不以map替代CAD。

RED时测试源码只引用已有API与第一方法；新锁方法断言在生产实现后才加入，不能让全测试编译失败冒充缺ID assertion RED。

Legacy新类唯一@Test `nativeCadMemorySurvivesDelayAndNewCasts`，一次fresh LaunchClassLoader/官方EventSubscriptionTransformer、一次environment、一次Psi.preInit、一个`nativeMemory(File)`业务helper。**只创建一个真实player/server并在其inventory上完成下述短阶段**；不调用旧历史scenario，不新增server/client/world矩阵。全部业务对象/断言留child，只有File跨loader。

唯一真实paid图（13格，bbox x0..3/y0..4，bandwidth5，complexity6，potency23；basic core14/socket bandwidth5、memory7足够）：

| 坐标 | 真实组件与参数 |
| --- | --- |
| (1,0) / (2,0) | save numberRIGHT、targetLEFT / number1 |
| (0,0) / (0,1) | vector_construct xBOTTOM、y/zOFF / number1；首写A=(1,0,0) |
| (1,1) / (2,1) | Delay timeRIGHT / number1 |
| (1,2) / (2,2) | 第二save numberRIGHT、targetLEFT / number1 |
| (0,2) / (0,3) | vector_construct xBOTTOM、y/zOFF / number9 |
| (2,3) / (3,3) / (3,4) | Debug targetRIGHT / 独立saved_vector numberBOTTOM / number1 |

逆entry build保证实际write1→Delay→write2→独立reader。read格尚未运行/缓存。真实bullet入CAD socket1，经ItemCAD.cast→LegacySpellCasting→acceptor→safeExecute；listener cost125/cooldown40/sound0，初始1000→875、Pre/Post各1，首段仅付款包。断原CAD `storedVector0`=A，bullet无此内存键、源spell不变；Delay期间把唯一CAD从inventory移走。START无事，END后第二writer必须静默跳过，无nocad；独立reader抛lockedmemory，唯一错误chat为该key，原CAD NBT仍A，无第二付款/事件。后续END不重复。这里同时证明写成功锁、第二写静默、锁跨delay及锁早于nocad。

恢复同一CAD，同player/server、复用同一个输入与一个真实accumulate compiled：save(2,2) numberBOTTOM→1(2,3)，targetTOP→vector_sum(2,1)，vector1LEFT→reader(1,1) numberTOP→1(1,0)，vector2RIGHT→construct(3,1) xTOP→1(3,0)，vector3OFF/y/zOFF。真实execute两次，NBT A→2A→3A，各返回不同实际session且各锁0；第二次reader成功证明新cast锁隔离。改第一次返回的reader结果和writer实际target的sum结果，不改变已写NBT；序列化CAD一次再load，读storedVector0仍3A，原spell/bullet未被用作内存。

同一helper内只补必要的原生错误/边界短断言：真实读取最后合法slot7未存→zero；slot8在无CAD/多CAD时nocad、唯一CAD时bounds；slot8写失败后无锁且无storedVector7。为读取失败会话的实际锁，允许一个只读反射utility取`SpellContext.execution`私有字段后调用新锁API；它不造Execution、不改current/results/queue，不新增生产测试getter。无/multiCAD用同player inventory顺序调整并finally恢复。-1→255、0容量与旧底层copy矩阵已有源码/既有测试证据，本批静态审查不重复跑旧套件。

cleanup沿LegacyWrapperDelayTest：clear会话、恢复isRemote=false、unregister本地listener、drain/release所有packet/ByteBuf、channel.finish再drain、RegionFileCache、fixture.cleanup；parent关闭loader并恢复Launch/context字段。不反射queue、不直调tick/resume替代registered END。

## 目录、原资源与原语言

Catalog只追加：

```java
add(entries, registry, "selector_saved_vector", "vector3", BLUE);
add(entries, registry, "trick_save_vector", "void", BLUE, RED);
```

行为语义来自真实registry；default全部OFF、无constantValue、numberInput=false，箭头IN。sortingName沿来源已接入规则，不改Panel生产。原PNG均16×16，直接从`source/main/resources/assets/psi/textures/spell/`同名原字节复制，不重绘/转码：

| 文件 | SHA-256 |
| --- | --- |
| selector_saved_vector.png | f5c9aa82dc226265d46d8d25f240282d9b8bb28e16097ffaea5419d898b85e88 |
| trick_save_vector.png | 5d7e7905cf03e0ad6f4b59ec0efb387b1a920dc1149fd19279d4d0e5613b2ff6 |

每语补四组件条目、两个缺失错误键，保留既有nocad/nonpositiveinteger：

| key | en_US 原值 | zh_CN 原值 |
| --- | --- | --- |
| psi.spellpiece.selector_saved_vector | Selector: Saved Vector | 选择符:读取矢量 |
| psi.spellpiece.selector_saved_vector.desc | Selects a saved vector from CAD Memory | 从CAD内存中读取一个储存的矢量 |
| psi.spellpiece.trick_save_vector | Trick: Save Vector | 启动式:储存矢量 |
| psi.spellpiece.trick_save_vector.desc | Saves a vector to CAD Memory | 将一个矢量存入CAD的内存中 |
| psi.spellerror.memoryoutofbounds | ERROR: Memory access out of bounds. | 错误:内存访问越界. |
| psi.spellerror.lockedmemory | ERROR: Memory slot is locked. | 错误:内存槽位被锁定. |

Task2旧CatalogTest只加一个本批方法，核两ID真实语义/default/两图hash/六键双语，并连接一幅save与reader图只做compile；普通环境不伪造caster执行。旧PanelTest不加方法，只改受影响pagination/selection常数，保留全部既有search/NBT/default/reset职责。

## 已复算的本批排序投影与验证门限

从固定对象实际63 Catalog ID，加已交付 catch、reader、writer，沿四connector preset和来源sortingName稳定排序；identity(nameKey) oracle得到**66 entries/69 choices、25/25/19**，不是实测交付：

| 全局index / 页内index | 候选值 |
| --- | --- |
| 0..5 | connector×4、cross_connector、error_suppressor |
| 6..11 | e、number、pi、tau、wrapper、error_catch |
| 25 / 50 | operator_max / operator_vector_negate |
| 61 / 第3页11 | selector_saved_vector |
| 64..68 / 第3页14..18 | debug、delay、die、evaluate、save_vector |

empty query number仍global7；独立numeric2.5 choice仍index0。第3页末save→首negate→末save回绕。未来实际BASE中catch或目录不同必须重算，禁止把预期旧总数或预计测试数量写为事实。

Task1唯一缺真实ID assertion RED，两个新类一次GREEN（普通≤2、Legacy恰1，读真实XML）。Task2唯一缺目录 assertion RED，两个直接旧目录类一次GREEN；只新增一个Catalog方法，真实总数以root交接XML为基准。成功同源码不重跑，不扩大历史套件；root最后仅一次reobfJar及静态资源/字节码审计后更新正式记录。游戏/持续server/GL/字体/Angelica联调与预测仍开放，common66不是整模组或全端完成。
