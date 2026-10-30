# Task 1：源向量与四元数移植报告

状态：DONE_WITH_CONCERNS（本任务实现与验证完成；保留参考源既有数学边界及警告，见末节）。

工作目录：E:/codex/Psi-1.7.10，分支 port/legacy-foundation。
Dispatch BASE：2e4026f4680431e6dd26081d60068ff5f29f3247。
需求：同目录 task-1-brief.md。已完整阅读指定 test-driven-development/SKILL.md、writing-good-tests.md、verification-before-completion/SKILL.md，以及只读参考工程 Xplat 的 Vector3.java、Quat.java。未读取整个计划，未修改参考工程或控制者账本/audit 工具。

## 实现与范围

- src/main/java/vazkii/psi/api/internal/Vector3.java：保留 public mutable x/y/z、public static final zero、链式算术、copy/set 值复制、dot 开区间误差夹取、叉积、长度/单位化、投影、弧度旋转、精确零谓词、5 位有效数字 HALF_UP 格式、源 equals/hashCode 算法。
- src/main/java/vazkii/psi/api/internal/Quat.java：保留 scalar-first 构造、不可变字段、半角 axis factory、源共轭乘法旋转、Locale.US 格式。不自动单位化轴。
- src/test/java/vazkii/psi/api/internal/Vector3Test.java：11 个真实生产数学测试，独立字面期望。
- src/test/java/vazkii/psi/api/internal/QuatTest.java：5 个真实生产四元数测试。
- src/test/java/vazkii/psi/common/legacy/player/VectorMinecraftAdapterTest.java：1 个真实 release8 Forge fixture 场景入口测试。
- src/test/java/vazkii/psi/common/legacy/player/LegacyVectorAdapterScenarios.java：实际 EntityPlayer 坐标快照、相互独立的 Vec3/ChunkCoordinates 转换、负小数向下取整、七种 ForgeDirection 偏移的可观察结果。
- src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java：仅增加 vector-adapters 路由的 4 行；旧断言、两种 Mixin 启动顺序、原生网络及伤害断言不变。

旧版平台替代：现代 Vec3i/BlockPos 均映射到 ChunkCoordinates；Direction 映射到 ForgeDirection.offsetX/Y/Z；Vec3 使用 xCoord/yCoord/zCoord 及 createVectorHelper；toVec3i/toBlockPos 使用 MathHelper.floor_double。已在 Vector3 Javadoc 中说明。现代 Codec/StreamCodec 未移植，因为平台没有这些 API。

未修改构建、平台、依赖锁、严格校验、heap/fork 设置、36 个 CAD JSON；未新增术式/世界施法/GUI 等功能。未推送、合并或发布。现有 174 个测试全部保留，本次增加 17 个，共 191。

## TDD 证据（各次目录互不复用）

所有证据位于 evidence/task-1/；每次包含 BASE.txt、changed-files.txt、snapshot/ 全部当次改动源文件、runner.ps1、command-environment.txt、完整 output.txt、exit.txt。测试运行另含仅本次新生成的 xml/；runner 在运行前验证并清除 build/test-results/test，未复制整个工程或旧 archive。格式化调用本身不执行测试，因此其目录没有 XML。

统一环境：JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2；JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC；PATH 和 PSI_DAMAGE_EVIDENCE 精确值见每次 command-environment.txt；测试原设置 maxParallelForks=1、forkEvery=1、16m/128m 保持不变。

1. red-math-stubs-20261030-155010-099
   - 命令：./gradlew.bat test --tests '*Vector3Test' --tests '*QuatTest' --rerun --offline --no-daemon --max-workers=1
   - 实现前无行为签名桩的完整源码保存在 snapshot/。
   - exit=1；16 tests completed, 16 failed；XML 为 AssertionFailedError / MultipleFailuresError，errors=0、skipped=0。包括数学坐标、夹取、旋转、谓词、格式断言，不是缺类或编译失败。
2. red-native-adapters-stubs-20261030-155214-251
   - 命令：./gradlew.bat test --tests '*VectorMinecraftAdapterTest' --rerun --offline --no-daemon --max-workers=1
   - exit=1；1 test completed, 1 failed；原生 fixture 成功进入场景后，Vector3.fromEntity 的 null 桩触发 assertNotNull（expected: not <null>）。errors=0、skipped=0，未伪造 Entity。
3. green-math-native-20261030-155743-667
   - 命令：./gradlew.bat test --tests '*Vector3Test' --tests '*QuatTest' --tests '*VectorMinecraftAdapterTest' --rerun --offline --no-daemon --max-workers=1
   - 实施参考数学及平台 adapter 后，exit=0，BUILD SUCCESSFUL in 55s；XML=17 tests / 3 suites，failures=errors=skipped=0。
   - 仅新测试中单位化 (0,3,4) 的 (0,0.6,0.8) 比较改用 1e-12 容差，因 3*(1/5) 的浮点舍入；字面期望不变。未改旧测试或生产算法以迎合错误的精确小数比较。
4. format-20261030-155916-698
   - 命令：./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
   - exit=0；BUILD SUCCESSFUL in 8s；只格式化本次文件。
5. full-test-build-20261030-160011-928
   - 命令：./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
   - exit=0；BUILD SUCCESSFUL in 1m 41s；30 actionable tasks: 13 executed, 17 up-to-date。
   - 本次完整 XML：25 suites / 191 tests；failures=0、errors=0、skipped=0。包括原有 174 和新 17。PsiDamageHookTest、ManifestPsiDamageHookTest 各 1 通过。
   - build 包含 spotlessCheck、checkstyleMain、checkstyleTest、reobfJar、assemble/check/build，均成功。
   - 同目录 self-review.ps1 / self-review-output.txt 保存实际自审命令及输出：精确 7 个预计源文件、Vector3/Quat downgrade 输出均 major52、无直接 client/LWJGL/GLSM 引用、构建及锁零 diff、git diff --check exit0、191 全绿和 router 的完整 4 行 diff。

## 新增测试名称

Vector3Test（11）：arithmeticUsesAllThreeComponents；mutatorsReturnTheirReceiver；copiesAndSetRemainIndependentAfterMutation；normalizePreservesZeroAndScalesByLength；dotProductClampsOnlyTheSourceOpenIntervals；projectHandlesZeroAndNonUnitTargets；rotateUsesRadiansAndAnIndependentNormalizedAxis；zeroRotationAxisRetainsSourceScaling；predicatesUseExactComponentZeros；stringUsesFiveSignificantDigitsAndHalfUp；equalityAndHashRetainSourceValueSemantics。

QuatTest（5）：directQuaternionRotatesAllComponents；axisAngleFactoriesRotateInRadians；factoryKeepsNonUnitAxisScaling；zeroAxisKeepsScalarSquaredScaling；stringUsesUsLocaleAndSourceComponentOrder。

VectorMinecraftAdapterTest（1）：nativeConversionsPreserveCoordinatesFloorAndIndependence。

## 自审、警告与疑虑

- 逐式对照参考源：叉积和 quaternion 临时值在写回前全部计算；rotate 对 axis.copy().normalize() 计算，调用者轴不变；zero axis 的 cos²(angle/2) 缩放保留，未替换 identity。
- dot 仅在 (1,1.00001)、(-1.00001,-1) 开区间夹取，非单位点积和边界不被改写；投影零目标归零，非单位目标除以其平方模。
- copy/set、原生转换均按值建立独立对象；负坐标 (-0.25,2.75,-3.01) 转为 (-1,2,-4)。未引入 finite sanitize；NaN 格式化仍按源抛 NumberFormatException。
- 参考源 equals 使用 ==，hashCode 使用 Double.hashCode，因此 +0.0/-0.0 可 equals 而 hash 不同。这是源既有 Java 契约风险，按明确兼容要求保留，测试覆盖，未自行修复。
- public static final zero 仍为可变实例，按源保留；消费者不得将其误当不可变常量。
- 构建显示既有 Eclipse JDT 版本缩写建议和 indentWithSpaces 弃用提示；反复 JAVA_TOOL_OPTIONS 为所需环境提示。完整 native XML 仍记录既有 MixinBootstrap.doInit tweak-constructor ERROR 文本及 FMLIndexedMessageCodec 异常负例日志；对应测试全通过，没有抑制原生日志或拆除 hooks。它们不表示新增测试失败。
- 当前任务仅交付数学基础和原生适配，不代表完整 Psi110 移植完成。

提交：提交命令及生成 SHA 在下方提交后记录；仅提交本任务 7 个 src 文件，runner、报告及证据保留本地 task workspace（现有 ignore 规则）。

提交命令：git commit -m 'feat: port source vector and quaternion math'
提交 SHA：31104551cf58d08ed232eb39e14a2a521a7706f0

## 审查修复：明确源兼容性例外（2026-10-30）

完整阅读 task-1-review.md 后，按控制者明确裁决处理 Important：本阶段保留参考源数学与 equals/hashCode 算法。逐分量 == 的 signed-zero 相等/哈希不同，以及 NaN 实例不与自身相等，作为有意保留的源兼容性例外，不能默认为正常值对象契约，也未静默修复算法。

本次唯一生产文件改动为 Vector3 公共 Javadoc：明确 signed-zero/NaN 的 equals/hashCode 风险，禁止用作 HashMap key 或 HashSet 元素，不得依赖这些边界的查找/去重语义；实例及 public static final zero 都可变，不可当不可变常量，需要独立快照时复制分量。没有改方法体、测试、包装层或消费者代码。

消费者约束：本次 rg -n '\bVector3\b' src/main/java 的完整结果保存在本次 self-review-output.txt，当前生产消费者仅 Quat（轴工厂与原地旋转），未用 Vector3 作为哈希键。控制者已裁定后续 CAD 使用 NBT primitive 分量复制，术式使用值运算，均不将 Vector3 作为 hash key；后续任务必须继续遵循此边界。

Minor 的 JDT/formatter 提示、既有 MixinBootstrap ERROR 和网络异常负例日志保留为延后项；前次完整原始 output/XML 均保留，不压制日志、不删除 hooks、不把预期异常日志等同于失败。

修复 BASE：31104551cf58d08ed232eb39e14a2a521a7706f0。仅本次一次聚焦验证：

./gradlew.bat test --tests '*Vector3Test' --tests '*QuatTest' --tests '*VectorMinecraftAdapterTest' --rerun --offline --no-daemon --max-workers=1

证据：evidence/task-1/review-contract-docs-20261030-161443-379/。该目录 BASE.txt 为精确修复 BASE；snapshot/ 仅含当次修改的 Vector3 完整源码；另有 changed-files.txt、runner.ps1、command-environment.txt、完整 output.txt、exit.txt、3 份全新 XML、自审输出。runner 新增可选 Base 参数以允许修复证据关联正确基线，未修改控制者 audit 工具。

结果：exit0，BUILD SUCCESSFUL in 49s；Vector3Test 11、QuatTest 5、原生 adapter 1，共17，failures/errors/skipped 均0。git diff --check exit0；自审 diff 仅增加公共 Javadoc，算法及测试与修复 BASE 完全一致。按控制者指令不重复 full suite/build；前次191全绿与JAR仍关联3110455，修复后 artifact 将由控制者最终 clean/full 重新生成。

审查修复提交：9e653b17542e71506173328aa4623c84b7d0809d

