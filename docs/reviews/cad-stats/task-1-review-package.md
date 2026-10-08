# Review package 1219566e1a359ec47dc8ec678d6d3e53c6ca96df..cee402519d29bd2143dfc0c2258f0a345ef4c551

## Commits
cee4025 fix: preserve original CAD resource bytes on checkout
89d5de3 feat: backport static CAD definitions and component items

## Files
 .gitattributes                                     |   2 +
 src/main/java/vazkii/psi/Psi.java                  |   2 +
 .../vazkii/psi/api/cad/CADComponentDefinition.java |  56 ++++
 .../vazkii/psi/api/cad/CADComponentLookup.java     |  39 +++
 .../java/vazkii/psi/api/cad/EnumCADComponent.java  |  18 +
 src/main/java/vazkii/psi/api/cad/EnumCADStat.java  |  31 ++
 .../java/vazkii/psi/api/cad/ICADComponent.java     |  10 +
 .../psi/common/item/base/ModCADComponents.java     |  43 +++
 .../common/item/component/ItemCADComponent.java    |  27 ++
 .../common/legacy/cad/CADComponentRegistry.java    | 143 ++++++++
 .../data/psi/psi/cad_component/builtin.txt         |  36 ++
 .../psi/cad_component/cad_assembly_creative.json   |   8 +
 .../cad_component/cad_assembly_ebony_psimetal.json |   8 +
 .../psi/psi/cad_component/cad_assembly_gold.json   |   8 +
 .../psi/psi/cad_component/cad_assembly_iron.json   |   8 +
 .../cad_component/cad_assembly_ivory_psimetal.json |   8 +
 .../psi/cad_component/cad_assembly_psimetal.json   |   8 +
 .../psi/psi/cad_component/cad_battery_basic.json   |   6 +
 .../psi/cad_component/cad_battery_extended.json    |   6 +
 .../psi/cad_component/cad_battery_ultradense.json  |   6 +
 .../psi/psi/cad_component/cad_colorizer_black.json |   4 +
 .../psi/psi/cad_component/cad_colorizer_blue.json  |   4 +
 .../psi/psi/cad_component/cad_colorizer_brown.json |   4 +
 .../psi/psi/cad_component/cad_colorizer_cyan.json  |   4 +
 .../psi/psi/cad_component/cad_colorizer_empty.json |   4 +
 .../psi/psi/cad_component/cad_colorizer_gray.json  |   4 +
 .../psi/psi/cad_component/cad_colorizer_green.json |   4 +
 .../cad_component/cad_colorizer_light_blue.json    |   4 +
 .../cad_component/cad_colorizer_light_gray.json    |   4 +
 .../psi/psi/cad_component/cad_colorizer_lime.json  |   4 +
 .../psi/cad_component/cad_colorizer_magenta.json   |   4 +
 .../psi/cad_component/cad_colorizer_orange.json    |   4 +
 .../psi/psi/cad_component/cad_colorizer_pink.json  |   4 +
 .../psi/cad_component/cad_colorizer_purple.json    |   4 +
 .../psi/psi/cad_component/cad_colorizer_red.json   |   4 +
 .../psi/psi/cad_component/cad_colorizer_white.json |   4 +
 .../psi/cad_component/cad_colorizer_yellow.json    |   4 +
 .../data/psi/psi/cad_component/cad_core_basic.json |   7 +
 .../psi/psi/cad_component/cad_core_conductive.json |   7 +
 .../psi/cad_component/cad_core_hyperclocked.json   |   7 +
 .../psi/cad_component/cad_core_overclocked.json    |   7 +
 .../psi/psi/cad_component/cad_core_radiative.json  |   7 +
 .../psi/psi/cad_component/cad_socket_basic.json    |   8 +
 .../psi/psi/cad_component/cad_socket_huge.json     |   8 +
 .../psi/psi/cad_component/cad_socket_large.json    |   8 +
 .../psi/cad_component/cad_socket_signaling.json    |   8 +
 .../psi/cad_component/cad_socket_transmissive.json |   8 +
 .../legacy/cad/CADComponentRegistryTest.java       | 364 +++++++++++++++++++++
 .../common/legacy/player/LegacyCADScenarios.java   | 104 ++++++
 .../legacy/player/LegacyForgeFixtureLauncher.java  |   9 +-
 .../legacy/player/LegacyForgeFixtureRuntime.java   |   6 +-
 .../common/legacy/player/PsiCADComponentsTest.java |  17 +
 52 files changed, 1114 insertions(+), 2 deletions(-)

## Diff
diff --git a/.gitattributes b/.gitattributes
new file mode 100644
index 0000000..623e944
--- /dev/null
+++ b/.gitattributes
@@ -0,0 +1,2 @@
+# Preserve copied CAD definitions byte-for-byte across Windows checkouts.
+/src/main/resources/data/psi/psi/cad_component/*.json -text
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index 1a179a1..c085c10 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -2,26 +2,28 @@
  * This class is distributed as part of the Psi Mod.
  * Get the Source Code in GitHub:
  * https://github.com/Vazkii/Psi
  * Psi is Open Source and distributed under the
  * Psi License: https://psi.vazkii.net/license.php
  */
 package vazkii.psi;
 
 import cpw.mods.fml.common.Mod;
 import cpw.mods.fml.common.event.FMLPreInitializationEvent;
+import vazkii.psi.common.item.base.ModCADComponents;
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
         PsiPlayerLifecycle.register();
+        ModCADComponents.register();
     }
 }
diff --git a/src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java b/src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java
new file mode 100644
index 0000000..bb158e9
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/CADComponentDefinition.java
@@ -0,0 +1,56 @@
+package vazkii.psi.api.cad;
+
+import java.util.Collections;
+import java.util.EnumMap;
+import java.util.Map;
+
+/** Immutable static component data; independent of modern codecs and registries. */
+public final class CADComponentDefinition {
+
+    private final EnumCADComponent type;
+    private final Map<EnumCADStat, Integer> stats;
+    private final Integer color;
+    private final String model;
+
+    public CADComponentDefinition(EnumCADComponent type, Map<EnumCADStat, Integer> stats, Integer color, String model) {
+        if (type == null || stats == null) throw new IllegalArgumentException("Component type and stats are required");
+        EnumMap<EnumCADStat, Integer> copy = new EnumMap<>(EnumCADStat.class);
+        for (Map.Entry<EnumCADStat, Integer> entry : stats.entrySet()) {
+            if (entry.getKey() == null || entry.getValue() == null
+                || entry.getKey()
+                    .getSourceType() != type)
+                throw new IllegalArgumentException("Stat does not belong to component type");
+            copy.put(entry.getKey(), entry.getValue());
+        }
+        if (type == EnumCADComponent.DYE && color == null) throw new IllegalArgumentException("Dye color is required");
+        if (type != EnumCADComponent.DYE && color != null)
+            throw new IllegalArgumentException("Only dyes define colors");
+        if (type != EnumCADComponent.ASSEMBLY && model != null)
+            throw new IllegalArgumentException("Only assemblies define models");
+        this.type = type;
+        this.stats = Collections.unmodifiableMap(copy);
+        this.color = color == null ? null : Integer.valueOf(color | 0xFF000000);
+        this.model = model;
+    }
+
+    public EnumCADComponent type() {
+        return type;
+    }
+
+    public int stat(EnumCADStat stat) {
+        Integer value = stats.get(stat);
+        return value == null ? 0 : value;
+    }
+
+    public Map<EnumCADStat, Integer> stats() {
+        return stats;
+    }
+
+    public Integer color() {
+        return color;
+    }
+
+    public String model() {
+        return model;
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/CADComponentLookup.java b/src/main/java/vazkii/psi/api/cad/CADComponentLookup.java
new file mode 100644
index 0000000..82931db
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/CADComponentLookup.java
@@ -0,0 +1,39 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.item.Item;
+import net.minecraft.item.ItemStack;
+
+import vazkii.psi.common.item.base.ModCADComponents;
+
+/** Registry definitions take precedence over the legacy item interface. Reads never create NBT. */
+public final class CADComponentLookup {
+
+    private CADComponentLookup() {}
+
+    private static boolean empty(ItemStack stack) {
+        return stack == null || stack.stackSize <= 0 || stack.getItem() == null;
+    }
+
+    private static CADComponentDefinition definition(ItemStack stack) {
+        String id = (String) Item.itemRegistry.getNameForObject(stack.getItem());
+        return id == null ? null
+            : ModCADComponents.definitions()
+                .get(id);
+    }
+
+    public static EnumCADComponent componentType(ItemStack stack) {
+        if (empty(stack)) return null;
+        CADComponentDefinition d = definition(stack);
+        if (d != null) return d.type();
+        return stack.getItem() instanceof ICADComponent ? ((ICADComponent) stack.getItem()).getComponentType(stack)
+            : null;
+    }
+
+    public static int statValue(ItemStack stack, EnumCADStat stat) {
+        if (empty(stack)) return 0;
+        CADComponentDefinition d = definition(stack);
+        if (d != null) return d.stat(stat);
+        return stack.getItem() instanceof ICADComponent ? ((ICADComponent) stack.getItem()).getCADStatValue(stack, stat)
+            : 0;
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/EnumCADComponent.java b/src/main/java/vazkii/psi/api/cad/EnumCADComponent.java
new file mode 100644
index 0000000..d6cfa4f
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/EnumCADComponent.java
@@ -0,0 +1,18 @@
+package vazkii.psi.api.cad;
+
+public enum EnumCADComponent {
+
+    ASSEMBLY,
+    CORE,
+    SOCKET,
+    BATTERY,
+    DYE;
+
+    public String getSerializedName() {
+        return name().toLowerCase(java.util.Locale.ROOT);
+    }
+
+    public String getName() {
+        return "psi.component." + getSerializedName();
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/EnumCADStat.java b/src/main/java/vazkii/psi/api/cad/EnumCADStat.java
new file mode 100644
index 0000000..c58f90e
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/EnumCADStat.java
@@ -0,0 +1,31 @@
+package vazkii.psi.api.cad;
+
+public enum EnumCADStat {
+
+    EFFICIENCY(EnumCADComponent.ASSEMBLY),
+    POTENCY(EnumCADComponent.ASSEMBLY),
+    COMPLEXITY(EnumCADComponent.CORE),
+    PROJECTION(EnumCADComponent.CORE),
+    BANDWIDTH(EnumCADComponent.SOCKET),
+    SOCKETS(EnumCADComponent.SOCKET),
+    SAVED_VECTORS(EnumCADComponent.SOCKET),
+    OVERFLOW(EnumCADComponent.BATTERY);
+
+    private final EnumCADComponent source;
+
+    EnumCADStat(EnumCADComponent s) {
+        source = s;
+    }
+
+    public EnumCADComponent getSourceType() {
+        return source;
+    }
+
+    public String getSerializedName() {
+        return name().toLowerCase(java.util.Locale.ROOT);
+    }
+
+    public String getName() {
+        return "psi.cadstat." + getSerializedName();
+    }
+}
diff --git a/src/main/java/vazkii/psi/api/cad/ICADComponent.java b/src/main/java/vazkii/psi/api/cad/ICADComponent.java
new file mode 100644
index 0000000..02fb236
--- /dev/null
+++ b/src/main/java/vazkii/psi/api/cad/ICADComponent.java
@@ -0,0 +1,10 @@
+package vazkii.psi.api.cad;
+
+import net.minecraft.item.ItemStack;
+
+public interface ICADComponent {
+
+    EnumCADComponent getComponentType(ItemStack stack);
+
+    int getCADStatValue(ItemStack stack, EnumCADStat stat);
+}
diff --git a/src/main/java/vazkii/psi/common/item/base/ModCADComponents.java b/src/main/java/vazkii/psi/common/item/base/ModCADComponents.java
new file mode 100644
index 0000000..d4f6262
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/item/base/ModCADComponents.java
@@ -0,0 +1,43 @@
+package vazkii.psi.common.item.base;
+
+import java.util.LinkedHashMap;
+import java.util.Map;
+
+import net.minecraft.item.Item;
+
+import cpw.mods.fml.common.registry.GameRegistry;
+import vazkii.psi.common.item.component.ItemCADComponent;
+import vazkii.psi.common.legacy.cad.CADComponentRegistry;
+
+/** Physical static components only. Dynamic Rainbow and Psi colorizers remain future work. */
+public final class ModCADComponents {
+
+    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
+    private static CADComponentRegistry definitions;
+    private static boolean registered;
+
+    private ModCADComponents() {}
+
+    public static synchronized void register() {
+        if (registered) return;
+        CADComponentRegistry loaded = CADComponentRegistry.loadBuiltin();
+        definitions = loaded;
+        for (String path : CADComponentRegistry.builtinPaths()) {
+            Item item = new ItemCADComponent(
+                loaded.get("psi:" + path)
+                    .type()).setUnlocalizedName("psi." + path);
+            GameRegistry.registerItem(item, path, "psi");
+            ITEMS.put(path, item);
+        }
+        registered = true;
+    }
+
+    public static Item get(String path) {
+        return ITEMS.get(path);
+    }
+
+    public static CADComponentRegistry definitions() {
+        if (definitions == null) throw new IllegalStateException("CAD components have not been initialized");
+        return definitions;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/item/component/ItemCADComponent.java b/src/main/java/vazkii/psi/common/item/component/ItemCADComponent.java
new file mode 100644
index 0000000..948ec13
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/item/component/ItemCADComponent.java
@@ -0,0 +1,27 @@
+package vazkii.psi.common.item.component;
+
+import net.minecraft.item.Item;
+import net.minecraft.item.ItemStack;
+
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICADComponent;
+
+/** A static CAD component; data is resolved through CADComponentLookup. */
+public final class ItemCADComponent extends Item implements ICADComponent {
+
+    private final EnumCADComponent type;
+
+    public ItemCADComponent(EnumCADComponent type) {
+        this.type = type;
+        setMaxStackSize(1);
+    }
+
+    public EnumCADComponent getComponentType(ItemStack stack) {
+        return type;
+    }
+
+    public int getCADStatValue(ItemStack stack, EnumCADStat stat) {
+        return 0;
+    }
+}
diff --git a/src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java b/src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java
new file mode 100644
index 0000000..29eb3cb
--- /dev/null
+++ b/src/main/java/vazkii/psi/common/legacy/cad/CADComponentRegistry.java
@@ -0,0 +1,143 @@
+package vazkii.psi.common.legacy.cad;
+
+import java.io.BufferedReader;
+import java.io.IOException;
+import java.io.InputStream;
+import java.io.InputStreamReader;
+import java.io.Reader;
+import java.nio.charset.StandardCharsets;
+import java.util.ArrayList;
+import java.util.Collections;
+import java.util.EnumMap;
+import java.util.LinkedHashMap;
+import java.util.List;
+import java.util.Map;
+
+import com.google.gson.JsonElement;
+import com.google.gson.JsonObject;
+import com.google.gson.JsonParser;
+
+import vazkii.psi.api.cad.CADComponentDefinition;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+
+/** Explicit legacy JSON adapter. External reload and synchronization are not implemented. */
+public final class CADComponentRegistry {
+
+    private static final String ROOT = "/data/psi/psi/cad_component/";
+    private volatile Map<String, CADComponentDefinition> definitions = Collections.emptyMap();
+
+    public CADComponentDefinition get(String id) {
+        return definitions.get(id);
+    }
+
+    /** Validate and snapshot the whole replacement before atomically publishing it. */
+    public void replaceAll(Map<String, CADComponentDefinition> entries) {
+        if (entries == null) throw new IllegalArgumentException("Definitions are required");
+        Map<String, CADComponentDefinition> copy = new LinkedHashMap<>();
+        for (Map.Entry<String, CADComponentDefinition> entry : entries.entrySet()) {
+            String id = entry.getKey();
+            if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || entry.getValue() == null)
+                throw new IllegalArgumentException("Invalid component definition: " + id);
+            copy.put(id, entry.getValue());
+        }
+        definitions = Collections.unmodifiableMap(copy);
+    }
+
+    public static CADComponentRegistry loadBuiltin() {
+        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
+        for (String path : builtinPaths()) {
+            try (InputStream stream = resource(ROOT + path + ".json");
+                Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
+                StringBuilder json = new StringBuilder();
+                char[] buffer = new char[1024];
+                int count;
+                while ((count = reader.read(buffer)) != -1) json.append(buffer, 0, count);
+                entries.put("psi:" + path, decode(json.toString()));
+            } catch (IOException e) {
+                throw new IllegalStateException("Cannot load CAD definition: " + path, e);
+            }
+        }
+        CADComponentRegistry result = new CADComponentRegistry();
+        result.replaceAll(entries);
+        return result;
+    }
+
+    /** Stable explicit manifest, shared by loading and physical item registration. */
+    public static List<String> builtinPaths() {
+        List<String> paths = new ArrayList<>();
+        try (BufferedReader reader = new BufferedReader(
+            new InputStreamReader(resource(ROOT + "builtin.txt"), StandardCharsets.UTF_8))) {
+            String line;
+            while ((line = reader.readLine()) != null) {
+                if (!line.isEmpty()) paths.add(line);
+            }
+        } catch (IOException e) {
+            throw new IllegalStateException("Cannot load CAD manifest", e);
+        }
+        return Collections.unmodifiableList(paths);
+    }
+
+    private static InputStream resource(String path) {
+        InputStream stream = CADComponentRegistry.class.getResourceAsStream(path);
+        if (stream == null) throw new IllegalStateException("Missing CAD resource: " + path);
+        return stream;
+    }
+
+    public static CADComponentDefinition decode(String json) {
+        try {
+            JsonObject object = new JsonParser().parse(json)
+                .getAsJsonObject();
+            String name = string(object.get("type"));
+            EnumCADComponent type = null;
+            for (EnumCADComponent candidate : EnumCADComponent.values()) if (candidate.getSerializedName()
+                .equals(name)) type = candidate;
+            if (type == null) throw new IllegalArgumentException("Unknown component type: " + name);
+            Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
+            if (object.has("stats")) {
+                for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("stats")
+                    .entrySet()) {
+                    EnumCADStat stat = null;
+                    for (EnumCADStat candidate : EnumCADStat.values()) if (candidate.getSerializedName()
+                        .equals(entry.getKey())) stat = candidate;
+                    if (stat == null || stat.getSourceType() != type)
+                        throw new IllegalArgumentException("Unknown or cross-type stat: " + entry.getKey());
+                    stats.put(stat, integer(entry.getValue()));
+                }
+            }
+            Integer color = null;
+            if (object.has("color")) {
+                JsonElement value = object.get("color");
+                if (value.isJsonPrimitive() && value.getAsJsonPrimitive()
+                    .isString()) {
+                    String hex = string(value);
+                    if (!hex.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("Color must be #RRGGBB");
+                    color = Integer.parseInt(hex.substring(1), 16);
+                } else color = integer(value);
+            }
+            String model = object.has("model") ? string(object.get("model")) : null;
+            return new CADComponentDefinition(type, stats, color, model);
+        } catch (RuntimeException e) {
+            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
+            throw new IllegalArgumentException("Invalid CAD JSON", e);
+        }
+    }
+
+    private static String string(JsonElement value) {
+        if (value == null || !value.isJsonPrimitive()
+            || !value.getAsJsonPrimitive()
+                .isString())
+            throw new IllegalArgumentException("Expected string");
+        return value.getAsString();
+    }
+
+    private static int integer(JsonElement value) {
+        if (value == null || !value.isJsonPrimitive()
+            || !value.getAsJsonPrimitive()
+                .isNumber()
+            || !value.getAsString()
+                .matches("-?(0|[1-9][0-9]*)"))
+            throw new IllegalArgumentException("Expected signed integer");
+        return Integer.parseInt(value.getAsString());
+    }
+}
diff --git a/src/main/resources/data/psi/psi/cad_component/builtin.txt b/src/main/resources/data/psi/psi/cad_component/builtin.txt
new file mode 100644
index 0000000..413143b
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/builtin.txt
@@ -0,0 +1,36 @@
+cad_assembly_creative
+cad_assembly_ebony_psimetal
+cad_assembly_gold
+cad_assembly_iron
+cad_assembly_ivory_psimetal
+cad_assembly_psimetal
+cad_battery_basic
+cad_battery_extended
+cad_battery_ultradense
+cad_colorizer_black
+cad_colorizer_blue
+cad_colorizer_brown
+cad_colorizer_cyan
+cad_colorizer_empty
+cad_colorizer_gray
+cad_colorizer_green
+cad_colorizer_light_blue
+cad_colorizer_light_gray
+cad_colorizer_lime
+cad_colorizer_magenta
+cad_colorizer_orange
+cad_colorizer_pink
+cad_colorizer_purple
+cad_colorizer_red
+cad_colorizer_white
+cad_colorizer_yellow
+cad_core_basic
+cad_core_conductive
+cad_core_hyperclocked
+cad_core_overclocked
+cad_core_radiative
+cad_socket_basic
+cad_socket_huge
+cad_socket_large
+cad_socket_signaling
+cad_socket_transmissive
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_creative.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_creative.json
new file mode 100644
index 0000000..989e817
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_creative.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_creative",
+  "stats": {
+    "efficiency": -1,
+    "potency": -1
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_ebony_psimetal.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_ebony_psimetal.json
new file mode 100644
index 0000000..74ffe6a
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_ebony_psimetal.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_ebony_psimetal",
+  "stats": {
+    "efficiency": 90,
+    "potency": 350
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_gold.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_gold.json
new file mode 100644
index 0000000..cf063ee
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_gold.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_gold",
+  "stats": {
+    "efficiency": 75,
+    "potency": 175
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_iron.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_iron.json
new file mode 100644
index 0000000..6301439
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_iron.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_iron",
+  "stats": {
+    "efficiency": 70,
+    "potency": 100
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_ivory_psimetal.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_ivory_psimetal.json
new file mode 100644
index 0000000..e186612
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_ivory_psimetal.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_ivory_psimetal",
+  "stats": {
+    "efficiency": 95,
+    "potency": 320
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_assembly_psimetal.json b/src/main/resources/data/psi/psi/cad_component/cad_assembly_psimetal.json
new file mode 100644
index 0000000..38d8c36
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_assembly_psimetal.json
@@ -0,0 +1,8 @@
+{
+  "type": "assembly",
+  "model": "psi:item/cad_psimetal",
+  "stats": {
+    "efficiency": 85,
+    "potency": 250
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_battery_basic.json b/src/main/resources/data/psi/psi/cad_component/cad_battery_basic.json
new file mode 100644
index 0000000..96fe40e
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_battery_basic.json
@@ -0,0 +1,6 @@
+{
+  "type": "battery",
+  "stats": {
+    "overflow": 100
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_battery_extended.json b/src/main/resources/data/psi/psi/cad_component/cad_battery_extended.json
new file mode 100644
index 0000000..5a59b83
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_battery_extended.json
@@ -0,0 +1,6 @@
+{
+  "type": "battery",
+  "stats": {
+    "overflow": 200
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_battery_ultradense.json b/src/main/resources/data/psi/psi/cad_component/cad_battery_ultradense.json
new file mode 100644
index 0000000..19875af
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_battery_ultradense.json
@@ -0,0 +1,6 @@
+{
+  "type": "battery",
+  "stats": {
+    "overflow": 400
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_black.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_black.json
new file mode 100644
index 0000000..d3d5cfc
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_black.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#000000"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_blue.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_blue.json
new file mode 100644
index 0000000..1b0e6de
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_blue.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#0000FF"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_brown.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_brown.json
new file mode 100644
index 0000000..edfbc72
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_brown.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#8B4513"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_cyan.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_cyan.json
new file mode 100644
index 0000000..eb85b8f
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_cyan.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#00FFFF"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_empty.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_empty.json
new file mode 100644
index 0000000..7a0a34e
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_empty.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#080808"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_gray.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_gray.json
new file mode 100644
index 0000000..3fe7f30
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_gray.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#808080"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_green.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_green.json
new file mode 100644
index 0000000..690ec08
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_green.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#00FF00"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_blue.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_blue.json
new file mode 100644
index 0000000..b623ddb
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_blue.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#9AC0CD"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_gray.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_gray.json
new file mode 100644
index 0000000..695ee26
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_light_gray.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#D3D3D3"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_lime.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_lime.json
new file mode 100644
index 0000000..7a2cf1c
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_lime.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#BFFF00"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_magenta.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_magenta.json
new file mode 100644
index 0000000..526ec23
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_magenta.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FF00FF"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_orange.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_orange.json
new file mode 100644
index 0000000..cf32d1f
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_orange.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FF681F"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_pink.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_pink.json
new file mode 100644
index 0000000..10d3623
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_pink.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FF69B4"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_purple.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_purple.json
new file mode 100644
index 0000000..01d4eb3
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_purple.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#A020F0"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_red.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_red.json
new file mode 100644
index 0000000..4826358
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_red.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FF0000"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_white.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_white.json
new file mode 100644
index 0000000..75efbaa
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_white.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FFFFFF"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_colorizer_yellow.json b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_yellow.json
new file mode 100644
index 0000000..f203ecc
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_colorizer_yellow.json
@@ -0,0 +1,4 @@
+{
+  "type": "dye",
+  "color": "#FFFF00"
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_core_basic.json b/src/main/resources/data/psi/psi/cad_component/cad_core_basic.json
new file mode 100644
index 0000000..16e22e6
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_core_basic.json
@@ -0,0 +1,7 @@
+{
+  "type": "core",
+  "stats": {
+    "complexity": 14,
+    "projection": 1
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_core_conductive.json b/src/main/resources/data/psi/psi/cad_component/cad_core_conductive.json
new file mode 100644
index 0000000..e13eb53
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_core_conductive.json
@@ -0,0 +1,7 @@
+{
+  "type": "core",
+  "stats": {
+    "complexity": 20,
+    "projection": 4
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_core_hyperclocked.json b/src/main/resources/data/psi/psi/cad_component/cad_core_hyperclocked.json
new file mode 100644
index 0000000..718ac99
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_core_hyperclocked.json
@@ -0,0 +1,7 @@
+{
+  "type": "core",
+  "stats": {
+    "complexity": 36,
+    "projection": 6
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_core_overclocked.json b/src/main/resources/data/psi/psi/cad_component/cad_core_overclocked.json
new file mode 100644
index 0000000..be33516
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_core_overclocked.json
@@ -0,0 +1,7 @@
+{
+  "type": "core",
+  "stats": {
+    "complexity": 24,
+    "projection": 3
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_core_radiative.json b/src/main/resources/data/psi/psi/cad_component/cad_core_radiative.json
new file mode 100644
index 0000000..7321afc
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_core_radiative.json
@@ -0,0 +1,7 @@
+{
+  "type": "core",
+  "stats": {
+    "complexity": 30,
+    "projection": 7
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_socket_basic.json b/src/main/resources/data/psi/psi/cad_component/cad_socket_basic.json
new file mode 100644
index 0000000..dfacd54
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_socket_basic.json
@@ -0,0 +1,8 @@
+{
+  "type": "socket",
+  "stats": {
+    "bandwidth": 5,
+    "saved_vectors": 7,
+    "sockets": 4
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_socket_huge.json b/src/main/resources/data/psi/psi/cad_component/cad_socket_huge.json
new file mode 100644
index 0000000..ee9015a
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_socket_huge.json
@@ -0,0 +1,8 @@
+{
+  "type": "socket",
+  "stats": {
+    "bandwidth": 8,
+    "saved_vectors": 21,
+    "sockets": 12
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_socket_large.json b/src/main/resources/data/psi/psi/cad_component/cad_socket_large.json
new file mode 100644
index 0000000..1ad0110
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_socket_large.json
@@ -0,0 +1,8 @@
+{
+  "type": "socket",
+  "stats": {
+    "bandwidth": 6,
+    "saved_vectors": 14,
+    "sockets": 8
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_socket_signaling.json b/src/main/resources/data/psi/psi/cad_component/cad_socket_signaling.json
new file mode 100644
index 0000000..b71c368
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_socket_signaling.json
@@ -0,0 +1,8 @@
+{
+  "type": "socket",
+  "stats": {
+    "bandwidth": 7,
+    "saved_vectors": 14,
+    "sockets": 6
+  }
+}
\ No newline at end of file
diff --git a/src/main/resources/data/psi/psi/cad_component/cad_socket_transmissive.json b/src/main/resources/data/psi/psi/cad_component/cad_socket_transmissive.json
new file mode 100644
index 0000000..7082427
--- /dev/null
+++ b/src/main/resources/data/psi/psi/cad_component/cad_socket_transmissive.json
@@ -0,0 +1,8 @@
+{
+  "type": "socket",
+  "stats": {
+    "bandwidth": 9,
+    "saved_vectors": 18,
+    "sockets": 10
+  }
+}
\ No newline at end of file
diff --git a/src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java b/src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java
new file mode 100644
index 0000000..3f0e1f7
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/cad/CADComponentRegistryTest.java
@@ -0,0 +1,364 @@
+package vazkii.psi.common.legacy.cad;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.util.Collections;
+import java.util.EnumMap;
+import java.util.LinkedHashMap;
+import java.util.Map;
+
+import org.junit.jupiter.api.Test;
+
+import vazkii.psi.api.cad.CADComponentDefinition;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+
+class CADComponentRegistryTest {
+
+    @Test
+    void builtinDefinitionsPreserveAllStaticInputs() {
+        CADComponentRegistry registry = CADComponentRegistry.loadBuiltin();
+        check(
+            registry,
+            "psi:cad_assembly_creative",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { -1, -1, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_creative");
+        check(
+            registry,
+            "psi:cad_assembly_ebony_psimetal",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { 90, 350, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_ebony_psimetal");
+        check(
+            registry,
+            "psi:cad_assembly_gold",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { 75, 175, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_gold");
+        check(
+            registry,
+            "psi:cad_assembly_iron",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { 70, 100, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_iron");
+        check(
+            registry,
+            "psi:cad_assembly_ivory_psimetal",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { 95, 320, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_ivory_psimetal");
+        check(
+            registry,
+            "psi:cad_assembly_psimetal",
+            EnumCADComponent.ASSEMBLY,
+            new int[] { 85, 250, 0, 0, 0, 0, 0, 0 },
+            null,
+            "psi:item/cad_psimetal");
+        check(
+            registry,
+            "psi:cad_battery_basic",
+            EnumCADComponent.BATTERY,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 100 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_battery_extended",
+            EnumCADComponent.BATTERY,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 200 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_battery_ultradense",
+            EnumCADComponent.BATTERY,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 400 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_black",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF000000,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_blue",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF0000FF,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_brown",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF8B4513,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_cyan",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF00FFFF,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_empty",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF080808,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_gray",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF808080,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_green",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF00FF00,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_light_blue",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFF9AC0CD,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_light_gray",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFD3D3D3,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_lime",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFBFFF00,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_magenta",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFF00FF,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_orange",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFF681F,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_pink",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFF69B4,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_purple",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFA020F0,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_red",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFF0000,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_white",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFFFFFF,
+            null);
+        check(
+            registry,
+            "psi:cad_colorizer_yellow",
+            EnumCADComponent.DYE,
+            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
+            (int) 0xFFFFFF00,
+            null);
+        check(registry, "psi:cad_core_basic", EnumCADComponent.CORE, new int[] { 0, 0, 14, 1, 0, 0, 0, 0 }, null, null);
+        check(
+            registry,
+            "psi:cad_core_conductive",
+            EnumCADComponent.CORE,
+            new int[] { 0, 0, 20, 4, 0, 0, 0, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_core_hyperclocked",
+            EnumCADComponent.CORE,
+            new int[] { 0, 0, 36, 6, 0, 0, 0, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_core_overclocked",
+            EnumCADComponent.CORE,
+            new int[] { 0, 0, 24, 3, 0, 0, 0, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_core_radiative",
+            EnumCADComponent.CORE,
+            new int[] { 0, 0, 30, 7, 0, 0, 0, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_socket_basic",
+            EnumCADComponent.SOCKET,
+            new int[] { 0, 0, 0, 0, 5, 4, 7, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_socket_huge",
+            EnumCADComponent.SOCKET,
+            new int[] { 0, 0, 0, 0, 8, 12, 21, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_socket_large",
+            EnumCADComponent.SOCKET,
+            new int[] { 0, 0, 0, 0, 6, 8, 14, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_socket_signaling",
+            EnumCADComponent.SOCKET,
+            new int[] { 0, 0, 0, 0, 7, 6, 14, 0 },
+            null,
+            null);
+        check(
+            registry,
+            "psi:cad_socket_transmissive",
+            EnumCADComponent.SOCKET,
+            new int[] { 0, 0, 0, 0, 9, 10, 18, 0 },
+            null,
+            null);
+        assertNull(registry.get("psi:unknown"));
+        assertNull(registry.get("psi:cad_colorizer_rainbow"));
+        assertNull(registry.get("psi:cad_colorizer_psi"));
+    }
+
+    private static void check(CADComponentRegistry r, String id, EnumCADComponent type, int[] values, Integer color,
+        String model) {
+        CADComponentDefinition d = r.get(id);
+        assertNotNull(d, id);
+        assertEquals(type, d.type(), id);
+        for (EnumCADStat s : EnumCADStat.values()) assertEquals(values[s.ordinal()], d.stat(s), id + ":" + s);
+        assertEquals(color, d.color(), id);
+        assertEquals(model, d.model(), id);
+    }
+
+    @Test
+    void rejectsMalformedTypedInputs() {
+        String[] invalid = { "{\"type\":\"Assembly\"}", "{\"type\":\"unknown\"}",
+            "{\"type\":\"assembly\",\"stats\":{\"overflow\":1}}", "{\"type\":\"assembly\",\"stats\":{\"wat\":1}}",
+            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":1.5}}",
+            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":2147483648}}",
+            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":\"1\"}}", "{\"type\":\"dye\"}",
+            "{\"type\":\"dye\",\"color\":\"#F00\"}", "{\"type\":\"dye\",\"color\":1.5}",
+            "{\"type\":\"core\",\"model\":\"x\"}" };
+        for (String json : invalid)
+            assertThrows(IllegalArgumentException.class, () -> CADComponentRegistry.decode(json), json);
+    }
+
+    @Test
+    void acceptsSignedStatsOptionalModelAndOpaqueColors() {
+        CADComponentDefinition d = CADComponentRegistry.decode(
+            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":-1,\"potency\":-2147483648},\"model\":\"addon:item/a\"}");
+        assertNotNull(d);
+        assertEquals(-1, d.stat(EnumCADStat.EFFICIENCY));
+        assertEquals(Integer.MIN_VALUE, d.stat(EnumCADStat.POTENCY));
+        assertEquals("addon:item/a", d.model());
+        assertEquals(
+            0,
+            CADComponentRegistry.decode("{\"type\":\"socket\"}")
+                .stat(EnumCADStat.SOCKETS));
+        assertNull(
+            CADComponentRegistry.decode("{\"type\":\"assembly\"}")
+                .model());
+        assertEquals(
+            (int) 0xFF123456,
+            CADComponentRegistry.decode("{\"type\":\"dye\",\"color\":1193046}")
+                .color());
+        assertEquals(
+            (int) 0xFFFFFFFF,
+            CADComponentRegistry.decode("{\"type\":\"dye\",\"color\":-1}")
+                .color());
+    }
+
+    @Test
+    void definitionsAndReplacementOwnTheirMaps() {
+        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
+        stats.put(EnumCADStat.EFFICIENCY, 70);
+        CADComponentDefinition d = new CADComponentDefinition(EnumCADComponent.ASSEMBLY, stats, null, null);
+        stats.put(EnumCADStat.EFFICIENCY, 4);
+        assertEquals(70, d.stat(EnumCADStat.EFFICIENCY));
+        assertThrows(
+            UnsupportedOperationException.class,
+            () -> d.stats()
+                .put(EnumCADStat.EFFICIENCY, 6));
+        CADComponentRegistry r = new CADComponentRegistry();
+        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
+        entries.put("psi:cad_assembly_iron", d);
+        r.replaceAll(entries);
+        entries.clear();
+        assertEquals(
+            70,
+            r.get("psi:cad_assembly_iron")
+                .stat(EnumCADStat.EFFICIENCY));
+        Map<String, CADComponentDefinition> broken = new LinkedHashMap<>();
+        broken.put("addon:valid", d);
+        broken.put("addon:invalid", null);
+        assertThrows(IllegalArgumentException.class, () -> r.replaceAll(broken));
+        assertEquals(
+            70,
+            r.get("psi:cad_assembly_iron")
+                .stat(EnumCADStat.EFFICIENCY));
+        assertNull(r.get("addon:valid"));
+        entries.put("INVALID ID", d);
+        assertThrows(IllegalArgumentException.class, () -> r.replaceAll(entries));
+    }
+
+    @Test
+    void constructorRejectsCrossTypeAndMissingDyeColor() {
+        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
+        stats.put(EnumCADStat.OVERFLOW, 1);
+        assertThrows(
+            IllegalArgumentException.class,
+            () -> new CADComponentDefinition(EnumCADComponent.ASSEMBLY, stats, null, null));
+        assertThrows(
+            IllegalArgumentException.class,
+            () -> new CADComponentDefinition(EnumCADComponent.DYE, Collections.emptyMap(), null, null));
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java
new file mode 100644
index 0000000..b574868
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyCADScenarios.java
@@ -0,0 +1,104 @@
+package vazkii.psi.common.legacy.player;
+
+import static org.junit.jupiter.api.Assertions.*;
+
+import java.io.File;
+import java.util.EnumMap;
+import java.util.LinkedHashMap;
+import java.util.Map;
+
+import net.minecraft.item.Item;
+import net.minecraft.item.ItemStack;
+import net.minecraft.nbt.NBTTagCompound;
+
+import cpw.mods.fml.common.registry.GameRegistry;
+import vazkii.psi.api.cad.CADComponentDefinition;
+import vazkii.psi.api.cad.CADComponentLookup;
+import vazkii.psi.api.cad.EnumCADComponent;
+import vazkii.psi.api.cad.EnumCADStat;
+import vazkii.psi.api.cad.ICADComponent;
+import vazkii.psi.common.item.base.ModCADComponents;
+
+public final class LegacyCADScenarios {
+
+    public static void run(String scenario, File directory) throws Exception {
+        new vazkii.psi.Psi().preInit(
+            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
+                new cpw.mods.fml.common.discovery.ASMDataTable(),
+                directory));
+        Item iron = ModCADComponents.get("cad_assembly_iron");
+        assertNotNull(iron, "production preInit must register components");
+        assertEquals("psi:cad_assembly_iron", Item.itemRegistry.getNameForObject(iron));
+        assertSame(iron, GameRegistry.findItem("psi", "cad_assembly_iron"));
+        ModCADComponents.register();
+        assertSame(iron, ModCADComponents.get("cad_assembly_iron"));
+        String[] paths = { "cad_assembly_creative", "cad_assembly_ebony_psimetal", "cad_assembly_gold",
+            "cad_assembly_iron", "cad_assembly_ivory_psimetal", "cad_assembly_psimetal", "cad_battery_basic",
+            "cad_battery_extended", "cad_battery_ultradense", "cad_colorizer_black", "cad_colorizer_blue",
+            "cad_colorizer_brown", "cad_colorizer_cyan", "cad_colorizer_empty", "cad_colorizer_gray",
+            "cad_colorizer_green", "cad_colorizer_light_blue", "cad_colorizer_light_gray", "cad_colorizer_lime",
+            "cad_colorizer_magenta", "cad_colorizer_orange", "cad_colorizer_pink", "cad_colorizer_purple",
+            "cad_colorizer_red", "cad_colorizer_white", "cad_colorizer_yellow", "cad_core_basic", "cad_core_conductive",
+            "cad_core_hyperclocked", "cad_core_overclocked", "cad_core_radiative", "cad_socket_basic",
+            "cad_socket_huge", "cad_socket_large", "cad_socket_signaling", "cad_socket_transmissive" };
+        for (String path : paths) {
+            Item item = ModCADComponents.get(path);
+            assertNotNull(item, path);
+            assertEquals("psi:" + path, Item.itemRegistry.getNameForObject(item));
+            assertEquals(1, new ItemStack(item).getMaxStackSize());
+            assertNotNull(CADComponentLookup.componentType(new ItemStack(item)));
+        }
+        assertNull(ModCADComponents.get("cad_colorizer_rainbow"));
+        assertNull(ModCADComponents.get("cad_colorizer_psi"));
+        ItemStack stack = new ItemStack(iron);
+        assertEquals(EnumCADComponent.ASSEMBLY, CADComponentLookup.componentType(stack));
+        assertEquals(70, CADComponentLookup.statValue(stack, EnumCADStat.EFFICIENCY));
+        assertFalse(stack.hasTagCompound());
+        NBTTagCompound tag = new NBTTagCompound();
+        stack.writeToNBT(tag);
+        ItemStack restored = ItemStack.loadItemStackFromNBT(tag);
+        assertSame(iron, restored.getItem());
+        assertEquals(70, CADComponentLookup.statValue(restored, EnumCADStat.EFFICIENCY));
+        assertFalse(restored.hasTagCompound());
+        Item ordinary = new Item();
+        GameRegistry.registerItem(ordinary, "ordinary", "psi");
+        ItemStack plain = new ItemStack(ordinary);
+        assertNull(CADComponentLookup.componentType(plain));
+        assertEquals(0, CADComponentLookup.statValue(plain, EnumCADStat.COMPLEXITY));
+        assertNull(CADComponentLookup.componentType(null));
+        assertEquals(0, CADComponentLookup.statValue(null, EnumCADStat.COMPLEXITY));
+        stack.stackSize = 0;
+        assertNull(CADComponentLookup.componentType(stack));
+        assertEquals(0, CADComponentLookup.statValue(stack, EnumCADStat.EFFICIENCY));
+        stack.stackSize = -1;
+        assertNull(CADComponentLookup.componentType(stack));
+        AddonItem addon = new AddonItem();
+        GameRegistry.registerItem(addon, "addon", "psi");
+        ItemStack addonStack = new ItemStack(addon);
+        assertEquals(EnumCADComponent.CORE, CADComponentLookup.componentType(addonStack));
+        assertEquals(77, CADComponentLookup.statValue(addonStack, EnumCADStat.COMPLEXITY));
+        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
+        stats.put(EnumCADStat.COMPLEXITY, 14);
+        CADComponentDefinition definition = new CADComponentDefinition(EnumCADComponent.CORE, stats, null, null);
+        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
+        entries.put("psi:addon", definition);
+        entries.put("psi:ordinary", definition);
+        ModCADComponents.definitions()
+            .replaceAll(entries);
+        assertEquals(14, CADComponentLookup.statValue(addonStack, EnumCADStat.COMPLEXITY));
+        assertEquals(EnumCADComponent.CORE, CADComponentLookup.componentType(plain));
+        assertEquals(14, CADComponentLookup.statValue(plain, EnumCADStat.COMPLEXITY));
+        assertEquals(0, ((ICADComponent) iron).getCADStatValue(new ItemStack(iron), EnumCADStat.EFFICIENCY));
+    }
+
+    public static final class AddonItem extends Item implements ICADComponent {
+
+        public EnumCADComponent getComponentType(ItemStack s) {
+            return EnumCADComponent.CORE;
+        }
+
+        public int getCADStatValue(ItemStack s, EnumCADStat stat) {
+            return 77;
+        }
+    }
+}
diff --git a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
index 6a23aa8..2a02d0f 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java
@@ -45,21 +45,28 @@ final class LegacyForgeFixtureLauncher {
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
-            runtime.addTransformerExclusion("vazkii.psi.");
+            // Native JDK25 fixtures need exclusions from Forge's old ASM reader.
+            // Do not exclude api.cad as a package: CADStatEvent must be transformed.
+            for (String prefix : new String[] { "vazkii.psi.Psi", "vazkii.psi.common.legacy.player.",
+                "vazkii.psi.common.legacy.cad.", "vazkii.psi.common.legacy.spell.", "vazkii.psi.common.spell.",
+                "vazkii.psi.common.item.", "vazkii.psi.api.cad.EnumCAD", "vazkii.psi.api.cad.ICADComponent",
+                "vazkii.psi.api.cad.CADComponent" }) {
+                runtime.addTransformerExclusion(prefix);
+            }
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
index 5b40075..8f71f96 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -42,25 +42,29 @@ public final class LegacyForgeFixtureRuntime {
         Loader loader = Loader.instance();
         LoadController controller = new LoadController(loader);
         // Vanilla bootstraps before FML installs its controller; null chooses minecraft: keys.
         set(loader, "modController", null);
         Bootstrap.func_151354_b();
         assertNotNull(net.minecraft.init.Blocks.fire);
         assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
         assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
         set(loader, "modController", controller);
         ModMetadata metadata = new ModMetadata();
-        metadata.modId = "psi_fixture";
+        metadata.modId = "psi";
         metadata.name = "Psi fixture";
         metadata.version = "1";
         set(controller, "activeContainer", new DummyModContainer(metadata));
         if (scenario.equals("environment")) return;
+        if (scenario.startsWith("cad-components-")) {
+            LegacyCADScenarios.run(scenario, directory);
+            return;
+        }
         if (scenario.startsWith("lifecycle-")) {
             LegacyLifecycleScenarios.run(scenario, directory);
             return;
         }
         World world = LegacyPlayerFixture.world(directory);
         EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
         EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
         if (scenario.equals("owners")) {
             PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
             assertSame(oldData, PsiPlayerProperties.attach(oldPlayer));
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiCADComponentsTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiCADComponentsTest.java
new file mode 100644
index 0000000..e531991
--- /dev/null
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiCADComponentsTest.java
@@ -0,0 +1,17 @@
+package vazkii.psi.common.legacy.player;
+
+import java.nio.file.Path;
+
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.io.TempDir;
+
+class PsiCADComponentsTest {
+
+    @TempDir
+    Path directory;
+
+    @Test
+    void actualPreInitRegistersStaticComponents() throws Throwable {
+        LegacyForgeFixtureLauncher.run("cad-components-registration", directory.toFile());
+    }
+}
