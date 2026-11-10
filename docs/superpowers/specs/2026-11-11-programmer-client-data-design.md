# Programmer 客户端会话与组件目录设计

2026-11-11。继续已批准路线 A：完整 Psi 110 内容移植，Angelica 为必需依赖。
前置是独立 ProgrammerEditor；本段提供真实屏幕将消费的会话和目录，
随后接普通 GuiScreen、共享绘制器及世界模型。

## 方案

会话通过 common 类型捕获当前连接、世界、玩家、tile 和坐标。
已完整解析的 S35 提供来源及服务器 editId；本地编辑持有独立 ProgrammerEditor。
目录显式描述已实现行为，参数执行语义直接取现有 registry。
直接修改客户端 tile 会混淆草稿与权威状态；通用窗口协议、命令总线、
反射枚举或并行组件模型会增加本功能不需要的机制。
采用小型会话加不可变目录，复用现有服务器编辑协议。

屏幕路线仍为普通客户端激活经 common proxy 打开 GuiScreen。
本段不实现打开或发送，不新增容器、open 消息或保存 ACK。

## 完整解析后的来源快照

TileProgrammer 增加嵌套不可变 ClientSnapshot，字段为真实 NetworkManager、
World、单调 revision、editId、owner 和独立文档；文档 getter 返回副本。
字段仅存在于运行期，构造 UUID、普通 NBT 载入均不能提供来源。
common 类不引用 Minecraft、WorldClient、GuiScreen 或其他 client 类型。

onDataPacket 保留 remote 门禁，先把整个文档、owner、UUID 和快照解析/复制成功，
才更新普通状态、revision 和单个来源引用。失败包保持这些状态全部不变。
成功的 null-manager 包保留既有解析功能，但清除旧来源，不能继承授权。
成功 readFromNBT、invalidate、onChunkUnload 清来源，后两者仍调用 super。
revision 不落盘、不因清来源归零；这里的原子性限定现有游戏线程的完整解析后提交。
来源不代表某次激活或某次保存成功，也不隔离同进程第三方代码。

## 独立会话

ProgrammerClientSession 的构造参数为 NetworkManager、World、EntityPlayer、
TileProgrammer；捕获这些对象及原坐标。状态为 WAITING、BROWSING、EDITABLE、INVALID。
它不依赖客户端单例、GL、发送回调或公开可变 Editor。

refresh 及每次 replace/undo/redo/editMessage 重验当前连接和开放 channel、
world/player 对象身份、remote 侧、原 tile/坐标、非 invalid 和 canPlayerInteract。
读取目标仍经过 loaded 门禁，不生成未加载 chunk。
初始没有匹配来源时保持 WAITING、document 返回 null，不编辑或生成消息。
首次来源同时匹配连接和世界后固定 editId，并从独立文档初始化 Editor；
空 tile 交给 Editor(null) 生成有效空草稿。

初始化后的后续 S35 不重建 Editor 或历史。owner 为空或等于当前用户名时
EDITABLE，否则 BROWSING；撤权保留草稿与撤销历史，恢复同 owner 后可继续。
连接、world/player、tile/坐标、来源或 editId 失效进入终态 INVALID，
保留最后草稿但不再写入，不自动迁移或重开窗口。
所有修改先重验权限，再委托既有 Editor。没有权限返回 false；
可编辑时非法文档遵循 Editor 的 IllegalArgumentException 原子拒绝契约。

editMessage 再次重验，用捕获坐标、维度、固定 editId 和独立文档构造
既有 MessageSpellModified；不能编辑则返回 null。它只产生载荷，未来屏幕
在实际变更后立即调用并发送，不把此返回值或一般 S35 显示成“已保存”。

## 真实行为目录

ProgrammerPieceCatalog 只描述当前 30 个可执行行为。固定数据表见
`docs/programmer-piece-catalog.md`；它是来源核对表，不是第二套执行规则。
create 使用 BasicSpellPieces.registry() 的公开 resolve，缺失真实行为立即失败。
参数名称、顺序、类型、canDisable/requiresConstant、kind 和结果类型取现有行为；
目录只补源名称、描述、图标路径、显示类型、参数颜色与 IN/NONE 箭头。

每次 newPiece 新建独立 NBT，写完整 key，参数全部以短键写 OFF=0，
必填参数也为0；无参数省略 params。仅 constant_number 写 constantValue="0"。
没有可变模板或公开可变列表。byId 使用现有 leading-underscore 别名，
未知 ID 返回 null，不改写既有文档中的 ID 或扩展。
未知组件可保留及浏览，本目录不合成它们的执行行为或参数。

withParameter 验证所属条目和参数下标，修改已有 full psi.spellparam.* 键；
没有 full 键才写 _short，其他键保持原样。复用 withData 保留 entry/piece 扩展。
helper 接受 OFF；未来 GUI 只在 canDisable 为 true 时提供 OFF 按钮，
不能把工厂默认 OFF 解释为所有必填参数都可以主动禁用。

connector 的四个预设仍是同一 ID，target 分别为 TOP1/BOTTOM2/LEFT3/RIGHT4；
条目工厂默认仍是0。源式面板以后以四预设替代裸 connector，实际为29+4=33项，
不提高30行为覆盖。caster 显示 player，两类 connector 显示 any；
cross_connector 的 to1/to2 不画普通输入箭头。
本段只提供资源路径；PNG、语言和实际绘制在屏幕任务迁移。

## 验证

会话增加两个真实 native 受控逻辑侧测试，复用现有 environment bootstrap，
使用独立 launcher/scenario，不修改共享 fixture。实际 WorldServer/EntityPlayerMP、
NetworkManager/EmbeddedChannel 和 S35 编解码验证来源、隔离、撤权保稿与身份失效。
remote 条件不代表真实 WorldClient、游戏启动或服务器授权验收。
目录只增加一个真实 NBT/Compiler 测试，验证独立默认数据、连接后实际执行、
full/short 参数编辑优先和扩展保留，不复制方向矩阵或执行器实现。

各任务先观察真实 assertion RED，再实现及定向 GREEN。最后只打包一次新产物，
不重复235项服务端完整验收。已有环境输出保留到工具链维护。
本段不声称屏幕、字体/剪贴板、真实连接生命周期、多人、模型/TESR 或 Angelica
渲染验收；覆盖仍为30/173术式、36/38 CAD、4/16消息。
