### 规格合规性

- ✅ **任务 4 符合规格。** 本次新增的真实组件仅为 connector/cross_connector，注册表合计五项；重定向接口位于自有 common/spell，具体行为留在 base 内部类，没有现代 Minecraft 仿真层或执行占位组件。证据：src/main/java/vazkii/psi/common/spell/PieceRedirector.java:6；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:25；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:35。
- ✅ walker 首次抵达时检查全部必填及重复侧，然后才 remap；OFF 必填定位连接器，空/越界/不匹配通道定位消费组件。普通 target 与 cross 的 from1/to1/from2/to2、opposite 方向及 complexity=1 正确。证据：src/main/java/vazkii/psi/common/spell/SpellCompiler.java:121；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:128；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:133；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:52；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:67；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:94；src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:98。
- ✅ 每次 lookup 的访问集按 Action 和 incoming Side 记录，合法第二通道可重访，同一对重复抛无坐标 loop；compile-local redirections 集跨入口和参数去重 metadata。证据：src/main/java/vazkii/psi/common/spell/SpellCompiler.java:68；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:115；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:118；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:121；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:107；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:136；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:158；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:171。
- ✅ 最终目标才接受类型检查并写入参数依赖；HashSet 依赖与共享 Action remove/append/revisit 规则保持，连接器没有加入执行栈。证据：src/main/java/vazkii/psi/common/spell/SpellCompiler.java:83；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:90；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:96；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:97；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:23；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:136；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:252。

### 优点

- 接口仅增加 remapSide，校验侧逻辑由普通依赖与连接器共用，查询、校验、执行职责清楚。证据：src/main/java/vazkii/psi/common/spell/PieceRedirector.java:8；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:93；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:125；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:133。
- 16 个新增测试经过真实 NBT codec 往返，输出字面量独立指定；覆盖四方向、两通道、真实 Sum、坐标错误、全部四个 OFF 和六对重复侧、全名优先、跨入口/参数去重及真实执行输出，不靠执行 mock。证据：src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:40；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:59；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:107；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:197；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:209；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:223；src/test/java/vazkii/psi/common/spell/SpellConnectorTest.java:282。

### 问题

#### Critical（必须修复）

- 无。

#### Important（应当修复）

- 无。

#### Minor（锦上添花）

- **1 项继承的工具维护提示，非本次代码缺陷。** evidence/task4-18-full-test-build-final.log:7、:8、:9 仍有 indentWithSpaces 弃用及 Eclipse JDT 4.19.0 → 4.19 建议；最终输出不能称为无告警。可在独立构建维护任务中评估并验证，不应为本任务改动现有锁定依赖。

### 跨任务核实项

- ⚠️ 全局最终验收仍为 173 个组件及全部当前内容；本任务只证明五个真实行为。其他 ID 的存储保留及全网格未知 ID 失败沿用前置任务，未扩大审查其未修改实现；控制者应保留前置任务验收与最终全内容清单。证据：docs/parity-status.md:15；docs/parity-status.md:43；src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java:137。
- ⚠️ raw NBT Action hash 与原版 canonical toNBT hash 的兄弟执行排列差异，是继承的最终验收项，本次未改变 hash 或排序方法。需以全量真实行为、别名/扩展标签和可观察执行顺序验证，不可由本次测试通过推导完整顺序等价。证据：docs/parity-status.md:49；src/main/java/vazkii/psi/common/spell/CompiledSpell.java:63；src/main/java/vazkii/psi/common/spell/SpellCompiler.java:90。
- ⚠️ 世界/CAD/客户端、能量、预测、延迟、异常处理器、权限和解锁适配器，以及客户端/专用服务器运行验收仍未覆盖，文档明确保留。证据：docs/parity-status.md:43；docs/parity-status.md:47；evidence/controller-task-4-inspection.json:97。

### 聚焦检查与验证证据

- 为核实 walker 顺序和 metadata 重访风险，仅对照来源的对应方法：E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellGrid.java:224、:229、:230 与 E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/SpellCompiler.java:179；当前实现遵循其顺序和首次去重。opposite 映射对照来源 PieceCrossConnector.java:65，普通 target 对照 PieceConnector.java:63。
- 为核实重定向后的执行依赖及 Action 身份风险，仅额外读取未修改的 CompiledSpell 与 SpellExecutionContext：src/main/java/vazkii/psi/common/spell/CompiledSpell.java:31 只遍历 actions，:49 的 Action 未覆盖 equals；src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:20 从编译后的 parameters 读取最终目标结果，没有按原始邻格重查。
- 只读证据确认实际 TDD RED 为 16/16 失败、GREEN 为 16/16 通过，exit 分别 1/0：evidence/task4-03-behavior-red-xml/TEST-vazkii.psi.common.spell.SpellConnectorTest.xml:2；evidence/task4-04-behavior-green-xml/TEST-vazkii.psi.common.spell.SpellConnectorTest.xml:2；对应 .exit:1。
- 最终 offline 构建日志 :test 实际执行、BUILD SUCCESSFUL、exit 0；控制者 fresh inspector 记录 100 tests、零失败/错误/跳过，新增接口及两个连接器产物 major 52。证据：evidence/task4-18-full-test-build-final.log:54、:84；evidence/task4-18-full-test-build-final.exit:1；evidence/controller-task-4-inspection.json:3、:75、:87、:89。依赖缓存恢复及 common 隔离由控制者既有验证负责，本审查没有重复运行测试、构建或 Git 命令。

### 评估

- **规格合规性：通过。** 本任务需求均在 diff 和具体测试中落实；跨任务完整移植验收仍独立保留。
- **代码质量：通过。** 未发现本次引入的正确性或可维护性阻断；Critical 0 / Important 0 / Minor 1（继承工具提示）。
- **理由：** 重定向保持现有执行调度语义，验证顺序、入侧环检测、去重范围和最终依赖均有直接实现及针对性行为断言。
