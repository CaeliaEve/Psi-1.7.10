# Programmer 悬浮术式显示设计

2026-11-11，沿用已批准路线 A、完整内容及持续实施授权。
前置屏幕、方块模型阶段已关闭；本段只接入真实世界 TESR，
不重复其验收，也不把本段完成当作完整移植完成。

## 选择与边界

使用原生 `TileEntitySpecialRenderer`、既有共享 `SpellPieceRenderer`
和 Angelica 公开 GLSM。另写网格/字体流水线会重复已迁移行为；
只设 Tessellator 顶点亮度则不能覆盖共享绘制器内的字体。
因此采用一个明确保存和恢复 lightmap 的 TESR 作用域。

本段明确允许该作用域切换 server/client active texture unit、
查询 GLSM brightness、设置和恢复 lightmap，以及独立恢复原生
`OpenGlHelper.lastBrightnessX/Y`。上一模型阶段的“无 GL”边界
不适用于本段必要的绘制。不得导入 Angelica 私有 pipeline、
字体实现、反射、shader 或 backend 类型。

## 数据、注册与时间

ClientProxy 现有一次性注册中绑定 `TileProgrammer` 的 TESR；
保留模型注册、GUI、网络及 ClientTick START inbox 接线。
TESR 只在 `isEnabled()` 时消费 `getSpellForDrive()` 的权威副本。
不加 owner、GUI、交互距离或编译成功门禁，不改文档/协议。
保留原生渲染 pass 0 和距离平方 4096。

magical 与来源一致，按 `Loader.isModLoaded("magipsi")` 判定，
不增配置框架。ClientProxy 保存来源三个时间字段：
`int ticksInGame`、`float partialTicks`、`float total`，初值零。
ClientTick END 在非暂停时增加 tick 并清 partial，随后重算
`total=(float)ticksInGame+partialTicks`；RenderTick START 更新
partial 并重算。TESR 读取一次 total，不叠加其 partialticks 参数，
不在断线时额外清零。

## 几何、面板和文字

在 TESR 的相机相对 `(x,y,z)` 平移之后，保持来源调用顺序：

```text
T(0,1.62,0) Rz(180) Ry(-90) T(.5,0,.5)
Ry(r) T(-.5,0,-.5) S(1/300,1/300,-1/300)
```

metadata 低三位取方向，N/S/E/W 的 r 分别为 90/-90/180/0。
损坏或非水平 metadata 与模型入口一致回退 SOUTH。
普通尾矩阵 `T(70,0,-200)`；magical 尾矩阵：

```text
Rx(90) T(70,-220,-100+10*sin(total/50))
Rx(-16+10*cos(total/100))
```

先调用共享 `SpellPieceRenderer.draw(document,catalog)`，
再在 z=-.01 绘制 `psi:textures/gui/programmer.png`：
xy 为 [-7,167]×[-7,177]，UV 为 [0,174/256]×[0,184/256]，
顶点次序左下、右下、右上、左上，normal alpha=.5、magical=1。
开启纹理、alpha test、透明混合及 LEQUAL depth/write，关闭固定
GL_LIGHTING 和 cull；全部在受保护作用域内恢复。
来源两种 text RenderType 均通过原生公开字体和共享绘制器适配，
不复制现代缓冲/着色器内部。

`I18n.format("psimisc.name")` 在 (0,164)，原样名称在 (38,164)，
normal 白、magical 黑，均不加阴影、截断或换行。
normal 网格/面板 fullbright 240/240；
magical 网格/面板取 tile 实际世界 packed light 低/高 16 位。
两模式最后两条文字都 fullbright。复用现有资源，不改语言基线。

## Angelica 光照与状态

绘制前独立保存原生 brightness 两字段、server active enum、
client active 零基 index。临时切到 unit1，以公开
`glGetFloat(GL_CURRENT_TEXTURE_COORDS,float[4])` 保存 GLSM 自己的
brightness；紧邻 finally 立即恢复查询前 server active enum。
不得假设原生和 GLSM 快照相等。

保存 matrix mode、modelview matrix 和
ENABLE/CURRENT/COLOR_BUFFER/DEPTH_BUFFER/TEXTURE/LIGHTING attrib。
绘制绑定纹理使用 unit0，不关闭或改绑 unit1 的 lightmap，
不改变 texture matrix/projection。所有 push 均与 finally pop 配对。

全部 nested/outer popAttrib 结束后显式恢复 GLSM brightness，
再分别恢复原生字段，最后以嵌套 finally 恢复 client unit
(`GL_TEXTURE0+savedIndex`) 和 server enum。属性栈不承担两套
Java brightness cache 的备份。只支持原生主渲染线程即时 TESR，
不新建 display list 或异步渲染。

## 可见性与 common 边界

TileProgrammer 的原生 `getRenderBoundingBox()` 经 CommonProxy/
ClientProxy 返回世界坐标盒；common 仅链接 native AxisAlignedBB。
CommonProxy 回退盒为块本地 [0,0,0]→[1,1.65,1]。
客户端按当前语言/字体和权威名称实时计算，不缓存旧字体宽度：

```text
extent(text) = max(0,font.getStringWidth(text)) + (double)text.length() + 2
Umax = max(167,labelExtent,38+nameExtent)
R = max(.5,abs(Umax-80)/300)
growth = max(0,font.FONT_HEIGHT-9)/300
local min = (.5-R-growth, -growth, .5-R-growth)
local max = (.5+R+growth, 1.65+growth, .5+R+growth)
```

长度余量覆盖原生 bold 零宽字符的累计 advance 差异，2 像素覆盖
italic/bold overhang；转换为 double 后再相加避免整数溢出。
来源矩阵除 1/300 缩放外均正交，额外字体高度在六面统一扩张。
小型 `ProgrammerRenderBounds` 只负责由像素范围产生 native AABB，
由实际 ClientProxy 调用；不是测试专用入口。

## 验证与未验收

只新增一个无 GL/Forge fixture 的 bounds 行为测试，实际运行 native
AxisAlignedBB，先 RED 后 GREEN；不为状态调用写 mock 或声明镜像测试。
实现者唯一执行聚焦测试，root 最后一次 reobfJar 并核 Java8、
TESR/bounds 接线、测试不入包和既有资源 hash。
不重跑历史 235 项及已关闭 GUI/模型测试，不改 build/锁/依赖/
heap/fork/native hooks、旧测试、共享 fixture；不下载或重试同一
已知启动失败，不 push/merge/release，不删除保留证据。

源矩阵、固定 API 与纯 bounds/打包通过均不能证明实际画面。
四朝向、normal/magical、暂停动画、字体/长名称、视锥、世界光、
重载、状态泄漏和 Angelica 各后端仍需真实游戏观察。
上次 runClient 在资源清单 onlyIf 条件失败，未开窗口；
本段保持该证据，不声称实机通过。
