# Angelica HUD 适配：后续实施输入

本记录仅来自源码检查，尚未实现 HUD，也没有光影、HUDCaching 或 SDL GPU 的运行验证。不能据此宣称 Angelica 的两个后端均可用。

## 当前 Psi 行为

源码根：`E:/codex/Psi-master/Xplat/`。

- `src/client/java/vazkii/psi/client/core/handler/HUDHandler.java:382` 同时绑定能量条和普通/破碎遮罩，设置 GameTime、PsiBarPercentile、PsiBarOverflowed。
- `src/client/java/vazkii/psi/client/core/handler/ShaderHandler.java:29` 通过现代 ShaderInstance 注册 POSITION_TEX_COLOR；旧版需要真实的 shader、顶点和资源重载实现。
- `src/main/resources/assets/psi/shaders/core/psi_bar.fsh:16` 使用遮罩亮度与能量百分比裁剪 alpha，并根据时间和过载状态改变颜色；只复制 PNG 不能保留该效果。

## Angelica 源码入口及边界

源码根：`E:/codex/ae2/GTNH/Angelica-master/`。本地源码不是锁定的 2.2.29 dev 构件的等价证明；实施前须再次核对实际依赖 JAR 的签名。

- `src/main/java/com/gtnewhorizons/angelica/api/tesr/TesrShaders.java:14` 注册唯一命名的程序及 bind/release 回调，文档说明它包装引用该 shader 的 TesrMaterial 绘制。这不是独立的 HUD 注册入口。
- `glsm/src/main/java/com/gtnewhorizons/angelica/glsm/GLStateManager.java:8108` 等入口把 shader/program 操作交给渲染后端；`glsm/.../backend/RenderBackend.java:475` 提供对应抽象。
- `src/main/java/com/gtnewhorizons/angelica/hudcaching/HUDCaching.java:116` 在合成前保存当前 program、VAO 和 GLSM 状态，并在 finally 中恢复。Psi 的 HUD 绘制也必须恢复实际修改的状态，不能用 program=0 代替恢复先前程序。
- `sdl-gpu/src/main/java/com/gtnewhorizons/angelica/sdlgpu/SDLGPULWJGLService.java:139` 的 shader 操作经过 GLSM；源码中存在入口不等于 Psi shader 已通过 SDL 翻译、链接或实际绘制。

## 后续验收输入

1. 先核对锁定依赖的 GLSM shader、uniform、状态栈及顶点接口，再确定 HUD 的具体绘制路径；不把 TESR 接口直接当作 GUI 接口。
2. 保留百分比、普通/破碎遮罩、时间颜色和过载颜色的语义，验证顶点投影与 UV。
3. shader 初始化和资源重载只在客户端渲染线程执行，失败诊断包含真实编译/链接日志。common 和专服入口不引用 GL 类型。
4. 绘制前后核对 program、VAO、texture units、blend、depth 状态；资源重载销毁过期程序及相关引用。
5. 在游戏内分别记录普通 OpenGL、Iris 光影、HUDCaching 开关和 SDL GPU 的画面与日志；未运行的组合保持未验证状态。
