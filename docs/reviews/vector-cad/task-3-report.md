# Task 3：18 个源向量算子与真实范围文档

状态：DONE（实现者任务已提交；控制者独立 clean/full/artifact 与整体审查仍待执行）。

- 工程：`E:/codex/Psi-1.7.10`；分支：`port/legacy-foundation`。
- Dispatch BASE：`afa4b256cb0b9d12444e8b6d5a3c5237ed392dbe`。
- 需求：本 workspace 的 `task-3-brief.md`；未读取整个计划。
- 已完整读取 TDD 技能、其相对路径 `test-driven-development/writing-good-tests.md`、完成前验证技能。
- 初次把 writing-good-tests 作为 skills 根文件读取时路径不存在；随即按技能相对路径读取完整文件，之后才写测试。
- 已读取只读 Xplat 参考的全部十八算子，PieceOperator、SpellParam、ParamVector/ParamNumber、getParamValue、LibPieceNames/ModSpellPieces 对应声明。另核对 Absolute 使用的 SpellHelpers.getVector3/checkPos。
- 未修改参考工程、Task1 数学算法、Task2 CAD/runtime、控制者账本或 audit 工具。

## 参数裁决

原 brief 例子把 Signum 参数写成 vector；当前权威源使用 `GENERIC_NAME_TARGET`。
已请求控制者裁决并获得明确确认：Signum 用 target，Absolute 用 vector，Planar 用 vector1。
控制者以文档提交 `90cb389` 修正 brief/计划；本任务 dispatch BASE 不变。
不是为了迎合现有实现而修改源行为或测试。

## 实现文件与范围

- `src/main/java/vazkii/psi/common/spell/base/VectorSpellPieces.java`：18 个纯行为注册，immutable 参数列表，共享 OPERATOR/复杂度 1 契约，copy/new 向量输出。
- `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`：保留原五项注册并调用 VectorSpellPieces.register。
- `src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java`：新增实际除法使用的 DIVIDE_BY_ZERO key。
- `src/test/java/vazkii/psi/common/spell/VectorSpellPiecesTest.java`：11 项真实 codec→default registry→compiler→execute 测试。
- `README.md`：纠正 CAD 未实现的过期简介；说明已经测试的 CAD/能量基础、23/173 孤立行为与尚不可玩边界。
- `docs/vector-cad-validation.md`、`docs/progress.md`、`docs/parity-status.md`：实际行为、前序审查、运行证据与后续验收边界。

无编译器架构改变，无新执行上下文接口，无测试专用生产向量常量。全部输入来自真实 Number/constructor/Sum/connector 图。
原有 193 测试源码、名称、数量与断言未改。没有改平台、build、锁、strict verification、heap/fork 或 36 个 CAD JSON。
未扩展子弹、世界施法、GUI、游戏解锁/注册或 Angelica 渲染功能；没有 push/merge/release。

## 十八源类→稳定 ID 与参数映射

参考路径前缀：`E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/operator/vector/`。
下列源文件名均以 `PieceOperator` 开头、`.java` 结尾；ID 均以 `psi:` 开头。
所有参数名完整前缀为 `psi.spellparam.`；V=Vector3，N=Number，?=可以 OFF，其余必需。
所有参数 `requiresConstant=false`；十八项全部 `Kind.OPERATOR`、complexity=1、potency/cost/projection=0，带宽由完整占用网格计算。

| 源后缀 | ID | 参数（声明顺序） | evaluationType | 字面执行结果 |
| --- | --- | --- | --- | --- |
| VectorConstruct | operator_vector_construct | x:N?, y:N?, z:N? | Vector3 | 2,-3,6→(2,-3,6)；OFF→fresh zero |
| VectorSum | operator_vector_sum | vector1:V, vector2:V, vector3:V? | Vector3 | a+b=(1,1,8)，+c=(2,2,9) |
| VectorSubtract | operator_vector_subtract | vector1:V, vector2:V, vector3:V? | Vector3 | a-b=(3,-7,4)，-c=(2,-8,3) |
| VectorMultiply | operator_vector_multiply | vector1:V, number2:N | Vector3 | a*2=(4,-6,12) |
| VectorDivide | operator_vector_divide | vector1:V, number2:N | Vector3 | a/2=(1,-1.5,3)，±0→dividebyzero |
| VectorCrossProduct | operator_vector_cross_product | vector1:V, vector2:V | Vector3 | a×b=(-30,-10,5) |
| VectorNormalize | operator_vector_normalize | target:V | Vector3 | (3,4,0)→(.6,.8,0)，zero→zero |
| VectorNegate | operator_vector_negate | target:V | Vector3 | a→(-2,3,-6) |
| VectorMagnitude | operator_vector_magnitude | target:V | Double | a→7D |
| VectorExtractX | operator_vector_extract_x | target:V | Double | a→2D |
| VectorExtractY | operator_vector_extract_y | target:V | Double | a→-3D |
| VectorExtractZ | operator_vector_extract_z | target:V | Double | a→6D |
| VectorProject | operator_vector_project | vector1:V, vector2:V | Vector3 | a onto (0,2,0)→(0,-3,0)，zero-axis→zero |
| VectorDotProduct | operator_vector_dot_product | vector1:V, vector2:V | Double | a·b→-2D |
| VectorRotate | operator_vector_rotate | vector:V, axis:V, angle:N | Vector3 | (1,0,0),axis(0,0,2),π/2→(0,1,0) within 1e-12 |
| VectorAbsolute | operator_vector_absolute | vector:V | Vector3 | a→(2,3,6) |
| VectorSignum | operator_vector_extract_sign | target:V | Vector3 | a→(1,-1,1) |
| PlanarNormalVector | operator_planar_normal_vector | vector1:V | Vector3 | a→(6,2,-3)，坐标循环 |

其中 a=(2,-3,6)，b=(-1,4,2)，c=(1,1,1)，均为字面夹具。
真实 Number 保留源五字符限制，因此 π/2 测试由十个五字符内的 Number 通过五个真实 Sum 构成：
`1.57 + 7e-4 + 9e-5 + 6e-6 + 3e-7 + 2e-8 + 6e-9 + 7e-10 + 9e-11 + 4e-12`。
测试先确认其距 π/2 小于 1e-12，再断言旋转结果 (0,1,0)；没有增加精确角度专用生产常量。
全十八项表的 rotate 另用真实 Number `1.57`，字面期望 `(0.0007963267107332633,0.9999996829318346,0)`。

## 测试具体契约

- construct→Debug 使用 brief 原始坐标和方向：输出 `Vector[2, -3, 6]`，complexity=1，bandwidth=3。
- 全十八项表对真实 compiled 结果做 Vector3/Double 类型和字面坐标/数值断言；复杂度包含实际输入构造器，带宽分别为 3/5/6 的字面值，其他 stat 为零。
- 逐项检查每个参数的完整名、类型、canDisable、requiresConstant，并以反类型真实图触发 invalidparam、启用空输入触发 nullparam、必需 OFF 触发 unsetparam。
- construct 各轴 OFF 为零，全部 OFF 产生 fresh zero；sum/subtract 的第三向量 OFF 仍执行前两项、启用则实际参与算术。
- 每种向量变换保留所有输入和旋转轴。先改结果、再查输入；再次执行得到独立结果/输入，改第一次输入也不污染第二次。检查全局 mutable zero 未被污染。
- 全十八种 ID 的 `_operator_*` alias 和完整参数名实际执行；普通网格使用缩写 `_target` 等，覆盖两种参数存储名。
- ±0 divisor 均为 `psi.spellerror.dividebyzero`。
- Number 的 NaN/overflow infinity 在构造器与 scalar/angle 参数消费时报既有 `psi.spellerror.nan`。
- 真实 finite `1e308 * 2` 得到 Vector infinity；真实叉积得到 Vector NaN。仍能消费其 finite 坐标；extract 非有限坐标或 magnitude 产生的 Number 被 Debug 消费时才报 nan。
- 未引入全局 finite-vector sanitize；Vector.toString 对非有限坐标的源 NumberFormatException 行为未修改。
- Vector3/Quat 的源 signed-zero/NaN equals/hash 和 mutable zero 兼容边界保留，不以向量作 hash key。

## 证据约定与首批 runner 失误

每次调用唯一 `evidence/task-3/<name>-<timestamp>/`，保存 BASE、command/env、exit、完整 output、runner、全部当次修改 src/config/build 源快照；测试另存当次 XML。
runner 在每次执行前校验绝对目录再清除旧 build/test-results/test；因此没有借用旧 XML。
未改文件由 dispatch BASE 提供，没有复制整个工程或旧 archive。

统一 JAVA_HOME=`E:/codex/.tools/java/jdk-25.0.2`；
JAVA_TOOL_OPTIONS=`-Xms8m -Xmx64m -XX:+UseSerialGC`。
精确 PATH、cwd、命令见每次 command-environment.txt。
测试原设置 maxParallelForks=1、forkEvery=1、min/max heap=16m/128m。

六项 mutation 首批调用通过 native `pwsh -File` 传数组时，被当成一个带逗号/引号的 Gradle task 字符串。
这六次只发生 task selection failure、没有 XML，**不计保护性变异证据**；每次源均由 finally 恢复，原始记录完整保留。
修正为直接脚本数组调用后，六个 `*-assertion-*` run 分别检查 XML 必须为 1 个 assertion failure / 0 errors 才接受；不以退出非零本身作为成功依据。

## 逐次实际运行

（下文由最终检查追加每次命令、退出码、XML 和原输出关键行；全部原始输出在对应目录。）

## 自审与最终状态

实现者完整 build、旧测试逐名对照、源范围和平台边界检查、提交记录在后续追加。
控制者独立 clean/full、artifact 和整体审查仍待执行；本任务不提前宣称阶段最终验收。


## 实际逐次运行清单（时间顺序，含无效调用）

### red-20261030-171732-128

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=11, failures=11, errors=0, skipped=0
allVectorTransformsPreserveInputsAndSeparateRepeatedResultObjects(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
codecConstructFeedsRealDebugWithLiteralVectorOutput(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
zeroNormalizeAndZeroProjectionAxisReturnIndependentZeroVectors(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
rotationUsesRadiansAndNonUnitAxisWithoutMutatingEitherInput(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
bothSignedZeroDivisorsRaiseTheSourceRuntimeError(): org.opentest4j.AssertionFailedError: Unexpected exception type thrown, expected: <vazkii.psi.common.spell.SpellRuntimeException> but was: <org.opentest4j.AssertionFailedError>
legacyPieceAndParameterAliasesExecuteAllEighteenBehaviors(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
overflowingVectorCoordinatesRemainVectorsUntilNumericResultIsConsumed(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
realNumberNonfiniteInputsAreRejectedWhenConstructAndScalarOperatorsConsumeThem(): org.opentest4j.AssertionFailedError: Unexpected exception type thrown, expected: <vazkii.psi.common.spell.SpellRuntimeException> but was: <org.opentest4j.AssertionFailedError>
allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
everyDeclaredParameterEnforcesRealCompilerTypeRequiredAndEmptyInputRules(): org.opentest4j.AssertionFailedError: psi:operator_vector_construct ==> expected: not <null>
optionalOffDefaultsConstructAxesAndThirdVectorsWhileEnabledInputsRemainRequired(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
11 tests completed, 11 failed
BUILD FAILED in 47s
14 actionable tasks: 3 executed, 11 up-to-date
```

### green-20261030-172051-999

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest --rerun --offline --no-daemon --max-workers=1
exit=0
XML: suites=1, tests=11, failures=0, errors=0, skipped=0
BUILD SUCCESSFUL in 53s
14 actionable tasks: 6 executed, 8 up-to-date
```

### mutation-no-registration-20261030-172255-080

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 20s
```

### mutation-mutates-input-20261030-172316-484

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 2s
```

### mutation-reversed-cross-20261030-172319-404

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 917ms
```

### mutation-degrees-20261030-172321-046

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 930ms
```

### mutation-omits-third-vector-20261030-172323-316

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 982ms
```

### mutation-missing-zero-guard-20261030-172325-054

```text
command=./gradlew.bat test,"--tests","*VectorSpellPiecesTest.$($mutation.Test)",--rerun,--offline,--no-daemon,--max-workers=1
exit=1
XML: none (not a passing/failing behavior test record)
Build script update from 2.0.27 to 2.0.34 available! Run ./gradlew updateBuildScript
Task 'test,--tests,*VectorSpellPiecesTest.$($mutation.Test),--rerun,--offline,--no-daemon,--max-workers=1' not found in root project 'Psi'.
BUILD FAILED in 864ms
```

### mutation-no-registration-assertion-20261030-172402-017

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.codecConstructFeedsRealDebugWithLiteralVectorOutput --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
codecConstructFeedsRealDebugWithLiteralVectorOutput(): org.opentest4j.AssertionFailedError: real graph must compile ==> Unexpected exception thrown: vazkii.psi.common.spell.SpellCompilationException: psi.spellerror.unknown_piece
1 test completed, 1 failed
BUILD FAILED in 53s
14 actionable tasks: 4 executed, 10 up-to-date
```

### mutation-mutates-input-assertion-20261030-172456-315

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.allVectorTransformsPreserveInputsAndSeparateRepeatedResultObjects --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
allVectorTransformsPreserveInputsAndSeparateRepeatedResultObjects(): org.opentest4j.AssertionFailedError: y ==> expected: <-3.0> but was: <2.0>
1 test completed, 1 failed
BUILD FAILED in 52s
14 actionable tasks: 4 executed, 10 up-to-date
```

### mutation-reversed-cross-assertion-20261030-172549-367

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata(): org.opentest4j.AssertionFailedError: x ==> expected: <-30.0> but was: <30.0>
1 test completed, 1 failed
BUILD FAILED in 55s
14 actionable tasks: 4 executed, 10 up-to-date
```

### mutation-degrees-assertion-20261030-172645-645

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.rotationUsesRadiansAndNonUnitAxisWithoutMutatingEitherInput --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
rotationUsesRadiansAndNonUnitAxisWithoutMutatingEitherInput(): org.opentest4j.AssertionFailedError: x ==> expected: <0.0> but was: <0.999624216859482>
1 test completed, 1 failed
BUILD FAILED in 50s
14 actionable tasks: 4 executed, 10 up-to-date
```

### mutation-omits-third-vector-assertion-20261030-172736-688

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
allSourceOperatorsExecuteLiteralGraphsWithSourceTypesAndMetadata(): org.opentest4j.AssertionFailedError: x ==> expected: <2.0> but was: <1.0>
1 test completed, 1 failed
BUILD FAILED in 1m
14 actionable tasks: 4 executed, 10 up-to-date
```

### mutation-missing-zero-guard-assertion-20261030-172837-612

```text
command=./gradlew.bat test --tests *VectorSpellPiecesTest.bothSignedZeroDivisorsRaiseTheSourceRuntimeError --rerun --offline --no-daemon --max-workers=1
exit=1
XML: suites=1, tests=1, failures=1, errors=0, skipped=0
bothSignedZeroDivisorsRaiseTheSourceRuntimeError(): org.opentest4j.AssertionFailedError: Unexpected exception type thrown, expected: <vazkii.psi.common.spell.SpellRuntimeException> but was: <java.lang.NumberFormatException>
1 test completed, 1 failed
BUILD FAILED in 58s
14 actionable tasks: 4 executed, 10 up-to-date
```

### format-20261030-173051-918

```text
command=./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
exit=0
XML: none (not a passing/failing behavior test record)
BUILD SUCCESSFUL in 7s
8 actionable tasks: 2 executed, 6 up-to-date
```

### full-test-build-20261030-173112-360

```text
command=./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
exit=0
XML: suites=27, tests=204, failures=0, errors=0, skipped=0
BUILD SUCCESSFUL in 1m 40s
30 actionable tasks: 13 executed, 17 up-to-date
```

## 最终自审、提交与疑虑

- 提交：`caccade75dab0fda83d7b891601215c5480e0b0b`，`feat: execute source vector operators in legacy spell graphs`。
- 严格只提交上述 8 个 src/README/指定 docs 文件；报告、runner、自审脚本和原始证据保留本地 workspace。
- `spotlessApply` exit0 后仅运行一次完整 `test --rerun build`；完整 XML=27 suites/204 tests，failures/errors/skipped 均0。Spotless、Checkstyle、reobfJar、assemble/check/build 全通过。
- 对照 Task2 当次 193 XML 的 classname/name，193 个全部保留（missing=0），新增仅 VectorSpellPiecesTest 的11个名称。原193测试源码没有修改。
- `full-test-build-20261030-173112-360/self-review-task-3.ps1` 和 `self-review-output.txt` 保存实际验证命令和输出。检查4个源快照与当前工作文件 SHA256完全相同、protected build/platform/锁/verification/resources/math diff为空。
- 78个 downgraded runtime base class 全major52；common/API/entry字节常量池无直接 net/minecraft/client、LWJGL、GLSM/GLStateManager符号。新 VectorSpellPieces 与其Operator均major52。
- git diff --check 和 git diff --cached --check 均exit0；git commit exit0。
- 提交后逐个使用 `git hash-object --path=<relative> <full-run-snapshot>` 与 `git rev-parse HEAD:<relative>` 比较，4个源全部一致：SpellRuntimeException=a9d435ed9d8aa78d2024ea7155f79fbf831a9301；BasicSpellPieces=a71fecce3a64267096a6c181e54e25e8c3ec842d；VectorSpellPieces=cd41cbff8615b25abdd27ed06d01eb16b7c798a3；VectorSpellPiecesTest=8e4a850de12301e52c682be8e881857b9c8c8a86。
- full 的 documentation-snapshot/ 保存最终 README/三份 docs；本任务保留23/173为孤立行为，36/38、3/16不变，并明确前两任务review与本任务实现验证不等于阶段最终验收。
- full 测试产生唯一 `.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class`，SHA256=`2690FAE2CD5FF58BAFBC53AFE4D0FC793F01F90A216E836C715C7DF7018476BD`。曾在提交前 Move-Item 到full/native-transform-dump，未删除/复制；收到控制者要求保留root后已原路径移回，供其绝对路径清单归档。最终git status只有这一个已知生成目录；源码/docs已提交且无剩余改动。
- 已知输出：既有JDT版本缩写建议、Spotless indentWithSpaces弃用提示、所需JAVA_TOOL_OPTIONS提示；原生负例/Mixin日志没有被抑制。无新增实现疑虑。
- 数学mutable-zero及signed-zero/NaN equals/hash兼容边界、非有限Vector格式化异常保持源行为，不在本任务修复。
- 控制者独立 clean/full/artifact、独立规格/质量与整体审查仍待执行；没有进行游戏/client/server/multiplayer/Angelica渲染验收，不宣称完整Psi110移植完成。
