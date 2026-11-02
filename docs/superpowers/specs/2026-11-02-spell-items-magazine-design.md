# 术式物品与 CAD 弹仓设计

日期：2026-11-02。沿用已批准的路线 A 和完整 Psi110 移植目标。
本阶段打通术式存取和装填的数据链，不改变最终范围。

## 方案与边界

采用原生 ItemStack NBT 保存术式，并以一个绑定 CAD 栈的
`LegacyCADMagazine` 管理弹仓。相比把所有逻辑继续加入 ItemCAD，
独立弹仓让容量、选择槽和保存规则集中；相比重建现代 capability/
data-component 框架，显式的旧版 lookup 不引入无用平台层。

本阶段注册 `psi:spell_bullet` 和 `psi:spell_drive`。普通子弹上限16、
存储盘上限1；实现术式名称、稀有度、潜行右键清空，以及普通静态图标
和清空音效。活动子弹材质、工具提示扩展、配方、Programmer 上传下载、
CAD 右键施法、CAD 编程冷却和特殊子弹留在各自的后续集成阶段。

## 术式保存

`ItemSpellDrive.setSpell(ItemStack, SpellDocument)` 和 `getSpell(ItemStack)`
共同服务两种物品。使用根键 `spell` 和现有 SpellDocumentCodec；
空术式移除该键，空读不分配 NBT。其他根键不变。已有键类型错误或
术式结构错误按 codec 的 IllegalArgumentException 明确拒绝。
写入先完整编码，编码失败不得破坏已有术式或减少子弹数量。
文档、读取结果和 ItemStack 副本之间不能共用可变状态。

旧版 `api.spell.ISpellAcceptor` 提供绑定栈的存取、容器判断、
cost modifier 和 CAD-only 属性。嵌套 Provider 接口由物品返回适配器，
静态 lookup 只识别非空栈及 Provider；acceptor 对无适配器的调用抛错。
普通子弹实现 Provider，cost modifier 为1.0、可装弹仓、非CAD-only。
存储盘不注册为 acceptor，不因保存有术式就成为合法弹药。
本阶段不增加尚未能执行的 cast/predict/loopcast 空入口。

子弹编程：单枚原地写入；多枚先生成并编码一枚副本，再将原栈减1，
调用真实玩家库存插入；满库存则走原生玩家掉落入口。保留其他栈 NBT。
潜行右键只清除当前物品栈的术式；服务端播放 compile_error，
客户端挥手，沿用源的即时清空反馈。

## 弹仓

`api.cad.ISocketable` 是绑定栈的最小完整弹仓接口，包含槽位可用性、
读取/写入、选择槽、末槽、选中子弹和合法弹药判断。
静态 lookup 为非空 ICAD 栈创建 LegacyCADMagazine。
没有为尚不存在的轮盘 GUI 或循环施法增加占位接口。

固定最多12格，容量每次通过实际 ICAD.getStatValue(SOCKETS) 读取，
包括 Forge CADStatEvent 的实时修改。-1或大于12按12计算，其他数值
保持源语义：槽位必须非负且小于容量；无socket时容量0、末槽-1。
selectedSlot 默认0，保存任意 int，不自动归一化。

直接使用历史键 `bullet0` 到 `bullet11` 和 `selectedSlot`，每枚子弹
为原生 ItemStack NBT；不批量重写整个弹仓。不可用槽读取null、写入
无操作；空子弹清除该可用槽。槽位缩小时隐藏数据保留，再扩容恢复。
get/set 必须隔离输入和输出 ItemStack/NBT。1.7.10 原生
writeToNBT/readFromNBT 会直接引用栈标签，因此写入使用 bullet.copy()，
读取使用保存 compound 的 copy()，不能将“做过序列化”当作已深复制。

`isItemValid` 同时检查槽位与 ISpellAcceptor.isContainer；普通CAD允许
CAD-only 容器。底层 setBulletInSocket 与源一致不增加物品类型校验，
存档层不承担 Assembler/Container 的入槽校验。

## 验证

复用现有真实 Forge fixture、World、EntityPlayer、库存、ItemStack、
NBT 和编译器。新增约六个聚焦场景：物品保存与原子写入，子弹拆分/
库存满掉落，潜行清空，CAD原生存档后编译执行，实时容量及隐藏槽，
选择槽和弹药校验。断言可观察结果，不增加getter测试、文本扫描测试、
mock库存、通用证据框架或大规模变异运行。

每个任务只跑覆盖其变更的RED/GREEN；结束执行一次完整测试和构建，
检查实际JAR及Java8基础类。独立任务审查和整体审查复用这些结果。
213个已有测试保留，不重跑已经归档的旧阶段流程。
该证据不代表实际游戏启动、Programmer闭环、多人或Angelica渲染验收。
