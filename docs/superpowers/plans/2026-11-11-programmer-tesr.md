# Programmer 悬浮术式显示实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 执行唯一实现任务，步骤使用复选框跟踪；沿用路线 A 和持续实施授权。

**目标：** 接入来源 Programmer TESR、magipsi 动画、受控 Angelica 光照和包含长名称的实际渲染盒。

**架构：** ClientProxy 绑定原生 TESR、提供来源时钟和实时字体度量；TESR 复用已验收网格；纯 bounds helper 生成原生 AABB，common/proxy 隔离客户端链接。

**技术栈：** Forge 1.7.10、Angelica 2.2.29、GTNHLib 0.11.52；JDK25 构建、Java8 发行字节码。

---

## 全局约束与职责

规格：`docs/superpowers/specs/2026-11-11-programmer-tesr-design.md`。
仓库 `E:/codex/Psi-1.7.10`、分支 `port/legacy-foundation`；
来源 `E:/codex/Psi-master/Xplat/src`、Angelica/GTNHLib checkout 只读。
一个生产实现者、一个 Gradle 执行者；子代理 gpt-6.1-sol/high，
exec 全部 `login:false`。不改 build/依赖/锁/verification/heap/fork/
native hooks、旧测试或共享 fixture，不下载，不 push/merge/release，
不删除证据、二进制、缓存、workspace 或 `.mixin.out/`。
不重跑已关闭任务、235 项服务端或屏幕/模型测试，不重试同一启动失败。

新增两个生产类：
`client/render/tile/RenderTileProgrammer.java` 负责真实绘制；
`client/render/tile/ProgrammerRenderBounds.java` 负责像素范围到 AABB。
修改 `client/ClientProxy.java`、`common/CommonProxy.java`、
`common/block/tile/TileProgrammer.java`，只接入注册、时钟、bounds。
新增 `src/test/java/vazkii/psi/client/render/tile/ProgrammerRenderBoundsTest.java`，
一个实际行为场景。保留共享 renderer、GUI、session、模型资源、
语言和全部现有玩法/协议。root 维护进度、审查和验收文档。

固定构建环境：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

## Task 1：实现并接入真实 TESR

- [ ] **1.1 读取任务约束、来源和固定构件证据。**

  先读本任务工作区 `prepared/tesr-lightmap-next.md`、
  `prepared/programmer-world-render-next.md`、`prepared/bounds-proxy-font-preflight.md`
  及规格。来源 renderer 与时钟以规格给出的消费关系为准；
  不重新全库/缓存搜索。保存三个既有目标文件、共享 renderer 及资源
  基线 hash，保护已完成屏幕与模型内容。

- [ ] **1.2 一个实际 bounds 测试先 RED。**

  新 helper 为 public final，不导入 Minecraft/GL/Angelica，
  仅链接 native `AxisAlignedBB`。公开生产消费入口：

```java
public static AxisAlignedBB at(
    int x, int y, int z, double labelExtent, double nameExtent, int fontHeight)
```

  RED 时声明此入口，只返回世界坐标普通基础盒，不实现扩张。
  新测试同包单个 `@Test`，实际调用 native AABB，点名要抓的破坏：
  漏长名称/标签扩张、漏世界坐标偏移、重用旧字体度量/高度。
  用以下手算 oracle（依次 minX/minY/minZ/maxX/maxY/maxZ）：

```text
at(10,64,-20,30,70,9)  => [10,64,-20,11,65.65,-19]
at(10,64,-20,30,942,9) => [7.5,64,-22.5,13.5,65.65,-16.5]
at(10,64,-20,980,70,9) => [7.5,64,-22.5,13.5,65.65,-16.5]
at(10,64,-20,30,70,309)=> [9,63,-21,12,66.65,-18]
```

  浮点断言允许 1e-9，不以被测算法算 expected。
  基础盒断言后第一条长名称 minX 断言须 RED expected 7.5 / actual 10；
  不是编译、classloader 或 GL 初始化失败。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerRenderBoundsTest'
```

  保留 RED 源、完整日志/exit/XML/hash，确认真实失败后实现行为。
  不新建 fixture/GL mock 或通用测试框架。

- [ ] **1.3 实现 bounds 与 common/proxy 边界。**

  helper 的实际公式：

```java
double maxU = Math.max(167D, Math.max(labelExtent, 38D + nameExtent));
double radius = Math.max(0.5D, Math.abs(maxU - 80D) / 300D);
double growth = Math.max(0D, (double) fontHeight - 9D) / 300D;
return AxisAlignedBB.getBoundingBox(
    x + .5D - radius - growth, y - growth, z + .5D - radius - growth,
    x + .5D + radius + growth, y + 1.65D + growth, z + .5D + radius + growth);
```

  CommonProxy 增 `public AxisAlignedBB programmerRenderBounds(TileProgrammer tile)`，
  返回坐标平移后的 [0,0,0]→[1,1.65,1]；TileProgrammer 覆写原生
  `getRenderBoundingBox()` 调 `Psi.proxy.programmerRenderBounds(this)`。
  此原生客户端方法保留 `@SideOnly(Side.CLIENT)`。
  ClientProxy override 从 `getSpellForDrive()` 副本取名字及 I18n 标签，
  font 未就绪/无文档时用 `super` 基础盒；否则每次计算两个 extent：

```java
Math.max(0, font.getStringWidth(text)) + (double) text.length() + 2D
```

  传 live `font.FONT_HEIGHT` 给 helper。不得缓存宽度、截断 name 或
  改 document；common 不导入/链接任何客户端类。保留原生距离/pass。

- [ ] **1.4 注册 TESR，接入来源客户端时间。**

  在已注册 guard 保护的现有入口绑定：

```java
ClientRegistry.bindTileEntitySpecialRenderer(
    TileProgrammer.class, new RenderTileProgrammer(this));
```

  ClientProxy 内私有 `int ticksInGame; float partialTicks; float total;`
  和 public 只读 `programmerRenderTime()`；保留 START inbox，
  END 用 `!mc.isGamePaused()` 增 tick/清 partial，随后重算 total。
  新 `@SubscribeEvent renderTick(TickEvent.RenderTickEvent)` 仅 START
  用 renderTickTime 更新 partial/total。不断线清零、不重复注册。

- [ ] **1.5 真实绘制并严格恢复状态。**

  RenderTileProgrammer extends native TileEntitySpecialRenderer，
  构造保存 ClientProxy 和一个真实 `ProgrammerPieceCatalog.create()`。
  覆写 `renderTileEntityAt(TileEntity,double,double,double,float)`，
  取 TileProgrammer，仅 enabled+非空权威文档绘制。
  magical=`Loader.isModLoaded("magipsi")`，total=proxy getter 读取一次。
  按规格矩阵、四朝向、source 图层次序/alpha/坐标/UV绘制；
  真实调用 `SpellPieceRenderer.draw(document,catalog)`，不另写网格。
  来源 normal/magical 尾矩阵、两条字体文字、world/fullbright 语义
  逐项按规格实现。面板使用当前 Tessellator，每批 begin→vertices→draw。

  只用公开 GLSM 状态方法；GL11/GL13 只用于常量。按规格独立
  快照/恢复两套 brightness 和 server/client active unit，查询失败
  也立即恢复 server unit；最终恢复在全部 popAttrib 之后，
  用嵌套 finally 保证 matrix mode、brightness、client/server unit。
  不改 lightmap 纹理绑定/enable/texture matrix，不依赖 pushAttrib
  自动恢复 Java brightness，不用原生字段代替 GLSM 查询结果。
  不加入配置框架/内部字体/GL mock/新 GL wrapper。

- [ ] **1.6 唯一聚焦 GREEN、提交并交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerRenderBoundsTest'
```

  预期该一个测试实际执行且零失败。保存完整日志、exit、XML、
  格式化后六个变更文件 hash；核 `git diff --check`、只改允许文件。
  保留既有构建告警，不把输出说成无噪声。显式 stage 五生产文件
  与一个测试（共六文件），提交：
  `feat: render Programmer projections through Angelica`。
  报告 `task-1-report.md` 写完整 TDD、变更、自审及实机未验收，
  回传短状态/commit/验证/疑虑，释放生产及 Gradle 权。

- [ ] **1.7 固定增量独立规格及质量审查。**

  root 生成 BASE..HEAD 审查包，独立审查矩阵/朝向、源数据消费、
  clock、font bounds、双缓存和所有 finally 恢复、common 隔离、
  原资源/旧调用保存。审查者不重跑已通过测试；真实问题由原实现者
  修复并定向复审。随后对该完整阶段做独立整体审查，记录残留项。

- [ ] **1.8 root 唯一最终打包与阶段记录。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

  保存日志、exit、JAR 副本/SHA256。Python ZIP/class-header 核所有
  base class major52、TESR/bounds/既有屏幕 runtime 条目在包、
  新测试不入包，既有模型十三资源和屏幕三十二 PNG hash 保持一致，
  common 常量池没有新增客户端链接。独立核最终源码 hash 对应 GREEN。
  不重跑 test/compile/runClient 或重复打包。
  更新 README/progress/parity、阶段 validation/review、正式复选框/
  ledger。覆盖计数保持 30/173、36/38、4/16；保留实机未验收和
  中文自动命名已有 Minor，继续完整内容目标。
