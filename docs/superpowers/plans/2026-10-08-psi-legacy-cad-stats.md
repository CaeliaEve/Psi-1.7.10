# CAD 静态组件、属性事件与电池实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务实现；每任务测试先行、独立规格与质量审查，最后对本计划完整变更审查。

**目标：** 将当前 Psi 的静态 CAD 定义接到实际 Forge 1.7.10 注册物品、CAD ItemStack、可修改属性事件与电池上。

**架构：** 独立定义注册表替代现代 Holder/Codec 注册表，保留定义优先、Java 接口回退。CAD 在旧 ItemStack NBT 中保存稳定物品 ID 和原始电池值，读取属性时发布真实 Forge CADStatEvent，创造属性通过监听器修改。客户端颜色动画、资源模型、组装 GUI、记忆/弹仓、施法成本及玩家 tick/hurt/sync 属于下一份功能规格。

**技术栈：** 锁定的 Forge 10.13.4.1614、Angelica 2.2.29、GTNHLib 0.11.52、现有 Gson、JUnit 5、JDK25 编译与 Java8 runtime 输出。

## 全局约束

- 工作目录 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`；源目录 `E:/codex/Psi-master/Xplat`。沿用已批准独立工程与 Angelica 必需依赖路线。
- 不修改依赖锁、关闭 verification、删除旧测试或重写已经接受的玩家/能量/编译器模块。
- 八个 stats：EFFICIENCY/POTENCY 来自 ASSEMBLY；COMPLEXITY/PROJECTION 来自 CORE；BANDWIDTH/SOCKETS/SAVED_VECTORS 来自 SOCKET；OVERFLOW 来自 BATTERY；另有 DYE。
- 36 静态定义的原文件从 `Xplat/src/generated/resources/data/psi/psi/cad_component/` 按字节复制。原始 ID/数字/颜色/model 不改；清单在 `docs/reviews/player-binding/evidence/cad-next-stage-definitions.json`。对应 36 件静态物品；Rainbow/Psi 两个动态染色器不注册空实现，也不计为完成。全部 38 件最终范围保留。
- 此阶段的 JSON 解码是显式旧平台适配：type/stat 名严格匹配；跨类型 stat、非整数或超 int 范围值拒绝；允许 signed int（包括 -1）；stats 缺失为零；dye 需要颜色；颜色接受 #RRGGBB 或 int 并置 opaque alpha；assembly 的可选 model 保留。该输入校验不得声称与未运行的现代 Codec 所有异常输入完全等价。
- Java API 定义替换保持可扩展，替换时先验证全部定义再原子发布，失败保持旧表；定义无条目才回退 ICADComponent。外部文件覆盖/重载/同步另行接入。
- null 或 stackSize<=0 是旧版空 stack；unknown 物品 ID 读取为空，但原 NBT 不删除。常规读取不能创建/污染 NBT。现代 component slots 只保存物品身份，不能悄悄保留输入组件的 count、damage 或附加 NBT。
- CADStatEvent 非取消事件，所有查询重新发布。创造 assembly：BANDWIDTH=9、SOCKETS=12、其他六 stats=-1；后续低优先级 addon 能继续修改。
- 真 Forge 事件验证必须加载新鲜 Java8 production 字节码并经过官方 EventSubscriptionTransformer；不得全包排除 Psi 后宣称事件行为成功。现有 native JDK25 普通 fixture 可以精确排除，不能覆盖 CADStatEvent。
- 只声明实际测试/build/artifact 证据；客户端、专服、联机、Angelica 渲染未运行。组件行为仍为 5/173。

## 文件职责

- `api/cad/EnumCADComponent.java`, `EnumCADStat.java`, `ICADComponent.java`：旧物品接口与固定 stat 来源。
- `api/cad/CADComponentDefinition.java`：不可变定义与独立 stat/颜色/model 数据。
- `common/legacy/cad/CADComponentRegistry.java`：JSON 读取、内置定义加载、验证与原子替换。
- `api/cad/CADComponentLookup.java`：实际 ItemStack 与稳定物品 ID 查找、定义优先/接口回退。
- `common/item/component/ItemCADComponent.java`, `common/item/base/ModCADComponents.java`：36 件实际静态组件注册。
- `api/cad/ICAD.java`：本阶段 component/stat/battery 子契约，文档明确剩余 ICAD 能力尚未移植。
- `api/cad/CADStatEvent.java`, `common/item/component/DefaultStats.java`：真实事件与创造监听器。
- `common/item/ItemCAD.java`, `common/item/base/ModCADItem.java`：实际单件 CAD、槽存储和电池行为。
- 既有 `Psi.java`：preInit 接入注册。
- `CADComponentRegistryTest`：独立解码与替换行为；`LegacyCADScenarios` 与外层 `PsiCADComponentsTest`/`PsiCADTest`：实际注册/NBT/事件场景。
- `build.gradle.kts` 与既有 `LegacyForgeFixtureLauncher/Runtime`：明确新鲜降级 classes 优先，必要的 fixture Java8 编译及 classloader bridge。

## 任务 1：静态定义、查找与实际组件物品

**创建：** 上述 enum、ICADComponent、definition、registry、lookup、ItemCADComponent、ModCADComponents；36 原 JSON、显式内置 ID 清单。测试文件放在既有测试结构内；实际 Forge 场景仍通过当前 player fixture launcher。
**修改：** `Psi.preInit` 调用 `ModCADComponents.register()`；fixture runtime 可以路由 `cad-components-` 场景到新的 `LegacyCADScenarios`，不复制游戏 bootstrap。

- [x] 先编写失败测试。pure registry 使用字面量期待：iron efficiency=70/potency=100，basic battery overflow=100，basic socket bandwidth=5/sockets=4/saved_vectors=7，red color=0xFFFF0000，creative assembly efficiency/potency=-1。源中其它静态项逐一与原 JSON 数据对照，不用生产 parser 算 expected。

```java
CADComponentRegistry registry = CADComponentRegistry.loadBuiltin();
assertEquals(70, registry.get("psi:cad_assembly_iron").stat(EnumCADStat.EFFICIENCY));
assertEquals(100, registry.get("psi:cad_battery_basic").stat(EnumCADStat.OVERFLOW));
assertEquals(0xFFFF0000, registry.get("psi:cad_colorizer_red").color().intValue());
```

- [x] 覆盖解码跨类型 stat、unknown type/stat、缺失 dye color、非整数/溢出、可选 stats/model、signed values；构造者/访问者与 replaceAll 输入不得共享可变 map。写一个有效后非法的替换 fixture，断言失败仍保留 iron=70。
- [x] 真 Forge 场景先用反射找缺失类并明确 AssertionError，记录 missing RED；已有类阶段运行实际行为 RED。调用真实 `Psi.preInit`，在 active `psi` container 下验证稳定 ID 查询、ItemStack NBT roundtrip、stack limit=1。断言 generic 注册物品可通过 registry 获得类型/stat；真实 addon Item implements ICADComponent 无定义时返回 77，有定义时返回 14。null/零 count/普通非组件返回空类型、stat=0。
- [x] 运行定向测试确认预期 RED，保留日志/exit/XML；环境启动失败与功能缺失分别记录。

```powershell
./gradlew.bat test --tests '*CADComponentRegistryTest' --tests '*PsiCADComponentsTest' --rerun --offline --no-daemon --max-workers=1
```

- [x] 实现 enum 与不可变 definition，实际 Gson decode 和 builtin load；registry `get(String)` 未知返回 null，`replaceAll(Map<String,CADComponentDefinition>)` 先完整验证后替换。lookup 提供 `componentType(ItemStack)`（空为 null）、`statValue(ItemStack,EnumCADStat)`，使用全局 `ModCADComponents.definitions()`，无定义时才调用接口。definition 的 `color()` 空为 null，`model()` 返回 optional 字符串或 null。
- [x] `ModCADComponents.register()` 幂等，先加载原始静态定义，再按稳定清单注册 36 件 ItemCADComponent；每件 maxStackSize=1，注册域固定 psi；提供 `get(String path)`、`definitions()`。`ItemCADComponent` 实现类型接口，接口 stat fallback 默认 0。不通过 fixture 写 registry 代替 production 注册。
- [x] 定向 GREEN → format → full test/build，检查实际输出并自审。不新增客户端链接。检查 36 资源复制 SHA-256 与 source 一致、runtime base major52。提交代码及测试，完整报告写本计划 workspace `task-1-report.md`，记录实际命令、RED/GREEN、限制和提交。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src build.gradle.kts
git commit -m "feat: backport static CAD definitions and component items"
```

## 任务 2：真实 CAD 槽、Forge 属性事件与电池

**创建：** ICAD 子契约、CADStatEvent、DefaultStats、ItemCAD、ModCADItem、PsiCADTest；扩展 LegacyCADScenarios。
**修改：** Psi.preInit、build test fixture Java8 路径及 launcher。保留任务 1 与原有 tests。

- [ ] 先写实际 CAD 场景失败测试：注册 `psi:cad`，makeCAD 返回新 stack，setCADComponent 保存 `psi:cad_assembly_iron`/basic battery 等身份，getComponentInSlot 返回 fresh count1/damage0、无原 component NBT 的 stack。CAD copy 的替换不改变原 CAD；unknown ID/错 NBT 类型/缺槽返回 null、读后 tag 未改。

```java
ItemStack cad = ItemCAD.makeCAD(new ItemStack(ModCADComponents.get("cad_assembly_iron")),
    new ItemStack(ModCADComponents.get("cad_battery_basic")));
ICAD item = (ICAD) cad.getItem();
assertEquals(70, item.getStatValue(cad, EnumCADStat.EFFICIENCY));
item.regenPsi(cad, 250);
assertEquals(100, item.getStoredPsi(cad));
assertEquals(30, item.consumePsi(cad, 130));
assertEquals(0, item.getStoredPsi(cad));
```

- [ ] 测试事件：实际 preInit 注册 DefaultStats，逐 stat 验证创造结果；LOWEST addon 将 OVERFLOW 从 -1 改为 80，结果与 battery 行为立即变化，取消注册后恢复 -1。监听器检查真实 cad identity/component/statProvider/初始值，无缺槽 crash，重复查询增加 listener 次数。CADStatEvent 的 listenerList 与 EntityConstructing 不同、isCancelable=false，并断言 class resource major52 且 CodeSource 指向新鲜降级目录；测试自定义 listener 也必须 ASM5 可读。
- [ ] 编写电池测试：raw `storedPsi` 150 配置 100 显示100但查询不改150；regen(0) no-op；有限 consume(0) 不改 raw；consume(30) 从可见100写70，短缺消费130返回30并写0；零容量；raw -1 的 consume 短路；创造 capacity=-1 查询min(raw,-1)，regen inert，consume剩余0且原NBT不变；CAD copy 与 ItemStack NBT roundtrip 保留余额且独立。源的 signed int 算术不擅自 clamp 或改写公式。
- [ ] 电池/槽 read API 均不创建 NBT。Canonical 槽使用顶层 `psi:cad_components` compound 中 enum serialized name→string item ID；兼容旧 `componentASSEMBLY` 等 ItemStack compound（canonical typed key 优先），转换为物品身份。battery 保持源 legacy key `storedPsi`，无 key默认为0；保留 unknown NBT。源能力 Time/Memory 与弹仓不由此任务迁移。
- [ ] 运行 missing/behavior RED 并分类保存环境问题，之后最小实现。Forge Event 继承 `cpw.mods.fml.common.eventhandler.Event`，提供源 `getStat/getStatProvider/getCad/getComponent/getStatValue/setStatValue`。DefaultStats 用 `@SubscribeEvent` 默认优先级；CAD getStatValue 每次 MinecraftForge.EVENT_BUS.post，再返回修改值。preInit 顺序 components→CAD registration→creative listener→player lifecycle，listener 和 registration 重复调用不重复安装。
- [ ] 建立测试 task dependency 保证 fresh `downgradeMainClasses`，优先其 Java8 base目录且避开 MR现代层；禁止仅依赖旧 JAR。必要时单独 JavaCompile 以 release8 编译 test runtime/listener/scenario，显式 classpath和输出；launcher 不使用 `vazkii.psi.` transformer exclusion。保留 context loader/Launch globals finally恢复与真实 bootstrap，outer JUnit 委派。任何 event/fixture环境错误要按实际根因修复，再回到 RED。
- [ ] 实现 ICAD：`setCADComponent/getComponentInSlot/getStatValue/getStoredPsi/regenPsi/consumePsi`；ItemCAD static `makeCAD(ItemStack... components)`；剩余能力不提供返回默认值的占位函数。电池严格沿用源 min/分支/写入：

```java
// getStoredPsi: 先查询属性（发布事件），之后读 rawBattery，再取 min。
int max = getStatValue(stack, EnumCADStat.OVERFLOW);
return Math.min(rawBattery, max);
// regenPsi: overflow==-1 return; current=getStoredPsi; end=Math.min(current+psi,max);
// 仅 end!=current 写 storedPsi。
// consumePsi: psi==0 return0; current==-1 return0;
// current>=psi 写 current-psi 返回0；否则写0 返回 psi-current。
```

- [ ] GREEN → format → full test/build；runtime字节码/入口common客户端链接检查；提交完整报告与代码，独立任务审查通过后才更新公开进度。

```powershell
./gradlew.bat test --tests '*PsiCADTest' --tests '*PsiCADComponentsTest' --tests '*PsiPlayerLifecycleTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src build.gradle.kts
git commit -m "feat: integrate Forge CAD stats and ItemStack batteries"
```

## 计划验收与后续接口

逐任务独立审查并对计划起点到最终 head 进行整体审查；记录不确定项及实际红绿/build/artifact证据。公开 validation/progress/parity 状态只报告实现范围。继续完整移植的下一规格包括 CAD 时间/向量/弹仓、实际 spell container 与 getRealCost 的 bullet modifier、真实取消 regen/tick/hurt顺序、FML/SimpleNetworkWrapper 同步以及 Programmer/Angelica GUI/HUD。不得将本计划当作完整 CAD 或完整移植验收。
