# Psi 1.7.10 移植状态与验收清单

> 目标：将 Psi（上游 110 内容基线）完整移植到 Minecraft 1.7.10（Forge 10.13.4.1614 + GTNHLib + Angelica）。

---

## 一、移植完成状态总览

| 模块 | 当前状态 | 关键验证结果 |
| --- | :---: | --- |
| 构建基座 & Mixin | ✅ 已完成 | 严格依赖校验（`gradle/verification-metadata.xml`）通过；`reobfJar` 产出 **Java 8 基础字节码（0 个 >52）+ Java 21 Multi-Release 类**，含 `mcmod.info`、`mixins.psi.json`、`mixins.psi.refmap.json`、`PsiAPI` (`@API`) 声明 |
| 法术引擎 & 173 部件 | ✅ 已完成 | **173/173 法术部件已全量通过 `runClient25` 实机验收**（含 `operator_focused_entity` 遮挡判定、`trick_break_loop` 循环停止同步、`trick_collapse_block` / `trick_collapse_block_sequence` 下落与掉落修复）；含 8 页编程器目录、174 张法术图标 |
| 玩家 Psi 能量 & Eidos | ✅ 已完成 | 扣蓝/回蓝/过载扣血 Mixin、循环施法切槽与再次右键停止、`BreakLoop` 客户端预测同步、Eidos 锚点与倒流服务端/客户端同步 |
| CAD & 组装台 & 配方 | ✅ 已完成 | 38/38 组件、空 CAD 红石注魔 Psidust、阶梯装配体注魔校验、组装台左右槽解耦与防复制子弹、完整配方（含引爆器/彩虹与 Psi 染色器/驱动器与子弹复制/传感器拆下返还） |
| 灵金属工具 & 外骨骼护甲 | ✅ 已完成 | 4 把灵金属工具（3 槽弹匣/挖掘与攻击施法/Psi 自修/铁砧修复/Tooltip）、外骨骼护甲（`getArmorTexture`/自修/`timesCast`/综合光照低光检测 `<= 7`/跳跃触发） |
| 法术实体（5 种） | ✅ 已完成 | `ModEntities` 使用 `Psi.INSTANCE` 正确归属 ModContainer；手雷引信与爆炸音效、施法脉冲/循环音效、粒子染色器及法阵法线渲染实机通过 |
| 闪光戒指 & 网络层 | ✅ 已完成 | 闪光戒指离线编程器模式与 2× 蓝耗乘数、预测闪现定位修复、16/16 网络包全部实装发送、服务端包主线程队列（`ServerPacketQueue`）、`MessageSpamlessChat`、`MessageSpellError` |
| 客户端 HUD / 轮盘 / 渲染 / 资源 | ✅ 已完成 | Angelica GLSM 安全渲染、`HUDHandler`、`KeybindHandler`、`GuiSocketSelect`、`ItemCAD` 双层着色图标、`GuiCADAssembler`、`GuiEncyclopaedia`、`WorldRenderHandler`、10 种 `.lang` 与完整 `sounds.json` |
| 自动化测试与服务端隔离 | ✅ 已完成 | **`91` 个测试套件 / `369` 项用例 100% 通过（`0` 失败 / `0` 错误 / `0` 跳过）**；`ModContractTest` 确认 common/API 零客户端符号泄漏、客户端强依赖 Angelica、专用服务端免装 Angelica 可直接通过 `runServer25` 启动 |
| 可选生态与多人长稳压测 | ⏳ 后续扩展 | 待真机多人专用服务器联机长稳测试；NEI 注魔配方插件与 Baubles 外骨骼控制器饰品位联动按需追加 |

---

## 二、最终构建产物

- **生产 JAR**：`build/libs/psi-1.7.10-0.1.0.jar`（Java 8 目标字节码，支持 Java 21/25 Multi-Release）
- **验证命令**：`./gradlew.bat test reobfJar`（严格依赖校验开启，`91` 套件 / `369` 用例全绿）

---

## 三、已实机通过与后续可拓展清单

1. **已完成实机验收**：
   - `runClient25` 全量 **173/173 术式件**、7 种子弹载体、CAD 组装台、编程器与闪光戒指、粒子着色器与音效、HUD / 选槽轮盘 / 矢量尺 / 指南书。
   - `runServer25` 专用服务端在**不安装 Angelica**、仅保留 `GTNHLib` 的前提下无报错正常加载全部 17 个模组并完成世界初始化。
2. **后续可选扩展**：
   - 真人多客户端连接 Dedicated Server 的长期联机与权限边界测试。
   - NEI 注魔配方插件、Baubles 外骨骼控制器饰品位支持。

---

## 四、当前源码与测试结构

- `vazkii.psi.common` 按功能划分：`cad` 管理 CAD 组件与存储，`player` 管理玩家能量和生命周期，`programmer` 管理编程器编辑队列，`spell` 管理法术文档、编译、施法与注魔。通用处理器位于 `common.core.handler`，早期 Mixin 加载器 `PsiEarlyMixinLoader` 位于 `common.core.loading`。
- 配方统一由 `common.item.base.ModRecipes` 注册。客户端实现留在 `vazkii.psi.client`，通过代理与通用逻辑交互。
- JUnit 测试按功能放在对应包中。`vazkii.psi.fixture.launcher` 负责从 JDK 25 测试进程启动 Forge 测试环境；`vazkii.psi.fixture.runtime` 提供引导与通用辅助代码，`vazkii.psi.fixture.scenarios` 存放场景。Gradle 的 `test` 任务会调用 `compileForgeFixtures`，将后两个包编译为 Forge 可加载的 Java 8 字节码。

测试放置与按包运行的示例见 [贡献指南](../CONTRIBUTING.md#source-and-test-layout)。
