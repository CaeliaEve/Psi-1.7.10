# Programmer 屏幕与共享术式绘制设计

2026-11-11。按已经批准的路线 A 持续实现完整 Psi 110 移植，Angelica 必需。
本段以已验收的 ProgrammerEditor、ClientSession 与真实组件目录为前置。
本段在前置客户端数据阶段关闭后执行，沿用既有持续实施授权。

## 方案和边界

采用普通客户端激活、common proxy 与真实 GuiScreen。服务器继续使用现有
beginEditing/S35 和 MessageSpellModified/SERVER END；不创建无库存用途的
Container、打开协议或保存确认。已有快照来源决定可编辑性；打开屏幕本身没有授权含义。
世界中的六部件模型和 TESR 属于后段，不以静态 cube 或绘制器类的存在宣称完成。

相比直接让屏幕编辑 tile，独立 session 能保留草稿、撤销历史和权限守卫。
相比把所有绘制塞进屏幕，共享绘制器可供随后 TESR 消费。
不引入通用 GUI 命令总线、render context、GL mock、缓存 mesh 或第二套术式语义。

## 共享绘制与资源

新增 client/render/spell/SpellPieceRenderer，公开 draw(document,catalog) 和
drawPiece(document,x,y,catalog,inGrid)；调用者的当前模型矩阵原点就是网格原点。
不读取屏幕、session、tile 或全局选格。逐格18像素，图标16像素；按源顺序绘制
图标、connector/number、参数箭头和注释角标。

同目录的包内 SpellRenderLayout 只计算 renderer 实际消费的箭头与 connector
线段数据。它读取现有 Parameter.semantics().side，不重写 full/short 优先级，
不编译或执行术式，不修改文档；邻边箭头共享空隙，NONE 不占箭头位但仍能连入 connector。
它是独立于 GL 的实际布局逻辑，允许用一个真实 NBT 场景验证可见错位。
不能通过测试专用 hook 或仅用于断言的生产接口代替真实调用。

复制源 programmer.png、30个目录图标和 connector_lines.png，保存源/目标 hash。
语言只转换本屏使用的源键，保留现有键；源中文缺失的键补中文并明确区分来源。
未知组件画灰色“?”并显示原ID，不能推导假图标或删除数据。
number 的空/过长显示回退0，但不向 NBT 写回；注释用源角标，分号分行由屏幕处理。

所有自有 GL 状态修改使用固定 Angelica 公开 GLStateManager。
入口捕获 matrix mode，MODELVIEW 的 push/pop 与原模式在 finally 配对恢复；
attrib 保护覆盖实际改变的 enable/color/blend/depth/texture/lighting 状态。
每格和文字缩放的矩阵配对恢复，不修改 projection、active texture unit 或 Java lightmap 缓存。
FontRenderer/Tessellator 的副作用也处在保护范围内。调用者负责外层朝向与光照。

## 打开、生命周期和数据流

CommonProxy.openProgrammer(World,EntityPlayer,TileProgrammer) 是空服务器入口，
签名不含客户端类型。ClientProxy 在当前 world/player、loaded 同 tile 和连接有效时打开。
BlockProgrammer 只在 remote 普通分支调用；drive 与 acceptor 编程早返保持既有功能。
S35 不自动打开或重开屏幕。

GuiProgrammer 构造一次 session，resize 只重建控件。updateScreen 及每次用户操作
用 Minecraft 当下连接/world/player 刷新；WAITING 禁文档操作，BROWSING 可看、选、
编译、导出和帮助，禁止修改/导入/发送；INVALID 禁写且仅在 currentScreen==this 时关闭自己。
owner 撤权不关闭屏幕或丢草稿，恢复 owner 继续使用原历史。
doesGuiPauseGame=false；Keyboard repeat 在实际 initGui/onGuiClosed 配对，
事件取消/替换不靠补偿窗口协议，不发送 C0D。
构造参数另带捕获的 x/y/z，仅用于坐标标签；不为显示信息扩大 session API，
所有交互和发送权限仍由 session 的原坐标检查决定。

所有文档变更统一走 session.replace；实际变更后重新获取当前身份调用 editMessage，
非null才通过既有 PsiNetwork 发送。undo/redo 接同一尾部。无变化、只选择/复制/搜索、
注释取消不发送。普通 S35、本地编译和 send 返回不显示“已保存”。

## 界面与输入

保留源174×184主体、7像素内边距、9×9/18像素格距。名称20字符、注释500字符；
文本框独占其输入和剪贴板组合键，再处理面板导航、数字和全局快捷键。
数字直接消费 ProgrammerNumberInput；Ctrl/Alt 不作为数字字符。
鼠标用当次坐标计算，负坐标先排除；弹出面板时不透传到底层网格。

名称、注释、数值、方向、剪切粘贴、删除、清空、平移/旋转/镜像及 Shift 箭头补 connector
都在独立文档副本中形成一次 replace；保留 UUID、root/entry/piece 扩展。
参数编辑使用目录 withParameter，只有 canDisable 允许主动选 OFF。
方向键、Ctrl/Shift 组合、Ctrl+C/X/V/Z/Y/D、Tab、Enter、Esc 的精确分支以源 API handoff 为准。
清空逐格置空并改名，不重新构造文档而丢扩展。

ProgrammerPiecePanel 独立负责选择、过滤和页内导航，屏幕负责真正写入。
实际目录30行为以四个同ID connector 预设替换裸 connector，共33选择，25+8两页。
查询名称/描述、in:/out:/@/has:/前后_权重，稳定排序；数字查询置入独立数值预设。
页2 Enter 必须使用 page*25+cursor，短/完整字符边界不能越界。
一个真实目录/NBT行为测试保护这两个具体分支，不能搭庞大 Minecraft mock。
面板夹在窗口内，搜索变化重置页和光标；Tab/Alt+Tab、滚轮和点击走同一可见索引。

NBT剪贴板用原生 JsonToNBT 和 Codec 完整验证后一次 replace，畸形输入不改变历史。
先解析原文，语法失败再尝试源旧序号前缀兼容，避免改写已经有效的文本。
浏览可 Shift 导出，导入需编辑权。
modsRequired 保留并提示缺模组/不可比版本，不假装源现代版本与移植版本语义相等。
未知组件允许保留和导入，编译器如实显示 unknown_piece。

实际变化后重新编译；有效错误坐标画红!!，错误字符串正确补格式参数。
成功显示真实 metadata/CAD限制/成本与CAD tooltip；不执行术式。
hover/Shift/Alt、参数/类型、注释和帮助显示本段实际支持的能力。
不放无功能截图分享、教程入口或缺失统计标签的空提示；这些仍在完整目标内。

## 验证和完成条件

两项实现任务各最多增加一个布局/目录的真实行为测试：先以非null空结果获得 assertion RED，
实现后定向 GREEN；不重复235项服务器验收，不改旧测试/fixture/build/依赖/内存设置。
最后只打包一次新产物，核对资源 hash、runtime基础字节码Java8和新类条目。
每项独立规格/质量审查，阶段完整固定diff再做一次集成审查。

实际客户端优先：使用现有固定 run 配置取得启动结果，允许启动和观察窗口，
不下载新依赖、不改 build/heap/native hooks。若启动失败，保存真实命令、exit、
首个异常及日志，不把编译、布局测试或历史环境日志算作实机 RED/GREEN。
GUI实际输入、中文/缩放/系统剪贴板、owner/生命周期、Angelica颜色/透明/深度恢复
必须有真实观察才能验收；不能运行时逐项保留未验收状态并继续可独立交付的源码移植。

本段不增加30/173行为、36/38 CAD或4/16消息计数，不声称完整 Programmer、
TESR/六部件模型、教程、截图分享、magical模式或所有 Angelica 后端已完成。
