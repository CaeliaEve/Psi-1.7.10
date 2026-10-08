# Psi 1.7.10 玩家能量隔离计划整体审查

审查日期：2026-10-08。分支：`port/legacy-foundation`。

Base：`60b07e7ea6241665221c156d94c2055aeccc7234`；Head：`78239071af53655de3e666da8f731323b744bfb9`。Base 是此前已独立审查并归档接受的编译器/foundation 基线。本次覆盖六个提交、十个变更文件；不重新验收已接受的全量编译器或 foundation。

结论：**规格符合，代码与任务质量通过，可以接受本隔离计划并进入真实玩家/CAD/网络接入的设计与实现。Critical 0，Important 0，Minor 2（均为已记录事项，没有新增阻断发现）。** 建议先补齐下述浮点回归断言；本结论不建立完整、可玩或游戏事件行为一致的移植。

## 规格符合与共同接口

| 项目 | 审查结果与依据 |
| --- | --- |
| 新玩家状态 | 无参构造后 `availablePsi=0`、`regenCooldown=0`、`overflowed=false`，没有混入 5000/25 属性或初始满能量假设。`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:8`；`src/test/java/vazkii/psi/common/legacy/player/PlayerPsiStateTest.java:14`。 |
| 持久化兼容与数据保留 | 使用真实旧版 `NBTTagCompound.getInteger/getBoolean` 读取；写回覆盖三个能量键、保留未知根/嵌套扩展，将五个锚点写为 Double、时间写为 Int。源缺省锚点及 lazy customData 的 fresh/read 区别保留。输入、输出、copy、customData getter/setter 均深拷贝。`PlayerPsiState.java:15`、`:24`、`:41`、`:51`、`:58`；同目录测试 `PlayerPsiStateTest.java:49`、`:88`、`:119`、`:131`、`:160`。 |
| 恢复及 modifier 语义 | 输入快照不可变，六个修改方法重新按快照分配；冷却先减一、默认 CAD 优先、单点/奇数恢复、上限与玩家优先、过载清除一点成本均符合来源。非零冷却在清空结果之前早返回，明确保留此前结果及 healOverflow。`src/main/java/vazkii/psi/common/legacy/player/PsiRegeneration.java:26`、`:103`、`:133`、`:151`、`:169`；`src/test/java/vazkii/psi/common/legacy/player/PsiRegenerationTest.java:37`、`:65`、`:101`、`:153`、`:164`。 |
| 扣能、回调及结果 | 玩家扣能和最大冷却先应用；负余额归零后，存在 CAD 才查询电池，回调接收不足部分、返回未满足部分。空但存在 CAD 仍查询；有 CAD 且 storedPsi=-1 完整短路；无 CAD 不使用该短路。普通/循环伤害为剩余不足的 float 除以 125/50。shatter 不制造新过载，既有过载保留。Result 为不可变基本类型快照。`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:12`、`:17`、`:26`、`:33`、`:55`。 |
| 跨模块与范围 | 扣能直接使用真实状态；Result/state 的能量和冷却值、实际电池余额一起断言。恢复类只输出分配，应用、取消、容量截断和真实属性属于接入层；状态只提供存档隔离契约。新增类未引用世界、玩家、客户端、GLSM、LWJGL，也没有 CAD/事件注册。全范围 diff 未改入口、构建、依赖锁或 verification。 |

上述表中简称 `PlayerPsiState.java` 均位于 `src/main/java/vazkii/psi/common/legacy/player/`，对应测试位于 `src/test/java/vazkii/psi/common/legacy/player/`。

`Result.becameOverflowed` 的合同澄清合理：它表示本次执行了正剩余、非 shatter 的过载分支；此前已经过载时仍为 true。实现和重复过载测试符合该合同（`PsiEnergyDeduction.java:33`；`PsiEnergyDeductionTest.java:35`）。不能把名字解释为单纯 false→true 的状态变化，也不能让后续同步层据此前状态抑制重复过载。

## 优点

- 存档隔离没有以新 schema 取代原键：既保留旧 getter 的缺省/数值转换，又保留未知扩展和已知锚点。`copy()` 直接复制字段，避免 fresh 状态经 read/write 往返时把未初始化 customData 强制变成保存标签（`PlayerPsiState.java:41`；`PlayerPsiStateTest.java:22`）。
- 容易在重构时被误改的来源细节有明确 fixture，包括一恢复点产生一 CAD 点、奇数成本、不清空的冷却早返回、已过载后的再次分支、空但存在 CAD 与无限 CAD（`PsiRegenerationTest.java:37`、`:164`；`PsiEnergyDeductionTest.java:35`、`:92`、`:103`）。
- 电池 fixture 实际改变余额，并在回调内检查玩家先归零、冷却先更新；没有仅凭调用次数宣称正确顺序（`PsiEnergyDeductionTest.java:195`）。状态/Result/电池余额的联合断言比独立的 getter 测试更能发现接口衔接错误（同文件 `:13`、`:66`、`:78`）。
- 证据和产品范围表述准确：缺类红灯与直接行为红灯分开；任务 1 的中间缺方法失败未冒充持久化红灯，任务 3 的零返回 stub 未冒充非负保护红灯。JDK 25 单测与 Java 8 产物检查、Gradle SKIPPED 与 JUnit skipped、数值验证与游戏启动均作了区分（`docs/energy-validation.md:22`、`:32`、`:42`、`:80`）。

## 问题

### Critical（必须修复）

无。

### Important（应该修复）

无。未发现本隔离计划范围内的功能遗漏、数据丢失或计算/接口缺陷。以下接入风险属于已明确承诺的下一阶段，不能据此宣称当前已实现游戏闭环。

### Minor（锦上添花）

1. **double/float 回归保护尚未兑现现有 mutation 注释。**
   - File: `src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java:132`。
   - 注释声称能够捕捉浮点提升变化，但现有 5000/1.5、75/1 与 10/1 fixture 不能区分 `0.02` 与 `0.02F`。生产实现当前使用正确的 double 字面量（`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:51`），所以不是实际数值 bug。
   - 建议增加字面量断言 `damageDeduction(500, 500, 0.7F) == 6`。0.7F 的实际数值略小于 0.7；double 运算结果约为 6.99999988，截断为 6，而全 float 运算会舍入到 7。将注释明确为该 fixture 保护字面量提升，其他 fixture 保护截断和上限；不把推理写成已执行的 mutation 测试。
   - 裁定：**建议在开始真实伤害/CAD 接入前补齐这项局部断言及注释修正**，防止后续重构悄然改变来源公式。不升格 Important，不阻断本隔离计划接受；本审查未编辑测试或执行新用例。

2. **继承的 formatter 提示继续延期到工具链维护。**
   - File: `.superpowers/sdd/2026-10-06-psi-legacy-energy/evidence/task3-06-full-test-build.log:7`（同日志 `:8`、`:9`）。
   - 实际日志仍建议 JDT `4.19.0`→`4.19`，并提示 `indentWithSpaces` 弃用。当前构建与检查成功，提示没有改变能量行为；因此不能把验证称为 warning-free，也不需要为本计划改变已锁定构建。
   - 裁定：保留 `docs/compiler-validation.md:69` 的独立维护门槛。后续维护时迁移 formatter 配置并重新核对锁、真实测试发现和降级产物；本计划不因这项既有提示阻断。

## deferred 事项与接入建议

- **LWJGL timestamp/SNAPSHOT verification-writer：继续既有延期，不列为新的能量缺陷。** `docs/compiler-validation.md:70` 已说明普通严格构建有精确 hash 支撑，而全配置 writer 再生成存在重复 timestamp 身份约束。本范围未动依赖/锁/verification，没有再生成 writer，也没有新增 LWJGL 引用；保存的最终严格离线构建成功。现有延期对本次数值/NBT 门槛没有实际阻断作用，不能扩张为已解决全配置 writer 或渲染/启动验收。依赖/渲染更新时仍需按现有门槛处理。
- **真实 hurt 与状态提交顺序必须在接入设计中具体解决。** 来源 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/core/handler/PlayerData.java:477` 的顺序是计算伤害→服务端 hurt（`:482`）→标记 overflowed（`:484`）→过载同步（`:485`）→扣能同步（`:491`）→保存（`:495`）。本 helper 在返回之前已经设置 overflowed（`PsiEnergyDeduction.java:35`），其 Result 也在 hurt 之前形成。因此直接调用 helper 后再攻击玩家，不能自动获得来源的嵌套 hurt 回调可见状态与最终同步值。接入层须设计提交/调用边界，覆盖回调所见的玩家能量、冷却、此前过载值、回调内修改及同步/保存顺序；必要时再调整 helper 的适配接口。当前任务明确只验收数值合同，`docs/energy-validation.md:80` 已诚实保留此门槛，故不作为本批阻断问题。
- **恢复事件必须真正转发全部设置并尊重取消。** 来源 `PlayerData.java:124` 的容量截断先于事件；`PlayerData.java:373` 的取消分支禁止应用 CAD、玩家、过载清除及事件冷却。修改方法的非零冷却早返回保留结果也是需要转发的来源行为，不能由事件 wrapper 自行清空。容量 -1 的 tick 置满（来源 `:133`）与储能 -1 的扣能短路（来源 `:457`）分别验证。
- **状态隔离接口与真实扩展 API 的用途不同。** `PlayerPsiState.customData()` 返回副本是本计划的明确契约；真实 `IPlayerData.getCustomData()` 来源返回可修改活对象（来源 `PlayerData.java:617`）。接入层必须实现实际扩展的读改写/存储语义，不能把副本 getter 直接当作来源扩展 API。`docs/energy-validation.md:67` 已列为接入要求。
- **玩家绑定与属性/生命周期按下一阶段门槛推进。** 5000/25 属于可修改属性，来源 `ModAttributes.java:18`、`:28`；状态构造的零值正确。接入须覆盖 `PlayerPersisted/PsiData` 导入、EntityConstructing 尚未完成玩家子类构造、死亡独立复制与维度属性映射转交/re-init、两个事件总线、真实 CAD 电池/效率/定义、网络游戏线程与 SimpleNetworkWrapper。不能用 `copy()` 单测代表全部 clone 行为（`docs/player-energy-backport-notes.md:50`、`:52`；`docs/energy-validation.md:65`）。
- **整数极值、畸形快照/回调和完整内容继续最终验收。** 当前保留来源整数运算，没有擅自夹值。通常容量 fixture 不是全配置证明；真实 hurt、网络、客户端、专服、多人、施法和渲染均未运行，五个组件行为也没有变成全部 173 个（`docs/energy-validation.md:83`、`:88`；`docs/parity-status.md:56`）。

## 实际检查与证据边界

1. 已读计划、energy-validation、当前 SDD 账本（含全部 deferred Minor）、三个任务报告与独立审查报告。按要求一次读取整体 `energy-review-package.md`；工具输出中段发生显示截断后，用当前 Head 的三份生产文件及状态测试补足被截断的代码审查内容，未再次读取整体包。Git 的六提交列表和十文件 name-status 与包一致；`git diff --check Base Head` 无输出、退出 0。周边仅聚焦入口/common 契约、单测输出设置、來源能量/恢复/存档/属性及既有延期，不重新审查 accepted 基线的编译器实现。
2. 独立读取四份锁定来源的实际 SHA-256，均与 `.superpowers/sdd/2026-10-06-psi-legacy-energy/evidence/source-baseline.json` 一致：PlayerData `9106a049…334bc0`，RegenPsiEvent `a1d6875b…cdcb`，PsiSpellCosts `d5a2b3c0…636`，ModAttributes `2ee3c4c0…f875`。恢复与存档/扣能相关来源代码均聚焦核对，未将现代玩家/API 复制为模拟层。
3. 只读解析已保存红绿 XML/退出码：三个缺类阶段各 1 test/1 failure；任务 1 直接行为 RED 为 7/6、GREEN 为 7/0；任务 2 为 14/14→14/0；任务 3 为 13/12→13/0，另有非负 stub RED 1/1。任务 1 中间缺方法失败与任务 3 初始零 guard 通过不算对应行为 RED，与报告范围一致。
4. 只读解析最终十二份 XML，实际汇总 **134 tests / 0 failures / 0 errors / 0 skipped**；三能量套件为 7+14+13=34。读取保存的 `task3-06-full-test-build.log:54`、`:59`、`:64`、`:77`、`:80`、`:84` 及 exit 文件，确认测试、reobfuscation、Spotless/Checkstyle 实际执行、BUILD SUCCESSFUL/exit 0。Gradle setup/虚拟任务的 SKIPPED 不等于 JUnit 跳过。
5. 读取 controller 的保存产物检查及检查脚本，确认 **33 个 runtime base classes 均 major 52**，包括状态、恢复、扣能和 Result；检查脚本扫描 Psi/common 的 client/LWJGL/GLSM 直接链接。JAR SHA-256 记录为 `849fc98d4b622c7e116c2b02310f4b250ca72a50719511aaae740da48d2ea572`。本审查未重新构建或重扫 JAR；结论采用现有留证。单测通过的是原生 JDK 25 编译输出，降级/reobf 产物是另一个检查对象（`build.gradle.kts:35`、`:41`、`:43`）。现有 ModContract 也只是契约/类加载测试，不能表述为实际专服启动。
6. **未重跑任何测试、构建或产物检查套件，也未改源码、索引、分支、构建、锁或 verification。** 现有证据已足够回答本次范围问题，无需额外最小运行验证；仅写本报告。
7. 审查时 `docs/reviews/energy` 尚不存在；scope 文档内的目标归档链接还不能作为已完成归档。按控制者给定交付顺序，本次所有证据引用以当前 `.superpowers/sdd/2026-10-06-psi-legacy-energy/` workspace 为准。**原字节归档、hash 核对和 pending/checkbox 状态更新是控制者尚需完成的收尾，不是本报告已执行的工作。** 接受技术 gate 不等于这些交付步骤已完成。

## 评估

**规格合规性：通过。代码与任务质量：通过。可以接受本隔离计划：是。可以进入真实玩家/CAD/网络接入：是。**

理由：三个模块保留需求明确规定的原存档、恢复 modifier 和扣能语义，真实 NBT 与余额变化 fixture 支撑核心边界，既有严格构建及 common/Java 8 证据完整；没有 Critical 或 Important。浮点回归保护建议在接入前做一个局部补齐，工具链两项既有延期按原门槛保留，控制者完成证据归档与状态收尾后可继续下一阶段。

本结论仅接受隔离持久化/数值计划；真实可取消事件、玩家属性与生命周期、CAD、hurt/嵌套回调、网络同步，以及全部 173 组件和当前内容仍需独立实现与验收。
