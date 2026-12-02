# Psi for Forge 1.7.10

[English](README.md) | 简体中文

面向 **Minecraft 1.7.10**（`Forge 10.13.4.1614`）的 [Psi](https://github.com/VazkiiMods/Psi) 独立移植项目（对齐上游 Psi 110 / MC 1.21.1 内容基线），基于 GTNHLib 与 Angelica 渲染体系构建。

> [!NOTE]
> 本项目为**非官方社区移植版本**，并非原作者 Vazkii 发布。请将 1.7.10 版本的 Bug 与建议提交到 [本仓库 Issues](https://github.com/CaeliaEve/Psi-1.7.10/issues)，**切勿向 `VazkiiMods/Psi` 上游汇报 1.7.10 问题**。

---

## 核心特性

- **完整法术引擎**：全 **173 / 173** 法术部件与 8 页编程器目录（选择器 / 运算器 / 术式 / 常量 / 连接器 / 延时与错误捕获 / 降雷 / Eidos 历史位置与动作同步）、174 张法术图标，支持普通、弹射、循环、法阵、手雷、蓄能与地雷 7 种法术载体。
- **CAD 组装与法术编程**：全 **38 / 38** CAD 组件（含贡献者 / 彩虹 / Psi 动态染色核心）、CAD 组装台界面、完整合成与红石注魔灵尘配方、法术编程器方块（含世界内全息投影）与闪光戒指（2× 消耗离线编程）。
- **灵金属工具与外骨骼护甲**：4 把灵金属工具（3 槽弹匣 / 挖掘与攻击触发 / Psi 自修）以及外骨骼护甲（全套传感器支持、低光 / 跳跃 / 受击 / 着火等自动触发、护甲层渲染）。
- **视觉、音效与指南书**：适配 Angelica GLSM 的能量条 HUD、按 `C` 打开径向选槽轮盘、矢量尺选区连线、法术粒子与完整音效映射；内置原生指南书 `Encyclopaedia`（无需 Patchouli），包含 `zh_CN`、`zh_TW`、`en_US` 等 10 种语言本地化。

---

## 安装说明（玩家与服主）

- **游戏与 Forge 版本**：Minecraft `1.7.10` / Forge `10.13.4.1614`
- **客户端（Client）前置**：
  - [**GTNHLib**](https://github.com/GTNewHorizons/GTNHLib) `>= 0.11.52`
  - [**Angelica**](https://github.com/GTNewHorizons/Angelica) `>= 2.2.29`（**与 OptiFine 不兼容**，客户端渲染强依赖 Angelica）
- **专用服务端（Dedicated Server）前置**：
  - [**GTNHLib**](https://github.com/GTNewHorizons/GTNHLib) `>= 0.11.52`
  - **服务端不要放置 Angelica**（Angelica 为纯客户端模组；Psi 在服务端仅强依赖 GTNHLib）。
- **游玩 Java 运行环境**：成品 JAR 内含 Java 8 基础字节码（`class` 版本 52）以及 Java 21/25 Multi-Release 类。配合 GTNHLib 提供的运行时桩，可同时在 **Java 8** 或现代 **Java 17 / 21 / 25**（配合 `lwjgl3ify`）下运行。

---

## 从源码构建（开发者）

Gradle 构建工具链需要 **JDK 25**（打包时由 JVM Downgrader 自动生成面向 Java 8 的生产 JAR）。

```powershell
# 运行全量单元测试与集成夹具测试，并构建混淆打包产物
./gradlew.bat test reobfJar
```

启动本地开发环境：

```powershell
# 启动开发客户端（包含 Angelica）
./gradlew.bat runClient25

# 启动开发服务端（自动排除纯客户端 Angelica）
./gradlew.bat runServer25 --mcArgs="nogui"
```

- 构建产物：`build/libs/psi-1.7.10-0.1.0.jar`
- 构建工具链：Gradle `9.4.0` / GTNH Conventions `2.0.27`
- 如需代理访问网络，请通过命令行参数传入 `-Dhttp.proxyHost=... -Dhttp.proxyPort=...` 等参数，切勿把本地代理或本机路径写入仓库文件。

---

## 验证状态与已知待完善项

- **自动化单测**：`./gradlew.bat test reobfJar --offline` 共 **`91` 个测试套件 / `369` 项测试全绿（`0` 失败、`0` 错误、`0` 跳过）**；`ModContractTest` 保证 `Psi`、`common/`、`api/` 字节码零客户端类泄漏。
- **实机游戏测试**：已在真实 `runClient25` 客户端通过 **173 / 173 全术式件**、粒子特效、音效、循环施法、外骨骼与工具实机验收，并在 `runServer25` 完成 Dedicated Server 无 Angelica 启动验证。
- **后续待补全联动**：多人真实专用服务器联机压力测试，以及可选 1.7.10 生态联动（NEI 注魔配方插件、Baubles 外骨骼控制器饰品位）。详见 [PORTING_PLAN.md](docs/PORTING_PLAN.md)。

---

## 贡献与开源协议

- 贡献指引与安全反馈请见 [CONTRIBUTING.md](CONTRIBUTING.md)、[CHANGELOG.md](CHANGELOG.md) 与 [SECURITY.md](SECURITY.md)。
- 原作 **Psi** 由 [Vazkii](https://github.com/VazkiiMods/Psi) 创作；本项目依据 **Psi License**（见 [LICENSE](LICENSE)）开源，遵循署名、Copyleft 与非商业条款，完整版权声明见 [NOTICE](NOTICE) 与 `docs/licenses/`。
