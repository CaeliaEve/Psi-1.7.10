# Review package: 9c8ae9e5d80f59a2a03f2a6032031f4f5f045277..25437865913eb4cb61796669efb66096248a4927

## Commits
2543786 docs: accept real player attribute and clone lifecycle review
54a1751 feat: bind real Psi attributes and Forge player lifecycle
d97f4db docs: accept player storage review and correct Forge fixture context
2f05da1 feat: persist Psi state in real Forge player properties

## Files changed
 .../plans/2026-10-08-psi-legacy-player-binding.md  |  24 +--
 src/main/java/vazkii/psi/Psi.java                  |   7 +
 .../psi/common/legacy/player/PlayerPsiState.java   |   6 +-
 .../common/legacy/player/PsiPlayerAttributes.java  |  37 ++++
 .../common/legacy/player/PsiPlayerLifecycle.java   |  37 ++++
 .../common/legacy/player/PsiPlayerProperties.java  |  99 +++++++++
 .../legacy/player/LegacyForgeFixtureLauncher.java  |  75 +++++++
 .../legacy/player/LegacyForgeFixtureRuntime.java   | 154 +++++++++++++
 .../legacy/player/LegacyLifecycleScenarios.java    | 235 ++++++++++++++++++++
 .../common/legacy/player/LegacyPlayerFixture.java  |  70 ++++++
 .../legacy/player/PsiPlayerLifecycleTest.java      |  35 +++
 .../legacy/player/PsiPlayerPropertiesTest.java     | 239 +++++++++++++++++++++
 12 files changed, 1005 insertions(+), 13 deletions(-)

## Diff
diff --git a/docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md b/docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md
index 55f1252..bba58f1 100644
--- a/docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md
+++ b/docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md
@@ -42,83 +42,83 @@
 存档读取优先级：顶层真实 compound `PsiData` 优先；不存在 typed compound 时查 `ForgeData/PlayerPersisted/PsiData` typed compound；两者均无时替换为 fresh 零状态。save 仅覆盖顶层 PsiData，不改变宿主其他字段，也不删除旧路径。读写/copy 均保留六锚点和未知根/嵌套扩展。init 只检查 EntityPlayer 并 weak 绑定，不重置状态；非玩家参数抛 IllegalArgumentException。
 
 `PsiPlayerAttributes`: `TOTAL_PSI`/`REGEN` 是 IAttribute；旧引擎 name 分别 `psi.total_psi`/`psi.regen`，default=5000/25，range=[0,Integer.MAX_VALUE]，setShouldWatch(true)。`register(EntityPlayer)` 只在该属性未注册时 registerAttribute，不覆盖已有 base/modifier。`totalPsi(EntityPlayer)`/`regenPerTick(EntityPlayer)` 读取实际 getAttributeValue 并截断到 int，未绑定/null 玩家读取源默认值。Properties 增加 `getTotalPsi()`/`getRegenPerTick()` 调用此类和当前 owner。不要把容量写入状态或每 tick 重设 base value。
 
 `PsiPlayerLifecycle`: `public static final INSTANCE`；`register()` 注册 MinecraftForge.EVENT_BUS；真实 `@SubscribeEvent` EntityConstructing 仅为 EntityPlayer attach + 属性注册。Forge PlayerEvent.Clone 中用只读 get 查两端：不同实例时 copyFrom；相同实例时保留当前状态；随后明确 init 新玩家。不访问 original.inventory，不为每个 Clone 再建立空状态。FML 的登入/重生/换维度总线由接着的实际同步计划注册，本计划没有空 FML handler。
 
 ## 任务 1：实际扩展属性存储与拥有者隔离
 
 **文件：** 创建 PsiPlayerProperties、LegacyPlayerFixture、LegacyForgeFixtureLauncher、LegacyForgeFixtureRuntime、PsiPlayerPropertiesTest；修改 PlayerPsiState 的 package-private 拥有者入口。运行环境准备折入真实属性存储任务，不作为只有脚手架的独立交付。
 
-- [ ] 先新增明确缺类断言，运行 `gradlew.bat test --tests '*PsiPlayerPropertiesTest' --offline --no-daemon --max-workers=1` 保存 RED。建立接口的 inert 类型后改为直接调用并保存实际存档/隔离行为 RED。
-- [ ] 真实 NBT fixture：顶层 PsiData 中 availablePsi=1234、regenCd=17、overflowed=true、六锚点和嵌套扩展；宿主 CustomHost="keep"。load/save 逐项断言；save 不改宿主未知字段。更新能量后保留锚点/扩展；修改输入/输出不影响状态。
+- [x] 先新增明确缺类断言，运行 `gradlew.bat test --tests '*PsiPlayerPropertiesTest' --offline --no-daemon --max-workers=1` 保存 RED。建立接口的 inert 类型后改为直接调用并保存实际存档/隔离行为 RED。
+- [x] 真实 NBT fixture：顶层 PsiData 中 availablePsi=1234、regenCd=17、overflowed=true、六锚点和嵌套扩展；宿主 CustomHost="keep"。load/save 逐项断言；save 不改宿主未知字段。更新能量后保留锚点/扩展；修改输入/输出不影响状态。
 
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
 
-- [ ] 覆盖只有 ForgeData/PlayerPersisted/PsiData 的兼容读取；canonical=1234/legacy=50 时取1234；缺少全部/错类型路径时回到 fresh 0/0/false。检查再次 load 替换旧状态，所有读取不修改输入。首次 getCustomData 懒初始化；重复 getter 返回同一拥有者对象，实际修改会写回；公开 state.customData 返回副本，仍不能通过它修改原状态。
-- [ ] 测试 fixture 使用实际 EntityPlayer 和 common World 构造器：真实 SaveHandler(@TempDir, "world", false)、WorldSettings(...SURVIVAL...DEFAULT)、WorldProviderSurface、Profiler、实际 ChunkProviderFlat。World 子类仅实现必需 abstract 方法；EntityPlayer 子类只实现实际 ICommandSender abstract 方法。不使用 client-only SaveHandlerMP 或 client-only World 构造器，不创建现代 World/Player 仿真。若真实 Bootstrap/FML 初始化阻止 fixture，先系统排错并上报实际错误，不能跳过这些测试冒充通过。
-- [ ] Launcher 从实际测试 runtime URL classloader/code source 获取锁定 classpath，建立官方 LaunchClassLoader，将 Forge、Minecraft、生产/场景类一起在该 loader 中加载。JUnit/assertion 包委派给外层；JDK 25 编译的普通 `vazkii.psi.` 生产/fixture 类排除事件转换，避免锁定 ASM5 在非事件现代字节码上误解析；本计划尚无 Psi 自定义 Event 子类。官方 Transformer 必须从同一 LaunchClassLoader 加载，不能在父 loader 的原始事件上做手工注入或替代 ListenerList。
+- [x] 覆盖只有 ForgeData/PlayerPersisted/PsiData 的兼容读取；canonical=1234/legacy=50 时取1234；缺少全部/错类型路径时回到 fresh 0/0/false。检查再次 load 替换旧状态，所有读取不修改输入。首次 getCustomData 懒初始化；重复 getter 返回同一拥有者对象，实际修改会写回；公开 state.customData 返回副本，仍不能通过它修改原状态。
+- [x] 测试 fixture 使用实际 EntityPlayer 和 common World 构造器：真实 SaveHandler(@TempDir, "world", false)、WorldSettings(...SURVIVAL...DEFAULT)、WorldProviderSurface、Profiler、实际 ChunkProviderFlat。World 子类仅实现必需 abstract 方法；EntityPlayer 子类只实现实际 ICommandSender abstract 方法。不使用 client-only SaveHandlerMP 或 client-only World 构造器，不创建现代 World/Player 仿真。若真实 Bootstrap/FML 初始化阻止 fixture，先系统排错并上报实际错误，不能跳过这些测试冒充通过。
+- [x] Launcher 从实际测试 runtime URL classloader/code source 获取锁定 classpath，建立官方 LaunchClassLoader，将 Forge、Minecraft、生产/场景类一起在该 loader 中加载。JUnit/assertion 包委派给外层；JDK 25 编译的普通 `vazkii.psi.` 生产/fixture 类排除事件转换，避免锁定 ASM5 在非事件现代字节码上误解析；本计划尚无 Psi 自定义 Event 子类。官方 Transformer 必须从同一 LaunchClassLoader 加载，不能在父 loader 的原始事件上做手工注入或替代 ListenerList。
 
 ```java
 runtime.addClassLoaderExclusion("org.junit.");
 runtime.addClassLoaderExclusion("org.opentest4j.");
 runtime.addTransformerExclusion("vazkii.psi.");
 runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
 ```
 
-运行环境使用官方 FMLInjectionData.build/data 读取现有 fmlversion.properties，再 Loader.injectData；build 是 package-private，可在测试桥中反射调用。源 ModClassLoader 需要实际 LaunchClassLoader。测试专用反射设置 Loader/LoadController 的 activeContainer 为实际 MinecraftDummyContainer 来 Bootstrap，随后实际 DummyModContainer 测试元数据拥有注册；这些只补齐加载上下文，不代替或修改事件/玩家/存档行为。禁止屏蔽 EventBus 的 registrant ERROR 后假称成功，不能改锁定 ASM/依赖去掩盖 fixture 问题。结束时恢复 Launch.classLoader/blackboard、线程 context loader，关闭 fixture loader；不能将它当作游戏启动验收。
+运行环境使用官方 FMLInjectionData.build/data 读取现有 fmlversion.properties，再 Loader.injectData；build 是 package-private，可在测试桥中反射调用。源 ModClassLoader 需要实际 LaunchClassLoader。Bootstrap 阶段采用真实游戏的 null active-container 路径：测试专用反射暂令 Loader.modController=null，官方 GameData.addPrefix 使用 minecraft 前缀；之后恢复/安装真实 LoadController 与 DummyModContainer 测试元数据拥有事件注册。不得把 metadata.modId 为 Minecraft 的 MinecraftDummyContainer 用作原版注册的 activeContainer，也不修改其 metadata；实际检查 Blocks.fire 与 minecraft:fire 注册一致。这些只补齐加载上下文，不代替或修改事件/玩家/存档行为。禁止屏蔽 EventBus 的 registrant ERROR 后假称成功，不能改锁定 ASM/依赖去掩盖 fixture 问题。结束时恢复 Launch.classLoader/blackboard、线程 context loader，关闭 fixture loader；不能将它当作游戏启动验收。
 
 转换环境先独立断言 EntityConstructing/Clone 的无参构造存在、不同事件各自 ListenerList 不相同；缺少转换或 FML 初始化是环境错误，不算产品行为 RED。真实 properties 测试场景在该 runtime 内执行，并将外层反射 InvocationTargetException 的实际 assertion cause 交给 JUnit，不能只检查桥函数被调用。普通 NBT contract 测试仍直接调用，无需桥。
-- [ ] 绑定两个真实玩家，init 重复调用保留状态/customData；copyFrom 复制到另一 owner，修改旧/新 energy 和 nested customData 互不影响，owner 保持目标。attach 同玩家两次只有同一个同键实例，get 只查询不重绑。测试错误类型键碰撞的明确异常。
+- [x] 绑定两个真实玩家，init 重复调用保留状态/customData；copyFrom 复制到另一 owner，修改旧/新 energy 和 nested customData 互不影响，owner 保持目标。attach 同玩家两次只有同一个同键实例，get 只查询不重绑。测试错误类型键碰撞的明确异常。
 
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
 
-- [ ] 实现最小存储/复制/weak init，既有 PlayerPsiState 七项测试继续通过。定向 GREEN 后格式，完整 `test --rerun build --offline`、实际 XML/Java8/common/JAR 检查，自审并提交指定文件，再独立规格/质量审查。
+- [x] 实现最小存储/复制/weak init，既有 PlayerPsiState 七项测试继续通过。定向 GREEN 后格式，完整 `test --rerun build --offline`、实际 XML/Java8/common/JAR 检查，自审并提交指定文件，再独立规格/质量审查。
 
 ## 任务 2：属性注册、真实构造与克隆事件
 
 **文件：** 创建 PsiPlayerAttributes、PsiPlayerLifecycle、PsiPlayerLifecycleTest；给 Properties 增加两个属性 getter；修改 Psi.preInit。
 
-- [ ] 缺类测试 RED 后建立 inert 接口，用真实玩家/属性/事件结果测试 RED：首次实际 EntityConstructing 得到同键 Psi properties，能量仍0；total=5000，regen=25，watched=true，base/范围与源一致。注册修改过的玩家第二次不能重置 base 或 modifier。
+- [x] 缺类测试 RED 后建立 inert 接口，用真实玩家/属性/事件结果测试 RED：首次实际 EntityConstructing 得到同键 Psi properties，能量仍0；total=5000，regen=25，watched=true，base/范围与源一致。注册修改过的玩家第二次不能重置 base 或 modifier。
 
 ```java
 PsiPlayerAttributes.register(player);
 player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI).setBaseValue(6000);
 player.getEntityAttribute(PsiPlayerAttributes.REGEN).setBaseValue(30);
 PsiPlayerAttributes.register(player);
 assertEquals(6000, PsiPlayerProperties.get(player).getTotalPsi());
 assertEquals(30, PsiPlayerProperties.get(player).getRegenPerTick());
 assertEquals(0, PsiPlayerProperties.get(player).state().availablePsi());
 ```
 
-- [ ] 使用实际 AttributeModifier 检验容量/恢复读的是有效值，非默认或缓存；测试非整数截断、0/上限与 unbound 默认。使用真实 EntityConstructing 总线触发，证明事件发生时无需 inventory/profile 已完成；非玩家 Entity 不获得 Psi 属性。Psi.preInit 必须调用真实 register，入口 common 加载检查保持。
-- [ ] 真实 `newPlayer.clonePlayer(oldPlayer,false)` 死亡路径（keepInventory=false/true 两 fixture）触发真实 Forge Clone 监听器：独立 properties/state 深复制，能量/冷却/过载、锚点/扩展保存，修改新 nested customData 不改旧。不要只手动调用 Clone handler 来代表引擎路径。
-- [ ] 真实 `clonePlayer(oldPlayer,true)` 保留/维度转交路径：明确 assertSame 两端 properties 映射内实例，owner 是新玩家，状态保留；调用 get(oldPlayer) 后 owner 仍为新玩家。该原路径只存在一个拥有者，不制造“两个深复制对象”的断言或误报共享映射为新 bug。
+- [x] 使用实际 AttributeModifier 检验容量/恢复读的是有效值，非默认或缓存；测试非整数截断、0/上限与 unbound 默认。使用真实 EntityConstructing 总线触发，证明事件发生时无需 inventory/profile 已完成；非玩家 Entity 不获得 Psi 属性。Psi.preInit 必须调用真实 register，入口 common 加载检查保持。
+- [x] 真实 `newPlayer.clonePlayer(oldPlayer,false)` 死亡路径（keepInventory=false/true 两 fixture）触发真实 Forge Clone 监听器：独立 properties/state 深复制，能量/冷却/过载、锚点/扩展保存，修改新 nested customData 不改旧。不要只手动调用 Clone handler 来代表引擎路径。
+- [x] 真实 `clonePlayer(oldPlayer,true)` 保留/维度转交路径：明确 assertSame 两端 properties 映射内实例，owner 是新玩家，状态保留；调用 get(oldPlayer) 后 owner 仍为新玩家。该原路径只存在一个拥有者，不制造“两个深复制对象”的断言或误报共享映射为新 bug。
 
 ```java
 newPlayer.clonePlayer(oldPlayer, true);
 PsiPlayerProperties transferred = PsiPlayerProperties.get(newPlayer);
 assertSame(PsiPlayerProperties.get(oldPlayer), transferred);
 assertSame(newPlayer, transferred.boundPlayer());
 assertEquals(1234, transferred.state().availablePsi());
 ```
 
 - [ ] 实现真实属性、两个 Forge listener 和 FML preInit。定向 GREEN、格式、完整严格离线 test/build 与 runtime common检查，源码baseline核验、自审/提交/独立审查；两任务通过后整体审查，归档原字节证据并更新范围文档。
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index 3f43a30..1a179a1 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -1,20 +1,27 @@
 /*
  * This class is distributed as part of the Psi Mod.
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
+import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
 
 /** Forge identity for the independent 1.7.10 backport foundation. */
 @Mod(
     modid = "psi",
     name = "Psi",
     version = "1.7.10-0.1.0-foundation",
     acceptedMinecraftVersions = "[1.7.10]",
     dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
 public final class Psi {
+
+    @Mod.EventHandler
+    public void preInit(FMLPreInitializationEvent event) {
+        PsiPlayerLifecycle.register();
+    }
 }
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
index 7ad1e6a..fecf01f 100644
--- a/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
+++ b/src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java
@@ -42,24 +42,28 @@ public final class PlayerPsiState {
         PlayerPsiState result = new PlayerPsiState();
         result.availablePsi = availablePsi;
         result.regenCooldown = regenCooldown;
         result.overflowed = overflowed;
         result.root = (NBTTagCompound) root.copy();
         result.customData = customData == null ? null : (NBTTagCompound) customData.copy();
         return result;
     }
 
     public NBTTagCompound customData() {
+        return (NBTTagCompound) customDataForOwner().copy();
+    }
+
+    NBTTagCompound customDataForOwner() {
         if (customData == null) {
             customData = new NBTTagCompound();
         }
-        return (NBTTagCompound) customData.copy();
+        return customData;
     }
 
     public void customData(NBTTagCompound tag) {
         customData = (NBTTagCompound) tag.copy();
     }
 
     public int availablePsi() {
         return availablePsi;
     }
 
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java
new file mode 100644
index 0000000..865db8c
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java
@@ -0,0 +1,37 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.ai.attributes.IAttribute;
+import net.minecraft.entity.ai.attributes.IAttributeInstance;
+import net.minecraft.entity.ai.attributes.RangedAttribute;
+import net.minecraft.entity.player.EntityPlayer;
+
+/** Real watched attributes, independent of the player's persisted energy balance. */
+public final class PsiPlayerAttributes {
+
+    public static final IAttribute TOTAL_PSI = new RangedAttribute("psi.total_psi", 5000, 0, Integer.MAX_VALUE)
+        .setShouldWatch(true);
+    public static final IAttribute REGEN = new RangedAttribute("psi.regen", 25, 0, Integer.MAX_VALUE)
+        .setShouldWatch(true);
+
+    private PsiPlayerAttributes() {}
+
+    public static void register(EntityPlayer player) {
+        for (IAttribute attribute : new IAttribute[] { TOTAL_PSI, REGEN }) {
+            if (player.getEntityAttribute(attribute) == null) player.getAttributeMap()
+                .registerAttribute(attribute);
+        }
+    }
+
+    public static int totalPsi(EntityPlayer player) {
+        return value(player, TOTAL_PSI);
+    }
+
+    public static int regenPerTick(EntityPlayer player) {
+        return value(player, REGEN);
+    }
+
+    private static int value(EntityPlayer player, IAttribute attribute) {
+        IAttributeInstance instance = player == null ? null : player.getEntityAttribute(attribute);
+        return (int) (instance == null ? attribute.getDefaultValue() : instance.getAttributeValue());
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java
new file mode 100644
index 0000000..e31695d
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java
@@ -0,0 +1,37 @@
+package vazkii.psi.common.legacy.player;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+
+/** Forge's construction and clone lifecycle for player-owned Psi data. */
+public final class PsiPlayerLifecycle {
+
+    public static final PsiPlayerLifecycle INSTANCE = new PsiPlayerLifecycle();
+
+    @SubscribeEvent
+    public void clonePlayer(Clone event) {
+        PsiPlayerProperties original = PsiPlayerProperties.get(event.original);
+        PsiPlayerProperties current = PsiPlayerProperties.get(event.entityPlayer);
+        if (current != original) current.copyFrom(original);
+        current.init(event.entityPlayer, event.entityPlayer.worldObj);
+    }
+
+    private PsiPlayerLifecycle() {}
+
+    public static void register() {
+        MinecraftForge.EVENT_BUS.register(INSTANCE);
+    }
+
+    @SubscribeEvent
+    public void constructing(EntityConstructing event) {
+        if (event.entity instanceof EntityPlayer) {
+            EntityPlayer player = (EntityPlayer) event.entity;
+            PsiPlayerProperties.attach(player);
+            PsiPlayerAttributes.register(player);
+        }
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
new file mode 100644
index 0000000..ca6914d
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
@@ -0,0 +1,99 @@
+package vazkii.psi.common.legacy.player;
+
+import java.lang.ref.WeakReference;
+
+import net.minecraft.entity.Entity;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.IExtendedEntityProperties;
+
+/** Player-owned persisted state; rebinding never resets progress. */
+public final class PsiPlayerProperties implements IExtendedEntityProperties {
+
+    public static final String KEY = "psi.player_data";
+    private PlayerPsiState state = new PlayerPsiState();
+    private WeakReference<EntityPlayer> owner = new WeakReference<>(null);
+
+    public PlayerPsiState state() {
+        return state;
+    }
+
+    public EntityPlayer boundPlayer() {
+        return owner.get();
+    }
+
+    @Override
+    public void init(Entity entity, World world) {
+        if (!(entity instanceof EntityPlayer)) {
+            throw new IllegalArgumentException("Psi properties require a player");
+        }
+        owner = new WeakReference<>((EntityPlayer) entity);
+    }
+
+    @Override
+    public void saveNBTData(NBTTagCompound tag) {
+        tag.setTag("PsiData", state.write());
+    }
+
+    @Override
+    public void loadNBTData(NBTTagCompound tag) {
+        PlayerPsiState loaded = new PlayerPsiState();
+        if (tag.hasKey("PsiData", 10)) {
+            loaded.read(tag.getCompoundTag("PsiData"));
+        } else if (tag.hasKey("ForgeData", 10)) {
+            NBTTagCompound forge = tag.getCompoundTag("ForgeData");
+            if (forge.hasKey("PlayerPersisted", 10)) {
+                NBTTagCompound persisted = forge.getCompoundTag("PlayerPersisted");
+                if (persisted.hasKey("PsiData", 10)) {
+                    loaded.read(persisted.getCompoundTag("PsiData"));
+                }
+            }
+        }
+        state = loaded;
+    }
+
+    /** Mutable owner data. The state's public accessor still returns an isolated copy. */
+    public NBTTagCompound getCustomData() {
+        return state.customDataForOwner();
+    }
+
+    public int getTotalPsi() {
+        return PsiPlayerAttributes.totalPsi(boundPlayer());
+    }
+
+    public int getRegenPerTick() {
+        return PsiPlayerAttributes.regenPerTick(boundPlayer());
+    }
+
+    public void copyFrom(PsiPlayerProperties source) {
+        state = source.state.copy();
+    }
+
+    public static PsiPlayerProperties attach(EntityPlayer player) {
+        IExtendedEntityProperties registered = player.getExtendedProperties(KEY);
+        if (registered == null) {
+            PsiPlayerProperties created = new PsiPlayerProperties();
+            String key = player.registerExtendedProperties(KEY, created);
+            if (!KEY.equals(key)) {
+                throw new IllegalStateException("Psi properties registered under unexpected key: " + key);
+            }
+            registered = created;
+        }
+        PsiPlayerProperties properties = checked(registered);
+        properties.init(player, player.worldObj);
+        return properties;
+    }
+
+    /** Lookup only: a transferred instance must not be rebound to its previous player. */
+    public static PsiPlayerProperties get(EntityPlayer player) {
+        return checked(player.getExtendedProperties(KEY));
+    }
+
+    private static PsiPlayerProperties checked(IExtendedEntityProperties registered) {
+        if (!(registered instanceof PsiPlayerProperties)) {
+            throw new IllegalStateException("Missing or invalid Psi player properties at " + KEY);
+        }
+        return (PsiPlayerProperties) registered;
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
new file mode 100644
index 0000000..6a23aa8
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
@@ -0,0 +1,75 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.lang.reflect.InvocationTargetException;
+import java.net.URL;
+import java.net.URLClassLoader;
+import java.util.LinkedHashSet;
+import java.util.Map;
+import java.util.Set;
+
+import net.minecraft.launchwrapper.Launch;
+import net.minecraft.launchwrapper.LaunchClassLoader;
+
+final class LegacyForgeFixtureLauncher {
+
+    static void run(String scenario, File directory) throws Throwable {
+        ClassLoader context = Thread.currentThread()
+            .getContextClassLoader();
+        LaunchClassLoader original = Launch.classLoader;
+        Map<String, Object> blackboard = Launch.blackboard;
+        Set<URL> urls = new LinkedHashSet<>();
+        for (ClassLoader loader = LegacyForgeFixtureLauncher.class.getClassLoader(); loader
+            != null; loader = loader.getParent()) {
+            if (loader instanceof URLClassLoader) {
+                for (URL url : ((URLClassLoader) loader).getURLs()) {
+                    urls.add(url);
+                }
+            }
+        }
+        // JDK 9+ application loaders expose their runtime paths through this property.
+        if (urls.isEmpty()) {
+            for (String path : System.getProperty("java.class.path")
+                .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
+                urls.add(
+                    new File(path).toURI()
+                        .toURL());
+            }
+        }
+        urls.add(
+            LegacyForgeFixtureLauncher.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation());
+        for (Class<?> type : new Class<?>[] { PlayerPsiState.class, net.minecraft.entity.player.EntityPlayer.class,
+            net.minecraftforge.common.IExtendedEntityProperties.class, LaunchClassLoader.class }) {
+            URL source = type.getProtectionDomain()
+                .getCodeSource()
+                .getLocation();
+            if (!urls.contains(source)) {
+                throw new IllegalStateException("Missing runtime code source: " + source);
+            }
+        }
+        try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
+            runtime.addClassLoaderExclusion("org.junit.");
+            runtime.addClassLoaderExclusion("org.opentest4j.");
+            runtime.addTransformerExclusion("vazkii.psi.");
+            Launch.classLoader = runtime;
+            Launch.blackboard = new java.util.HashMap<>();
+            Thread.currentThread()
+                .setContextClassLoader(runtime);
+            runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
+            try {
+                runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
+                    .getMethod("run", String.class, File.class)
+                    .invoke(null, scenario, directory);
+            } catch (InvocationTargetException exception) {
+                throw exception.getCause();
+            }
+        } finally {
+            Launch.classLoader = original;
+            Launch.blackboard = blackboard;
+            Thread.currentThread()
+                .setContextClassLoader(context);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
new file mode 100644
index 0000000..5b40075
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -0,0 +1,154 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.lang.reflect.Field;
+import java.lang.reflect.Method;
+
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.init.Bootstrap;
+import net.minecraft.launchwrapper.LaunchClassLoader;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.IExtendedEntityProperties;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
+
+import cpw.mods.fml.common.DummyModContainer;
+import cpw.mods.fml.common.LoadController;
+import cpw.mods.fml.common.Loader;
+import cpw.mods.fml.common.ModMetadata;
+import cpw.mods.fml.relauncher.FMLInjectionData;
+
+public final class LegacyForgeFixtureRuntime {
+
+    public static void run(String scenario, File directory) throws Exception {
+        assertSame(
+            LegacyForgeFixtureRuntime.class.getClassLoader(),
+            cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer.class.getClassLoader());
+        EntityConstructing constructing = EntityConstructing.class.getConstructor()
+            .newInstance();
+        Clone clone = Clone.class.getConstructor()
+            .newInstance();
+        assertNotSame(
+            constructing.getListenerList(),
+            clone.getListenerList(),
+            "Official event transformation required");
+        Method build = FMLInjectionData.class.getDeclaredMethod("build", File.class, LaunchClassLoader.class);
+        build.setAccessible(true);
+        build.invoke(null, directory, LegacyForgeFixtureRuntime.class.getClassLoader());
+        Loader.injectData(FMLInjectionData.data());
+        Loader loader = Loader.instance();
+        LoadController controller = new LoadController(loader);
+        // Vanilla bootstraps before FML installs its controller; null chooses minecraft: keys.
+        set(loader, "modController", null);
+        Bootstrap.func_151354_b();
+        assertNotNull(net.minecraft.init.Blocks.fire);
+        assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
+        assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
+        set(loader, "modController", controller);
+        ModMetadata metadata = new ModMetadata();
+        metadata.modId = "psi_fixture";
+        metadata.name = "Psi fixture";
+        metadata.version = "1";
+        set(controller, "activeContainer", new DummyModContainer(metadata));
+        if (scenario.equals("environment")) return;
+        if (scenario.startsWith("lifecycle-")) {
+            LegacyLifecycleScenarios.run(scenario, directory);
+            return;
+        }
+        World world = LegacyPlayerFixture.world(directory);
+        EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
+        EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
+        if (scenario.equals("owners")) {
+            PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
+            assertSame(oldData, PsiPlayerProperties.attach(oldPlayer));
+            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
+            assertSame(oldPlayer, oldData.boundPlayer());
+            oldData.state()
+                .availablePsi(100);
+            NBTTagCompound nested = new NBTTagCompound();
+            nested.setInteger("addon", 8);
+            oldData.getCustomData()
+                .setTag("nested", nested);
+            oldData.init(oldPlayer, world);
+            assertEquals(
+                100,
+                oldData.state()
+                    .availablePsi());
+            assertEquals(
+                8,
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            PsiPlayerProperties newData = PsiPlayerProperties.attach(newPlayer);
+            newData.copyFrom(oldData);
+            assertEquals(
+                oldData.state()
+                    .write(),
+                newData.state()
+                    .write());
+            assertSame(newPlayer, newData.boundPlayer());
+            assertEquals(
+                100,
+                newData.state()
+                    .availablePsi());
+            newData.state()
+                .availablePsi(50);
+            newData.getCustomData()
+                .getCompoundTag("nested")
+                .setInteger("addon", 9);
+            assertEquals(
+                100,
+                oldData.state()
+                    .availablePsi());
+            assertEquals(
+                8,
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            oldData.state()
+                .availablePsi(200);
+            oldData.getCustomData()
+                .getCompoundTag("nested")
+                .setInteger("addon", 7);
+            assertEquals(
+                50,
+                newData.state()
+                    .availablePsi());
+            assertEquals(
+                9,
+                newData.getCustomData()
+                    .getCompoundTag("nested")
+                    .getInteger("addon"));
+            oldData.init(newPlayer, world);
+            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
+            assertSame(newPlayer, oldData.boundPlayer(), "get must never rebind shared properties");
+            assertThrows(IllegalArgumentException.class, () -> oldData.init(null, world));
+            assertThrows(
+                IllegalArgumentException.class,
+                () -> oldData.init(new net.minecraft.entity.item.EntityItem(world), world));
+        } else if (scenario.equals("collision")) {
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
+            oldPlayer.registerExtendedProperties(PsiPlayerProperties.KEY, new IExtendedEntityProperties() {
+
+                public void init(net.minecraft.entity.Entity entity, World ownerWorld) {}
+
+                public void saveNBTData(NBTTagCompound tag) {}
+
+                public void loadNBTData(NBTTagCompound tag) {}
+            });
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
+            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.attach(oldPlayer));
+            assertNull(oldPlayer.getExtendedProperties(PsiPlayerProperties.KEY + "1"));
+        } else throw new IllegalArgumentException(scenario);
+    }
+
+    private static void set(Object target, String name, Object value) throws Exception {
+        Field field = target.getClass()
+            .getDeclaredField(name);
+        field.setAccessible(true);
+        field.set(target, value);
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java
new file mode 100644
index 0000000..23fe59e
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java
@@ -0,0 +1,235 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.util.UUID;
+
+import net.minecraft.entity.ai.attributes.AttributeModifier;
+import net.minecraft.entity.ai.attributes.IAttribute;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraft.world.World;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+
+public final class LegacyLifecycleScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        java.lang.reflect.Method preInit = vazkii.psi.Psi.class
+            .getMethod("preInit", cpw.mods.fml.common.event.FMLPreInitializationEvent.class);
+        assertNotNull(preInit.getAnnotation(cpw.mods.fml.common.Mod.EventHandler.class));
+        preInit.invoke(
+            new vazkii.psi.Psi(),
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        World world = LegacyPlayerFixture.world(directory);
+        if (scenario.equals("lifecycle-attributes")) {
+            ConstructionProbe probe = new ConstructionProbe();
+            MinecraftForge.EVENT_BUS.register(probe);
+            EntityPlayer player = LegacyPlayerFixture.player(world, "attributes");
+            assertTrue(probe.sawEarlyPlayer, "actual constructor event precedes inventory/profile initialization");
+            PsiPlayerProperties data = PsiPlayerProperties.get(player);
+            assertSame(player, data.boundPlayer());
+            assertEquals(
+                0,
+                data.state()
+                    .availablePsi());
+            assertEquals(
+                0,
+                data.state()
+                    .regenCooldown());
+            assertFalse(
+                data.state()
+                    .overflowed());
+            assertEquals(5000, data.getTotalPsi());
+            assertEquals(25, data.getRegenPerTick());
+            assertAttribute(player, PsiPlayerAttributes.TOTAL_PSI, "psi.total_psi", 5000);
+            assertAttribute(player, PsiPlayerAttributes.REGEN, "psi.regen", 25);
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .setBaseValue(6000);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .setBaseValue(30);
+            PsiPlayerAttributes.register(player);
+            assertEquals(6000, data.getTotalPsi());
+            assertEquals(30, data.getRegenPerTick());
+            AttributeModifier capacity = new AttributeModifier(UUID.randomUUID(), "capacity", 0.5, 2);
+            AttributeModifier regen = new AttributeModifier(UUID.randomUUID(), "regen", 2.75, 0);
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .applyModifier(capacity);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .applyModifier(regen);
+            PsiPlayerAttributes.register(player);
+            assertEquals(9000, data.getTotalPsi());
+            assertEquals(32, data.getRegenPerTick());
+            assertSame(
+                capacity,
+                player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                    .getModifier(capacity.getID()));
+            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
+                .removeModifier(capacity);
+            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
+                .removeModifier(regen);
+            for (IAttribute attribute : new IAttribute[] { PsiPlayerAttributes.TOTAL_PSI, PsiPlayerAttributes.REGEN }) {
+                player.getEntityAttribute(attribute)
+                    .setBaseValue(-1);
+                assertEquals(
+                    0,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+                player.getEntityAttribute(attribute)
+                    .setBaseValue((double) Integer.MAX_VALUE + 100);
+                assertEquals(
+                    Integer.MAX_VALUE,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+                player.getEntityAttribute(attribute)
+                    .setBaseValue(12.9);
+                assertEquals(
+                    12,
+                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
+            }
+            assertEquals(
+                0,
+                data.state()
+                    .availablePsi());
+            PsiPlayerProperties unbound = new PsiPlayerProperties();
+            assertEquals(5000, unbound.getTotalPsi());
+            assertEquals(25, unbound.getRegenPerTick());
+            assertEquals(5000, PsiPlayerAttributes.totalPsi(null));
+            assertEquals(25, PsiPlayerAttributes.regenPerTick(null));
+            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(world);
+            assertNull(item.getExtendedProperties(PsiPlayerProperties.KEY));
+            net.minecraft.entity.monster.EntityZombie mob = new net.minecraft.entity.monster.EntityZombie(world);
+            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
+            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.REGEN));
+            MinecraftForge.EVENT_BUS.unregister(probe);
+            MinecraftForge.EVENT_BUS.unregister(PsiPlayerLifecycle.INSTANCE);
+            EntityPlayer unregistered = LegacyPlayerFixture.player(world, "unregistered");
+            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
+            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.REGEN));
+            assertEquals(5000, PsiPlayerAttributes.totalPsi(unregistered));
+            assertEquals(25, PsiPlayerAttributes.regenPerTick(unregistered));
+        } else {
+            boolean transfer = scenario.equals("lifecycle-transfer");
+            world.getGameRules()
+                .setOrCreateGameRule("keepInventory", String.valueOf(scenario.equals("lifecycle-keep")));
+            EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
+            EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
+            PsiPlayerProperties oldData = PsiPlayerProperties.get(oldPlayer);
+            NBTTagCompound tag = new NBTTagCompound();
+            NBTTagCompound state = new NBTTagCompound();
+            state.setInteger("availablePsi", 1234);
+            state.setInteger("regenCd", 17);
+            state.setBoolean("overflowed", true);
+            state.setDouble("eidosAnchorX", 1.25);
+            state.setDouble("eidosAnchorY", -2.5);
+            state.setDouble("eidosAnchorZ", 3.75);
+            state.setDouble("eidosAnchorPitch", -45.5);
+            state.setDouble("eidosAnchorYaw", 120.25);
+            state.setInteger("eidosAnchorTime", 97);
+            NBTTagCompound extension = new NBTTagCompound();
+            extension.setString("value", "future");
+            state.setTag("external", extension);
+            tag.setTag("PsiData", state);
+            oldData.loadNBTData(tag);
+            NBTTagCompound nested = new NBTTagCompound();
+            nested.setInteger("addon", 8);
+            oldData.getCustomData()
+                .setTag("nested", nested);
+            PlayerPsiState oldState = oldData.state();
+            NBTTagCompound before = oldData.state()
+                .write();
+            newPlayer.clonePlayer(oldPlayer, transfer);
+            PsiPlayerProperties newData = PsiPlayerProperties.get(newPlayer);
+            assertSame(newPlayer, newData.boundPlayer());
+            assertEquals(
+                before,
+                newData.state()
+                    .write());
+            assertEquals(
+                1234,
+                newData.state()
+                    .availablePsi());
+            assertEquals(
+                17,
+                newData.state()
+                    .regenCooldown());
+            assertTrue(
+                newData.state()
+                    .overflowed());
+            NBTTagCompound copied = newData.state()
+                .write();
+            assertEquals(1.25, copied.getDouble("eidosAnchorX"));
+            assertEquals(-2.5, copied.getDouble("eidosAnchorY"));
+            assertEquals(3.75, copied.getDouble("eidosAnchorZ"));
+            assertEquals(-45.5, copied.getDouble("eidosAnchorPitch"));
+            assertEquals(120.25, copied.getDouble("eidosAnchorYaw"));
+            assertEquals(97, copied.getInteger("eidosAnchorTime"));
+            assertEquals(
+                "future",
+                copied.getCompoundTag("external")
+                    .getString("value"));
+            if (transfer) {
+                assertSame(oldData, newData);
+                assertSame(oldState, newData.state());
+                assertSame(newData, PsiPlayerProperties.get(oldPlayer));
+                assertSame(newPlayer, newData.boundPlayer());
+            } else {
+                assertNotSame(oldData, newData);
+                assertNotSame(oldData.state(), newData.state());
+                assertSame(oldPlayer, oldData.boundPlayer());
+                newData.getCustomData()
+                    .getCompoundTag("nested")
+                    .setInteger("addon", 9);
+                newData.state()
+                    .availablePsi(100);
+                assertEquals(
+                    8,
+                    oldData.getCustomData()
+                        .getCompoundTag("nested")
+                        .getInteger("addon"));
+                assertEquals(
+                    1234,
+                    oldData.state()
+                        .availablePsi());
+                oldData.getCustomData()
+                    .getCompoundTag("nested")
+                    .setInteger("addon", 7);
+                assertEquals(
+                    9,
+                    newData.getCustomData()
+                        .getCompoundTag("nested")
+                        .getInteger("addon"));
+            }
+        }
+    }
+
+    private static void assertAttribute(EntityPlayer player, IAttribute attribute, String name, double value) {
+        assertEquals(name, attribute.getAttributeUnlocalizedName());
+        assertEquals(value, attribute.getDefaultValue());
+        assertEquals(
+            value,
+            player.getEntityAttribute(attribute)
+                .getBaseValue());
+        assertTrue(attribute.getShouldWatch());
+        assertEquals(0, attribute.clampValue(-1));
+        assertEquals(Integer.MAX_VALUE, attribute.clampValue((double) Integer.MAX_VALUE + 100));
+    }
+
+    public static final class ConstructionProbe {
+
+        boolean sawEarlyPlayer;
+
+        @SubscribeEvent
+        public void constructing(EntityConstructing event) {
+            if (event.entity instanceof EntityPlayer) {
+                EntityPlayer player = (EntityPlayer) event.entity;
+                assertNull(player.inventory);
+                assertNull(player.getGameProfile());
+                sawEarlyPlayer = true;
+            }
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java
new file mode 100644
index 0000000..d7bc342
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java
@@ -0,0 +1,70 @@
+package vazkii.psi.common.legacy.player;
+
+import java.io.File;
+import java.util.UUID;
+
+import net.minecraft.entity.Entity;
+import net.minecraft.entity.player.EntityPlayer;
+import net.minecraft.profiler.Profiler;
+import net.minecraft.util.IChatComponent;
+import net.minecraft.world.World;
+import net.minecraft.world.WorldProviderSurface;
+import net.minecraft.world.WorldSettings;
+import net.minecraft.world.WorldType;
+import net.minecraft.world.chunk.IChunkProvider;
+import net.minecraft.world.gen.ChunkProviderFlat;
+import net.minecraft.world.storage.SaveHandler;
+
+import com.mojang.authlib.GameProfile;
+
+final class LegacyPlayerFixture {
+
+    static World world(File directory) {
+        return new FixtureWorld(directory);
+    }
+
+    static EntityPlayer player(World world, String name) {
+        return new FixturePlayer(world, name);
+    }
+
+    private static final class FixtureWorld extends World {
+
+        FixtureWorld(File directory) {
+            super(
+                new SaveHandler(directory, "world", false),
+                "world",
+                new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
+                new WorldProviderSurface(),
+                new Profiler());
+        }
+
+        protected IChunkProvider createChunkProvider() {
+            return new ChunkProviderFlat(this, 1L, false, null);
+        }
+
+        protected int func_152379_p() {
+            return 0;
+        }
+
+        public Entity getEntityByID(int id) {
+            return null;
+        }
+    }
+
+    private static final class FixturePlayer extends EntityPlayer {
+
+        FixturePlayer(World world, String name) {
+            super(world, new GameProfile(UUID.randomUUID(), name));
+        }
+
+        public void addChatMessage(IChatComponent message) {}
+
+        public boolean canCommandSenderUseCommand(int permissionLevel, String command) {
+            return false;
+        }
+
+        public net.minecraft.util.ChunkCoordinates getPlayerCoordinates() {
+            return new net.minecraft.util.ChunkCoordinates(0, 64, 0);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java
new file mode 100644
index 0000000..f82c85b
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java
@@ -0,0 +1,35 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiPlayerLifecycleTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void constructorRegistersRealAttributesWithoutFillingEnergy() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-attributes", directory.toFile());
+    }
+
+    @Test
+    void deathCloneDeepCopiesState() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-death", directory.toFile());
+    }
+
+    @Test
+    void keepInventoryDeathCloneDeepCopiesState() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-keep", directory.toFile());
+    }
+
+    @Test
+    void dimensionCloneTransfersOwnershipWithoutLookupRebinding() throws Throwable {
+        LegacyForgeFixtureLauncher.run("lifecycle-transfer", directory.toFile());
+    }
+
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java
new file mode 100644
index 0000000..6974e7e
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java
@@ -0,0 +1,239 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.nio.file.Path;
+
+import net.minecraft.nbt.NBTTagCompound;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiPlayerPropertiesTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void officialForgeEnvironmentIsReady() throws Throwable {
+        LegacyForgeFixtureLauncher.run("environment", directory.toFile());
+    }
+
+    @Test
+    void bindsRealPlayersAndCopiesWithoutSharingOwnersOrData() throws Throwable {
+        LegacyForgeFixtureLauncher.run("owners", directory.toFile());
+    }
+
+    @Test
+    void rejectsMissingAndWrongTypedRegistration() throws Throwable {
+        LegacyForgeFixtureLauncher.run("collision", directory.toFile());
+    }
+
+    @Test
+    void canonicalRoundTripPreservesExtensionsAndDoesNotAliasInputsOrOutputs() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        assertNull(properties.boundPlayer());
+        NBTTagCompound input = canonical();
+        properties.loadNBTData(input);
+        assertEquals(
+            1234,
+            properties.state()
+                .availablePsi());
+        assertEquals(
+            17,
+            properties.state()
+                .regenCooldown());
+        assertTrue(
+            properties.state()
+                .overflowed());
+        input.getCompoundTag("PsiData")
+            .getCompoundTag("external")
+            .setString("value", "changed");
+        input.getCompoundTag("PsiData")
+            .getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setInteger("addon", 0);
+        properties.state()
+            .availablePsi(900);
+        NBTTagCompound saved = new NBTTagCompound();
+        saved.setString("CustomHost", "keep");
+        saved.setTag("ForgeData", legacy(50).getCompoundTag("ForgeData"));
+        NBTTagCompound priorLegacy = (NBTTagCompound) saved.getCompoundTag("ForgeData")
+            .copy();
+        properties.saveNBTData(saved);
+        assertEquals("keep", saved.getString("CustomHost"));
+        assertEquals(priorLegacy, saved.getCompoundTag("ForgeData"));
+        NBTTagCompound data = saved.getCompoundTag("PsiData");
+        assertEquals(900, data.getInteger("availablePsi"));
+        assertEquals(17, data.getInteger("regenCd"));
+        assertTrue(data.getBoolean("overflowed"));
+        assertEquals(1.25, data.getDouble("eidosAnchorX"));
+        assertEquals(-2.5, data.getDouble("eidosAnchorY"));
+        assertEquals(3.75, data.getDouble("eidosAnchorZ"));
+        assertEquals(-45.5, data.getDouble("eidosAnchorPitch"));
+        assertEquals(120.25, data.getDouble("eidosAnchorYaw"));
+        assertEquals(97, data.getInteger("eidosAnchorTime"));
+        assertEquals(
+            "future",
+            data.getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            8,
+            data.getCompoundTag("customData")
+                .getCompoundTag("nested")
+                .getInteger("addon"));
+        data.getCompoundTag("customData")
+            .getCompoundTag("nested")
+            .setInteger("addon", 0);
+        data.getCompoundTag("external")
+            .setString("value", "changed");
+        NBTTagCompound again = new NBTTagCompound();
+        properties.saveNBTData(again);
+        assertEquals(
+            "future",
+            again.getCompoundTag("PsiData")
+                .getCompoundTag("external")
+                .getString("value"));
+        assertEquals(
+            8,
+            properties.getCustomData()
+                .getCompoundTag("nested")
+                .getInteger("addon"));
+    }
+
+    @Test
+    void legacyFallbackCanonicalPriorityAndInvalidPathsReplaceStateWithoutMutatingInput() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        NBTTagCompound input = legacy(50);
+        NBTTagCompound before = (NBTTagCompound) input.copy();
+        properties.loadNBTData(input);
+        assertEquals(
+            50,
+            properties.state()
+                .availablePsi());
+        assertEquals(before, input);
+        input.setTag("PsiData", canonical().getCompoundTag("PsiData"));
+        properties.loadNBTData(input);
+        assertEquals(
+            1234,
+            properties.state()
+                .availablePsi());
+        input.setString("PsiData", "wrong");
+        properties.loadNBTData(input);
+        assertEquals(
+            50,
+            properties.state()
+                .availablePsi());
+        for (String path : new String[] { "missing", "canonical", "forge", "persisted", "data" }) {
+            properties.loadNBTData(canonical());
+            NBTTagCompound invalid = new NBTTagCompound();
+            if (path.equals("canonical")) invalid.setString("PsiData", "wrong");
+            if (path.equals("forge")) invalid.setString("ForgeData", "wrong");
+            if (path.equals("persisted")) {
+                NBTTagCompound forge = new NBTTagCompound();
+                forge.setString("PlayerPersisted", "wrong");
+                invalid.setTag("ForgeData", forge);
+            }
+            if (path.equals("data")) {
+                invalid = legacy(50);
+                invalid.getCompoundTag("ForgeData")
+                    .getCompoundTag("PlayerPersisted")
+                    .setString("PsiData", "wrong");
+            }
+            NBTTagCompound unchanged = (NBTTagCompound) invalid.copy();
+            properties.loadNBTData(invalid);
+            assertEquals(
+                0,
+                properties.state()
+                    .availablePsi(),
+                path);
+            assertEquals(
+                0,
+                properties.state()
+                    .regenCooldown(),
+                path);
+            assertFalse(
+                properties.state()
+                    .overflowed(),
+                path);
+            assertTrue(
+                properties.getCustomData()
+                    .hasNoTags(),
+                path);
+            assertFalse(
+                properties.state()
+                    .write()
+                    .hasKey("external"),
+                path);
+            assertEquals(unchanged, invalid);
+        }
+    }
+
+    @Test
+    void ownerCustomDataIsMutableLazyAndTracksStateSetterWhilePublicGetterIsIsolated() {
+        PsiPlayerProperties properties = new PsiPlayerProperties();
+        assertFalse(
+            properties.state()
+                .write()
+                .hasKey("customData"));
+        NBTTagCompound ownerData = properties.getCustomData();
+        assertSame(ownerData, properties.getCustomData());
+        ownerData.setInteger("addon", 8);
+        properties.state()
+            .customData()
+            .setInteger("addon", 0);
+        NBTTagCompound saved = new NBTTagCompound();
+        properties.saveNBTData(saved);
+        assertEquals(
+            8,
+            saved.getCompoundTag("PsiData")
+                .getCompoundTag("customData")
+                .getInteger("addon"));
+        NBTTagCompound replacement = new NBTTagCompound();
+        replacement.setInteger("addon", 9);
+        properties.state()
+            .customData(replacement);
+        replacement.setInteger("addon", 0);
+        assertEquals(
+            9,
+            properties.getCustomData()
+                .getInteger("addon"));
+        assertNotSame(ownerData, properties.getCustomData());
+    }
+
+    private static NBTTagCompound legacy(int energy) {
+        NBTTagCompound entity = new NBTTagCompound();
+        NBTTagCompound forge = new NBTTagCompound();
+        NBTTagCompound persisted = new NBTTagCompound();
+        NBTTagCompound data = canonical().getCompoundTag("PsiData");
+        data.setInteger("availablePsi", energy);
+        persisted.setTag("PsiData", data);
+        forge.setTag("PlayerPersisted", persisted);
+        entity.setTag("ForgeData", forge);
+        return entity;
+    }
+
+    private static NBTTagCompound canonical() {
+        NBTTagCompound entity = new NBTTagCompound();
+        NBTTagCompound data = new NBTTagCompound();
+        data.setInteger("availablePsi", 1234);
+        data.setInteger("regenCd", 17);
+        data.setBoolean("overflowed", true);
+        data.setDouble("eidosAnchorX", 1.25);
+        data.setDouble("eidosAnchorY", -2.5);
+        data.setDouble("eidosAnchorZ", 3.75);
+        data.setDouble("eidosAnchorPitch", -45.5);
+        data.setDouble("eidosAnchorYaw", 120.25);
+        data.setInteger("eidosAnchorTime", 97);
+        NBTTagCompound external = new NBTTagCompound();
+        external.setString("value", "future");
+        data.setTag("external", external);
+        NBTTagCompound custom = new NBTTagCompound();
+        NBTTagCompound nested = new NBTTagCompound();
+        nested.setInteger("addon", 8);
+        custom.setTag("nested", nested);
+        data.setTag("customData", custom);
+        entity.setTag("PsiData", data);
+        return entity;
+    }
+}
