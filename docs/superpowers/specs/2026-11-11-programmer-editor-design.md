# Programmer 独立草稿与历史设计

2026-11-11。完整目标仍是已批准路线 A 的全部 Psi 110 内容及 Angelica 适配。
本次交付 GUI 将实际使用的无 GL 编辑核心；屏幕、输入焦点、目录和绘制继续后续接入。

## 方案和边界

在客户端保留独立 `SpellDocument`，统一通过替换经过验证的文档来提交本地改动。
这复用现有 Codec、网格变换和编译器，保留未知组件及根/条目/组件扩展。
直接修改客户端 tile 会混淆权威快照和未提交草稿；按操作建立命令总线会增加尚无需要的框架。
因此采用小型草稿历史对象，不引入第二套 Spell 模型、通用命令系统或编辑协议。

真正屏幕采用客户端激活后的普通 GuiScreen，与源路径一致；未来根据当前连接/world/tile
的 S35 来源及 owner 放行编辑，再经已接受的 MessageSpellModified 写入服务器。
其他 owner 的玩家仍可浏览。本次不增加打开/保存确认包，不把本地改动或 S35 作为保存 ACK。

## 文档拷贝

`SpellDocument.withName(String)` 返回改名后的深拷贝，保持 UUID、全部 grid/root/entry 数据。
`PieceDocument.withData(NBTTagCompound)` 替换独立 data，同时保留原 entry 扩展。
这两个接口服务真实编辑，不暴露 mutable backing NBT，不在 GUI 中重建而丢失扩展。

## 草稿与历史

`ProgrammerEditor` 不加载 Minecraft 单例或 GL/LWJGL；构造接受独立文档，
null 初始输入创建空名称、随机 UUID 的有效空文档。
document 返回独立副本。replace 先完整 Codec write→read 验证，再比较完整 NBT；
相同文档返回 false，不占历史。null/结构无效输入抛 IllegalArgumentException，
当前文档、undo 和 redo 均不改变。

每次实际替换保存前一独立状态，最多 25 步 undo；新的实际修改清空 redo。
undo/redo 返回是否发生切换，文档 UUID 不因历史操作改变。
GUI 将先取得副本，再用 withName/withData/现有 Transforms 修改，最后调用同一个 replace。
不增加仅测试需要的栈大小、销毁或内部存储访问接口。

## 数字输入

`ProgrammerNumberInput` 是纯字符串处理，复刻源 PieceConstantNumber：
禁止 FDfd；0/-0 在输入 `+`、`-`、`.` 以外字符时移除0，正负号处理、trim、最多五字符、
Double.parseDouble 合法性及 Backspace 均保持源行为。
无效或无变化时返回原字符串，由消费者决定是否产生历史/发包。
不额外把源允许的数字表示或非有限解析结果过滤掉；既有参数消费仍处理非有限值。

## 验证与完整目标

两个顶层测试覆盖真实 NBT 扩展隔离/原子拒绝/25步历史，以及数字键入后
Debug+Number 从4.0变7.0、撤销恢复、复制/变换通过同一编辑入口后仍能真实编译执行。
不重复现有变换方向矩阵，不写源文本/常量存在性测试或 GUI mock 框架。
真实 assertion RED 后实现，聚焦 GREEN；只执行相关文档/变换测试及分发 JAR 打包，
不重复刚完成的235项服务端验收。

本次不声称实际 GUI、中文字体、剪贴板、多人、模型/TESR 或 Angelica 后端通过。
不增加术式行为、CAD 定义或消息，覆盖仍为30/173、36/38、4/16。
