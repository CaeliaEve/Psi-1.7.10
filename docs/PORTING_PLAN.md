# Psi 1.7.10 移植状态与验收清单

> 目标：将 Psi（上游 110 内容基线）完整移植到 Minecraft 1.7.10（Forge 10.13.4.1614 + GTNHLib + Angelica）。

---

## 一、移植完成状态总览（已全部通过严格依赖校验全量测试与打包）

| 模块 | 当前状态 | 关键验证结果 |
| --- | :---: | --- |
| 构建基座 & Mixin | ✅ 已完成 | 严格依赖校验（`gradle/verification-metadata.xml`）通过；`reobfJar` 产出 **372 个 Java 8 基础字节码类（0 个 >52）**，含 `mcmod.info`、`mixins.psi.json`、`mixins.psi.refmap.json` |
| 法术引擎 & 173 部件 | ✅ 已完成 | 173/173 法术部件与 8 页编程器目录、174 张法术图标、Delay/ErrorCatcher/Smite(`addWeatherEffect`)/`selector_eidos_changelog`(`vector3`) 全部实装并过测 |
| 玩家 Psi 能量 & Eidos | ✅ 已完成 | 扣蓝/回蓝/过载扣血 Mixin、循环施法切槽与再次右键停止、Eidos 锚点与倒流服务端/客户端同步 |
| CAD & 组装台 & 配方 | ✅ 已完成 | 38/38 组件、空 CAD 红石注魔 Psidust、阶梯装配体注魔校验、组装台左右槽解耦与防复制子弹、完整配方（含引爆器/彩虹与 Psi 染色器/驱动器与子弹复制/传感器拆下返还） |
| 灵金属工具 & 外骨骼护甲 | ✅ 已完成 | 4 把灵金属工具（3 槽弹匣/挖掘与攻击施法/Psi 自修/铁砧修复/Tooltip）、外骨骼护甲（`getArmorTexture`/自修/`timesCast`/综合光照低光检测 `<= 7`/跳跃触发） |
| 法术实体（5 种） | ✅ 已完成 | `ModEntities` 使用 `Psi.INSTANCE` 正确归属 ModContainer；手雷/地雷/蓄能落地固定与服务端爆炸粒子；法阵按命中面法线方向渲染 |
| 闪光戒指 & 网络层 | ✅ 已完成 | 闪光戒指离线编程器模式与 2× 蓝耗乘数、**16/16 网络包全部实装发送**、服务端包主线程队列（`ServerPacketQueue`）、`MessageSpamlessChat` 原地刷新、`MessageSpellError` 1-based 坐标提示 |
| 客户端 HUD / 轮盘 / 渲染 / 资源 | ✅ 已完成 | Angelica GLSM 安全的 `HUDHandler`、`KeybindHandler`、`GuiSocketSelect`、`ItemCAD` 双层着色图标与 Tooltip、`GuiCADAssembler` 属性面板、`GuiEncyclopaedia` Patchouli 标记清洗、`WorldRenderHandler`（矢量尺与循环法阵）、CreativeTab、10 种 `.lang` `.name` 本地化、17 张方块贴图 + 2 张护甲层贴图 + 完整 `sounds.json` |
| 自动化测试与服务端隔离 | ✅ 已完成 | **86 个测试套件 / 343 个用例 100% 通过（0 失败 / 0 错误 / 0 跳过）**；`ModContractTest` 确认全部 common/API 字节码零客户端符号泄漏 |
| 实机启动与可选生态联动 | ⏳ 待实机验收 | 需在真实 MC 1.7.10 + Angelica + GTNHLib 客户端与专用服务器启动实测；NEI / Baubles 联动按需追加 |

---

## 二、最终构建产物

- **生产 JAR**：`build/libs/psi-1.7.10-0.1.0-foundation.jar`（Java 8 目标字节码，支持 Java 21/25 Multi-Release）
- **验证命令**：`./gradlew.bat test reobfJar`（严格依赖校验开启，86 套件 / 343 用例全绿）

---

## 三、待实机/联机验收清单（人工启动游戏确认）

1. **客户端实机（MC 1.7.10 + Forge 10.13.4.1614 + GTNHLib + Angelica，开/关光影）**
   - 创造模式 Psi 物品栏显示全部方块与物品，无紫黑贴图、无 `*.name` 漏翻译。
   - 生存闭环：铁 CAD 右键地上红石粉 → 灵尘 → 合成编程器/CAD 组装台/子弹 → 编程器编辑与全息投影 → 7 种法术子弹（普通/弹射/循环/法阵/手雷/蓄能/地雷）施放。
   - 客户端交互：Psi 能量条 HUD、`C` 键径向选槽轮盘、灵金属工具与护甲（含跳跃靴/低光头盔）触发、闪光戒指潜行右键离线编程、矢量尺世界内选区连线、指南书排版无 `$(...)` 原始标记。
2. **专用服务器联机**
   - Dedicated Server 正常启动无 `NoClassDefFoundError`，双人联机验证能量同步、循环施法法阵、注魔粒子、法术报错与权限隔离。
3. **可选 1.7.10 生态联动（按需）**
   - NEI 注魔配方插件、Baubles 外骨骼控制器饰品位支持。
