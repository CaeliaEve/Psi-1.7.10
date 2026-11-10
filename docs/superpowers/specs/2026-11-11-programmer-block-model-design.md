# Programmer 方块模型移植设计

2026-11-11。继续已批准的完整 Psi 110 路线 A，Angelica 必需。
本段落实 `docs/approved-design.md` 第 7 节的 GTNHLib 模型方案，
接续 Programmer 屏幕阶段；不改变已批准的功能范围。

## 方案

使用锁定的 GTNHLib 0.11.52 模型系统消费来源 JSON。原样保留三份
`models/block/` 模型和 `blockstates/programmer.json`，把它们引用的
七张 PNG 及两份动画 mcmeta 原样复制到 1.7.10 `textures/blocks/`。
库的解析器把 JSON 中 `psi:block/name` 对应到旧图集的 `psi:name`。

相比手写 28 个面，这条路径直接保留六部件的缺面、反向 UV、0.01
偏移和源 cullface，也复用库的烘焙、图集、物品绘制和资源重载。
完整立方体占位不能满足本段要求。Psi 不增加 ISBRH、几何转换器、
模型缓存或额外全局渲染注册。

## 接线和状态

只改两个现有 Java 文件：

- `ClientProxy` 在既有 `registerHandlers()` 的一次性初始化中注册
  `psi` 模型域及 Programmer 的 `facing`、`enabled` 属性。此入口在
  Psi preInit 末尾，方块和 ItemBlock 已注册，早于库的 postInit
  重载/图集监听器。保留现有网络、tick 和屏幕接线。
- `BlockProgrammer` 返回非 opaque、非 normal-render，并将原生图标
  回退指向来源 particle 纹理 `psi:cad_assembler_bottom`。保留方块
  bounds、交互、比较器、朝向、tile 和服务端写入逻辑。

世界朝向读取 metadata 低三位：2 北、3 南、4 西、5 东。其他值映射
为南，避免命令放置的默认 metadata 缺少模型；不改写实际 metadata。
方向属性的写入保留其他位。`enabled` 读取位 8，不读屏幕草稿。
两个状态按来源分别选 inactive/active 模型，北/南/西/东旋转为
180/0/90/270 度。

物品属性默认 `facing=SOUTH`、`enabled=false`，选同一未旋转 inactive
模型。来源 `models/item/programmer.json` 仅继承该模型，库不自动消费
这份物品 JSON，故不额外复制无消费者资源。库存、手持和掉落绘制
交给库的现有物品 renderer 与父模型 display 适配。

## 来源和兼容边界

原样复制四份 JSON、七张 PNG、两份 mcmeta，总计 13 个资源。
以来源文件及 SHA-256 核验，不重写 UV 或“修正”源上部四个侧面
均为 south 的 cullface。动画保留 frametime=4、interpolate=true
和原帧序列，实际插值取决于旧版引擎和 Angelica，需实机观察。

另加本地根 `pack.mcmeta`，`pack.pack_format=4`，说明为
`Psi 1.7.10 resources`。固定 GTNHLib 的 FileResourcePack 钩子会拒绝
旧格式包中的 JSON blockstate；FML 模组 JAR 缺省补出的格式为 1。
显式 metadata 是打包资源的必要入口，不改变依赖或构建配置。
本段最终新增资源合计 14 个，其中只有前 13 个声称与源字节相同。

固定构件 public API 和相关加载生命周期须以 0.11.52 构件为准。
本地 GTNHLib 源码快照为旧版本，只作明确标注的参考，不用它替代
固定构件的签名与方法体证据。Psi 不改变库配置或复制库的内部 GL。

## 验证

本段是已有模型加载器的声明接线与原字节资源迁移。运行格式化和
生产编译，独立审查固定 diff 后打包一次，检查资源的来源/目标/JAR
hash、JSON 解析、六部件 28 面、八个来源 variant、Java 8 基础字节码
和既有屏幕 runtime 类仍在产物中。不为声明和复制操作增加镜像测试、
GL mock、通用 fixture 或完整旧回归；不声称执行了新的行为 TDD。

沿用固定 JDK/Gradle 环境。不得改 build、依赖、锁、verification、
heap、fork、native hooks、旧测试或共享 fixture；不下载、
push、merge、release，也不删除证据、二进制、缓存或 `.mixin.out/`。
只有一个生产实现者和一个 Gradle 执行者。

屏幕阶段的真实客户端启动在 `downloadAssetManifest` onlyIf 条件处
失败，未打开游戏，普通输出未显示内层原因。本段不通过重复相同
启动命令替代移植进展。没有新的实际窗口观察时，四朝向/两状态、
动画、邻块裁面、光照、粒子、物品显示、资源重载及 Angelica 后端
均明确列为未实机验收。

本段不实现 TESR 悬浮网格/名称、magical 模式、教程或分享，不增加
30/173 行为、36/38 CAD、4/16 消息计数，不宣称完整 Programmer。
