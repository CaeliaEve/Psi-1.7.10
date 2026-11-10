# Programmer 方块、存储与服务端编辑设计

日期：2026-11-10。按已批准路线 A 继续实现，完整目标仍是
`docs/approved-design.md` 中全部 Psi 110 内容和 Angelica 适配。
本段依赖已实现的术式文档、普通子弹、CAD 编程和权威施法。

## 本段交付和方案

交付真实 `psi:programmer` 方块、物品和 TileEntity，术式及玩家锁存档，
比较器/启用状态、原生 tile 同步、子弹与 CAD 编程、存储盘导入导出，
以及在服务器 END tick 应用的编辑消息。

采用原生 BlockContainer/TileEntity，复用已有文档 Codec 和物品接受端。
把所有状态放在 GUI 会造成客户端权威；复制现代 blockstate 和网络 API
会增加无实际用途的模拟层。因此将世界状态放在 tile，线程交接放在一个
窄的编辑队列，具体物品保留自己的 NBT/拆栈行为。

下一段接完整编辑 GUI 和模型/TESR/Angelica 绘制。本段服务器状态可独立验证，
不以占位 GUI 或贴图文件宣称编辑闭环可玩。

## 方块和 tile

注册 `psi:programmer` 方块/ItemBlock 和 `psi:programmer` tile id。
方块/物品注册依赖真实 preInit 的 active `psi` container，并实际核对注册结果；
旧 Forge 的显式 modId 重载忽略该参数，不能将它当成命名空间保证。
方块源硬度 5、抗爆 10、金属声音，物品 uncommon。
旧版 metadata 低三位使用原生朝向 2/3/4/5，bit 8 表示启用。
放置时 yaw 四象限 0/1/2/3 对应朝向 2/5/3/4；启用变化保留朝向。
非空术式网格即启用。比较器输出：能编译 2，非空但不能编译 1，空 0。
只将已知 `SpellCompilationException` 变为不能编译，不吞未知异常。

tile 使用源键 `spell`、`playerLock`，保留原生 super NBT。
无术式写空 compound；非空文档经真实 Codec 写后读验证，再独立复制。
未知组件可存储，仍启用，但不能假装可编译。
公开读取和原生同步包不共享可变文档/NBT。
接受编辑后 markDirty、更新启用位、通知比较器并 markBlockForUpdate；
不引入另一个术式缓存。
本段原生网络证据区分直接 S35 传输与 watcher 广播；只构造描述包或直接发送，
不能证明已登录玩家的区块 watcher 广播链已验收。

原生 `S35PacketUpdateTileEntity` 发送独立 NBT 快照，不计为新增 Psi 自定义消息。
tile 在每次实例创建时生成一个运行期 UUID，作为编辑目标标识。
仅同步包携带该标识，普通存档不保存，读存档不能恢复旧实例的标识。
客户端应用原生 tile 包时保存服务器标识，未来 GUI 据此发送编辑。
这样区块卸载重载或方块替换后，旧消息不能写入新 tile；
网络线程不需要读取世界来捕获 tile 引用。

方块 common 代码不直接引用客户端图标、LWJGL 或 GLSM 类型。
本段使用原生静态纹理入口，源模型的多元素形状/动画由下一段客户端负责；
此基础绘制不计为视觉等价。源完整碰撞范围与非遮挡模型是不同属性。

## 所有权和世界校验

`canPlayerInteract` 检查玩家存活、同一 World 实例、当前已加载 tile 身份，
距方块中心距离平方不超过 64。该方法可供未来客户端 GUI 使用；
所有写入口还要求逻辑服务端。
检查目标前先确认坐标及 chunk 已加载，不通过读取目标触发加载。

编辑器写入仅允许空锁或同名玩家。导入存储盘时，已启用且属于其他玩家的
tile 拒绝；空或无锁的 tile 取得导入者名字。普通激活准备编辑时也遵循
源规则：空或无锁才取得该玩家名字，其余保留原锁，可供其他玩家只读查看。
锁只管理 tile 编辑；复制已有可编译术式到弹药仍遵循源行为。

结构无效的文档在修改锁、术式、启用位或物品之前被拒绝。
保存文档、导入和网络解码必须通过 Codec 的完整读写验证，
不能认为公开 `SpellDocument` 构造或只调用 write 已验证所有根扩展。

## 方块编程和存储盘

已启用、可编译的 tile 对实际手持 `ISpellAcceptor` 编程：
只有玩家潜行或接受端无需潜行时才进入该路线。
生成新术式 UUID，委托真实接受端，回调正常返回后更新 tile 的该身份并同步。
接受端 `setSpell` 返回 void；此处保留源的编译成功并委托语义，
不把正常返回解释为 CAD 一定存在有效的选中弹药。
普通子弹复用真实拆栈/库存/掉落；CAD 只写选中子弹并启动既有十 tick 冷却。
编译失败不编程，服务端播放 `compile_error`；成功播放源 `bullet_create`。
1.7.10 单一 boolean 激活结果中，失败尝试被消费，不再触发其他编辑交互。
逻辑客户端只消费合适交互，不写物品/tile 或播放权威音效。
音效保持源方块中心位置。1.7.10 的坐标音效不触发实体声音事件，
原生场景通过真实 WorldManager、服务器玩家列表和 S29 声音包核对，
不为观察事件而把音效移动到玩家身上；临时原生观察接线在 finally 撤销。

空盘仅在可编译时导出，不刷新源 UUID。已有术式的盘可导入不可编译但
结构有效的文档，遵循锁规则。拒绝他人导入时发送红色
`psimisc.not_your_programmer`。成功播放 `bullet_create`，保留空中潜行清空行为。
原生物品使用先调用方块激活；方块必须给存储盘的实际 onItemUse 路线留出处理，
不能先消费激活而使上传/下载不可达。
1.7.10 潜行时默认跳过方块激活，CAD 和普通子弹的 `onItemUse` 必须转发到
同一个 Programmer 编程入口；非 Programmer 返回 false。
使用真实 `ItemInWorldManager.activateBlockOrUseItem` 验证潜行入口，
不能仅直接调用 block 方法后声称原生交互可达。

## 编辑消息与线程

`MessageSpellModified` 注册 discriminator 3、Side.SERVER，携带维度、
x/y/z、目标运行期 UUID 和独立文档。构造和解码均完整验证文档；
解码复用前清空旧载荷，截断/无效 NBT 不能复用上次内容。
未知组件与扩展保持原样，不在网络层编译或丢弃。

原生 handler 只取得实际 `NetHandlerPlayServer`/玩家并排队快照，不读世界或修改 tile。
队列在 FML `ServerTickEvent` END 执行；START 不执行。
应用前重新核对该 handler 仍属于玩家、连接开放、玩家存活、维度相同、
坐标合法且 chunk 已加载、实际 tile 类型和运行期 UUID、距离及锁。
应用时已移出范围、死亡、断线、维度不符、tile 已替换的请求被拒绝。
距离、存活、连接、维度和锁检查描述应用时的当前状态；
当前 owner 不再授权时拒绝，不记录离开又返回或锁改动后恢复的历史。
服务器停止时清空队列，避免旧世界请求进入下个服务器会话。
队列只做这一个协议的交接，不变成通用调度框架。

## 实现边界和验证

共三个任务：方块/tile 三个原生场景，真实交互两个场景，消息/队列两个场景。
最多八个新增顶层测试，不加 mock 框架、文本扫描或组合矩阵。
复用已有真实 Forge/NBT/WorldServer/MP/库存/网络 fixture；
每任务真实断言 RED、聚焦 GREEN、独立审查；最后一次完整离线构建。
原 228 项测试保留；新增 SERVER 协议必需将既有 SERVER handler 数量断言
从 0 更新为 1，原 CLIENT 三个断言保留，不能弱化其它既有行为。
构建/锁/校验/heap/fork/native hooks 与共享 fixture 不改。
保留所有证据、二进制、分支、workspace 和 `.mixin.out/`，不 push/merge/release。

本段新增一个自定义协议，消息覆盖变为 4/16 的前提是其真实 handler/线程
交接验收通过；术式行为 30/173、CAD 部件 36/38 不因方块注册而增加。
完整 GUI、配方、解锁/禁用定义、全部组件和玩法、客户端/专服/多人启动及
Angelica 渲染仍需继续实现和验收，不能以本段测试替代。
