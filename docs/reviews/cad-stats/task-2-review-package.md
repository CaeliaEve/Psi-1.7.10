# Review package 6fdb9c1be7608afa25b39bd041478aba1394671b..fb9dfa5cc415f001933dae11fcd51c5b5621ff73

## Commits
fb9dfa5 feat: integrate Forge CAD stats and ItemStack batteries
155c702 docs: clarify CAD stat query order before battery reads

## Files
 build.gradle.kts                                   |  16 ++
 .../plans/2026-10-08-psi-legacy-cad-stats.md       |   5 +-
 src/main/java/vazkii/psi/Psi.java                  |   6 +-
 src/main/java/vazkii/psi/api/cad/CADStatEvent.java |  45 +++
 src/main/java/vazkii/psi/api/cad/ICAD.java         |  19 ++
 src/main/java/vazkii/psi/common/item/ItemCAD.java  | 103 +++++++
 .../vazkii/psi/common/item/base/ModCADItem.java    |  18 ++
 .../psi/common/item/component/DefaultStats.java    |  39 +++
 .../legacy/player/LegacyCADItemScenarios.java      | 307 +++++++++++++++++++++
 .../legacy/player/LegacyForgeFixtureLauncher.java  |  17 +-
 .../legacy/player/LegacyForgeFixtureRuntime.java   |   4 +
 .../psi/common/legacy/player/PsiCADTest.java       |  27 ++
 12 files changed, 594 insertions(+), 12 deletions(-)

## Diff
diff --git a/build.gradle.kts b/build.gradle.kts
index 74abce6..62af0ab 100644
--- a/build.gradle.kts
+++ b/build.gradle.kts
@@ -24,21 +24,37 @@ dependencyLocking {
 // while retaining the same already resolved artifacts.
 configurations.named("lwjgl3Classpath") {
     resolutionStrategy.eachDependency {
         if (requested.group == "org.lwjgl" && requested.version == "3.4.2-SNAPSHOT") {
             useVersion("3.4.2-20260225.192616-2")
             because("Lock the timestamped LWJGL version already selected by GTNH 2.0.27")
         }
     }
 }
 
+// Forge's ASM5 transformer must read Java8 fixture listeners and a fresh Java8 event.
+val compileLegacyForgeFixtures = tasks.register<JavaCompile>("compileLegacyForgeFixtures") {
+    dependsOn(tasks.named("compileJava"))
+    source(fileTree("src/test/java") {
+        include("**/Legacy*.java")
+        exclude("**/LegacyForgeFixtureLauncher.java")
+    })
+    classpath = sourceSets["test"].compileClasspath + files(tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory })
+    destinationDirectory.set(layout.buildDirectory.dir("classes/java/legacyForgeFixtures"))
+    options.release.set(8)
+    options.compilerArgs.add("-Xlint:-options")
+}
+
 tasks.withType<Test>().configureEach {
+    dependsOn(tasks.named("downgradeMainClasses"), compileLegacyForgeFixtures)
+    systemProperty("psi.fixture.main", layout.buildDirectory.dir("tmp/downgradeMainClasses/main").get().asFile.absolutePath)
+    systemProperty("psi.fixture.classes", compileLegacyForgeFixtures.get().destinationDirectory.get().asFile.absolutePath)
     useJUnitPlatform()
     // JVMDG 1.3.5 snapshots only existing input directories when registering
     // outputs; on the first clean build this makes the convention skip tests.
     // Use compiler output providers and the native build JDK for unit tests.
     val compiledTests = tasks.named<JavaCompile>("compileTestJava").flatMap { it.destinationDirectory }
     val compiledMain = tasks.named<JavaCompile>("compileJava").flatMap { it.destinationDirectory }
     testClassesDirs = files(compiledTests)
     classpath = files(compiledTests, compiledMain) + sourceSets["test"].runtimeClasspath
     javaLauncher.set(javaToolchains.launcherFor {
         languageVersion.set(JavaLanguageVersion.of(25))
diff --git a/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md b/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md
index 23a5b49..b3004aa 100644
--- a/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md
+++ b/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md
@@ -87,22 +87,23 @@ assertEquals(0, item.getStoredPsi(cad));
 ```
 
 - [ ] 测试事件：实际 preInit 注册 DefaultStats，逐 stat 验证创造结果；LOWEST addon 将 OVERFLOW 从 -1 改为 80，结果与 battery 行为立即变化，取消注册后恢复 -1。监听器检查真实 cad identity/component/statProvider/初始值，无缺槽 crash，重复查询增加 listener 次数。CADStatEvent 的 listenerList 与 EntityConstructing 不同、isCancelable=false，并断言 class resource major52 且 CodeSource 指向新鲜降级目录；测试自定义 listener 也必须 ASM5 可读。
 - [ ] 编写电池测试：raw `storedPsi` 150 配置 100 显示100但查询不改150；regen(0) no-op；有限 consume(0) 不改 raw；consume(30) 从可见100写70，短缺消费130返回30并写0；零容量；raw -1 的 consume 短路；创造 capacity=-1 查询min(raw,-1)，regen inert，consume剩余0且原NBT不变；CAD copy 与 ItemStack NBT roundtrip 保留余额且独立。源的 signed int 算术不擅自 clamp 或改写公式。
 - [ ] 电池/槽 read API 均不创建 NBT。Canonical 槽使用顶层 `psi:cad_components` compound 中 enum serialized name→string item ID；兼容旧 `componentASSEMBLY` 等 ItemStack compound（canonical typed key 优先），转换为物品身份。battery 保持源 legacy key `storedPsi`，无 key默认为0；保留 unknown NBT。源能力 Time/Memory 与弹仓不由此任务迁移。
 - [ ] 运行 missing/behavior RED 并分类保存环境问题，之后最小实现。Forge Event 继承 `cpw.mods.fml.common.eventhandler.Event`，提供源 `getStat/getStatProvider/getCad/getComponent/getStatValue/setStatValue`。DefaultStats 用 `@SubscribeEvent` 默认优先级；CAD getStatValue 每次 MinecraftForge.EVENT_BUS.post，再返回修改值。preInit 顺序 components→CAD registration→creative listener→player lifecycle，listener 和 registration 重复调用不重复安装。
 - [ ] 建立测试 task dependency 保证 fresh `downgradeMainClasses`，优先其 Java8 base目录且避开 MR现代层；禁止仅依赖旧 JAR。必要时单独 JavaCompile 以 release8 编译 test runtime/listener/scenario，显式 classpath和输出；launcher 不使用 `vazkii.psi.` transformer exclusion。保留 context loader/Launch globals finally恢复与真实 bootstrap，outer JUnit 委派。任何 event/fixture环境错误要按实际根因修复，再回到 RED。
 - [ ] 实现 ICAD：`setCADComponent/getComponentInSlot/getStatValue/getStoredPsi/regenPsi/consumePsi`；ItemCAD static `makeCAD(ItemStack... components)`；剩余能力不提供返回默认值的占位函数。电池严格沿用源 min/分支/写入：
 
 ```java
-// getStoredPsi
-return Math.min(rawBattery, getStatValue(stack, EnumCADStat.OVERFLOW));
+// getStoredPsi: 先查询属性（发布事件），之后读 rawBattery，再取 min。
+int max = getStatValue(stack, EnumCADStat.OVERFLOW);
+return Math.min(rawBattery, max);
 // regenPsi: overflow==-1 return; current=getStoredPsi; end=Math.min(current+psi,max);
 // 仅 end!=current 写 storedPsi。
 // consumePsi: psi==0 return0; current==-1 return0;
 // current>=psi 写 current-psi 返回0；否则写0 返回 psi-current。
 ```
 
 - [ ] GREEN → format → full test/build；runtime字节码/入口common客户端链接检查；提交完整报告与代码，独立任务审查通过后才更新公开进度。
 
 ```powershell
 ./gradlew.bat test --tests '*PsiCADTest' --tests '*PsiCADComponentsTest' --tests '*PsiPlayerLifecycleTest' --rerun --offline --no-daemon --max-workers=1
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index c085c10..dfba7c4 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -3,27 +3,31 @@
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
 import cpw.mods.fml.common.event.FMLPreInitializationEvent;
 import vazkii.psi.common.item.base.ModCADComponents;
+import vazkii.psi.common.item.base.ModCADItem;
+import vazkii.psi.common.item.component.DefaultStats;
 import vazkii.psi.common.legacy.player.PsiPlayerLifecycle;
 
 /** Forge identity for the independent 1.7.10 backport foundation. */
 @Mod(
     modid = "psi",
     name = "Psi",
     version = "1.7.10-0.1.0-foundation",
     acceptedMinecraftVersions = "[1.7.10]",
     dependencies = "required-after:angelica@[2.2.29,);required-after:gtnhlib@[0.11.52,)")
 public final class Psi {
 
     @Mod.EventHandler
     public void preInit(FMLPreInitializationEvent event) {
-        PsiPlayerLifecycle.register();
         ModCADComponents.register();
+        ModCADItem.register();
+        DefaultStats.register();
+        PsiPlayerLifecycle.register();
     }
 }
diff --git a/src/main/java/vazkii/psi/api/cad/CADStatEvent.java b/src/main/java/vazkii/psi/api/cad/CADStatEvent.java
new file mode 100644
index 0000000..0d747ea
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/CADStatEvent.java
@@ -0,0 +1,45 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.item.ItemStack;
+
+import cpw.mods.fml.common.eventhandler.Event;
+
+/** Non-cancelable, uncached stat query. Listeners may change the result on every read. */
+public class CADStatEvent extends Event {
+
+    private final EnumCADStat stat;
+    private final ItemStack cad;
+    private final ItemStack component;
+    private int statValue;
+
+    public CADStatEvent(EnumCADStat stat, ItemStack cad, ItemStack component, int statValue) {
+        this.stat = stat;
+        this.cad = cad;
+        this.component = component;
+        this.statValue = statValue;
+    }
+
+    public EnumCADStat getStat() {
+        return stat;
+    }
+
+    public EnumCADComponent getStatProvider() {
+        return stat.getSourceType();
+    }
+
+    public ItemStack getCad() {
+        return cad;
+    }
+
+    public ItemStack getComponent() {
+        return component;
+    }
+
+    public int getStatValue() {
+        return statValue;
+    }
+
+    public void setStatValue(int value) {
+        statValue = value;
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/ICAD.java b/src/main/java/vazkii/psi/api/cad/ICAD.java
new file mode 100644
index 0000000..09ac316
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/ICAD.java
@@ -0,0 +1,19 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.item.ItemStack;
+
+/** Legacy CAD component/stat/battery contract. Spell, memory and magazine capabilities are not yet ported. */
+public interface ICAD {
+
+    void setCADComponent(ItemStack cad, ItemStack component);
+
+    ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot);
+
+    int getStatValue(ItemStack cad, EnumCADStat stat);
+
+    int getStoredPsi(ItemStack cad);
+
+    void regenPsi(ItemStack cad, int psi);
+
+    int consumePsi(ItemStack cad, int psi);
+}
diff --git a/src/main/java/vazkii/psi/common/item/ItemCAD.java b/src/main/java/vazkii/psi/common/item/ItemCAD.java
new file mode 100644
index 0000000..b42133e
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/item/ItemCAD.java
@@ -0,0 +1,103 @@
+package vazkii.psi.common.item;
+
+import net.minecraft.item.Item;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraftforge.common.MinecraftForge;
+
+import vazkii.psi.api.cad.CADComponentLookup;
+import vazkii.psi.api.cad.CADStatEvent;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICAD;
+import vazkii.psi.common.item.base.ModCADItem;
+
+/** Legacy identity-only CAD slots and signed-int battery. Reads never allocate NBT. */
+public final class ItemCAD extends Item implements ICAD {
+
+    private static final String SLOTS = "psi:cad_components";
+    private static final String BATTERY = "storedPsi";
+
+    public ItemCAD() {
+        setMaxStackSize(1);
+        setUnlocalizedName("psi.cad");
+    }
+
+    public static ItemStack makeCAD(ItemStack... components) {
+        ItemStack result = new ItemStack(ModCADItem.CAD);
+        for (ItemStack component : components) ModCADItem.CAD.setCADComponent(result, component);
+        return result;
+    }
+
+    private static NBTTagCompound tagForWrite(ItemStack stack) {
+        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
+        return stack.getTagCompound();
+    }
+
+    @Override
+    public void setCADComponent(ItemStack cad, ItemStack component) {
+        EnumCADComponent type = CADComponentLookup.componentType(component);
+        if (type == null) return;
+        String id = (String) Item.itemRegistry.getNameForObject(component.getItem());
+        if (id == null) return;
+        NBTTagCompound root = tagForWrite(cad);
+        if (!root.hasKey(SLOTS, 10)) root.setTag(SLOTS, new NBTTagCompound());
+        root.getCompoundTag(SLOTS)
+            .setString(type.getSerializedName(), id);
+    }
+
+    @Override
+    public ItemStack getComponentInSlot(ItemStack cad, EnumCADComponent slot) {
+        if (cad == null || cad.stackSize <= 0 || !cad.hasTagCompound()) return null;
+        NBTTagCompound root = cad.getTagCompound();
+        if (root.hasKey(SLOTS, 10)) {
+            NBTTagCompound slots = root.getCompoundTag(SLOTS);
+            if (slots.hasKey(slot.getSerializedName(), 8)) {
+                Item item = (Item) Item.itemRegistry.getObject(slots.getString(slot.getSerializedName()));
+                return item == null ? null : new ItemStack(item);
+            }
+        }
+        String oldKey = "component" + slot.name();
+        if (!root.hasKey(oldKey, 10)) return null;
+        ItemStack old = ItemStack.loadItemStackFromNBT(root.getCompoundTag(oldKey));
+        return old == null || old.stackSize <= 0 ? null : new ItemStack(old.getItem());
+    }
+
+    @Override
+    public int getStatValue(ItemStack cad, EnumCADStat stat) {
+        ItemStack component = getComponentInSlot(cad, stat.getSourceType());
+        CADStatEvent event = new CADStatEvent(stat, cad, component, CADComponentLookup.statValue(component, stat));
+        MinecraftForge.EVENT_BUS.post(event);
+        return event.getStatValue();
+    }
+
+    @Override
+    public int getStoredPsi(ItemStack cad) {
+        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
+        int raw = cad.hasTagCompound() ? cad.getTagCompound()
+            .getInteger(BATTERY) : 0;
+        return Math.min(raw, max);
+    }
+
+    @Override
+    public void regenPsi(ItemStack cad, int psi) {
+        int max = getStatValue(cad, EnumCADStat.OVERFLOW);
+        if (max == -1) return;
+        int current = getStoredPsi(cad);
+        int end = Math.min(current + psi, max);
+        if (end != current) tagForWrite(cad).setInteger(BATTERY, end);
+    }
+
+    @Override
+    public int consumePsi(ItemStack cad, int psi) {
+        if (psi == 0) return 0;
+        int current = getStoredPsi(cad);
+        if (current == -1) return 0;
+        if (current >= psi) {
+            tagForWrite(cad).setInteger(BATTERY, current - psi);
+            return 0;
+        }
+        tagForWrite(cad).setInteger(BATTERY, 0);
+        return psi - current;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/item/base/ModCADItem.java b/src/main/java/vazkii/psi/common/item/base/ModCADItem.java
new file mode 100644
index 0000000..c68805d
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/item/base/ModCADItem.java
@@ -0,0 +1,18 @@
+package vazkii.psi.common.item.base;
+
+import cpw.mods.fml.common.registry.GameRegistry;
+import vazkii.psi.common.item.ItemCAD;
+
+public final class ModCADItem {
+
+    public static final ItemCAD CAD = new ItemCAD();
+    private static boolean registered;
+
+    private ModCADItem() {}
+
+    public static synchronized void register() {
+        if (registered) return;
+        GameRegistry.registerItem(CAD, "cad", "psi");
+        registered = true;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/item/component/DefaultStats.java b/src/main/java/vazkii/psi/common/item/component/DefaultStats.java
new file mode 100644
index 0000000..a633e80
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/item/component/DefaultStats.java
@@ -0,0 +1,39 @@
+package vazkii.psi.common.item.component;
+
+import net.minecraft.item.ItemStack;
+import net.minecraftforge.common.MinecraftForge;
+
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import vazkii.psi.api.cad.CADStatEvent;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.ICAD;
+import vazkii.psi.common.item.base.ModCADComponents;
+
+/** Default-priority creative stats remain editable by later addon listeners. */
+public final class DefaultStats {
+
+    private static boolean registered;
+
+    public static synchronized void register() {
+        if (registered) return;
+        MinecraftForge.EVENT_BUS.register(new DefaultStats());
+        registered = true;
+    }
+
+    @SubscribeEvent
+    public void onStat(CADStatEvent event) {
+        ItemStack cad = event.getCad();
+        ItemStack assembly = ((ICAD) cad.getItem()).getComponentInSlot(cad, EnumCADComponent.ASSEMBLY);
+        if (assembly == null || assembly.getItem() != ModCADComponents.get("cad_assembly_creative")) return;
+        switch (event.getStat()) {
+            case BANDWIDTH:
+                event.setStatValue(9);
+                break;
+            case SOCKETS:
+                event.setStatValue(12);
+                break;
+            default:
+                event.setStatValue(-1);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java
new file mode 100644
index 0000000..fa6a31a
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyCADItemScenarios.java
@@ -0,0 +1,307 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.DataInputStream;
+import java.io.File;
+
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+import net.minecraftforge.common.MinecraftForge;
+import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
+
+import cpw.mods.fml.common.eventhandler.EventPriority;
+import cpw.mods.fml.common.eventhandler.SubscribeEvent;
+import vazkii.psi.api.cad.CADStatEvent;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICAD;
+import vazkii.psi.common.item.ItemCAD;
+import vazkii.psi.common.item.base.ModCADComponents;
+import vazkii.psi.common.item.base.ModCADItem;
+
+/** Real ItemStack/Forge scenarios: identity loss, raw-NBT mutation and missing event posts are regressions. */
+public final class LegacyCADItemScenarios {
+
+    static ItemStack component(String id) {
+        return new ItemStack(ModCADComponents.get(id));
+    }
+
+    static ItemStack cad() {
+        return ItemCAD.makeCAD(component("cad_assembly_iron"), component("cad_battery_basic"));
+    }
+
+    static ICAD api(ItemStack stack) {
+        return (ICAD) stack.getItem();
+    }
+
+    static void raw(ItemStack stack, int value) {
+        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
+        stack.getTagCompound()
+            .setInteger("storedPsi", value);
+    }
+
+    static int raw(ItemStack stack) {
+        return stack.getTagCompound()
+            .getInteger("storedPsi");
+    }
+
+    public static void run(String scenario, File directory) throws Exception {
+        vazkii.psi.Psi psi = new vazkii.psi.Psi();
+        cpw.mods.fml.common.event.FMLPreInitializationEvent init = new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+            new cpw.mods.fml.common.discovery.ASMDataTable(),
+            directory);
+        psi.preInit(init);
+        psi.preInit(init);
+        assertSame(ModCADItem.CAD, cpw.mods.fml.common.registry.GameRegistry.findItem("psi", "cad"));
+        assertEquals(1, new ItemStack(ModCADItem.CAD).getMaxStackSize());
+        if (scenario.equals("cad-slots")) slots();
+        else if (scenario.equals("cad-battery")) battery();
+        else if (scenario.equals("cad-events")) events();
+        else throw new IllegalArgumentException(scenario);
+    }
+
+    static void slots() {
+        ItemStack input = component("cad_assembly_iron");
+        input.stackSize = 5;
+        input.setItemDamage(7);
+        input.setTagCompound(new NBTTagCompound());
+        input.getTagCompound()
+            .setInteger("addon", 99);
+        ItemStack stack = ItemCAD.makeCAD(input, component("cad_battery_basic"));
+        ICAD item = api(stack);
+        assertTrue(stack.hasTagCompound(), "installed slots must be serialized");
+        assertEquals(
+            "psi:cad_assembly_iron",
+            stack.getTagCompound()
+                .getCompoundTag("psi:cad_components")
+                .getString("assembly"));
+        assertEquals(
+            "psi:cad_battery_basic",
+            stack.getTagCompound()
+                .getCompoundTag("psi:cad_components")
+                .getString("battery"));
+        ItemStack read = item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY);
+        assertEquals(1, read.stackSize);
+        assertEquals(0, read.getItemDamage());
+        assertFalse(read.hasTagCompound());
+        assertNotSame(read, item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY));
+        assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
+        ItemStack copy = stack.copy();
+        item.setCADComponent(copy, component("cad_assembly_gold"));
+        assertSame(
+            ModCADComponents.get("cad_assembly_iron"),
+            item.getComponentInSlot(stack, EnumCADComponent.ASSEMBLY)
+                .getItem());
+        ItemStack empty = ItemCAD.makeCAD();
+        assertNotSame(empty, ItemCAD.makeCAD());
+        assertNull(item.getComponentInSlot(empty, EnumCADComponent.CORE));
+        assertEquals(0, item.getStoredPsi(empty));
+        assertFalse(empty.hasTagCompound());
+        NBTTagCompound tag = new NBTTagCompound();
+        empty.setTagCompound(tag);
+        NBTTagCompound legacy = new NBTTagCompound();
+        input.writeToNBT(legacy);
+        tag.setTag("componentASSEMBLY", legacy);
+        read = item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY);
+        assertSame(input.getItem(), read.getItem());
+        assertEquals(1, read.stackSize);
+        assertFalse(read.hasTagCompound());
+        assertEquals(0, read.getItemDamage());
+        NBTTagCompound canonical = new NBTTagCompound();
+        tag.setTag("psi:cad_components", canonical);
+        canonical.setString("assembly", "missing:unknown");
+        NBTTagCompound before = (NBTTagCompound) tag.copy();
+        assertNull(item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY));
+        assertEquals(before, tag);
+        canonical.setInteger("assembly", 4);
+        assertSame(
+            input.getItem(),
+            item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY)
+                .getItem());
+        tag.removeTag("componentASSEMBLY");
+        before = (NBTTagCompound) tag.copy();
+        assertNull(item.getComponentInSlot(empty, EnumCADComponent.ASSEMBLY));
+        assertNull(item.getComponentInSlot(empty, EnumCADComponent.CORE));
+        assertEquals(before, tag);
+        item.setCADComponent(empty, null);
+        input.stackSize = 0;
+        item.setCADComponent(empty, input);
+        assertEquals(before, tag);
+    }
+
+    static void battery() throws Exception {
+        ItemStack stack = cad();
+        ICAD item = api(stack);
+        item.regenPsi(stack, 250);
+        assertEquals(100, item.getStoredPsi(stack));
+        assertEquals(30, item.consumePsi(stack, 130));
+        assertEquals(0, item.getStoredPsi(stack));
+        raw(stack, 150);
+        NBTTagCompound before = (NBTTagCompound) stack.getTagCompound()
+            .copy();
+        assertEquals(100, item.getStoredPsi(stack));
+        assertEquals(before, stack.getTagCompound());
+        item.regenPsi(stack, 0);
+        assertEquals(150, raw(stack));
+        assertEquals(0, item.consumePsi(stack, 0));
+        assertEquals(150, raw(stack));
+        assertEquals(0, item.consumePsi(stack, 30));
+        assertEquals(70, raw(stack));
+        ItemStack copy = stack.copy();
+        item.consumePsi(copy, 10);
+        assertEquals(70, raw(stack));
+        assertEquals(60, raw(copy));
+        NBTTagCompound serialized = new NBTTagCompound();
+        stack.writeToNBT(serialized);
+        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
+        net.minecraft.nbt.CompressedStreamTools.writeCompressed(serialized, bytes);
+        ItemStack restored = ItemStack.loadItemStackFromNBT(
+            net.minecraft.nbt.CompressedStreamTools
+                .readCompressed(new java.io.ByteArrayInputStream(bytes.toByteArray())));
+        assertEquals(70, api(restored).getStoredPsi(restored));
+        api(restored).consumePsi(restored, 20);
+        assertEquals(70, raw(stack));
+        assertEquals(50, raw(restored));
+        raw(stack, -1);
+        before = (NBTTagCompound) stack.getTagCompound()
+            .copy();
+        assertEquals(0, item.consumePsi(stack, 100));
+        assertEquals(before, stack.getTagCompound());
+        ItemStack zero = ItemCAD.makeCAD();
+        raw(zero, 150);
+        assertEquals(0, item.getStoredPsi(zero));
+        assertEquals(7, item.consumePsi(zero, 7));
+        assertEquals(0, raw(zero));
+        raw(stack, 10);
+        item.regenPsi(stack, -20);
+        assertEquals(-10, raw(stack));
+        raw(stack, 10);
+        assertEquals(0, item.consumePsi(stack, -5));
+        assertEquals(15, raw(stack));
+        raw(stack, 100);
+        item.regenPsi(stack, Integer.MAX_VALUE);
+        assertEquals(-2147483549, raw(stack));
+        ItemStack creative = ItemCAD.makeCAD(component("cad_assembly_creative"));
+        raw(creative, 150);
+        before = (NBTTagCompound) creative.getTagCompound()
+            .copy();
+        assertEquals(-1, item.getStoredPsi(creative));
+        item.regenPsi(creative, 250);
+        assertEquals(0, item.consumePsi(creative, 999));
+        assertEquals(before, creative.getTagCompound());
+        raw(creative, -2);
+        assertEquals(-2, item.getStoredPsi(creative));
+        raw(stack, 10);
+        BatteryWrite writer = new BatteryWrite();
+        MinecraftForge.EVENT_BUS.register(writer);
+        try {
+            assertEquals(40, item.getStoredPsi(stack), "source queries overflow before reading raw battery");
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(writer);
+        }
+    }
+
+    static void events() throws Exception {
+        ItemStack stack = cad();
+        ICAD item = api(stack);
+        CADStatEvent event = new CADStatEvent(EnumCADStat.OVERFLOW, stack, component("cad_battery_basic"), 100);
+        assertFalse(event.isCancelable());
+        assertNotSame(
+            EntityConstructing.class.getConstructor()
+                .newInstance()
+                .getListenerList(),
+            event.getListenerList());
+        try (DataInputStream stream = new DataInputStream(
+            CADStatEvent.class.getResourceAsStream("CADStatEvent.class"))) {
+            assertEquals(0xCAFEBABE, stream.readInt());
+            stream.readUnsignedShort();
+            assertEquals(52, stream.readUnsignedShort());
+        }
+        try (DataInputStream stream = new DataInputStream(
+            Probe.class.getResourceAsStream("LegacyCADItemScenarios$Probe.class"))) {
+            assertEquals(0xCAFEBABE, stream.readInt());
+            stream.readUnsignedShort();
+            assertEquals(52, stream.readUnsignedShort());
+        }
+        assertTrue(
+            CADStatEvent.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation()
+                .toString()
+                .contains("downgradeMainClasses/main"));
+        Probe probe = new Probe(stack);
+        MinecraftForge.EVENT_BUS.register(probe);
+        try {
+            assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
+            assertEquals(70, item.getStatValue(stack, EnumCADStat.EFFICIENCY));
+            assertEquals(2, probe.calls);
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(probe);
+        }
+        ItemStack empty = ItemCAD.makeCAD();
+        assertEquals(0, item.getStatValue(empty, EnumCADStat.OVERFLOW));
+        assertFalse(empty.hasTagCompound());
+        ItemStack creative = ItemCAD.makeCAD(component("cad_assembly_creative"));
+        for (EnumCADStat stat : EnumCADStat.values()) assertEquals(
+            stat == EnumCADStat.BANDWIDTH ? 9 : stat == EnumCADStat.SOCKETS ? 12 : -1,
+            item.getStatValue(creative, stat));
+        Override listener = new Override();
+        MinecraftForge.EVENT_BUS.register(listener);
+        try {
+            assertEquals(80, item.getStatValue(creative, EnumCADStat.OVERFLOW));
+            item.regenPsi(creative, 250);
+            assertEquals(80, item.getStoredPsi(creative));
+            assertEquals(20, item.consumePsi(creative, 100));
+        } finally {
+            MinecraftForge.EVENT_BUS.unregister(listener);
+        }
+        assertEquals(-1, item.getStatValue(creative, EnumCADStat.OVERFLOW));
+        System.out.println(
+            "CAD_EVENT_EVIDENCE major=52 source=" + CADStatEvent.class.getProtectionDomain()
+                .getCodeSource()
+                .getLocation() + " distinctListenerList=true probePosts=" + probe.calls);
+    }
+
+    public static final class Probe {
+
+        final ItemStack expected;
+        int calls;
+
+        Probe(ItemStack expected) {
+            this.expected = expected;
+        }
+
+        @SubscribeEvent(priority = EventPriority.HIGHEST)
+        public void onStat(CADStatEvent event) {
+            assertSame(expected, event.getCad());
+            assertEquals(EnumCADStat.EFFICIENCY, event.getStat());
+            assertEquals(EnumCADComponent.ASSEMBLY, event.getStatProvider());
+            assertSame(
+                ModCADComponents.get("cad_assembly_iron"),
+                event.getComponent()
+                    .getItem());
+            assertEquals(70, event.getStatValue());
+            calls++;
+        }
+    }
+
+    public static final class Override {
+
+        @SubscribeEvent(priority = EventPriority.LOWEST)
+        public void onStat(CADStatEvent event) {
+            if (event.getStat() == EnumCADStat.OVERFLOW) {
+                assertEquals(-1, event.getStatValue());
+                event.setStatValue(80);
+            }
+        }
+    }
+
+    public static final class BatteryWrite {
+
+        @SubscribeEvent
+        public void onStat(CADStatEvent event) {
+            if (event.getStat() == EnumCADStat.OVERFLOW) raw(event.getCad(), 40);
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
index 2a02d0f..8ff7fcb 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
@@ -12,30 +12,36 @@ import net.minecraft.launchwrapper.Launch;
 import net.minecraft.launchwrapper.LaunchClassLoader;
 
 final class LegacyForgeFixtureLauncher {
 
     static void run(String scenario, File directory) throws Throwable {
         ClassLoader context = Thread.currentThread()
             .getContextClassLoader();
         LaunchClassLoader original = Launch.classLoader;
         Map<String, Object> blackboard = Launch.blackboard;
         Set<URL> urls = new LinkedHashSet<>();
+        urls.add(
+            new File(System.getProperty("psi.fixture.classes")).toURI()
+                .toURL());
+        urls.add(
+            new File(System.getProperty("psi.fixture.main")).toURI()
+                .toURL());
         for (ClassLoader loader = LegacyForgeFixtureLauncher.class.getClassLoader(); loader
             != null; loader = loader.getParent()) {
             if (loader instanceof URLClassLoader) {
                 for (URL url : ((URLClassLoader) loader).getURLs()) {
                     urls.add(url);
                 }
             }
         }
         // JDK 9+ application loaders expose their runtime paths through this property.
-        if (urls.isEmpty()) {
+        if (urls.size() == 2) {
             for (String path : System.getProperty("java.class.path")
                 .split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                 urls.add(
                     new File(path).toURI()
                         .toURL());
             }
         }
         urls.add(
             LegacyForgeFixtureLauncher.class.getProtectionDomain()
                 .getCodeSource()
@@ -45,28 +51,21 @@ final class LegacyForgeFixtureLauncher {
             URL source = type.getProtectionDomain()
                 .getCodeSource()
                 .getLocation();
             if (!urls.contains(source)) {
                 throw new IllegalStateException("Missing runtime code source: " + source);
             }
         }
         try (LaunchClassLoader runtime = new LaunchClassLoader(urls.toArray(new URL[0]))) {
             runtime.addClassLoaderExclusion("org.junit.");
             runtime.addClassLoaderExclusion("org.opentest4j.");
-            // Native JDK25 fixtures need exclusions from Forge's old ASM reader.
-            // Do not exclude api.cad as a package: CADStatEvent must be transformed.
-            for (String prefix : new String[] { "vazkii.psi.Psi", "vazkii.psi.common.legacy.player.",
-                "vazkii.psi.common.legacy.cad.", "vazkii.psi.common.legacy.spell.", "vazkii.psi.common.spell.",
-                "vazkii.psi.common.item.", "vazkii.psi.api.cad.EnumCAD", "vazkii.psi.api.cad.ICADComponent",
-                "vazkii.psi.api.cad.CADComponent" }) {
-                runtime.addTransformerExclusion(prefix);
-            }
+            // All child-loaded Psi production and fixtures are Java8. No Psi transformer exclusions.
             Launch.classLoader = runtime;
             Launch.blackboard = new java.util.HashMap<>();
             Thread.currentThread()
                 .setContextClassLoader(runtime);
             runtime.registerTransformer("cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer");
             try {
                 runtime.loadClass("vazkii.psi.common.legacy.player.LegacyForgeFixtureRuntime")
                     .getMethod("run", String.class, File.class)
                     .invoke(null, scenario, directory);
             } catch (InvocationTargetException exception) {
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
index 8f71f96..c2d154c 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -47,20 +47,24 @@ public final class LegacyForgeFixtureRuntime {
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
         metadata.modId = "psi";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
+            LegacyCADItemScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("cad-components-")) {
             LegacyCADScenarios.run(scenario, directory);
             return;
         }
         if (scenario.startsWith("lifecycle-")) {
             LegacyLifecycleScenarios.run(scenario, directory);
             return;
         }
         World world = LegacyPlayerFixture.world(directory);
         EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiCADTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiCADTest.java
new file mode 100644
index 0000000..83a5a91
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiCADTest.java
@@ -0,0 +1,27 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiCADTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void slotsStoreOnlyIdentityAndReadsDoNotMutate() throws Throwable {
+        LegacyForgeFixtureLauncher.run("cad-slots", directory.toFile());
+    }
+
+    @Test
+    void batteryUsesSourceSignedArithmeticAndIndependentNbt() throws Throwable {
+        LegacyForgeFixtureLauncher.run("cad-battery", directory.toFile());
+    }
+
+    @Test
+    void forgeEventsAreTransformedAndCreativeStatsRemainEditable() throws Throwable {
+        LegacyForgeFixtureLauncher.run("cad-events", directory.toFile());
+    }
+}
