# Programmer 方块模型实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 执行唯一实现任务，步骤使用复选框跟踪。沿用已批准路线 A 及持续移植授权。

**目标：** 在锁定 GTNHLib 上接入 Programmer 来源六部件模型、方向、active 动画纹理及 inactive 物品模型。

**架构：** 两个现有 Java 文件注册域/属性并声明非完整方块；模型和绘制复用库的 JSON 系统。十三个来源资源保持原字节，另一个本地 pack metadata 使打包后的 blockstate 可被固定版加载。

**技术栈：** Forge 1.7.10、GTNHLib 0.11.52、Angelica 2.2.29、JDK 25 构建与 Java 8 发行字节码。

---

## 范围和门禁

规格为 `docs/superpowers/specs/2026-11-11-programmer-block-model-design.md`。
只有屏幕阶段的固定 diff 审查与最终产物验证结束后才给实现 GO。
root 记录本段 BASE；实现者只读自己的 task brief、全局约束和准备报告，
不得覆盖屏幕阶段最终源码或重做历史任务。

仓库 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`；
源 `E:/codex/Psi-master`、Angelica、GTNHLib checkout 只读。
一个生产实现者和一个 Gradle 执行者。子代理 gpt-6.1-sol/high，
所有 exec `login:false`。不改 build、依赖/锁/verification、
heap/fork/native hooks、旧测试或共享 fixture；不下载、
push/merge/release，不删除证据、二进制、缓存、workspace 或 `.mixin.out/`。

固定环境：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

本段只有声明接线和原资源复制，不添加测试专用入口或为这些声明编写
镜像测试。既有布局/Panel 测试、235 项服务端验收均不重复。
不声称有新行为 TDD 或实机通过。保留屏幕启动失败证据及其明确边界。

## 文件职责

| 文件 | 责任 |
| --- | --- |
| `src/main/java/vazkii/psi/client/ClientProxy.java` | 既有 preInit 入口内一次性注册模型域及两个属性 |
| `src/main/java/vazkii/psi/common/block/BlockProgrammer.java` | 非 opaque/非 normal 标志，正确 particle 图标回退 |
| `src/main/resources/assets/psi/models/block/programmer_shape.json` | 来源六件 28 面及 particle |
| `src/main/resources/assets/psi/models/block/programmer.json` | 来源 inactive 子模型 |
| `src/main/resources/assets/psi/models/block/programmer_active.json` | 来源 active 子模型 |
| `src/main/resources/assets/psi/blockstates/programmer.json` | 来源八个方向/active variant |
| `src/main/resources/assets/psi/textures/blocks/{cad_assembler_bottom,cad_assembler_bottom_top,cad_assembler_side,programmer_side_inactive,programmer_top_inactive,programmer_side,programmer_top}.png` | 七张来源图集贴图 |
| `src/main/resources/assets/psi/textures/blocks/{programmer_side,programmer_top}.png.mcmeta` | 两份来源动画 |
| `src/main/resources/pack.mcmeta` | 本地格式 4 metadata，允许库加载 JAR 内的 blockstate |

不新增 ISBRH、renderId、模型几何/helper/cache 类，不改 tile、session、
screen 或 shared renderer。root 收尾维护验证文档。

## Task 1：接入来源模型和状态

- [x] **1.1 读取固定构件证据，记录实际源 hash。**

  先读本计划工作区 `prepared/programmer-world-render-next.md` 与
  `prepared/model-runtime-integration.md`；后者固定构件的方法体结果
  覆盖前者明确标注的旧源码缺口。不得重新全库/缓存调查。
  按文件职责表逐一读取来源四 JSON、七 PNG、两 mcmeta，
  保存来源/目标对应表与 SHA-256，不把准备报告当实际编译证据。

- [x] **1.2 原样复制来源资源，添加必要包 metadata。**

  四 JSON 保持 `assets/psi/` 下相同路径。七 PNG 和两 mcmeta 从
  来源 `textures/block/` 复制到目标 `textures/blocks/`；
  JSON 内 `psi:block/` 引用不改。不要额外复制无自动消费者的
  `models/item/programmer.json`，物品默认属性实现其 inactive 语义。

  新建根 `src/main/resources/pack.mcmeta`：

```json
{
  "pack": {
    "pack_format": 4,
    "description": "Psi 1.7.10 resources"
  }
}
```

- [x] **1.3 在既有客户端初始化中注册模型与属性。**

  在 `ClientProxy.registerHandlers()` 的 `if (registered) return;` 之后、
  既有 FML 总线注册之前添加以下实际接线，使用固定构件 public API。
  `ModProgrammerBlock.BLOCK` 已由同一次 Psi preInit 注册。
  保留已有 registered 一次性保护及其余方法。

```java
ModelRegistry.registerModid("psi");
BlockPropertyRegistry.registerBlockItemProperty(
    ModProgrammerBlock.BLOCK,
    DirectionBlockProperty.facing(
        7,
        ForgeDirection::ordinal,
        meta -> meta >= 2 && meta <= 5
            ? ForgeDirection.getOrientation(meta) : ForgeDirection.SOUTH),
    ForgeDirection.SOUTH);
BlockPropertyRegistry.registerBlockItemProperty(
    ModProgrammerBlock.BLOCK,
    BooleanBlockProperty.flag("enabled", 8),
    false);
```

  imports：`com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry`、
  `com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry`、
  `com.gtnewhorizon.gtnhlib.blockstate.properties.DirectionBlockProperty`、
  `com.gtnewhorizon.gtnhlib.blockstate.properties.BooleanBlockProperty`、
  `net.minecraftforge.common.util.ForgeDirection` 和已有 common
  `vazkii.psi.common.block.base.ModProgrammerBlock`。
  不注册库自身 handler、不取 `ModelISBRH.INSTANCE`，不链接私有 pipeline。

- [x] **1.4 声明方块形态和来源 particle 回退。**

  `BlockProgrammer` 构造将纹理名设为 `psi:cad_assembler_bottom`，
  添加以下两个直接覆写，更新旧占位注释：

```java
@Override
public boolean isOpaqueCube() {
    return false;
}

@Override
public boolean renderAsNormalBlock() {
    return false;
}
```

  保留原生 renderType=0，由库的模型 mixin 接管；不要返回 -1。
  不改碰撞 bounds、激活、tile、metadata/比较器或协议。

- [x] **1.5 格式化与定向生产编译，保留完整结果。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply compileJava
```

  唯一实现者保存 command/log/exit、两个 Java 最终 hash 与 13 对资源
  hash。预期 exit0；若固定 API 不符，保存实际编译错误再只修窄接线，
  不换依赖。不运行 test、runClient 或打包。
  确认格式化未动旧源码/测试；`git diff --check`。
  显式 stage 上述两 Java、14 个资源，提交：
  `feat: load Programmer block models through GTNHLib`。
  报告写本计划工作区 `task-1-report.md`，回传 commit/命令结果/疑虑，
  释放生产与 Gradle 权。

- [x] **1.6 独立审查固定增量。**

  root 生成 BASE..HEAD 审查包；新审查者核规格与质量，重点实际
  preInit 时序、metadata mask/item defaults、模型消费者、根 pack
  metadata、13 个来源 hash、几何/variant/动画保留与 common 隔离。
  不重复执行编译或旧测试。修复真实 Critical/Important 后定向复审。
  本计划只有一个生产任务；整体审查使用同一完整增量及任务验收记录。

- [x] **1.7 root 唯一最终打包并检查产物。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

  保留完整 log、exit、源 hash、产物 SHA-256 及 JAR 副本。
  Python 标准库 ZIP/JSON/class-header 检查发行
  `build/libs/psi-1.7.10-0.1.0-foundation.jar`：
  所有基础 class major52；此前九个屏幕 runtime 条目仍在、
  两个布局/Panel test 不在；13 个来源资源 source/live/JAR hash
  一致；根 pack format=4；shape 六件/28 面、八个方向/状态 variant、
  两份来源动画 JSON 与原值一致。

  不重复已经成功的编译或测试；产物检查不等于模型已在游戏中加载。
  root 更新 README/progress/parity、写独立验证和审查记录、完成本段
  ledger，保留资源扫描/渲染实机未验收边界以及既有构建告警。
  计数保持 30/173、36/38、4/16；继续后续 TESR 与完整移植目标。
