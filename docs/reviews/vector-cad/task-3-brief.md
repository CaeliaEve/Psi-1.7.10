## 全局约束

- 实际工程 E:/codex/Psi-1.7.10，分支 port/legacy-foundation，阶段基线 1131a406987aa13743c43546a8f9d6e56d572ee8；参考 E:/codex/Psi-master 与 E:/codex/ae2/GTNH/Angelica-master 只读。
- 用户批准路线 A、完整移植全部 Psi110 内容、Angelica 必需；本阶段结束不能声称完整移植完成。
- 保留已有174个测试的名称和数量、两种真实 Mixin 启动顺序和所有原生伤害/网络断言，不通过削弱旧断言解决新代码失败。
- 平台/依赖锁/strict verification 不变；所有新基础 Psi 类 major52，common/API/entry 无直接 client/LWJGL/GLSM 符号。
- 保留 maxParallelForks=1、forkEvery=1、16m/128m 测试 heap；不删除原生 FML streams/Log4j hooks，不扩大 heap。
- 保留36个 CAD JSON 的原始字节；不改参考源、不推送/合并/发布，不删除旧计划工作区。
- 每个任务先有真实 assertion RED，编译失败/缺类不能冒充行为 RED。每次运行独立目录，保存 command/env/exit/output/XML，以及当次修改的全部源/config/build快照和 dispatch BASE。未改文件由 BASE 提供，不重复复制整个工程。
- 纯数学/编译测试使用真实生产类和字面期望；原生 CAD/tick 测试复用当前 release8 Forge fixture，不以 mock transport/伪 Tick 方法替代原生入口。
- 一次只分派一个实现者，每任务独立规格/质量审查，全部任务后整体审查。控制者执行独立 clean/full/artifact 验收。
- 尽量只跑当前改动的聚焦测试；每任务提交前一次完整 test/build。新运行不得混入旧 XML 冒充该次证据。
- 不增加未实现的子弹、世界施法、护甲事件、GUI/渲染功能。CAD component/message 覆盖保持36/38、3/16。

## 验证环境

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
```

本计划 workspace：`.superpowers/sdd/2026-10-28-psi-legacy-vector-cad`。每任务报告 `task-N-report.md`，证据 `evidence/task-N/<unique-run>/`。实现者报告回传 DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED、提交、测试一句话及疑虑。

## 任务 3：18 个纯向量术式接入默认编译执行

**创建：** src/main/java/vazkii/psi/common/spell/base/VectorSpellPieces.java；src/test/java/vazkii/psi/common/spell/VectorSpellPiecesTest.java。
**修改：** BasicSpellPieces.registry；SpellRuntimeException 增加实际使用的 DIVIDE_BY_ZERO key。仅必要时拆分聚焦 operator 类，不改编译器架构。
**依赖：** Task1 Vector3/Quat 的源数学行为。Task2 不新增执行器上下文接口。

完整阅读参考 `common/spell/operator/vector/` 下列18类，以及 api/spell/piece/PieceOperator、api/spell/SpellPiece.getParamValue、SpellParam、LibPieceNames、ModSpellPieces 的对应声明。每个参数名、必需/可禁用、类型和复杂度都取这些源；不得根据文件名猜测。例如 magnitude/extract/signum 的参数是target，absolute是vector，planar-normal是vector1，rotate是vector/axis/angle，subtract与sum都有可选vector3。

| 源 class 后缀（PieceOperator 前缀） | 稳定 ID（psi:前缀） | 字面行为例子 |
| --- | --- | --- |
| VectorConstruct | operator_vector_construct | x2,y-3,z6→(2,-3,6)；所有方向OFF→新零向量 |
| VectorSum | operator_vector_sum | a(2,-3,6)+b(-1,4,2)→(1,1,8)；可选c(1,1,1)→(2,2,9) |
| VectorSubtract | operator_vector_subtract | a-b→(3,-7,4)；可选c→(2,-8,3) |
| VectorMultiply | operator_vector_multiply | a*2→(4,-6,12) |
| VectorDivide | operator_vector_divide | a/2→(1,-1.5,3)；±0→dividebyzero |
| VectorCrossProduct | operator_vector_cross_product | a×b→(-30,-10,5) |
| VectorNormalize | operator_vector_normalize | (3,4,0)→(.6,.8,0)，zero→zero |
| VectorNegate | operator_vector_negate | a→(-2,3,-6) |
| VectorMagnitude | operator_vector_magnitude | a→Double7 |
| VectorExtractX | operator_vector_extract_x | a→Double2 |
| VectorExtractY | operator_vector_extract_y | a→Double-3 |
| VectorExtractZ | operator_vector_extract_z | a→Double6 |
| VectorProject | operator_vector_project | a onto(0,2,0)→(0,-3,0)，zero-axis→zero |
| VectorDotProduct | operator_vector_dot_product | a·b→Double-2 |
| VectorRotate | operator_vector_rotate | (1,0,0),axis(0,0,2),angleπ/2→(0,1,0) |
| VectorAbsolute | operator_vector_absolute | a→(2,3,6) |
| VectorSignum | operator_vector_extract_sign | a→(1,-1,1) |
| PlanarNormalVector | operator_planar_normal_vector | a→(6,2,-3)，是坐标循环，不是几何平面叉积 |

18个均 Kind.OPERATOR、complexity1（源 PieceOperator 默认）；evaluationType 按返回值 Vector3/Double。每种变换不得修改输入，源该批使用copy/new；无需替min/max修source global-zero行为，因为这两个不在本任务注册范围。

- [ ] **1. 先写完整 codec→compiler→execute 行为测试。** 默认registry开始只有5种，缺失真实行为须造成 assertion RED；可先检查实际grid产生预期向量/Debug输出，不以注册count常量或源码字符串代替执行。

```java
// 通过真实 SpellDocumentCodec round-trip 后编译，Debug消费实际构造器结果。
spell.put(4, 4, piece("trick_debug", "_target", 4));
spell.put(5, 4, piece("operator_vector_construct", "_x", 1, "_y", 4, "_z", 2));
spell.put(5, 3, number("2"));
spell.put(6, 4, number("-3"));
spell.put(5, 5, number("6"));
assertEquals(Collections.singletonList("Vector[2, -3, 6]"), output(compileBasic(spell)));
```

按上述18个字面例子建立codec-round-tripped网格，不用mock Execution直接返回预置结果替代编译；必要测试用 source构造器/Number生成inputs，不新增生产测试专用 constant_vector。测试逐组件的参数声明与实际类型错误、缺少必需/启用的可选空输入错误、可选OFF默认、metadata复杂度/带宽、重复执行及结果/输入别名隔离。

- [ ] **2. 先保存 RED，再最小实现默认注册与行为。**

```java
// BasicSpellPieces.registry() existing five registrations stay.
VectorSpellPieces.register(registry);
```

```java
// Representative operator execute; actual parameter names/types come from each source.
Vector3 first = (Vector3) execution.parameter("psi.spellparam.vector1");
Vector3 second = (Vector3) execution.parameter("psi.spellparam.vector2");
return first.copy().crossProduct(second);
```

不要为向量添加全局 finite 检查。现代 SpellPiece.getParamValue 只检查 Number NaN/Infinity，现有 SpellExecutionContext.parameter 已实现；Vector3可包含非有限值，numeric extract/magnitude被下游消费时仍走现有Number错误。测试NaN/Infinity保留这一真实边界，不“改进”为不相同的语义。除零 message为 `psi.spellerror.dividebyzero`。

- [ ] **3. GREEN及保护性变异。** 对新默认registry的真实编译测试，去掉register、返回输入本身再mutate、颠倒叉积、角度错用度数、遗漏optional3、漏除零判断必须至少有对应断言失败；不要求每次全套跑。

```powershell
./gradlew.bat test --tests '*VectorSpellPiecesTest' --rerun --offline --no-daemon --max-workers=1
```

- [ ] **4. 自审、完整 build、文档和提交。** 若原有test真的断言旧registry总数，只为已批准的默认registry增长更新那一条预期，保留原测试名称/数量及真实旧行为断言。报告所有18个源→ID映射、参数/类型/metadata覆盖、非有限与别名边界、实际compiled结果。更新docs/vector-cad-validation.md、progress.md、parity-status.md，将23/173写为孤立行为，不冒充游戏中可编辑/解锁/施法。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src docs/vector-cad-validation.md docs/progress.md docs/parity-status.md
git commit -m 'feat: execute source vector operators in legacy spell graphs'
```

## 控制者最终验收

- [ ] 每个任务独立规格/质量审查，处理Critical/Important；记下Minor供整体审查裁定。
- [ ] 单独 spotlessApply clean，确认产物目录消失，再test --rerun build；逐名保留174旧tests，新增测试全部执行。
- [ ] 实JAR基础major52、common隔离、36CAD资源原字节、参考源哈希与生产HEAD同一性；不改依赖图/校验。
- [ ] 整体审查全部阶段diff与CAD/tick/数学/编译边界；不重复全量测试，除非新发现确需验证。
- [ ] 归档本阶段原始文本记录与SHA256 manifest并核对staged/HEAD Git blobs；保留唯一二进制证据，不删除旧workspace。
- [ ] 记录最终artifact hash、已完成能力、23/173等实际覆盖和游戏/Angelica未验收范围；保持分支，不push/merge/release。

## 前序数学兼容性边界
Vector3/Quat已按源算法实现（3110455，9e653b1文档补充）。Vector3 mutable，zero mutable；signed-zero/NaN equals/hash保持源行为，禁止以向量作hash key或依赖其哈希值语义。术式按copy/new消费，不能污染输入或全局zero。不要修改Task1算法或其既有17测试。


## 文档同步补充
README.md 当前仍声称 CAD 未实现，已与前序验收事实不符；本任务在更新三份指定文档时一并同步简介，只描述实际已验收的 CAD/能量基础与本任务23个孤立术式行为，并保持尚不可玩、GUI/世界施法/Angelica渲染仍未验收的边界。此补充仅纠正文档，不扩充生产实现范围。
