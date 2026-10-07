### 规格合规性

- ✅ 符合任务 1 规格。行为接口与实现分离，七种 Kind 与五个行为方法、三个无默认实现的 Execution 方法齐全：src/main/java/vazkii/psi/common/spell/PieceBehavior.java:9、:11、:21、:31。参数构造器及四项 getter、类型匹配与常量约束齐全：src/main/java/vazkii/psi/common/spell/SpellParameter.java:40、:47、:63。
- ✅ ID 注册和查询均规范化前导下划线别名，拒绝规范化后的重复 ID 且不替换现有行为；未知行为返回 null；spellKey 即使为空仍优先，未添加猜测别名：src/main/java/vazkii/psi/common/spell/PieceRegistry.java:16、:26、:31、:41；真实注册与 NBT 测试：src/test/java/vazkii/psi/common/spell/PieceRegistryTest.java:16、:26、:102、:113、:127。
- ✅ 完整参数名优先于缩写，缺失为 OFF，方向顺序和偏移保留；解析仅读取文档数据，不反写原标签：src/main/java/vazkii/psi/common/spell/SpellParameter.java:20、:68；src/test/java/vazkii/psi/common/spell/PieceRegistryTest.java:56、:69、:82、:92。
- ✅ 五项属性具备 getter 和 checked add；溢出转为原翻译键且异常前不修改属性；全网格包围框最大边长包括空格、单格、水平和垂直跨度：src/main/java/vazkii/psi/common/spell/SpellMetadata.java:16、:36、:56、:65；src/test/java/vazkii/psi/common/spell/SpellMetadataTest.java:13、:43、:68。
- ✅ 编译和运行异常保留翻译键，编译异常提供坐标且无位置默认为 -1/-1：src/main/java/vazkii/psi/common/spell/SpellCompilationException.java:8、:12、:18；src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java:5。
- ✅ 本次 diff 只增加六个生产类型、两个测试和进度记录，没有修改存储、构建或依赖锁；未完成的游戏、预测、延迟、异常处理器及权限等明确记录：task-1-review-package.md:6；docs/progress.md:45。
- ⚠️ 173 个组件及全部当前内容的最终验收、未知组件的编译错误、TRICK/MODIFIER 入口的编译器使用尚不能由任务 1 diff 核实；本任务提供契约且明确未宣称完成，后续编译器与完整组件验收仍须检查：PieceRegistry.java:26、PieceBehavior.java:16、docs/progress.md:45。

### 优点

- 注册、参数契约、属性和异常各自职责明确；接口没有依赖尚不存在的编译器/上下文，也未引入现代 Minecraft 仿真层：src/main/java/vazkii/psi/common/spell/PieceBehavior.java:7、:31；src/main/java/vazkii/psi/common/spell/PieceRegistry.java:12；src/main/java/vazkii/psi/common/spell/SpellMetadata.java:6。
- 核心测试使用真实旧版 NBT 和文档验证保留标签与优先级；行为替身只提供类型数据，断言的是注册表和匹配规则实际逻辑：src/test/java/vazkii/psi/common/spell/PieceRegistryTest.java:56、:82、:113、:139。
- 属性溢出测试覆盖全部五条更新路径，并检查翻译键、默认坐标和旧值保留；带宽测试验证删格后缩小与空网格重置：src/test/java/vazkii/psi/common/spell/SpellMetadataTest.java:13、:43、:68。

### 问题

#### 关键（必须修复）

- 无。

#### 重要（应当修复）

- 无。

#### 次要（锦上添花）

- [次要] evidence/09-directed-final.log:5、:6；evidence/10-full-build.log:5、:6：成功验证日志仍含 Eclipse JDT 版本建议及重复的 indentWithSpaces 弃用提示，输出不完全干净。该噪声不影响任务行为，也不是本 diff 引入的构建改动；按审查模板记录为非阻断事项。建议在允许维护既有构建的后续任务中集中处理，并在验证摘要中区分“测试通过”和“无警告”。不得为本项随意更改已锁定依赖。

### 聚焦检查与验证证据

- 检查名为“源行为优先级和类型契约偏离”的风险，仅聚焦读取原源码 createFromNBT/readFromNBT、canAccept 与 Side；结果与任务规定的优先级、类型规则和方向一致：E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellPiece.java:65、:383；E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellParam.java:130、:144。
- 读取完整 review package。首次工具合并输出被截断，仅补取被截断的包头、进度记录及报告尾部；未单独重读本次改动文件，未运行 git 命令，未泛扫代码库：task-1-review-package.md:1、:19。
- 检查已归档日志而未复跑套件：定向验证和格式检查成功，完整 test/build 成功：evidence/09-directed-final.log:62；evidence/10-full-build.log:82。
- 检查归档 XML 的套件汇总：12+6 个新增测试及既有 12+10+2 个测试合计 42，失败/错误/跳过均为 0，测试 system-out/system-err 为空：evidence/10-xml/TEST-vazkii.psi.common.spell.PieceRegistryTest.xml:2、:16；evidence/10-xml/TEST-vazkii.psi.common.spell.SpellMetadataTest.xml:2、:10；evidence/10-xml/TEST-vazkii.psi.common.legacy.spell.SpellDocumentCodecTest.xml:2；evidence/10-xml/TEST-vazkii.psi.common.legacy.spell.SpellGridTransformsTest.xml:2；evidence/10-xml/TEST-vazkii.psi.ModContractTest.xml:2。
- 红绿过程有归档记录与对应阶段，最终代码覆盖其要求的主要行为；本审查没有重新执行历史阶段：task-1-report.md:67。

### 评估

**任务质量：** 通过。

**理由：** 本次实现满足任务 1 的最小可扩展契约，注册与解析不污染存储，属性运算和包围框行为有实质测试支持。未发现阻断交接的代码或规格缺陷；唯一记录的问题是既有构建日志噪声。

**问题计数：** 关键 0，重要 0，次要 1；规格缺陷 0。全局最终验收有 1 项范围性核实保留，不计为任务缺陷。

**审查范围：** Base 24583b2cd510b7ea76354eb548c82d8da998593e → Head ba3b3833c5c590f35423458881fabbed786b8495；仅写入本审查文档，未修改源码、索引、HEAD 或分支。
