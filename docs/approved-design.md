# Psi 1.7.10 全内容反向移植与 Angelica 适配：设计提案

日期：2026-10-06。状态：用户已批准路线 A 及本设计，进入分阶段实现。

## 1. 已确认的目标

- 来源：`E:\codex\Psi-master`，Minecraft 1.21.1，Psi 110 的当前本地快照。
- 目标：Minecraft 1.7.10 / Forge 10.13.4.1614。
- 完整保留玩法、物品、术式、GUI、教学和配置能力；第三方集成采用 1.7.10 对应方案。
- Angelica 是必需依赖。
- 分阶段实现，每阶段形成可验证的交付；第一阶段闭环不代表最终范围缩减。

源码基准：[Psi 版本配置](E:/codex/Psi-master/gradle.properties:8)、[Angelica 研究笔记](E:/codex/ae2/GTNH/Angelica-master/docs/project-overview.zh-CN.md:1)。
两个源码目录没有 Git 元数据，版本字符串不足以唯一定位源码；迁移基准采用源码清单及 SHA-256。

## 2. 完整性清单

已从当前源码和资源生成 [机器可读清单](E:/codex/Psi-master/docs/psi-1.7.10-source-inventory.json)。它记录来源，不声明任何内容已移植。

| 内容 | 当前基准 | 验收用途 |
|---|---:|---|
| 内置术式组件 | 173 | 逐 ID 核对参数、类型、属性、编译和执行行为 |
| ModItems 对外条目 | 82 | 核对材料、CAD/部件、子弹、工具、护甲、传感器等；条目数不冒充独立注册数量 |
| 已注册方块 | 12 | 包含 ModBlocks 门面未列出的 conjured block |
| 实体类型 | 5 | projectile、circle、grenade、charge、mine |
| 网络消息 | 16 | 行为和方向映射；旧版协议重新定义 |
| main/generated 资源文件 | 921 | 按文件和转换规则核对，不要求 JSON 在旧引擎原样加载 |
| 语言资源 | 10 | 转换为旧版语言文件，保留翻译内容 |

173 个组件分布为 operator 71、trick 60、selector 33、constant 5、other 4。来源为 [ModSpellPieces](E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/base/ModSpellPieces.java:40)。
资源基准还包括 36 个 CAD 定义、29 个分组、98 个 Psi recipe JSON、教学书籍、模型与 HUD shader。统计必须区分原始文件、生成文件和运行时定义，不能凭文件数宣布功能等价。

## 3. 三条实施路线

| 路线 | 优点 | 代价与判断 |
|---|---|---|
| A：独立 Forge 1.7.10 项目，迁移当前逻辑并重写平台/客户端层 | 直接以当前内容验收，平台差异集中，Angelica 可从起点纳入 | 平台和 GUI/渲染重写量大；推荐 |
| B：先以历史 Psi 版本为底座，再追齐当前内容 | 可参考旧注册、NBT、Container、GUI 实现 | 仍需补齐当前数据驱动、预测及内容，历史源码仅适合作为参考；当前未下载或验证该底座 |
| C：在 1.7.10 模拟大量 1.21 Minecraft API，直接编译当前模块 | 表面改动较少 | BlockState、registry、network、renderer 都需仿真，问题集中到巨大兼容层；不推荐 |

推荐 A。保留法术模型、算法、常量、资源和行为；对 Minecraft API 采用明确的旧版实现，不复制 Fabric/NeoForge 发布结构。

## 4. 项目和构建形态

建议实现目录：`E:\codex\Psi-1.7.10`，作为独立项目；当前两份源码用于对照。
采用 GTNH 的 Forge 1.7.10 构建体系，参考 [ExampleMod](E:/codex/ae2/GTNH/ExampleMod1.7.10/gradle.properties:26)，对照 Angelica 的 JVM Downgrader 配置。
构建基线为 JDK 25，成品输出 Java 8 基础字节码及现代 JVM 分层；GTNHLib 提供需要的运行时 stubs。降级解决 Java 特性兼容，Minecraft API 仍需迁移。

依赖基线：Forge、Angelica、GTNHLib、UniMixins。Angelica TESR API 以本地快照的 API version 2 为接口基准；实际发布构件必须在首个构建交付中解析并锁定版本和校验值。
本机目前默认 Java 8，Angelica 测试命令因缺少 JDK 25 daemon 失败。实施阶段先准备隔离的 JDK/toolchain，不能沿用“旧游戏只需要旧 JDK”的假设。
发布版的运行参数采用普通用户配置。SDL、Tracy、测试方块和 unmapped GL fail 不直接复制成 Psi 的发布默认值。

按必需依赖的字面契约，使用 Forge 的强依赖声明；客户端和专用服务器的安装清单均列出 Angelica 及其依赖。专服仍必须只加载 common 代码，避免触发客户端 GLSM/context 初始化。

## 5. 代码职责

保持 `psi` namespace 和原有内容 ID。建议用一个 Forge 项目，按职责分包；不建立十一个没有第二种实现需求的 ServiceLoader provider。

| 部分 | 职责 | 主要依赖 |
|---|---|---|
| api/spell 与 common/spell | 网格、参数、编译器、元数据、执行器、内置组件 | 1.7 类型与少量集中的世界/玩家操作门面 |
| common/legacy | 注册、NBT、玩家属性、网络、世界交互、资源定义 | Forge 1.7.10 |
| common/item、block、entity | CAD、容器、工具护甲、方块和施法实体 | 游戏逻辑、legacy 实现 |
| client | Programmer、Assembler、HUD、粒子、模型和书籍界面 | 1.7 客户端 API |
| client/angelica | GLSM 绘制状态、mesh 缓存、材质、shader 与资源重载 | Angelica/GTNHLib |
| compat | Backhand、NEI、脚本及空间扩展对应方案 | 对应旧版依赖，按功能管理加载 |

原有 SpellCompiler 算法不能视为完全脱离游戏：Spell、SpellPiece、Vector3 已依赖现代 NBT、Codec、ResourceLocation 等。迁移时保留语义并替换这些类型，测试从调用入口验证结果。[SpellPiece](E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellPiece.java:30)、[Vector3](E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/internal/Vector3.java:32)。

## 6. 平台替换规则

| 当前机制 | 1.7.10 目标实现 |
|---|---|
| Fabric/NeoForge 注册、生命周期 | Forge Mod + SidedProxy + GameRegistry/EntityRegistry/事件总线 |
| DataComponentType | 版本化 ItemStack NBTTagCompound；封装读写、默认值与深拷贝 |
| Codec/StreamCodec、CustomPacketPayload | 独立 NBT/ByteBuf 编码 + SimpleNetworkWrapper；不直接继承现代网络类 |
| 玩家 attachments/平台 storage | IExtendedEntityProperties 与实体构造、克隆、登入/重生/维度同步 |
| 动态数据包 registry/holder | 服务器加载配置定义，冻结一个世界会话的快照，客户端接收对应定义；CAD 保存稳定 ID |
| BlockState | Block + 4-bit metadata，超出可表达状态放 TileEntity NBT；属性转换逐块定义 |
| Tags | 物品/方块匹配器与 OreDictionary 对应项；不把所有标签语义都降为 ore 名称 |
| Menu/Screen | Container + IGuiHandler + GuiContainer/GuiScreen；保留原交互与编辑功能 |
| advancement | 自有进度/分组解锁存储和同步；Achievement 作为展示或对应机制 |
| JSON recipe/loot/damage registry | 配方注册、自定义 IRecipe、旧事件/掉落路径、DamageSource |
| 多加载器物品/实体能力查找 | 原 API 接口和明确的 lookup 实现 |

持久化要求：Spell 的 ID、名称、UUID、网格、参数方向与注释往返一致；CAD 部件、子弹、选择槽位、电池与工具状态独立存储；读写不能共用可变 NBT 引用。
数据定义保留 CAD 属性、分组/解锁规则、禁用组件及普通物品成为 CAD 部件的能力。建议默认定义来自原资源，服务器覆写位于 `config/psi/definitions/`，世界覆写位于存档 `psi/definitions/`，优先级为世界 > 服务器 > 内置。世界会话开始时加载，登入同步；调整需要重开世界，与当前设计一致。
同一个 ID 的新定义在下一世界会话重新绑定，不能把 holder 永久复制成 CAD 数值。网络消息只携带该会话约定的定义、数据与版本信息。

服务端是施法、扣能、冷却、掉落、权限和编辑结果的最终权威。客户端预测只能提供当前逻辑允许的反馈。移动需要核对服务器执行与客户端预测，避免双倍移动；包处理必须在对应游戏线程执行，并校验玩家距离、锁定状态、槽位和数据范围。
世界操作保留 FakePlayer、Forge 权限事件、已加载区块检查、掉落/采掘规则，避免绕过其他模组保护。[世界交互入口](E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/platform/PsiWorldInteractionService.java:21)。

## 7. Angelica 适配设计

### 地形和普通模型

1.7 ISBRH 只提交顶点，模型/图集缓存使用不可变快照。优先评估 GTNHLib 模型系统以保留现有 JSON 资产；动态 CAD、tint、display transform 和不支持的元素按实际格式转换，不假定现代模型可原样加载。[GTNHLib 模型注册](E:/codex/ae2/GTNH/GTNHLib/src/main/java/com/gtnewhorizon/gtnhlib/client/model/loading/ModelRegistry.java:68)。
只有核实无共享可变状态、世界读取来自 IBlockAccess、Tessellator 未缓存到成员字段后，才声明 ThreadSafeISBRH。动态 TESR 继续在渲染线程执行，不借地形线程化运行。

### Programmer、实体和粒子

Programmer 渲染拆分为可缓存的屏幕/静态网格几何与动态名称、选中/错误反馈、动画。TesrMeshProvider 用结构化版本/key 和 dirty 标志管理静态 mesh；动态部分用普通渲染或明确的 stream 材质。首个正确实现可以使用普通 TESR，缓存优化在等价画面可验证后加入。
法术圆、投射物与护甲使用旧版实体 renderer/ModelBase；颜色、fullbright、透明及层次保持原含义。所有几何路径经 GLSM/GTNHLib 交接，不在同一渲染周期混用原生 LWJGL 和 GLSM 状态镜像。[Angelica TESR 契约](E:/codex/ae2/GTNH/Angelica-master/src/main/java/com/gtnewhorizons/angelica/api/tesr/TesrMeshProvider.java:6)。
Wisp/Sparkle 的加色、深度写入、图集过滤和 lightmap 必须成组设置/恢复。顶点布局保留 UV、color、normal/lightmap 等实际需要的属性，交给 Iris/GLSM 处理扩展，不能自行猜测额外 attribute 编号。[当前 Wisp 状态](E:/codex/Psi-master/Xplat/src/client/java/vazkii/psi/client/fx/FXWisp.java:39)。

### HUD shader 和光影

Psi 自带 `psi_bar` shader，用遮罩和时间生成能量条及过载效果；要移植 ShaderInstance、sampler 和 uniform 调用，不只是复制 PNG。通过受 Angelica 管理的 shader 绘制路径实现，并在结束时恢复 program、texture units、blend 与 depth 状态。[原 shader](E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/shaders/core/psi_bar.fsh:1)。
世界效果使用当前 Iris 阶段；HUD/GUI 使用其对应绘制时点，不自行接管整个 WorldRenderingPipeline。资源重载和世界卸载清空相关 shader/mesh/图集引用。
验收覆盖无光影、Complementary + Euphoria、有/无 HUDCaching、地形线程化，以及 OpenGL 与 SDL GPU 两条路径。SDL 尚属实验后端，不能用 OpenGL 测试结果宣称 SDL 通过；所有后端支持声明都以实际测试记录为依据。

## 8. 旧版本缺失概念的对应方案

| 差异 | 提案 |
|---|---|
| 副手施法、Flash Ring、循环施法手别 | 用本地已有 Backhand API 保留副手行为；完整功能安装配置包含 Backhand，不把副手悄悄退化成主手 |
| Nearby Glowing 选择器 | 保留末影之眼与着火条件；glowing tag/effect 使用旧版状态实现或已安装旧版扩展的对应状态，逐条件测试 |
| 下界合金采掘等级 | 保留法术等级/消耗语义，以旧版采掘规则或内部虚拟工具能力映射，不额外移植整套下界合金材料 |
| 进度解锁 | 原分组与解锁条件迁入 Psi 自有进度模型，死亡/换维度/重连和客户端同步验证 |
| Patchouli | 以旧版书籍 GUI/Guide-API 可扩展页面承载全部教程、图示、配方和术式组件示例；保留现有文本与资源，逐页面核对 |
| JEI | 用 NEI 对应配方/用途展示，保留 CAD 装配、自定义配方等展示能力 |
| KubeJS | 移植 Java 扩展契约、脚本组件类型/参数/属性/执行与事件，再通过旧版脚本环境绑定；原 KubeJS 脚本需要转换 |
| Sable 子世界 | 空间操作集中在 SpatialHelper；普通世界由旧版坐标实现，旧版移动空间模组通过对应 adapter 实现；不复制 1.21 Sable 依赖 |

Backhand 已有 [getOffhandItem/setPlayerOffhandItem](E:/codex/ae2/GTNH/Backhand/src/main/java/xonin/backhand/api/core/BackhandUtils.java:32)。Guide-API 的 [说明](E:/codex/ae2/GTNH/Guide-API/README.md:3) 支持旧版书籍和 JSON，但未据此声明所有 Patchouli custom component 自动兼容。
Sable 对应的跨空间功能必须选定实际存在的旧版空间环境后验证；普通世界测试不能冒充子世界功能验收。
脚本功能单独覆盖当前 14 类事件及 trick/crafting trick/operator/selector builder。编译期 folding、客户端前缀求值与服务端执行分别测试；不能用“脚本都只在服务器运行”概括当前所有组件。[现有脚本插件](E:/codex/Psi-master/NeoForge/src/main/java/vazkii/psi/neoforge/compat/kubejs/PsiKubeJSPlugin.java:70)。

## 9. 交付顺序

| 阶段 | 可以独立验证的交付 |
|---|---|
| 1：平台与一条施法闭环 | Forge 项目可构建/启动；Psi 能量、CAD、Programmer 编辑、NBT 和网络贯通；基础组件可编译施放，Angelica 下 HUD/GUI 正常 |
| 2：编译器与全部组件 | 173 个组件逐 ID 覆盖；类型检查、依赖顺序、错误处理、延迟、循环、向量/列表与世界交互语义核对 |
| 3：全部玩法载体 | CAD 全部部件/模型、所有子弹和 5 类实体、工具、护甲/传感器、Flash Ring、存档与多人 |
| 4：完整资源和整合包功能 | 配方、语言、进度、教学、数据定义覆写与同步、NEI、脚本及空间替代集成 |
| 5：渲染与组合回归 | TESR 缓存优化、粒子/HUD shader、Iris、线程化、资源重载、世界切换、SDL GPU 与压力场景 |

阶段 1 中基础组件只是用于验证闭环；剩余条目保留在清单，不能通过空实现或仅注册图标算作完成。
各阶段按较小功能规格/计划执行，避免一次性复制全部源码后只处理编译报错。

## 10. 验证与完成标准

遵循测试先行：编译器依赖顺序/环检测/参数类型与元数据；NBT 往返和旧格式读取；CAD 能力和扣能/电池/过载；循环与延迟；服务器权限和预测一致性；定义覆写/同步均需要行为回归。
运行验证包含客户端、专服、至少两客户端联机、死亡/换维度/重连、存档重开；渲染验证覆盖上述后端和 Iris/HUDCaching 组合。每次交付记录命令、实际成功/失败/跳过数及游戏测试场景。
最终完整移植需要清单逐条映射、核心行为测试通过、全部玩法流程可用、所有依赖/替代方案说明完整；仅编译成功或阶段 1 可玩均不满足最终目标。

本轮实际完成的是源码对照、清单和设计提案，尚未创建移植项目或编写功能代码。921 个资源文件已列出来源与 SHA-256；两份资源目录的 JSON 静态解析无错误。该结果不证明任何移植功能已运行。

## 11. 开始实施前的确认

建议采用路线 A、上述模块职责和阶段顺序。首个实施规格只覆盖阶段 1，并保留本文件和完整清单作为最终验收基准。
明确的第一步交付是“能构建并在 Angelica 下编辑、保存和施放基础法术的 1.7.10 Psi”；后续阶段补齐全部内容。
