# Psi 1.7.10 第一阶段：基础术式编译与执行计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法跟踪进度。

**目标：** 在真实旧版 NBT 存储上实现可测试的基础法术编译/执行链，保留当前 Psi 的方向、依赖、校验和属性语义。

**架构：** `common/spell` 消费 `common/legacy/spell/SpellDocument`，通过行为注册表绑定稳定组件 ID。世界、玩家和客户端反馈在接下来的适配器中接入；此计划的执行输出是可注入的 Debug 消息，不能据此称 CAD 或游戏施法已可用。

**技术栈：** 已锁定的 Forge 1.7.10/Angelica 工程、真实 NBTTagCompound、JUnit 5、Java 8 基础字节码。

## 前置条件与约束

- 构建与存储底座三项任务通过审查与实际测试后才执行此计划；不能绕过失败的构建。
- 最终验收仍为 173 个术式组件及全部当前内容。其他 ID 在存储中保留，编译时明确报未知组件。
- 当前源码根为 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`；其中 `common/spell/SpellCompiler.java`、`api/spell/CompiledSpell.java`、`api/spell/SpellPiece.java`、`api/spell/SpellParam.java` 是行为基准。不能用普通拓扑排序改变当前 Trick 顺序和共享 Action 的调整语义。
- 新行为接口与内部实现分离，放在自有 `common/spell` 包；不建立大量现代 Minecraft 类型的仿真层。
- 首个测试通过反射缺类产生明确断言失败，类型存在后改为正常调用。新增行为在已有真实类型上先写失败测试。
- 继承现有构建和依赖锁；每项保存红灯与绿灯。游戏、预测、延迟、异常处理器和权限等未覆盖功能明确记录。

## 文件职责

以下生产类位于 `src/main/java/vazkii/psi/common/spell/`，测试位于对应 `src/test/java` 包。

| 文件 | 职责 |
|---|---|
| `PieceBehavior.java`, `SpellParameter.java` | 组件类型、返回类型、参数、属性贡献与执行契约 |
| `PieceRegistry.java` | 稳定 ID 注册/解析；重复注册拒绝 |
| `SpellMetadata.java` | complexity/potency/cost/projection/bandwidth 与溢出 |
| `SpellCompilationException.java`, `SpellRuntimeException.java` | 原失败翻译键，编译失败坐标 |
| `SpellCompiler.java` | 全网格可用性、执行入口、依赖、方向和循环检查 |
| `CompiledSpell.java`, `SpellExecutionContext.java` | 独立执行上下文、结果网格、停止状态和 Debug 输出 |
| `base/BasicSpellPieces.java` | 真实基础组件逻辑注册 |
| `PieceRegistryTest.java`, `SpellMetadataTest.java` | 类型/注册与溢出行为 |
| `SpellCompilerTest.java`, `SpellExecutionTest.java`, `SpellConnectorTest.java` | 校验、顺序、结果、可重用性和重定向 |
| `docs/parity-status.md` | 当前组件逻辑和未完成的游戏接入记录 |

## 任务 1：类型、注册与元数据契约

- [x] 写注册测试，缺类转明确 fail。`_constant_number` 与 `psi:constant_number` 指向同一行为；重复 ID 抛 IllegalArgumentException，未知 ID 不返回假常量。观察红灯后实现。
- [x] 编译文档中的 ID 时，`spellKey` 存在则优先于 `key`，对应原 `SpellPiece.createFromNBT`；解析与存储分离，不能反写文档原标签。规范化后的 ID 作为可用性策略和错误信息的稳定身份。历史类名或第三方额外别名只有有源码/fixture 依据时添加，不猜测注册不存在的行为。
- [x] 定义 `SpellParameter` 的 name、requiredType、canDisable、requiresConstant；`PieceBehavior` 的 kind、evaluationType、parameters、metadata contribution 和 execution 方法；`PieceRegistry.register(String,PieceBehavior)` 与 `resolve(String)`。
- [x] 为后续任务固定最小可扩展接口：`SpellParameter(String name, Class<?> requiredType, boolean canDisable, boolean requiresConstant)`、`canAccept(PieceBehavior)`、`side(PieceDocument)`；`PieceBehavior.Kind` 包含 SELECTOR/OPERATOR/CONSTANT/CONNECTOR/MODIFIER/TRICK/ERROR_HANDLER，TRICK 与 MODIFIER 为执行入口。行为接口为 `kind()`、`evaluationType()`、`parameters()`、`addToMetadata(PieceDocument,SpellMetadata)` 与 `execute(PieceDocument,PieceBehavior.Execution)`。Execution 是只声明 `parameter(String)`、`debug(String)`、`stop()` 的嵌套接口，不提供返回假结果的默认实现；下一任务的真实 SpellExecutionContext 实现它，避免任务 1 对尚不存在的编译器类产生依赖。编译与运行异常类型在本任务定义，以原翻译键为 message；编译异常提供 x()/y()，无位置为 -1/-1。
- [x] 参数 NBT 当前 `_number1` 与历史 `psi.spellparam.number1` 的读取优先级沿用原源码：完整名称优先。规范化只在解析阶段，不改存储原 key。
- [x] 写类型测试：Number 接受 Double；要求 CONSTANT 时拒绝返回 Double 的 OPERATOR；ANY 接受来源实际返回类型。实现类型匹配。
- [x] 写元数据测试：2147483647 再加 1 产生 `psi.spellerror.statoverflow`，不能变负数后被误用于 CAD 校验。实现五项属性；bandwidth 为全网格占用包围框的最大边长。
- [x] 元数据提供五项 getter 与 checked add 方法（例如 `complexity()` / `addComplexity(int)`）；bandwidth 的网格计算可在编译器任务调用 setter，需覆盖空网格与横纵包围框。此阶段不宣称已实现倍率、flags、常量 folding、CAD 校验或错误处理器，它们在完整组件计划继续实现。

```java
SpellMetadata stats = new SpellMetadata();
stats.addComplexity(Integer.MAX_VALUE);
SpellCompilationException error = assertThrows(SpellCompilationException.class,
    () -> stats.addComplexity(1));
assertEquals("psi.spellerror.statoverflow", error.getMessage());
```

- [x] 运行 `gradlew.bat test --tests '*PieceRegistryTest' --tests '*SpellMetadataTest'`；通过后审查并提交。

## 任务 2：当前顺序的编译校验

- [x] 定义 `new SpellCompiler(PieceRegistry)`、`compile(SpellDocument)` 返回 CompiledSpell，失败抛含 x/y 的 SpellCompilationException。
- [x] 提供可注入的可用性策略（默认全部启用/解锁）供真实配置和玩家进度适配器接入；策略接受稳定组件 ID，不引入现代 RegistryAccess/Player 类型。执行上下文实现任务 1 的 Execution 接口，参数从已解析依赖的结果中读取；任意 Number 为 NaN/Infinity 时抛原运行错误。`CompiledSpell.execute(Consumer<String>)` 每次创建独立上下文并按当前 Action 栈顺序执行，为本任务的共享依赖行为测试提供真实输出。
- [x] 写无 Spell、无 Trick、无名称测试，分别期待 `psi.spellerror.nospell/notricks/noname`；名称检查在结构编译之后。
- [x] 写必填 OFF、方向空目标、同组件两个参数同侧、类型不匹配 fixture，分别期待 unsetparam/nullparam/samesideparams/invalidparam 和正确坐标。观察失败后实现。
- [x] 写两个 OPERATOR 互相依赖且从 Trick 可达的 fixture，期待 `psi.spellerror.loop`，不能递归到栈溢出。
- [x] 实现当前算法：全网格可用性校验 → 当前反向扫描规则获取 Trick/Modifier → 创建/复用 Action → 递归参数。共享 Action 移到栈顶，执行从顶弹出。每个组件元数据只计一次。
- [x] 记录源码的兄弟依赖遍历边界：原 HashSet 使用 SpellPiece 的坐标及 canonical toNBT hash。本阶段保持 HashSet 与 Action 栈规则，用固定坐标/原始 NBT 快照的内容 hash；入口及共享链输出精确验证，独立兄弟分支验证依赖先于消费者。完整内容验收仍须核对规范化 ID、参数、组件序列化和扩展标签对兄弟排列的影响，本阶段不宣称所有现代分支排列完全等价。
- [x] 写策略禁止/锁定 fixture，包括未被引用的组件，返回原 disabled_piece/locked_piece 键。未知 ID 明确报 unknown_piece 并保留文档。
- [x] 写两个 Trick 共享依赖的行为测试，通过真实执行输出确认共享组件只执行一次且依赖先于使用者；不只断言内部栈形状。
- [x] 运行 `gradlew.bat test --tests '*SpellCompilerTest'`；审查后提交。

## 任务 3：常量、求和、Debug 的真实执行链

真实 NBT fixture：Debug `(4,4)` `_target=RIGHT(4)`、`_number=OFF(0)`；Sum `(5,4)` `_number1=TOP(1)`、`_number2=RIGHT(4)`、`_number3=OFF(0)`；Number `(5,3)` `constantValue="1.5"`，Number `(6,4)` `constantValue="2.5"`。

- [x] 写执行测试，文档先用真实 SpellDocumentCodec 往返，再编译执行，期待以下独立推导结果。

```java
List<String> messages = new ArrayList<>();
CompiledSpell compiled = new SpellCompiler(BasicSpellPieces.registry()).compile(fixture);
compiled.execute(messages::add);
assertEquals(Collections.singletonList("4.0"), messages);
assertEquals(1, compiled.metadata().complexity());
assertEquals(3, compiled.metadata().bandwidth());
assertEquals(0, compiled.metadata().cost());
assertEquals(0, compiled.metadata().projection());
```

- [x] 实现 `constant_number`：NBT 字符串；空/超过五字符/解析失败返回 0；NaN/Infinity 在取参数时返回运行错误 `psi.spellerror.nan`。
- [x] 非有限值用 `"NaN"` 和 `"1e309"` 两个不超过五字符的字符串覆盖；`"Infinity"` 本身超过五字符，应依照原 evaluate 长度检查得到 0。Number 类型的有限性检查放在参数读取边界，同样覆盖 Any 类型参数消费非有限 Number；不能为测试便利改变常量长度限制。
- [x] 实现 `operator_sum`：必填 number1/number2，可选 number3 缺省 0，返回 Double，complexity=1。
- [x] 实现 `trick_debug`：target 必填、number 可选，元数据贡献为零；保留原 `number.doubleValue()-number.intValue()==0` 的编号格式条件，命中时使用 int 字符串，否则保留 Number 的原字符串，目标用 String.valueOf。验证普通整数、小数、负零及超过 int 范围的 `"1e10"`；带编号输出的格式是 `[编号] 目标`。实际聊天颜色由接下来的适配器处理，common 不导入客户端类型。
- [x] 写复用测试：同一编译结果执行两次各输出一次；第一次结果网格/停止状态不污染第二次；编译后修改原文档不改变已有结果。
- [x] 运行完整 `gradlew.bat test build`，检查底座测试不回归；更新 parity 记录，审查后提交。

## 任务 4：连接器重定向

- [x] 写 connector 直连/双重重定向 fixture，期望与直连相同输出。编译时 walker 先检查重定向组件的必填参数，所以 connector 的 `_target` OFF 报 `psi.spellerror.unsetparam` 并定位到 connector；方向已启用但最终目标为空，或合法 cross_connector 入侧没有对应输出通道时，消费组件报 `psi.spellerror.nullparam`。这一区别来自原版 `SpellGrid.getPieceAtSideWithRedirections` 在 `remapSide` 之前调用 `SpellCompiler.buildRedirect`；不能把无 walker 的运行期查询行为误用于编译测试。
- [x] 写重定向环 fixture，沿 `(piece,incoming side)` 记录访问，重复时抛 loop；不能只按坐标把交叉连接器合法的第二通道判为环。
- [x] 实现 connector 和 cross_connector 的当前 remapSide：普通去 `_target`；交叉当 out1 的 opposite==入侧时走 in1，out2 类似，否则 OFF。交叉 complexity=1，重复经过只统计一次；四个方向仍检查必填和重复侧。
- [x] 写四方向和两通道测试，输出字面量独立推导；重定向不创建会执行的假 Action。
- [x] 运行定向 `SpellConnectorTest` 和完整 `test build`，审查后提交。

## 继续第一阶段

这些交付只证明基础编译/执行模型。下一子计划接入能量、IExtendedEntityProperties、CAD 和 Programmer 的服务端权威消息，再接入 Angelica 下的 GUI/HUD。173 项内容、错误处理器、延迟、循环、预测及世界交互仍按完整清单逐条验收。
