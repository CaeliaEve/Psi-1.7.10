# CAD 向量能力设计

本规格细化已批准的路线 A 和完整 Psi110 目标。用户已授权持续移植，
沿用既有独立 Forge1.7.10 工程和 Angelica 必需依赖，不重新选择平台。

## 方案与选择

| 方案 | 结果 |
| --- | --- |
| 保留历史 CAD NBT，移植源向量数学与真实术式 | 采用；保持已验收电池/组件数据，无额外迁移，直接服务1.7 ItemStack |
| 新建 CAD 命名空间并迁移现有数据 | 增加不必要的迁移和双写风险，本阶段没有需要它的第二种存储 |
| 模拟现代 DataComponents/Codec/平台类型 | 不符合已批准路线 A 的明确旧版适配边界 |

三项交付按依赖顺序进行：向量/四元数，CAD 时钟/记忆，18个纯向量组件。
每项单独测试和审查；不实现子弹、世界射线、施法入口或客户端界面占位。

## 数据与时序

Vector3保留源 mutable 算法、拷贝与弧度旋转；Quat保留源四元数运算。
Minecraft Vec3/坐标/方向替换为1.7 Vec3、ChunkCoordinates、ForgeDirection。
现代编解码器不伪造；CAD实际使用原生NBT。

CAD时间为root time，电池storedPsi保持，记忆为storedVectorN的x/y/z compound。
读取无NBT分配；向量输入、返回值、ItemStack副本和NBT往返隔离。
记忆容量从SAVED_VECTORS事件链读取，-1只代表255槽。非法公共访问产生
psi.spellerror.memoryoutofbounds并保持数据不变。原始ICADData负索引仍拒绝；
null向量写入不得留下部分修改。现有电池算法/字段/事件行为保持。

源时钟在唯一可更新CAD上先+1，再进入能量tick。非null openContainer只更新
hotbar（1.7原生没有offhand）；container=null时允许其他库存位置。
两个CAD、PRE tick不更新。通过原生FML入口验证END、客户端/服务端及事件顺序。

## 术式与边界

默认registry保留5个既有行为，再注册计划列出的18个实际向量operator。
沿用源参数名、可禁用状态、Vector3/Double类型、complexity1、输入拷贝和错误key。
所有行为经真实SpellDocumentCodec、编译器和执行器验证，不以注册图标算完成。
Number非有限值在消费时拒绝；不增加源没有的全局向量有限性限制。

VectorMinimum/Maximum源实现共享并修改Vector3.zero，另需明确的别名验收，
本批不注册它们；raycast、saved-vector selector/trick、世界caster适配亦未实现。
阶段覆盖将是23/173个孤立行为，36/38 CAD组件、3/16消息，不能声明完整游戏玩法。

## 验收

先真实assertion RED，再实现与GREEN；逐次保留源码快照、命令、exit、输出和XML。
保留174个旧测试和既定fork/heap/Mixin约束；独立clean/full后检查Java8基础字节码、
common/client隔离、36资源原字节、参考源与Git身份。每任务规格/质量审查及阶段整体
审查后，按字节归档。实际客户端、专服、多人、混淆启动与Angelica渲染仍是后续验收。
