### 规格合规性

- ✅ 符合任务 3 规格。`src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:24` 只注册 Number/Sum/Debug 三个真实实现，没有生产占位行为；实现留在自有 common/spell/base 包，与既有接口分离，没有现代 Minecraft 仿真层或客户端导入。
- ✅ `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:48` 保留空值、超过五字符与解析失败返回 0D；NaN/1e309 不在常量求值阶段截断。`src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:62` 声明必填 number1/2、可选 number3，`src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:80` 贡献 complexity=1，执行返回 Double。
- ✅ `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:113` 按 number 后 target 的读取顺序，使用 String.valueOf(target) 和原 `doubleValue()-intValue()==0` 条件，保留超出 int 范围及其他 Number 子类型原字符串；Debug 元数据贡献为零（同文件:111）。
- ✅ `src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java:21` 用真实 Codec 往返文档执行基础 fixture，独立断言 4.0、complexity 1、bandwidth 3 和其余属性零；diff 中复用测试直接改变传入文档及第一次上下文的结果/stop 状态，再验证第二次结果。
- ⚠️ 跨任务核实：`docs/parity-status.md:27` 保留 173 个组件及全部当前内容的最终验收；控制者需要继续验证全部行为及游戏接入。`docs/parity-status.md:33` 明确 raw document NBT 与 canonical toNBT hash 的 sibling Action 顺序风险，当前三组件 fixture 不能证明完整排列和可观察行为等价；本次不扩大为分支级审查。
- ⚠️ 跨任务核实：`docs/parity-status.md:14` 描述其他 ID 的存储保留/编译拒绝；本次 diff 未修改 Codec/未知组件编译路径，也未独立重验既有底座全部契约，由控制者结合底座审查验收。

### 优点

- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:24` 每次提供独立注册表，三个私有行为类职责清晰，参数表不可变；126 行实现没有重复框架或无效注册。
- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java:119` 精确保留 Debug 编号原判断。`evidence/task3-09-debug-string-mutation-red.log:51` 与 :54 显示 target.toString/null 及标签 double 强制转换变异均被测试击中，不是只验证 mock 接线。
- `src/test/java/vazkii/psi/common/spell/BasicSpellPiecesTest.java:25` 独立断言真实执行输出；`evidence/task3-13-full-test-build-xml/TEST-vazkii.psi.common.spell.BasicSpellPiecesTest.xml:2` 记录全部 12 个新增行为测试零失败，包括五字符/非有限/格式/复用边界。
- `docs/parity-status.md:29` 明确记录 CAD、预测、延迟、异常处理器、权限、游戏适配与启动验证未完成，未夸大 isolated common 行为的可用性。

### 问题

#### Critical（必须修复）

- 无。

#### Important（应当修复）

- 无。

#### Minor（锦上添花）

- `evidence/task3-13-full-test-build.log:8` 和 :9 仍输出 `indentWithSpaces` 弃用提示，:7 输出 JDT 版本建议；定向日志同样包含这些提示（`evidence/task3-12-directed-final.log:7`）。报告仅提及已有 JDT 建议，没有完整披露日志噪声。属于既有构建配置的清理/报告完整性事项，不是本次行为缺陷；控制者可在后续构建维护任务确认出处，按原锁定构建约束处理，并补充准确的证据说明。

### 聚焦检查及验证证据

- 风险：常量允许非有限值是否使 Any 绕过有限性检查。仅检查未修改的 `src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java:21`；:25 对所有参数的 Number 值统一验证 Double.isNaN/isInfinite，:28 抛出 psi.spellerror.nan。与新增 Any/Sum 真实消费测试一致，未发现绕过。
- 风险：fixture 的方向/参数是否只是测试 helper 假映射。仅检查未修改的 `src/test/java/vazkii/psi/common/spell/SpellFixtures.java:34`；helper 直接创建真实 NBTTagCompound 的 key/params 整数方向，新增测试再调用真实 Codec，未替换 Codec 或编译执行路径。
- `evidence/task3-01-missing-red.log:51` 至 :55 记录反射缺类产生明确 AssertionFailedError，满足首个红灯形式；`evidence/task3-09-debug-string-mutation-red.log:57` 记录两个语义变异失败。
- `evidence/task3-12-directed-final.log:64` 定向验证/Spotless 成功；`evidence/task3-13-full-test-build.log:77`、:80、:84 记录 Checkstyle 和 test/build 成功；对应 exit 文件为 0。
- 只读解析已有全套 XML：8 个 suite、84 个 tests、failures/errors/skipped 均为 0；与 `evidence/task3-14-inspection.json:3` 一致。`evidence/task3-14-inspection.json:80` 至 :83 记录四个新增 runtime base 类 major version=52。没有重跑定向或全套测试，没有操作 Git；唯一写入是本报告。

### 评估

**任务质量：通过。**

**理由：** 三种行为按源语义实现，边界与真实 Codec 执行链有独立预期和变异红灯，现有绿灯/构建证据吻合。日志噪声为 Minor；完整内容 hash 排序和游戏功能继续作为明确的跨任务验收项，不据此阻断任务 3。

**计数：** Critical 0，Important 0，Minor 1；跨任务核实项 3（完整内容/游戏接入、hash 顺序、既有未知 ID 底座契约）。
