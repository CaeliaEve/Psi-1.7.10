# 真实玩家绑定阶段整体独立审查

审查范围：`9c8ae9e5d80f59a2a03f2a6032031f4f5f045277..25437865913eb4cb61796669efb66096248a4927`。依据 `C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md`，对照 `docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md`，审查两任务的组合行为、规格、质量与下一阶段接入边界。

**结论：接受本阶段，可以进入真实 CAD／恢复事件／同步阶段。0 Critical、0 Important；无需局部修复波。** 接受的是真实 Forge 玩家存储、属性、构造和引擎 Clone 绑定。完整 173 组件／全部内容、Angelica 必需路线 A 保持；本结论不等于完整移植、可玩版本、客户端／专服／联机启动完成。当前流程仍只保留本地提交，不执行 push 或 merge。

## 优点

- 存储只有一份当前 `PlayerPsiState`，weak owner 与状态复制相互独立。`init` 只校验并绑定玩家，`copyFrom` 深复制而保留目标 owner，`get` 只查询；两任务组合没有引入隐式回绑或跨死亡玩家的可变状态别名。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:15`、`:27`、`:69`、`:88`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:85`、`:125`。
- 拥有者的 mutable customData 直接来自当前 state，公开 state accessor 继续返回深拷贝；setter、load、copy 替换后 properties getter 随当前 state 读取，没有另建缓存。输入、输出、独立玩家的嵌套 compound 都有隔离断言。证据：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:41`、`:51`、`:55`、`:62`；`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:40`、`:56`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:33`、`:173`；`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:183`。
- 属性读真实 `IAttributeInstance.getAttributeValue()`；幂等注册只补缺，允许其他内容修改 base／modifier，容量与恢复率也没有写回或置满能量状态。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java:11`、`:18`、`:33`；`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:52`、`:59`、`:76`、`:93`。
- 真实 LaunchClassLoader／官方 EventSubscriptionTransformer、真实 common World／EntityPlayer 与引擎 `clonePlayer` 均参与测试。桥接层转交实际异常 cause，独立事件 ListenerList 有断言，loader／Launch globals／context loader 在 finally 恢复；没有把仅调用桥函数当作行为通过。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:52`、`:60`、`:65`、`:68`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:27`、`:30`、`:34`；`src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java:33`、`:43`、`:57`；`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:144`。

## 规格及跨任务边界核对

### 存档与可变状态

- 精确注册键 `psi.player_data` 与顶层 `PsiData` 落实；attach 同键幂等，拒绝错误类型和 Forge 意外后缀；缺失或错误类型的 get 明确失败。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:14`、`:73`、`:93`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:65`、`:132`。
- canonical typed compound 优先于 `ForgeData/PlayerPersisted/PsiData`，每层 legacy 路径先检查 compound 类型；无有效路径时替换 fresh 零状态。save 只覆盖顶层 PsiData，宿主其他键与旧路径保留，六锚点和未知扩展保留，读写不把输入／输出别名交给 state。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:35`、`:40`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:33`、`:105`。
- mutable owner customData 是有意 API；返回对象可参与 save/copy，公开 `PlayerPsiState.customData()` 仍隔离。独立复制后旧／新 energy 和 nested customData 双向互不影响。weak reference 没有由 state 重新引入玩家强引用。状态替换后旧的 mutable compound 句柄并非当前存储，测试也明确断言 getter 跟随 setter 的替换；后续内容应在当前 properties 上取值。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:16`、`:57`、`:70`；`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:55`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:173`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:97`、`:111`。

### 构造、属性及 preInit

- `Psi.preInit` 的真实 FML 注解入口调用 Forge lifecycle 注册；生产监听器只对 EntityPlayer attach／注册真实属性，没有读取尚未初始化的 inventory／profile，也没有占位 FML login／respawn handler。证据：`src/main/java/vazkii/psi/Psi.java:23`；`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java:25`、`:30`。
- 此处对外部锁定源码做过一次聚焦核对，理由是两项跨任务风险：早期 EntityConstructing 的属性注册是否会被子类字段初始化覆盖，以及 keepInventory／维度路径是否应使用不同状态身份规则。`Entity.java:222`、`:224`、`:226` 证明 properties 映射在事件前建立、事件后再 init；`EntityLivingBase.java:58` 无 attributeMap 显式初始化器，`:1409` 懒建立真实 ServersideAttributeMap，因而早期注册不会被字段初始化擦掉。真实构造探针和构造后的属性数值进一步证明该路径。外部路径均在 `build/rfg/minecraft-src/java/net/minecraft/entity/` 下；没有再次爬历史 foundation/compiler/energy 源码。
- watched 名称、默认 5000／25、范围 0..Integer.MAX_VALUE、effective modifier、截断、上下界、null／未绑定／未注册默认值均符合规格，新玩家 energy／cooldown／overflow 保持 0／0／false。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerAttributes.java:11`、`:33`；`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:35`、`:48`、`:59`、`:76`、`:97`、`:109`、`:209`、`:229`。
- preInit 测试反射调用实际注解方法并传入真实 FMLPreInitializationEvent，随后由实际构造器触发 Forge 总线；这验证入口与监听器组合，但没有验证完整 FML mod discovery／启动流程。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:21`、`:24`、`:33`。

### 死亡复制与原生共享转交

- 锁定 `build/rfg/minecraft-src/java/net/minecraft/entity/player/EntityPlayer.java:2264` 的 `clonePlayer(old,true)` 分支在 `:2275` 直接转交整个 extendedProperties 映射，`:2276` 再 init 新玩家；`:2300` 之后发布 Clone。`false` 分支的 keepInventory 规则在 `:2279` 仅复制原版 inventory／experience 等，并没有转交 properties。因此两个死亡 fixture 都应复制独立 Psi 状态，而保留／维度 fixture 应保留共享实例。
- 实现按实例身份区分这两个情况，而不是错误地把 keepInventory=true 视作共享状态。不同 properties 才深 copy，之后显式 init 新 owner；same instance 不替换原 state，get(oldPlayer) 不回绑。证据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycle.java:16`；`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:69`、`:88`。
- 测试实际调用 `newPlayer.clonePlayer(oldPlayer, transfer)`；两种死亡规则断言 properties／state 不同、literal 数据和锚点扩展保存、nested customData 双向隔离；转交断言同一 properties／原 state 身份、新 owner 和旧玩家 lookup 后 owner 不倒退。这里的共享映射是源引擎路径，不是本阶段新引入的数据共享缺陷。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyLifecycleScenarios.java:116`、`:123`、`:144`、`:164`、`:175`、`:180`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerLifecycleTest.java:21`、`:26`、`:31`。

## 测试、产物与 fixture 真实性

- 已读取保存的完整十四个最终原始 XML suite header，合计 **145 tests／0 failures／0 errors／0 skipped**，保留原有 suites。Properties 是 6 项，lifecycle 最终是 4 项；早期 5 项包含随后移除的临时缺类 case。实际最终两个 XML 的 stdout／stderr 均为空。证据：`evidence/task2-12-full-test-build-xml/` 各 XML `:2`；其中 `TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:4`、`:10`、`:11`，`TEST-vazkii.psi.common.legacy.player.PsiPlayerLifecycleTest.xml:4`、`:8`、`:9`。
- native exit=0；实际日志记录 test、Spotless/checkstyle、reobfJar 和 build 完成，BUILD SUCCESSFUL，13 executed／16 up-to-date。Gradle 配置任务 SKIPPED 没有冒充 JUnit skipped。证据：`evidence/task2-12-full-test-build.exit:1`；`evidence/task2-12-full-test-build.log:54`、`:59`、`:65`、`:77`、`:80`、`:84`、`:85`。
- 核对控制器真实检查记录：36 个 runtime base classes 均 major 52，JAR SHA-256 为 `c8e098f7fc1d1f9e6a6702f453b8d9cfcfaeb940e9bddfb098c9aaa9c65a06d5`，common／入口无直接 Minecraft client／LWJGL／GLSM 链接，metadata 检查保持。七个 source baseline expected／actual hash 全部一致。这里的测试执行 native JDK25 Psi classes，Java8 runtime artifact 单独检查；不能宣称已执行完整 Java8 游戏。证据：`evidence/controller-task-2-inspection.json:3`、`:21`、`:94`、`:132`、`:134`；`task-2-report.md:29`；`evidence/task2-14-source-baseline-check.json:3`、`:8`、`:13`、`:18`、`:23`、`:28`、`:33`。
- 缺类、真实行为 RED、环境错误分开记录，不能互相替代。实际 task1 行为 RED 的独立环境 case 通过，五项产品断言失败；task2 接入构造后 getter／死亡复制仍为真实 assertion RED，原生已经正确的 transfer case 通过，没有制造假缺失。证据：`task-1-report.md:21`、`:26`；`evidence/task1-07-behavior-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`、`:36`；`task-2-report.md:19`、`:20`；`evidence/task2-03-getter-clone-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerLifecycleTest.xml:4`、`:6`、`:25`、`:44`。
- 已核对实际错误变体的 native exit／XML：公开 mutable getter／shallow copy、get 回绑、默认值代替 effective 值、Clone 回绑旧 owner、重复注册重设 base 和同实例误 copy 均失败，恢复后的最终 suite 为 GREEN。这些证明断言对核心共享状态风险有敏感度；它们是 mutation 证据，不算原始缺陷 RED。证据：`evidence/task1-10-copy-mutation-red-xml/`、`evidence/task1-11-get-mutation-red-xml/`、`evidence/task2-05-effective-value-mutation-red-xml/`、`evidence/task2-06-transfer-owner-mutation-red-xml/`、`evidence/task2-07-repeat-registration-mutation-red-xml/`、`evidence/task2-09-transfer-self-copy-mutation-red-xml/`；最终 properties／lifecycle XML `:2`。
- Bootstrap 采用已由源码／实际异常裁定的 null modController 路径，随后用真实 LoadController／DummyModContainer 提供注册元数据，没有改 MinecraftDummyContainer metadata；实际 fire 命名空间断言仍在。此元数据上下文只服务真实总线和引擎对象 fixture，不是完整 FML 游戏加载。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:38`、`:45`、`:47`、`:50`、`:55`；`validation-draft.md:61`、`:64`。

## 问题

### Critical（必须修复）

无。没有发现本阶段的数据丢失、死亡共享别名、原 owner 回退或生命周期功能损坏。

### Important（应当修复）

无。计划内接口、真实属性／构造／clone 行为、存储优先级、可变状态契约和入口接入均符合；没有发现需要在后续内容扩散前修复的本阶段缺口。

### Minor（既有独立维护延期）

1. **构建输出的 JDT／Spotless 提示仍存在。** File: `evidence/task2-12-full-test-build.log:7`、`:8`、`:9`。影响是工具链维护债务及不能称 warning-free；本次 diff 未改构建配置，没有引入或扩大该问题，实际严格离线 build／检查通过。继续既定独立维护延期，不阻挡本阶段接受。
2. **LWJGL verification-writer 限制仍未解决。** File: `task-2-report.md:48`；`validation-draft.md:77`。本次未改依赖／锁／verification，也未重跑 writer；不能把存储／生命周期接受写成限制已修复。延续已接受维护门槛，不作为本阶段新增错误或阻断项。

## 建议与下一阶段门槛

- 本阶段可接受并进入真实 CAD stacks／组件／stats／battery／efficiency／成本、服务端 tick／hurt、可取消 RegenPsiEvent 与真实网络同步。它们明确列在后续计划，当前没有这些入口不构成本阶段遗漏。新的阶段仍要证明成本和能量写入使用当前 properties／真实属性，并验证 hurt／overflow／sync 顺序以及 FML 独立 login／respawn／dimension 总线。证据：`docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md:126`；`validation-draft.md:71`。
- **未来自定义 Psi Event 的转换路径必须在接入时兑现。** 当前 fixture 全包 `vazkii.psi.` 排除 ASM5 转换，只因本阶段没有 Psi Event 子类且测试使用 native JDK25 输出；不可把下一阶段 RegenPsiEvent 放入同一排除路径并称官方事件转换验证完成。下一阶段应提供明确 Java8／官方 transformer 的真实事件注册和取消证据。这是未来接入门槛，当前代码没有违反它。证据：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:55`；`validation-draft.md:65`、`:66`。
- 归档原字节证据、兑现 validation draft 中的发布链接，再关闭整体接受／归档复选框。草稿目前的相对发布链接和计划尚未关闭的最后复选框都是正常的审查后工作，未将它们误列为已完成或代码缺陷。证据：`validation-draft.md:20`、`:28`、`:39`；`docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md:124`。
- 实际游戏存档重开、客户端／专服／双客户端、死亡／维度／重连、施法和 Angelica GUI／HUD／渲染组合仍需要后续运行验收；当前真实 NBT／类／总线／clonePlayer 证据不能替代这些运行结果。证据：`docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md:130`；`validation-draft.md:74`、`:80`。

## 评估

**可以合并吗：是（本阶段代码审查意义上的可接受；当前批准流程仍只本地接受，不实际 push／merge）。**

**理由：** 生产实现与锁定 Forge 的早期构造和两种 Clone 分支一致，共享状态、weak owner、mutable customData 与属性有效值边界明确；保存的真实行为、错误变体、最终 145 项 GREEN 和 runtime artifact 检查相互印证。无需局部修复波，可以归档接受当前阶段并继续完整范围路线的真实 CAD／事件／同步实现。

审查操作说明：使用完整 `binding-review-package.md` 为 diff 输入；工具输出截断处以当前带行号源码补齐，没有生成新 diff 或运行 Git。只对上述点名的构造属性／Clone 共享风险做一次聚焦外部源码读取；未重跑测试／构建，未重新审查已接受历史阶段，未改源码、索引、HEAD、ledger 或发布草稿。本报告是唯一写入文件。报告内 `evidence/`、`task-*-report.md`、`validation-draft.md` 均相对本报告目录；其余源码路径相对 `E:/codex/Psi-1.7.10`。
