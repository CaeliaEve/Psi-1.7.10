### 规格合规性

- ✅ 符合 Task 1 规格：保留可变字段、zero、方法名称、链式行为、源数学及 equals/hashCode 算法；1.7 类型替代、负数 floor 和现代序列化缺口均按简报实现并记载（src/main/java/vazkii/psi/api/internal/Vector3.java:20、:27、:84、:150、:174、:192、:203、:213；src/main/java/vazkii/psi/api/internal/Quat.java:20、:27、:37）。下列 Important 是计划强制保留的源行为风险，不是实现偏离规格。
- ✅ 改动仅涉及要求的两份生产类、四份新测试/场景及 runtime 的 vector-adapters 路由；没有弱化 diff 中既有断言或增加 CAD/施法功能（src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:59；src/test/java/vazkii/psi/common/legacy/player/VectorMinecraftAdapterTest.java:14）。
- ⚠️ 无法从 diff 核实运行证据的完整快照、真实 assertion RED 和独立目录隔离；报告作出了这些声明，但本审查没有将声明当成已验证事实，控制者应核对相应证据目录（task-1-report.md:25、:29、:33、:43）。
- ⚠️ 未改的依赖锁/strict verification、heap/fork、FML hooks、36 个 CAD JSON 字节及两种原生启动入口不能仅凭任务 diff 证明；major52 也需要 artifact 检查。控制者应在最终 clean/full/artifact 验收确认（task-1-report.md:21、:27、:48）。控制者已独立确认本次 XML 保留旧174项名称和数量、25 suites/191 tests、0 failures/errors/skips；本审查未重复运行全量测试。

### 优点

- ✅ 叉积与 quaternion 旋转先计算全部中间值再写回，避免 receiver 的先写后读污染；rotate 对轴做 copy 后 normalize，保留调用者轴与零轴源结果（src/main/java/vazkii/psi/api/internal/Vector3.java:94、:203；src/main/java/vazkii/psi/api/internal/Quat.java:37）。
- ✅ 数学测试使用真实生产对象及字面结果，覆盖开区间夹取端点、非单位投影、self alias、零 normalize、零旋转轴和直接 quaternion；容差只用于需要舍入容忍的浮点结果（src/test/java/vazkii/psi/api/internal/Vector3Test.java:92、:103、:118、:130、:141；src/test/java/vazkii/psi/api/internal/QuatTest.java:14、:37、:47）。
- ✅ 原生 adapter 场景观察坐标变换、负数 floor 与双向修改后的对象独立性，使用既有真实 player fixture，七种方向均参与实际向量运算（src/test/java/vazkii/psi/common/legacy/player/LegacyVectorAdapterScenarios.java:19、:31、:52、:68）。
- ✅ 为排除“移植时改变源数学/平台替代”的具体风险，完整阅读只读参考 E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/internal/Vector3.java 与 Quat.java，逐式对照；仅排除现代 serialization 与按简报指定替代平台类型，其余算法一致（src/main/java/vazkii/psi/api/internal/Vector3.java:20、:84、:192、:213；src/main/java/vazkii/psi/api/internal/Quat.java:27、:37）。初读工具输出截断了 Vector3 hunk，随后只补读该 hunk；未读取改动源文件本体、重新 git diff 或广泛爬库。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- **计划强制：equals/hashCode 违反 Java 值对象契约。** src/main/java/vazkii/psi/api/internal/Vector3.java:213、:222：逐分量 `==` 令 `(0,0,0)` 与 `(-0.0,0,0)` 相等，但 `Double.hashCode` 令两者 hash 分别为 29791 和 -2147453857；测试明确固定这组矛盾（src/test/java/vazkii/psi/api/internal/Vector3Test.java:178）。实际后果是以其中一个 Vector3 作为 HashMap key 后，使用与之 equals 的另一个向量查找可返回 null，HashSet 也可同时保留这两个“相等”元素。含 NaN 的实例即使 `v.equals(v)` 也为 false，违反自反性。算法与参考源、简报完全一致，因此不应由实现者私自改语义；控制者应明确裁决兼容性例外，并约束当前/后续消费者不得依赖这些边界的哈希值语义，或经批准后同步修改 equals/hashCode 及兼容性测试。

#### 次要（锦上添花）

- **验证输出仍含噪声。** task-1-report.md:65 记录 JDT/formatter 弃用提示以及既有 MixinBootstrap ERROR 与网络异常负例日志；按审查模板这是输出质量发现。报告将其标为既有现象，本 diff 没有改变对应 hooks 或旧断言，故不归因于本任务生产逻辑；控制者应保留并审阅原始日志，后续可明确区分预期异常日志与真正失败，避免靠压制 hooks 获得“干净”结果。

### 评估

**任务质量：** 需要修复（计划强制的 equals/hashCode 风险需控制者裁决；除此以外任务实现通过）。

**理由：** 源数学、旧版 adapter、真实场景测试与范围控制均符合任务要求，未发现移植引入的行为偏差。源算法的哈希契约缺陷具有可触发的容器后果，必须由控制者明确接受兼容性例外或授权修正，不能以“按源保留”自动消除质量发现。
