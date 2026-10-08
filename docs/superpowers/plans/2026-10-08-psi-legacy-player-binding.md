# Psi 1.7.10：Forge 玩家存储、属性与克隆生命周期接入计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法跟踪进度。

**目标：** 将已验证能量状态绑定到真实 Forge 玩家，注册可修改的容量/恢复属性，并保留存档、死亡复制与维度转交语义。

**架构：** IExtendedEntityProperties 持有 PlayerPsiState；EntityConstructing 注册，Forge Clone 区分独立对象复制与相同对象转交。真实属性来自玩家 BaseAttributeMap。此计划先交付存储与生命周期；紧接的 CAD/恢复事件/网络计划接通实际 tick、伤害、物品和同步。

**技术栈：** 已锁定 Forge 10.13.4.1614、Angelica 2.2.29、GTNHLib、真实 Minecraft NBT/EntityPlayer/属性/事件总线，JUnit 5，JDK 25 构建与 Java 8 runtime base classes。

## 前置条件与全局约束

- 能量三任务和整体审查接受后才实现；保持已批准完整 173 组件/全部内容范围及 Angelica 强依赖。
- 只使用本地锁定 Forge 生成源码实际 API，不能根据现代 Forge 猜测。来源记录见 `docs/player-energy-backport-notes.md` 和 `docs/energy-validation.md`。
- 新玩家初始能量 0、冷却 0、过载 false；容量/恢复率 5000/25 是独立的真实属性，属性注册不能将玩家状态置满。
- common 不引入 net.minecraft.client、LWJGL、GLSM，不改构建/锁/verification，不注册空 CAD 或假施法。不把类加载、事件/存档测试称为游戏或专服启动。
- EntityConstructing 发生在 EntityPlayer 子类字段初始化前。注册/init 仅操作 Extended Properties 和懒初始化属性图，不能读取 inventory、游戏 profile 或其他后构造字段。
- clonePlayer 的保留分支直接转交整个 Extended Properties 映射并先重新 init，再发布 Clone。static get(player) 必须仅查找，不能顺便重新绑定：维度转交后查旧玩家不能将共享属性绑定回旧玩家。
- 当前 JUnit 的原始 Forge 类尚未经过 EventSubscriptionTransformer：事件源码没有自动注入的无参构造器/独立 ListenerList，Loader 的 ModClassLoader 还要求 LaunchClassLoader。因此真实事件测试必须先使用锁定 LaunchWrapper 和官方转换器建立测试运行环境，不能直接在未转换事件上注册后把日志异常当作行为 RED。
- 每任务直接调用真实对象测试，先缺类型明确断言 RED，签名建立后实际行为 RED；保存日志、native exit、原始 XML。正确存在的行为不要制造假缺失。已有正确逻辑的回归测试可通过实际错误变体证明断言敏感度，然后恢复原逻辑并记录。
- 完整测试/离线 build 和产物检查交付前执行一次；审查者不重复相同套件。工作继续保留在本地开发分支，不推送或合并。

## 文件、接口与职责

| 文件 | 职责 |
| --- | --- |
| `src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java` | IExtendedEntityProperties、状态存档/兼容读取、weak owner、拥有者自定义数据 API、独立复制 |
| `src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java` | 保持已有公开深拷贝契约；增加仅 package-private 的拥有者 mutable customData 入口 |
| `src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java` | 两个真实 watched RangedAttribute，幂等注册和读取 |
| `src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java` | EntityConstructing/Forge Clone 处理与 Forge 总线注册 |
| `src/main/java/vazkii/psi/Psi.java` | FML preInit 调用真实生命周期注册 |
| `src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java` | 测试专用真实 World/EntityPlayer 子类与 @TempDir 存储，不模拟现代 API |
| `src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java` | 外层 JUnit 与真实 LaunchClassLoader 的反射桥，隔离/恢复 context loader 与 Launch globals |
| `src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java` | 在 LaunchClassLoader 内准备实际 FML 元数据/Bootstrap，运行真实存档和克隆场景 |
| `src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java` | 真实 NBT/owner/init/customData/存档优先级和复制隔离 |
| `src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java` | 真实属性修改、实际总线构造、death/keepInventory/dimension Clone 路径 |

`PsiPlayerProperties`: `public static final String KEY = "psi.player_data"`，保存顶层 compound 键 `PsiData`。无参构造；`state()` 返回当前独立拥有的 PlayerPsiState；`boundPlayer()` 返回 weak reference 当前玩家（未绑定为 null）；`init(Entity, World)`、`saveNBTData(NBTTagCompound)`、`loadNBTData(NBTTagCompound)`；`getCustomData()` 返回真实拥有者可修改 compound；`copyFrom(PsiPlayerProperties)` 深复制状态并保留目标 owner；`static attach(EntityPlayer)` 幂等注册并绑定，`static get(EntityPlayer)` 只查找。缺少/错误类型的注册项由 get 明确抛 IllegalStateException；attach 遇到同键错误类型也报错，不能接受 Forge 自动加后缀后继续查原键。

`PlayerPsiState.customDataForOwner()` 为 package-private：懒初始化并返回内部 compound。已有公开 `customData()` 调用该方法后 copy，setter/read/write/copy 深拷贝语义保持。Properties.getCustomData 仅转发拥有者入口，修改会参与 save/copy；不要维护另一份可能与 state setter 失步的缓存。

存档读取优先级：顶层真实 compound `PsiData` 优先；不存在 typed compound 时查 `ForgeData/PlayerPersisted/PsiData` typed compound；两者均无时替换为 fresh 零状态。save 仅覆盖顶层 PsiData，不改变宿主其他字段，也不删除旧路径。读写/copy 均保留六锚点和未知根/嵌套扩展。init 只检查 EntityPlayer 并 weak 绑定，不重置状态；非玩家参数抛 IllegalArgumentException。

`PsiPlayerAttributes`: `TOTAL_PSI`/`REGEN` 是 IAttribute；旧引擎 name 分别 `psi.total_psi`/`psi.regen`，default=5000/25，range=[0,Integer.MAX_VALUE]，setShouldWatch(true)。`register(EntityPlayer)` 只在该属性未注册时 registerAttribute，不覆盖已有 base/modifier。`totalPsi(EntityPlayer)`/`regenPerTick(EntityPlayer)` 读取实际 getAttributeValue 并截断到 int，未绑定/null 玩家读取源默认值。Properties 增加 `getTotalPsi()`/`getRegenPerTick()` 调用此类和当前 owner。不要把容量写入状态或每 tick 重设 base value。

`PsiPlayerLifecycle`: `public static final INSTANCE`；`register()` 注册 MinecraftForge.EVENT_BUS；真实 `@SubscribeEvent` EntityConstructing 仅为 EntityPlayer attach + 属性注册。Forge PlayerEvent.Clone 中用只读 get 查两端：不同实例时 copyFrom；相同实例时保留当前状态；随后明确 init 新玩家。不访问 original.inventory，不为每个 Clone 再建立空状态。FML 的登入/重生/换维度总线由接着的实际同步计划注册，本计划没有空 FML handler。

## 任务 1：实际扩展属性存储与拥有者隔离

**文件：** 创建 PsiPlayerProperties、LegacyPlayerFixture、LegacyForgeFixtureLauncher、LegacyForgeFixtureRuntime、PsiPlayerPropertiesTest；修改 PlayerPsiState 的 package-private 拥有者入口。运行环境准备折入真实属性存储任务，不作为只有脚手架的独立交付。

- [x] 先新增明确缺类断言，运行 `gradlew.bat test --tests '*PsiPlayerPropertiesTest' --offline --no-daemon --max-workers=1` 保存 RED。建立接口的 inert 类型后改为直接调用并保存实际存档/隔离行为 RED。
- [x] 真实 NBT fixture：顶层 PsiData 中 availablePsi=1234、regenCd=17、overflowed=true、六锚点和嵌套扩展；宿主 CustomHost="keep"。load/save 逐项断言；save 不改宿主未知字段。更新能量后保留锚点/扩展；修改输入/输出不影响状态。

```java
PsiPlayerProperties properties = new PsiPlayerProperties();
properties.loadNBTData(entityTag);
assertEquals(1234, properties.state().availablePsi());
properties.state().availablePsi(900);
NBTTagCompound saved = new NBTTagCompound();
saved.setString("CustomHost", "keep");
properties.saveNBTData(saved);
assertEquals(900, saved.getCompoundTag("PsiData").getInteger("availablePsi"));
assertEquals("keep", saved.getString("CustomHost"));
```

- [x] 覆盖只有 ForgeData/PlayerPersisted/PsiData 的兼容读取；canonical=1234/legacy=50 时取1234；缺少全部/错类型路径时回到 fresh 0/0/false。检查再次 load 替换旧状态，所有读取不修改输入。首次 getCustomData 懒初始化；重复 getter 返回同一拥有者对象，实际修改会写回；公开 state.customData 返回副本，仍不能通过它修改原状态。
- [x] 测试 fixture 使用实际 EntityPlayer 和 common World 构造器：真实 SaveHandler(@TempDir, "world", false)、WorldSettings(...SURVIVAL...DEFAULT)、WorldProviderSurface、Profiler、实际 ChunkProviderFlat。World 子类仅实现必需 abstract 方法；EntityPlayer 子类只实现实际 ICommandSender abstract 方法。不使用 client-only SaveHandlerMP 或 client-only World 构造器，不创建现代 World/Player 仿真。若真实 Bootstrap/FML 初始化阻止 fixture，先系统排错并上报实际错误，不能跳过这些测试冒充通过。
- [x] Launcher 从实际测试 runtime URL classloader/code source 获取锁定 classpath，建立官方 LaunchClassLoader，将 Forge、Minecraft、生产/场景类一起在该 loader 中加载。JUnit/assertion 包委派给外层；JDK 25 编译的普通 `vazkii.psi.` 生产/fixture 类排除事件转换，避免锁定 ASM5 在非事件现代字节码上误解析；本计划尚无 Psi 自定义 Event 子类。官方 Transformer 必须从同一 LaunchClassLoader 加载，不能在父 loader 的原始事件上做手工注入或替代 ListenerList。

```java
runtime.addClassLoaderExclusion("org.junit.");
runtime.addClassLoaderExclusion("org.opentest4j.");
runtime.addTransformerExclusion("vazkii.psi.");
runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
```

运行环境使用官方 FMLInjectionData.build/data 读取现有 fmlversion.properties，再 Loader.injectData；build 是 package-private，可在测试桥中反射调用。源 ModClassLoader 需要实际 LaunchClassLoader。Bootstrap 阶段采用真实游戏的 null active-container 路径：测试专用反射暂令 Loader.modController=null，官方 GameData.addPrefix 使用 minecraft 前缀；之后恢复/安装真实 LoadController 与 DummyModContainer 测试元数据拥有事件注册。不得把 metadata.modId 为 Minecraft 的 MinecraftDummyContainer 用作原版注册的 activeContainer，也不修改其 metadata；实际检查 Blocks.fire 与 minecraft:fire 注册一致。这些只补齐加载上下文，不代替或修改事件/玩家/存档行为。禁止屏蔽 EventBus 的 registrant ERROR 后假称成功，不能改锁定 ASM/依赖去掩盖 fixture 问题。结束时恢复 Launch.classLoader/blackboard、线程 context loader，关闭 fixture loader；不能将它当作游戏启动验收。

转换环境先独立断言 EntityConstructing/Clone 的无参构造存在、不同事件各自 ListenerList 不相同；缺少转换或 FML 初始化是环境错误，不算产品行为 RED。真实 properties 测试场景在该 runtime 内执行，并将外层反射 InvocationTargetException 的实际 assertion cause 交给 JUnit，不能只检查桥函数被调用。普通 NBT contract 测试仍直接调用，无需桥。
- [x] 绑定两个真实玩家，init 重复调用保留状态/customData；copyFrom 复制到另一 owner，修改旧/新 energy 和 nested customData 互不影响，owner 保持目标。attach 同玩家两次只有同一个同键实例，get 只查询不重绑。测试错误类型键碰撞的明确异常。

```java
PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
oldData.state().availablePsi(100);
oldData.getCustomData().setInteger("addon", 8);
PsiPlayerProperties newData = PsiPlayerProperties.attach(newPlayer);
newData.copyFrom(oldData);
assertSame(newPlayer, newData.boundPlayer());
newData.getCustomData().setInteger("addon", 9);
assertEquals(8, oldData.getCustomData().getInteger("addon"));
```

- [x] 实现最小存储/复制/weak init，既有 PlayerPsiState 七项测试继续通过。定向 GREEN 后格式，完整 `test --rerun build --offline`、实际 XML/Java8/common/JAR 检查，自审并提交指定文件，再独立规格/质量审查。

## 任务 2：属性注册、真实构造与克隆事件

**文件：** 创建 PsiPlayerAttributes、PsiPlayerLifecycle、PsiPlayerLifecycleTest；给 Properties 增加两个属性 getter；修改 Psi.preInit。

- [x] 缺类测试 RED 后建立 inert 接口，用真实玩家/属性/事件结果测试 RED：首次实际 EntityConstructing 得到同键 Psi properties，能量仍0；total=5000，regen=25，watched=true，base/范围与源一致。注册修改过的玩家第二次不能重置 base 或 modifier。

```java
PsiPlayerAttributes.register(player);
player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI).setBaseValue(6000);
player.getEntityAttribute(PsiPlayerAttributes.REGEN).setBaseValue(30);
PsiPlayerAttributes.register(player);
assertEquals(6000, PsiPlayerProperties.get(player).getTotalPsi());
assertEquals(30, PsiPlayerProperties.get(player).getRegenPerTick());
assertEquals(0, PsiPlayerProperties.get(player).state().availablePsi());
```

- [x] 使用实际 AttributeModifier 检验容量/恢复读的是有效值，非默认或缓存；测试非整数截断、0/上限与 unbound 默认。使用真实 EntityConstructing 总线触发，证明事件发生时无需 inventory/profile 已完成；非玩家 Entity 不获得 Psi 属性。Psi.preInit 必须调用真实 register，入口 common 加载检查保持。
- [x] 真实 `newPlayer.clonePlayer(oldPlayer,false)` 死亡路径（keepInventory=false/true 两 fixture）触发真实 Forge Clone 监听器：独立 properties/state 深复制，能量/冷却/过载、锚点/扩展保存，修改新 nested customData 不改旧。不要只手动调用 Clone handler 来代表引擎路径。
- [x] 真实 `clonePlayer(oldPlayer,true)` 保留/维度转交路径：明确 assertSame 两端 properties 映射内实例，owner 是新玩家，状态保留；调用 get(oldPlayer) 后 owner 仍为新玩家。该原路径只存在一个拥有者，不制造“两个深复制对象”的断言或误报共享映射为新 bug。

```java
newPlayer.clonePlayer(oldPlayer, true);
PsiPlayerProperties transferred = PsiPlayerProperties.get(newPlayer);
assertSame(PsiPlayerProperties.get(oldPlayer), transferred);
assertSame(newPlayer, transferred.boundPlayer());
assertEquals(1234, transferred.state().availablePsi());
```

- [ ] 实现真实属性、两个 Forge listener 和 FML preInit。定向 GREEN、格式、完整严格离线 test/build 与 runtime common检查，源码baseline核验、自审/提交/独立审查；两任务通过后整体审查，归档原字节证据并更新范围文档。

## 后续闭环与验收

此计划之后接入实际 CAD/36 个组件定义、battery/efficiency/真实成本，真实可取消 RegenPsiEvent 与服务端 tick/LivingHurtEvent，并通过 FML 登入/重生/维度事件和 SimpleNetworkWrapper 完成状态同步。当前源 full/deduction/overflow 三消息语义分别保留；game-thread 投递和实际 hurt/overflow/sync 顺序单独验证。随后 Programmer/基础施法与 Angelica HUD/GUI形成第一阶段闭环。

实际客户端、专服、两客户端、死亡/维度/重连/存档重开及渲染组合仍须运行验收。本计划的真实引擎类/事件/存档测试提高接入证据，不能代替启动或联机测试；最终目标仍是全部173组件和全部内容。
