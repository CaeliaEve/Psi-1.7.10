# 施法上下文与玩家/CAD 选择器设计

本规格细化已批准的完整 Psi110 路线 A。继续使用独立 Forge1.7.10 工程、
Angelica 必需依赖和现有分支；当前用户已授权持续推进实现。

## 选择与边界

| 方案 | 取舍 |
| --- | --- |
| 每次执行显式传入施法者、焦点和循环序号 | 采用；没有全局当前玩家，支持投射物焦点、重复和嵌套执行 |
| 从客户端 singleton 或全局字段寻找当前施法者 | 无法正确支持专服、不同玩家和嵌套执行 |
| 先复制整个现代 SpellContext 并模拟所有缺失 API | 引入尚无消费者的副手、采掘、预测和延迟状态，违背既有平台边界 |

本轮交付一个运行输入边界，以及七个读取真实游戏状态的选择器。
不改变编译器依赖算法、Action 哈希、NBT 格式、网络或已有能量时钟。
保存向量选择器/技巧还需要常量参数编译及一次施法内的槽锁，
不把未实现这些契约的组件提前注册。

## 执行输入

新增 `common.spell.SpellCastContext`，只持有不可变的三项输入引用/数值：
`EntityPlayer caster`、`Entity focalPoint`、`int loopcastIndex`。
单参数构造以玩家同时作为施法者和焦点，序号为 0；完整构造允许不同焦点
及任意 int 序号，保留源未作范围限制的行为。`EMPTY` 的两实体为 null、序号为 0。
实体仍是实时游戏实体，不复制或缓存其能量、潜行和 CAD。

`PieceBehavior.Execution` 增加默认 `castContext()`，返回 `EMPTY`，
保持既有自定义 Execution 实现的兼容性。`SpellExecutionContext` 在每次执行
保存输入，暴露同一接口；结果、current、stop、debug 仍属于该次调用。
`CompiledSpell.execute(SpellCastContext, Consumer<String>)` 创建独立运行状态；
原有 `execute(Consumer<String>)` 使用 `EMPTY`。显式 null 输入应立即拒绝。
真实玩家选择器的调用者负责提供已绑定 Psi 属性的玩家。

## 源行为

权威来源为本地 Psi110 的 SpellContext、PieceSelector、七个对应源类、
LibPieceNames 和 ModSpellPieces；记录这些文件 SHA-256。
所有新增行为 Kind.SELECTOR、无参数、complexity 1，其余元数据为 0。

| 稳定 ID（psi: 前缀） | 类型 | 执行结果 |
| --- | --- | --- |
| selector_caster | EntityPlayer | 输入施法者，同一实体引用 |
| selector_focal_point | Entity | 输入焦点，同一实体引用 |
| selector_loopcast_index | Double | 输入 int 转 double |
| selector_sneak_status | Double | caster.isSneaking() 时 0D，否则 1D |
| selector_time | Double | 唯一 CAD 的 ICAD.getTime；无 CAD 时 psi.spellerror.nocad |
| selector_caster_energy | Double | 当前 PsiPlayerProperties.state.availablePsi 转 double |
| selector_caster_battery | Double | 唯一 CAD 的 OVERFLOW 属性容量；无 CAD 时 0D |

CAD 查询复用既有 PsiAPI，保留全库存唯一性、原 ItemStack 身份及属性事件链。
电池容量与 storedPsi 不混同；-1 等有符号属性不作新归一化。
仅查询不得修改 CAD NBT、能量、库存、时钟或已注册属性。
实体类型使用真实 1.7.10 类型，不把两个实体选择器的声明放宽为 Object。

## 验收

先验证执行输入的真实 assertion RED/GREEN，覆盖传递、空上下文兼容、
同一个已编译术式的不同/嵌套执行以及运行状态隔离。
再在原生 Forge fixture 中先断言 RED，使用真实实体、IEEP、注册 CAD 和
属性事件，通过 SpellDocumentCodec → 默认 registry → 编译 → 执行验证七项行为。
检验实时属性变化、缺失/歧义 CAD、容量与余额区别、源潜行极性、
元数据、类型错误和旧 ID 别名；执行有针对性的变异后恢复原字节。

保留 204 个旧测试的名称、次数和断言，保留 36 CAD JSON 原字节、
平台/锁/strict verification、测试 heap/fork 和原生启动 hooks。
每任务独立规格/质量审查；最终 clean/full、实际 JAR Java8 基础字节码、
common 隔离、资源/源身份审计和整体审查后归档原始文本与哈希。
覆盖达到 30/173 个受控编译执行行为；36/38 部件、3/16 消息不变。
真实客户端/专服/多人启动、GUI、世界施法入口、预测和 Angelica 渲染仍未验收。
