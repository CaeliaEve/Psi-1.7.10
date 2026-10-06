# Psi 1.7.10 foundation 整体审查

日期：2026-10-06。审查依据：`requesting-code-review/code-reviewer.md` 模板、`docs/superpowers/plans/2026-10-06-psi-legacy-foundation.md`，最终范围仍为 `docs/approved-design.md` 中完整 Psi 110 移植。

**Base：96d849b；Head：c44f77fa512216d61c7aba971aa9ef3bcd6a935b。** 以控制者提供的 `foundation-review.diff` 为唯一 Git 范围，覆盖 76 个文件，未重新推导范围。审查源代码、构建/锁定/校验配置、测试、署名许可、任务报告及归档证据；只读源码、索引和 HEAD，仅写本报告。

### 优点

- 构建和运行身份一致：Gradle 9.4.0 wrapper 带发行包 SHA-256（`gradle/wrapper/gradle-wrapper.properties:3`），GTNH 2.0.27 固定（`settings.gradle.kts:18`），生产降级目标为 Java 8（`gradle.properties:15`）。真实 Forge 注解要求 Angelica 2.2.29 和 GTNHLib 0.11.52（`src/main/java/vazkii/psi/Psi.java:13`），没有虚假玩法注册；入口及四个 common 类型只引用 JDK/common NBT。Angelica dev JAR 的 TESR API version 2 与 GLSM 存在性已有实物检查证据（`docs/build-baseline.md:34`）。
- 文档存储独立于组件注册。组件 NBT 和条目扩展都由独立副本保存（`src/main/java/vazkii/psi/common/legacy/spell/PieceDocument.java:20`）；根扩展由文档保存并在写出时合并（`src/main/java/vazkii/psi/common/legacy/spell/SpellDocument.java:24`、`SpellDocumentCodec.java:73`）。读取遵循来源的历史坐标/数据标签优先级，写出当前格式；未知 ID、旧 `spellKey`、UUID、无版本 mod 记录及嵌套扩展不会因未注册而消失（`SpellDocumentCodec.java:51`、`:95`、`:111`、`:125`）。
- 读端与写端复用组件结构/方向验证（`SpellDocumentCodec.java:61`、`:100`、`:136`），并检查原始列表元素类型，避免旧版 NBT API 默默把错误类型列表读为空（`:170`）。公开构造的非法组件会在序列化时明确拒绝，而不是写出无法再读取的法术。
- 三种变换都保留根和条目扩展；旋转、镜像先验证并生成完整临时网格再写回。平移以 long 计算目的坐标，继续验证所有组件，最后汇总越界结果（`src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:17`、`:34`、`:48`）。失败与 dry-run 不部分修改文档。方向表与来源 SpellParam.Side 完全一致，包括 `rotate(false)` 的 TOP→LEFT 和 OFF 保持 0。
- 测试使用真实 Minecraft NBT，涵盖别名隔离、历史标签、未知数据、错误类型、边界、整数极值和失败原子性。归档中的三份最终 XML 明确记录 2+12+10=24 个测试，失败/错误/跳过均为 0；红灯日志证明缺失功能转为断言失败，而不是把编译失败当 TDD 证据。此前三个 Important 已通过新增回归和修复关闭（`docs/reviews/foundation/task-2-fix1-review.md:3`、`task-3-fix1-review.md:3`）。
- 署名与修改范围明确（`NOTICE:1`、`:14`、`:18`）；Psi 许可源与来源 `web/module/license.php` 一致，wrapper 脚本保留 Apache 声明，wrapper JAR 与 ExampleMod 实物一致。README 明确基础阶段还没有玩法和游戏启动验证（`README.md:7`、`:34`），完整最终目标未被缩减。

### 问题

#### Critical（必须修复）

无。

#### Important（应该修复）

无。

#### Minor（锦上添花）

1. **LWJGL 别名及校验元数据写入器仍需特殊维护。**
   - File:line：`gradle.lockfile:115`、`build.gradle.kts:25`、`gradle/verification-metadata.xml:2072`、`docs/build-baseline.md:66`。
   - 锁文件保留 `3.4.2-SNAPSHOT` 标识，解析规则将该配置的请求收敛到时间戳 `3.4.2-20260225.192616-2`。已有 `lwjgl-zstd-normalized-insight.log:7`、`:24` 证实相同时间戳；校验元数据记录具体构件 SHA-256，而全配置 writer 因重复时间戳身份失败。
   - 这不影响当前固定版本的普通严格构建，也未关闭验证，但更新依赖或重建元数据时不能依赖一次全配置自动写入。保留现有 metadata，逐个验证新增构件的哈希；待上游处理该身份冲突后移除 workaround 并正常重生成。严格校验会拒绝未知变更，不能将 writer 故障当作跳过验证的理由。
   - **不阻塞编译器阶段。** 当前编译器工作不需要升级 LWJGL 或工具链。

2. **固定上游工具链仍输出 JDT、Spotless 和 Gradle 弃用提示。**
   - File:line：`docs/reviews/foundation/evidence/task-3-review1-build.log:5`、`:6`；`.superpowers/sdd/2026-10-06-psi-legacy-foundation/evidence/build-normalized-metadata.log:97`。
   - JDT 的 `4.19.0` 建议改为 `4.19`，两条 `indentWithSpaces` 弃用来自共享格式器配置；早期 writer 失败运行还记录 Gradle 10 不兼容提示。当前固定 Gradle 9.4.0 下 Java/misc Spotless、Checkstyle、测试和构建均有成功输出，不能把这些上游提示升级为当前功能故障。
   - 随 GTNH conventions/格式器升级处理，升级前重验锁定、测试发现和降级产物。保留告警记录，避免未来升级直接越过兼容检查。
   - **不阻塞编译器阶段。** 继续沿用已验证的工具链即可。

### 建议

后续编译器直接消费文档的复制 NBT，单独处理 ID/参数名的来源兼容规则；存储层继续保留原值，不能因未知行为缺失而删除组件。新增编辑器替换组件时，应使用保留 entry 扩展的路径，避免仅以 `new PieceDocument(data)` 重建已读取组件而丢失条目扩展。新增 common 代码后扩展服务端隔离检查，并在后续计划取得真实专服/客户端启动日志；当前静态产物检查和入口隔离测试不替代游戏启动。

### 规格与验证评估

**规格合规性：通过。代码质量：通过，保留上述 2 个 Minor。** 三项 foundation 职责已实现，跨模块接口一致：存储校验每个 params 成员为整数 0..4，变换使用同一方向契约；get 返回不可变 holder，data/entry/root 和 copy 都隔离可变 NBT；读写与变换均不修改调用者提供的 NBT。没有将尚未迁移的内容、渲染、施法或游戏启动计作完成。

本次未重复运行同代码整套测试/构建。逐项读取实际日志和 XML：`docs/reviews/foundation/evidence/task-3-review1-test.log:49`、`:51` 为实际完整测试成功与 exit 0；三份 `task-3-review1-*-results.xml:2` 为 24/0/0/0；最终严格 offline 控制者构建日志 `evidence/controller-foundation-build.log:79` 为成功（任务均 up-to-date，未虚称又执行了 24 个测试）。`docs/reviews/foundation/artifact-inspection.json:28` 记录五个基础类 major 52，运行 JAR SHA-256 为 `726006bb682893e5c12567e12279581e10fac7d3836351cdc75f3c79e4972393`；元数据与客户端引用检查范围见 `docs/foundation-validation.md:31`。测试执行 JDK 25 原生编译输出，发行产物另外降级检查，范围说明准确。

本次新执行的只读 Python 审计（`$reviewCode | python -`，exit 0）确认：审查包的 74 个新增文本文件与当前 head 内容一致；627 个校验构件条目都有合法 SHA-256，metadata 验证开启且没有 trusted-artifacts/ignored-keys 宽泛绕过；归档最终 XML 汇总为 24/0/0/0；wrapper 与许可来源一致（文本仅容许换行差异）。对唯一已有文本修改的计划逐项核对，验收门控仍保留；没有改变源码、索引或 HEAD。

### 评估

**可以合并吗？是，限本地 foundation 交付。**

**可以继续编译器计划吗？是。** 构建身份、真实 NBT 和网格变换之间没有发现阻塞接口或数据保留缺陷；剩余两项是已解释并可延期的上游构建维护问题。此判断只接受 foundation，不宣称第一阶段施法闭环或完整 Psi 110 移植完成，不授权远端发布。

**问题数量：Critical 0；Important 0；Minor 2。**
