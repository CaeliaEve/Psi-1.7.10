# Review package 6600d09feae539874526c8d39296316b701bf399..89b46160ba203da0d2d4b3bb4e03da06f4ac57af

## Commits
89b4616 docs: accept CAD battery and Forge event review
fb9dfa5 feat: integrate Forge CAD stats and ItemStack batteries
155c702 docs: clarify CAD stat query order before battery reads
6fdb9c1 docs: accept static CAD component review
cee4025 fix: preserve original CAD resource bytes on checkout
89d5de3 feat: backport static CAD definitions and component items
1219566 docs: plan real CAD definitions stats and battery integration

## Files
 .gitattributes                                     |   2 +
 build.gradle.kts                                   |  16 +
 .../plans/2026-10-08-psi-legacy-cad-stats.md       | 118 +++++++
 src/main/java/vazkii/psi/Psi.java                  |   6 +
 .../vazkii/psi/api/cad/CADComponentDefinition.java |  56 ++++
 .../vazkii/psi/api/cad/CADComponentLookup.java     |  39 +++
 src/main/java/vazkii/psi/api/cad/CADStatEvent.java |  45 +++
 .../java/vazkii/psi/api/cad/EnumCADComponent.java  |  18 +
 src/main/java/vazkii/psi/api/cad/EnumCADStat.java  |  31 ++
 src/main/java/vazkii/psi/api/cad/ICAD.java         |  19 ++
 .../java/vazkii/psi/api/cad/ICADComponent.java     |  10 +
 src/main/java/vazkii/psi/common/item/ItemCAD.java  | 103 ++++++
 .../psi/common/item/base/ModCADComponents.java     |  43 +++
 .../vazkii/psi/common/item/base/ModCADItem.java    |  18 +
 .../psi/common/item/component/DefaultStats.java    |  39 +++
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
 .../legacy/player/LegacyCADItemScenarios.java      | 307 +++++++++++++++++
 .../common/legacy/player/LegacyCADScenarios.java   | 104 ++++++
 .../legacy/player/LegacyForgeFixtureLauncher.java  |  10 +-
 .../legacy/player/LegacyForgeFixtureRuntime.java   |  10 +-
 .../common/legacy/player/PsiCADComponentsTest.java |  17 +
 .../psi/common/legacy/player/PsiCADTest.java       |  27 ++
 61 files changed, 1814 insertions(+), 3 deletions(-)

## Diff
diff --git a/.gitattributes b/.gitattributes
new file mode 100644
index 0000000..623e944
--- /dev/null
+++ b/.gitattributes
@@ -0,0 +1,2 @@
+# Preserve copied CAD definitions byte-for-byte across Windows checkouts.
+/src/main/resources/data/psi/psi/cad_component/*.json -text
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
new file mode 100644
index 0000000..ce5172d
--- /dev/null
+++ b/docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md
@@ -0,0 +1,118 @@
+# CAD 静态组件、属性事件与电池实现计划
+
+> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务实现；每任务测试先行、独立规格与质量审查，最后对本计划完整变更审查。
+
+**目标：** 将当前 Psi 的静态 CAD 定义接到实际 Forge 1.7.10 注册物品、CAD ItemStack、可修改属性事件与电池上。
+
+**架构：** 独立定义注册表替代现代 Holder/Codec 注册表，保留定义优先、Java 接口回退。CAD 在旧 ItemStack NBT 中保存稳定物品 ID 和原始电池值，读取属性时发布真实 Forge CADStatEvent，创造属性通过监听器修改。客户端颜色动画、资源模型、组装 GUI、记忆/弹仓、施法成本及玩家 tick/hurt/sync 属于下一份功能规格。
+
+**技术栈：** 锁定的 Forge 10.13.4.1614、Angelica 2.2.29、GTNHLib 0.11.52、现有 Gson、JUnit 5、JDK25 编译与 Java8 runtime 输出。
+
+## 全局约束
+
+- 工作目录 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`；源目录 `E:/codex/Psi-master/Xplat`。沿用已批准独立工程与 Angelica 必需依赖路线。
+- 不修改依赖锁、关闭 verification、删除旧测试或重写已经接受的玩家/能量/编译器模块。
+- 八个 stats：EFFICIENCY/POTENCY 来自 ASSEMBLY；COMPLEXITY/PROJECTION 来自 CORE；BANDWIDTH/SOCKETS/SAVED_VECTORS 来自 SOCKET；OVERFLOW 来自 BATTERY；另有 DYE。
+- 36 静态定义的原文件从 `Xplat/src/generated/resources/data/psi/psi/cad_component/` 按字节复制。原始 ID/数字/颜色/model 不改；清单在 `docs/reviews/player-binding/evidence/cad-next-stage-definitions.json`。对应 36 件静态物品；Rainbow/Psi 两个动态染色器不注册空实现，也不计为完成。全部 38 件最终范围保留。
+- 此阶段的 JSON 解码是显式旧平台适配：type/stat 名严格匹配；跨类型 stat、非整数或超 int 范围值拒绝；允许 signed int（包括 -1）；stats 缺失为零；dye 需要颜色；颜色接受 #RRGGBB 或 int 并置 opaque alpha；assembly 的可选 model 保留。该输入校验不得声称与未运行的现代 Codec 所有异常输入完全等价。
+- Java API 定义替换保持可扩展，替换时先验证全部定义再原子发布，失败保持旧表；定义无条目才回退 ICADComponent。外部文件覆盖/重载/同步另行接入。
+- null 或 stackSize<=0 是旧版空 stack；unknown 物品 ID 读取为空，但原 NBT 不删除。常规读取不能创建/污染 NBT。现代 component slots 只保存物品身份，不能悄悄保留输入组件的 count、damage 或附加 NBT。
+- CADStatEvent 非取消事件，所有查询重新发布。创造 assembly：BANDWIDTH=9、SOCKETS=12、其他六 stats=-1；后续低优先级 addon 能继续修改。
+- 真 Forge 事件验证必须加载新鲜 Java8 production 字节码并经过官方 EventSubscriptionTransformer；不得全包排除 Psi 后宣称事件行为成功。现有 native JDK25 普通 fixture 可以精确排除，不能覆盖 CADStatEvent。
+- 只声明实际测试/build/artifact 证据；客户端、专服、联机、Angelica 渲染未运行。组件行为仍为 5/173。
+
+## 文件职责
+
+- `api/cad/EnumCADComponent.java`, `EnumCADStat.java`, `ICADComponent.java`：旧物品接口与固定 stat 来源。
+- `api/cad/CADComponentDefinition.java`：不可变定义与独立 stat/颜色/model 数据。
+- `common/legacy/cad/CADComponentRegistry.java`：JSON 读取、内置定义加载、验证与原子替换。
+- `api/cad/CADComponentLookup.java`：实际 ItemStack 与稳定物品 ID 查找、定义优先/接口回退。
+- `common/item/component/ItemCADComponent.java`, `common/item/base/ModCADComponents.java`：36 件实际静态组件注册。
+- `api/cad/ICAD.java`：本阶段 component/stat/battery 子契约，文档明确剩余 ICAD 能力尚未移植。
+- `api/cad/CADStatEvent.java`, `common/item/component/DefaultStats.java`：真实事件与创造监听器。
+- `common/item/ItemCAD.java`, `common/item/base/ModCADItem.java`：实际单件 CAD、槽存储和电池行为。
+- 既有 `Psi.java`：preInit 接入注册。
+- `CADComponentRegistryTest`：独立解码与替换行为；`LegacyCADScenarios` 与外层 `PsiCADComponentsTest`/`PsiCADTest`：实际注册/NBT/事件场景。
+- `build.gradle.kts` 与既有 `LegacyForgeFixtureLauncher/Runtime`：明确新鲜降级 classes 优先，必要的 fixture Java8 编译及 classloader bridge。
+
+## 任务 1：静态定义、查找与实际组件物品
+
+**创建：** 上述 enum、ICADComponent、definition、registry、lookup、ItemCADComponent、ModCADComponents；36 原 JSON、显式内置 ID 清单。测试文件放在既有测试结构内；实际 Forge 场景仍通过当前 player fixture launcher。
+**修改：** `Psi.preInit` 调用 `ModCADComponents.register()`；fixture runtime 可以路由 `cad-components-` 场景到新的 `LegacyCADScenarios`，不复制游戏 bootstrap。
+
+- [x] 先编写失败测试。pure registry 使用字面量期待：iron efficiency=70/potency=100，basic battery overflow=100，basic socket bandwidth=5/sockets=4/saved_vectors=7，red color=0xFFFF0000，creative assembly efficiency/potency=-1。源中其它静态项逐一与原 JSON 数据对照，不用生产 parser 算 expected。
+
+```java
+CADComponentRegistry registry = CADComponentRegistry.loadBuiltin();
+assertEquals(70, registry.get("psi:cad_assembly_iron").stat(EnumCADStat.EFFICIENCY));
+assertEquals(100, registry.get("psi:cad_battery_basic").stat(EnumCADStat.OVERFLOW));
+assertEquals(0xFFFF0000, registry.get("psi:cad_colorizer_red").color().intValue());
+```
+
+- [x] 覆盖解码跨类型 stat、unknown type/stat、缺失 dye color、非整数/溢出、可选 stats/model、signed values；构造者/访问者与 replaceAll 输入不得共享可变 map。写一个有效后非法的替换 fixture，断言失败仍保留 iron=70。
+- [x] 真 Forge 场景先用反射找缺失类并明确 AssertionError，记录 missing RED；已有类阶段运行实际行为 RED。调用真实 `Psi.preInit`，在 active `psi` container 下验证稳定 ID 查询、ItemStack NBT roundtrip、stack limit=1。断言 generic 注册物品可通过 registry 获得类型/stat；真实 addon Item implements ICADComponent 无定义时返回 77，有定义时返回 14。null/零 count/普通非组件返回空类型、stat=0。
+- [x] 运行定向测试确认预期 RED，保留日志/exit/XML；环境启动失败与功能缺失分别记录。
+
+```powershell
+./gradlew.bat test --tests '*CADComponentRegistryTest' --tests '*PsiCADComponentsTest' --rerun --offline --no-daemon --max-workers=1
+```
+
+- [x] 实现 enum 与不可变 definition，实际 Gson decode 和 builtin load；registry `get(String)` 未知返回 null，`replaceAll(Map<String,CADComponentDefinition>)` 先完整验证后替换。lookup 提供 `componentType(ItemStack)`（空为 null）、`statValue(ItemStack,EnumCADStat)`，使用全局 `ModCADComponents.definitions()`，无定义时才调用接口。definition 的 `color()` 空为 null，`model()` 返回 optional 字符串或 null。
+- [x] `ModCADComponents.register()` 幂等，先加载原始静态定义，再按稳定清单注册 36 件 ItemCADComponent；每件 maxStackSize=1，注册域固定 psi；提供 `get(String path)`、`definitions()`。`ItemCADComponent` 实现类型接口，接口 stat fallback 默认 0。不通过 fixture 写 registry 代替 production 注册。
+- [x] 定向 GREEN → format → full test/build，检查实际输出并自审。不新增客户端链接。检查 36 资源复制 SHA-256 与 source 一致、runtime base major52。提交代码及测试，完整报告写本计划 workspace `task-1-report.md`，记录实际命令、RED/GREEN、限制和提交。
+
+```powershell
+./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
+./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
+git add src build.gradle.kts
+git commit -m "feat: backport static CAD definitions and component items"
+```
+
+## 任务 2：真实 CAD 槽、Forge 属性事件与电池
+
+**创建：** ICAD 子契约、CADStatEvent、DefaultStats、ItemCAD、ModCADItem、PsiCADTest；扩展 LegacyCADScenarios。
+**修改：** Psi.preInit、build test fixture Java8 路径及 launcher。保留任务 1 与原有 tests。
+
+- [x] 先写实际 CAD 场景失败测试：注册 `psi:cad`，makeCAD 返回新 stack，setCADComponent 保存 `psi:cad_assembly_iron`/basic battery 等身份，getComponentInSlot 返回 fresh count1/damage0、无原 component NBT 的 stack。CAD copy 的替换不改变原 CAD；unknown ID/错 NBT 类型/缺槽返回 null、读后 tag 未改。
+
+```java
+ItemStack cad = ItemCAD.makeCAD(new ItemStack(ModCADComponents.get("cad_assembly_iron")),
+    new ItemStack(ModCADComponents.get("cad_battery_basic")));
+ICAD item = (ICAD) cad.getItem();
+assertEquals(70, item.getStatValue(cad, EnumCADStat.EFFICIENCY));
+item.regenPsi(cad, 250);
+assertEquals(100, item.getStoredPsi(cad));
+assertEquals(30, item.consumePsi(cad, 130));
+assertEquals(0, item.getStoredPsi(cad));
+```
+
+- [x] 测试事件：实际 preInit 注册 DefaultStats，逐 stat 验证创造结果；LOWEST addon 将 OVERFLOW 从 -1 改为 80，结果与 battery 行为立即变化，取消注册后恢复 -1。监听器检查真实 cad identity/component/statProvider/初始值，无缺槽 crash，重复查询增加 listener 次数。CADStatEvent 的 listenerList 与 EntityConstructing 不同、isCancelable=false，并断言 class resource major52 且 CodeSource 指向新鲜降级目录；测试自定义 listener 也必须 ASM5 可读。
+- [x] 编写电池测试：raw `storedPsi` 150 配置 100 显示100但查询不改150；regen(0) no-op；有限 consume(0) 不改 raw；consume(30) 从可见100写70，短缺消费130返回30并写0；零容量；raw -1 的 consume 短路；创造 capacity=-1 查询min(raw,-1)，regen inert，consume剩余0且原NBT不变；CAD copy 与 ItemStack NBT roundtrip 保留余额且独立。源的 signed int 算术不擅自 clamp 或改写公式。
+- [x] 电池/槽 read API 均不创建 NBT。Canonical 槽使用顶层 `psi:cad_components` compound 中 enum serialized name→string item ID；兼容旧 `componentASSEMBLY` 等 ItemStack compound（canonical typed key 优先），转换为物品身份。battery 保持源 legacy key `storedPsi`，无 key默认为0；保留 unknown NBT。源能力 Time/Memory 与弹仓不由此任务迁移。
+- [x] 运行 missing/behavior RED 并分类保存环境问题，之后最小实现。Forge Event 继承 `cpw.mods.fml.common.eventhandler.Event`，提供源 `getStat/getStatProvider/getCad/getComponent/getStatValue/setStatValue`。DefaultStats 用 `@SubscribeEvent` 默认优先级；CAD getStatValue 每次 MinecraftForge.EVENT_BUS.post，再返回修改值。preInit 顺序 components→CAD registration→creative listener→player lifecycle，listener 和 registration 重复调用不重复安装。
+- [x] 建立测试 task dependency 保证 fresh `downgradeMainClasses`，优先其 Java8 base目录且避开 MR现代层；禁止仅依赖旧 JAR。必要时单独 JavaCompile 以 release8 编译 test runtime/listener/scenario，显式 classpath和输出；launcher 不使用 `vazkii.psi.` transformer exclusion。保留 context loader/Launch globals finally恢复与真实 bootstrap，outer JUnit 委派。任何 event/fixture环境错误要按实际根因修复，再回到 RED。
+- [x] 实现 ICAD：`setCADComponent/getComponentInSlot/getStatValue/getStoredPsi/regenPsi/consumePsi`；ItemCAD static `makeCAD(ItemStack... components)`；剩余能力不提供返回默认值的占位函数。电池严格沿用源 min/分支/写入：
+
+```java
+// getStoredPsi: 先查询属性（发布事件），之后读 rawBattery，再取 min。
+int max = getStatValue(stack, EnumCADStat.OVERFLOW);
+return Math.min(rawBattery, max);
+// regenPsi: overflow==-1 return; current=getStoredPsi; end=Math.min(current+psi,max);
+// 仅 end!=current 写 storedPsi。
+// consumePsi: psi==0 return0; current==-1 return0;
+// current>=psi 写 current-psi 返回0；否则写0 返回 psi-current。
+```
+
+- [x] GREEN → format → full test/build；runtime字节码/入口common客户端链接检查；提交完整报告与代码，独立任务审查通过后才更新公开进度。
+
+```powershell
+./gradlew.bat test --tests '*PsiCADTest' --tests '*PsiCADComponentsTest' --tests '*PsiPlayerLifecycleTest' --rerun --offline --no-daemon --max-workers=1
+./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
+./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
+git add src build.gradle.kts
+git commit -m "feat: integrate Forge CAD stats and ItemStack batteries"
+```
+
+## 计划验收与后续接口
+
+逐任务独立审查并对计划起点到最终 head 进行整体审查；记录不确定项及实际红绿/build/artifact证据。公开 validation/progress/parity 状态只报告实现范围。继续完整移植的下一规格包括 CAD 时间/向量/弹仓、实际 spell container 与 getRealCost 的 bullet modifier、真实取消 regen/tick/hurt顺序、FML/SimpleNetworkWrapper 同步以及 Programmer/Angelica GUI/HUD。不得将本计划当作完整 CAD 或完整移植验收。
diff --git a/src/main/java/vazkii/psi/Psi.java b/src/main/java/vazkii/psi/Psi.java
index 1a179a1..dfba7c4 100644
--- a/src/main/java/vazkii/psi/Psi.java
+++ b/src/main/java/vazkii/psi/Psi.java
@@ -2,26 +2,32 @@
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
+        ModCADComponents.register();
+        ModCADItem.register();
+        DefaultStats.register();
         PsiPlayerLifecycle.register();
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
index 6a23aa8..8ff7fcb 100644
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
@@ -45,21 +51,21 @@ final class LegacyForgeFixtureLauncher {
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
index 5b40075..c2d154c 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java
@@ -42,25 +42,33 @@ public final class LegacyForgeFixtureRuntime {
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
+        if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
+            LegacyCADItemScenarios.run(scenario, directory);
+            return;
+        }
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
