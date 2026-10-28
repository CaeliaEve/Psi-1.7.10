# Task 1 独立审查 — 2026-10-28

## 规格合规性

- ✅ 本任务范围符合规格；未发现缺失的生产行为或额外功能。审查对象为 `44f6621d374dc56e79eb42a52d4bfd84b46b4f06..f3d9807a27686c35233488f46a423373c58db1fe`，主视图为给定完整 diff。
- ✅ 钩子位于实际覆写的 `EntityPlayer.damageEntity`，首次 absorption 调用之前，`require/expect/allow` 均为 1；回调只把当前参数交给桥接，没有取消、返回值或原生伤害参数修改：`src/main/java/vazkii/psi/mixins/EntityPlayerDamageMixin.java:16`。原生源码 `build/rfg/minecraft-src/java/net/minecraft/entity/player/EntityPlayer.java:1218` 的顺序与此一致；full35 的 `EntityPlayer.transformed.javap.txt:2611` 显示 potion 计算后 `fstore_2`，`:2619` 的 `fload_2` 进入 handler，`:2622` 才首次读取 absorption。
- ✅ 缺失属性、foreign IEEP 和旧宿主均早退，未 attach/init/rebind；只复用已有 runtime/sync：`src/main/java/vazkii/psi/common/legacy/player/PsiDamageHook.java:11`。真实 missing/foreign/clonePlayer 场景检查了原生健康、属性身份和新宿主无保存/包：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:177`。
- ✅ double `0.02`、live capacity、当前能量上限、cd20、sync/shatter 语义沿用已有实现：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyDeduction.java:59`、`PsiEnergyRuntime.java:94`；原生 damage/current3/CAD/live-capacity 的字面期望实际经过安装后的方法：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:125`。
- ✅ blocking、真实 ItemArmor、非 vanilla 点数的 ISpecialArmor、完整抵消、PotionEffect、真实附魔 NBT、partial/full absorption、Forge hurt 修改/取消、原生免疫都检查了真实效果：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:56`、`:125`。附魔期望使用 native `nextInt(1)` 的确定结果，未把 getter 或生产计算器作为 expected：`docs/damage-hook-validation.md:71`；原生公式见 `build/rfg/minecraft-src/java/net/minecraft/enchantment/EnchantmentHelper.java:209`。
- ✅ 按已明确的客户端验收裁定，先验证 remote 原生 attack 拒绝且状态不变，再反射调用实际变换的原生 damageEntity；未调用 callback，本地扣能且无 server snapshot/包：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:260`。已有 runtime 的 server guard 与 save guard 支持该结论：`src/main/java/vazkii/psi/common/legacy/player/PsiEnergyRuntime.java:89`、`PsiPlayerProperties.java:67`。
- ✅ owner 网络使用真实既有 transport，而非发送记录器；断言真实 FMLProxyPacket 的 discriminator、previous/current、cd、shatter 及剩余字节，并检查无重复/overflow/其他 owner 包：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:296`、`:365`；transport 的 `NetworkManager/NetHandlerPlayServer/NetworkDispatcher` 实现见 `LegacyEnergyNetworkScenarios.java:610`。
- ✅ 嵌套 overload 验证 prepare 后 listener 可见状态、listener 改为 3 后 incoming hook 扣完、内 deduction → overflow → 外 deduction 顺序及最终保存，且仅一个 hurt 事件：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:207`、`:419`。未为保持旧 hook-free 预期而隐藏钩子。
- ✅ 一个生产配置、唯一 mixin、两种真实注册顺序都保留；early loader 的其他入口为空，没有无用途 plugin/source set：`src/main/java/vazkii/psi/common/legacy/loading/PsiEarlyMixinLoader.java:16`、`src/main/resources/mixins.psi.json:8`。测试实际调用 Tweaker/GTNH early 注册并安装 Proxy：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:58`。full35 两个 suite 的原始 XML 各记录一次 `Mixing EntityPlayerDamageMixin`，并各执行 23 个构造玩家场景；packet 断言也排除了重复扣能。
- ✅ Gradle 锁文件只增加现有 UniMixins 的 compile/AP 配置及精确 AP transitives，未更改已固定平台版本或放松 verification：`gradle.lockfile:12`、`:45`、`gradle/verification-metadata.xml:2605`。native GTNHExtLib manifest 的 java-api2.0.1 冲突选择按已批准的平台行为审查；full35 原始 XML 的 manifest 声明/替换/URL 记录与报告一致，已加载 cache 代表只有 deploader/fastutil，没有把 API/JOML/Brigadier URL 夸称为实际类使用：`docs/damage-hook-validation.md:137`、`:146`。
- ✅ 进度文档把受控 fixture 与真实游戏验收分开，未虚增术式/组件/消息覆盖或宣称完整移植完成：`docs/progress.md:144`、`docs/damage-hook-validation.md:119`。
- ⚠️ 新增阶段的 clean/full、最终 HEAD 重建 JAR、major52、36 资源及参考源原字节、172 旧测试逐名基线比对仍由控制者独立验收；它们不能仅由本 diff 成立。full35 提供了对应 audit JSON 和构建证据，尚不能代替控制者重新取证：`docs/damage-hook-validation.md:160`、`.superpowers/sdd/2026-10-08-psi-legacy-damage-hook/task-1-report.md:176`。
- ⚠️ 生产混淆启动、实际客户端/专服/多人和 Angelica GL 路径未在本任务获验收；MCP fixture 的 PREINIT dev remapper 是测试适配，不能推出这些路径已通过：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:61`、`docs/damage-hook-validation.md:132`。

## 优点

- 生产改动非常集中：loader 只负责发现，Mixin 只负责时点，桥接只负责身份验证并复用 runtime；没有复制能量运算或网络逻辑：`src/main/java/vazkii/psi/common/legacy/loading/PsiEarlyMixinLoader.java:16`、`src/main/java/vazkii/psi/mixins/EntityPlayerDamageMixin.java:25`、`src/main/java/vazkii/psi/common/legacy/player/PsiDamageHook.java:11`。
- 测试检查伤害副作用和实际包字节，同时明确每组可捕获的现实破坏；完整取消/零值/吸收/旧宿主覆盖避免了只测普通扣能的假阳性：`src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:56`、`:125`、`:177`、`:296`。
- 安装后的 no-op RED 与 manifest-first RED 均是断言失败；四个定位变异确实失败于错误时点、错误 owner 和缺失同步，而非启动失败：`evidence/recovery-startup-16/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:5`、`evidence/red-manifest-first-32/TEST-vazkii.psi.common.legacy.player.ManifestPsiDamageHookTest.xml:5`、`evidence/mutation-early-head-21/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:5`、`evidence/mutation-after-absorption-22/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:5`、`evidence/mutation-owner-guard-23/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:5`、`evidence/mutation-missing-sync-24/TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:5`；本段 evidence 均相对于当前阶段 workspace。
- 对缺失历史输出、错误命名的旧 GREEN、native resolver 的 checksum fallback 与 Gradle offline 边界进行了显式披露，没有把已批准版本选择等同于下载已受 Gradle 验证：`docs/damage-hook-validation.md:114`、`:146`。

## 问题

### Critical（必须修复）

- 无。

### Important（应当修复）

- 无。

### Minor（非阻断）

- **新增启动 fixture 的成功输出仍含 ERROR，且没有自动限制预期诊断。** `src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:66` 的直接 `acceptOptions` 入口在两种顺序下都产生 `MixinBootstrap.doInit() called during a tweak constructor!`（full35 XML：`TEST-vazkii.psi.common.legacy.player.PsiDamageHookTest.xml:52`、`TEST-vazkii.psi.common.legacy.player.ManifestPsiDamageHookTest.xml:49`）。实际变换、能量和网络断言已证明本次不是缺失安装，故不据此阻断；但文档说明不能让未来新增启动错误自动可见。建议后续在证据审计中精确限定允许的这一条诊断，并让额外 ERROR 失败；保留原始日志，不删除 FML streams/Log4j hooks 或降低日志级别。当前边界说明位置：`docs/damage-hook-validation.md:126`。
- **测试输出尚不干净。** full35 两个新增 suite 的 XML `:6`–`:7` 都尝试加载不存在的可选 Fernflower 并报告 `NoClassDefFoundError`；各自 `:172`/`:173` 还输出 native Netty direct-buffer fallback。full35 `output.log:8`–`:10` 保留 inherited Spotless `indentWithSpaces` 与 JDT 版本格式提示。它们未造成真实解码或变换失败，且后两类是既有平台/环境噪声，不能通过升级依赖、扩大 heap 或删除 hooks 来“修复”。建议关闭不需要的可选反编译尝试（继续保留 class export 与 javap 证据），其余在后续工具配置工作中处理或精确记录为已知输出；本任务报告不能称输出零告警。参见 `src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:41`、`docs/damage-hook-validation.md:130`。

## 聚焦检查与验证

- 只因“新增 hook 在 remote/嵌套 overload 下是否误发包、保存或递归”这一具体风险，聚焦检查了 diff 外的 `PsiEnergyRuntime.java:62`、`:94`、`PsiEnergyDeduction.java:20`、`:59`、`PsiPlayerProperties.java:67` 和 `NetworkPlayerPsiSync.java:27`；未发现新生产错误。
- 只因“既有 transport 是否只是 recorder”这一具体风险，聚焦检查了 `LegacyEnergyNetworkScenarios.java:610`；确认使用 native NetworkManager/handlers/dispatcher。
- 只因“注入参数已减伤及附魔随机期望是否成立”这一具体风险，聚焦检查了原生 `EntityPlayer.java:1214`、`EntityLivingBase.java:1203`、`EnchantmentHelper.java:198` 和 full35 导出 javap 的对应方法；未改原生源。
- 直接解析 full35 的 22 份 JUnit XML，合计 **174 tests，0 failures/errors/skips**；两个新增 suite 各一次实际 mixin 应用、23 个 `DAMAGE_CASE` 标记。未重跑测试套件。
- 读取 full35 的原始命令/exit/output，确认 `test --rerun build --offline --no-daemon --max-workers=1` exit0；读取同次 build 配置，确认 `forkEvery=1`、`maxParallelForks=1`、`16m/128m`。
- 对 full35 导出 class 独立执行 SHA-256，结果为 `0ed8dc1ac099af176496e026f1acd165c657860ee099ea204da2e6e8af3987c3`，与记录一致；核对真实 handler 调用发生于 native potion 后、absorption 前。未把二进制提交到工作树。
- 本次没有运行 git 命令，没有改变源码、索引、HEAD 或分支，只写入本审查报告；未读取整个计划或旧阶段工作区。

## 评估

**任务质量：通过（有上述 Minor 输出质量项）。**

**理由：** 实际变换、字面原生结果、身份/remote 边界及真实 owner 网络证据相互支持，未发现需要拦下本任务的规格或行为问题。控制者 clean/full/artifact 验收与实际游戏路径仍按既定边界保留。
