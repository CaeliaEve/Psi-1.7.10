# 精确受伤扣能阶段整体审查 — 2026-10-28

## 范围与结论

审查范围为已接受检查点 `1262e8476138af2e3c1a527c766e24bab5f07ae9` 到
`7584ed792bf4c4ce1658fe1c756e03a5c12f01f4` 的全部 19 个文件改动，包括计划、
生产钩子、early loader、构建与依赖元数据、测试及阶段文档。主视图为本工作区
`review-1262e84..7584ed7.diff`，并逐项读取被截断部分对应的实际 diff/文件。
对照要求是本工作区 `task-1-brief.md`、`global-constraints.md`；已读取
`task-1-report.md`、`task-1-review.md`、`progress.md`，结论由本次检查重新形成，
没有沿用先前审查的严重度。

使用并完整读取
`C:/Users/Caelia/.gemini/config/skills/requesting-code-review/code-reviewer.md`
模板、同目录 `SKILL.md` 和 `verification-before-completion/SKILL.md`。
未派遣代理，未读取其他计划工作区或重审旧归档。为验证具体跨模块风险，聚焦读取了
当前既有 energy runtime、deduction、properties/lifecycle、network transport、
entry preInit 与原生伤害相关源码。

**结论：Critical 0，Important 0，Minor 2。本阶段可继续收尾和后续工作。**
两个延期 Minor 都不承重；结论不代表合并、发布、完整移植或实际游戏验收。

## 优点

- **生产职责清楚，改动集中。** `src/main/java/vazkii/psi/mixins/EntityPlayerDamageMixin.java:16`
  只负责时点，`src/main/java/vazkii/psi/common/legacy/player/PsiDamageHook.java:11`
  只负责现有 IEEP 的类型与 owner 门控，
  `src/main/java/vazkii/psi/common/legacy/loading/PsiEarlyMixinLoader.java:16`
  只负责 early discovery。没有复制扣能计算、网络编码或持久化逻辑。
- **读取的确实是减伤后的当前 float。** 原生
  `build/rfg/minecraft-src/java/net/minecraft/entity/player/EntityPlayer.java:1214`
  与实际导出的方法相互印证：Forge hurt、blocking、ArmorProperties、potion/enchantment
  均先于 handler；导出方法在 bytecode offset 74 调用 potion calculations、77
  写回 slot 2，84 读取 slot 2 传给 86 的 handler，89 才首次读取 absorption。
  `require/expect/allow=1`、不修改参数/取消状态的 callback 与该行为一致。
- **启动顺序的实际失败经过回归约束。**
  `src/main/resources/mixins.psi.json:8` 和 early loader 返回同一个唯一 mixin，
  避免 manifest 空配置先注册时丢失 hook。两个隔离 JVM 分别经过真实 Tweaker
  `--mixin` 优先和 GTNH early loader 优先路径，最终 XML 各记录一次实际应用；
  普通伤害的单包与精确能量断言也约束重复应用。
- **新集成检查真实副作用。**
  `src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookMatrix.java:56`
  使用真实 blocking、ItemArmor、ISpecialArmor、PotionEffect、enchant NBT 和 Forge
  listener，并核对健康、吸收和磨损；`:296` 解码真实 owner FMLProxyPacket，
  `:365` 同时核对 cooldown、snapshot 和无重复/overflow。
- **身份与嵌套过载覆盖了新连接带来的主要风险。**
  `LegacyDamageHookMatrix.java:177` 实际移除/替换 IEEP，并通过原生 clonePlayer
  转移 owner；`:207` 和 `:419` 验证 prepare 后 listener 状态、重新加入的 3 点能量、
  内 deduction → overflow → 外 deduction 的包顺序和最终保存。
  没有为了保留原无钩子 fixture 的预期而跳过新 hook。
- **文档区分了事实与验收边界。**
  `docs/damage-hook-validation.md:119` 明确 remote attack 原生拒绝与另一次反射调用
  实际 native damageEntity 的区别；`:146` 明确 native cache 不受 Gradle strict
  verification 保护；`:175` 起区分控制者重建成品与实现者 full35 成品，未声称
  可复现相同字节或实际游戏已通过。

## 计划对齐与跨模块检查

1. 生产 hook 安装于 EntityPlayer 的实际覆写方法，而非只安装在 EntityLivingBase。
   玩家类型由 mixin target 保证，桥接查询 `getExtendedProperties(KEY)` 后早退，
   没有 attach/init/rebind；boundPlayer 身份检查避免已转移旧宿主损害新 owner。
   原生 `EntityPlayer.java:2262` 的 clonePlayer 会共享并重新 init IEEP，测试确实
   穿过此路径，且与既有 `PsiPlayerLifecycle.java:16` 的 clone listener 一致。
2. `PsiEnergyRuntime.java:94` 继续使用 `PsiEnergyDeduction.java:59` 的 double `0.02`、
   live totalPsi 和 current-energy cap，正数扣能才进入 cd20/sync/shatter 路径。
   incoming payment 被当前能量封顶，因此不触发 CAD 超额付款或递归 overload；
   current3/真实 CAD battery10、zero energy、rounded-zero 都由安装后的原生流程验证。
3. 新 hook 对 native overload 的重入是有意集成。`PsiEnergyRuntime.java:72` 先 prepare，
   `:81` 原生 attack 后才标 overflow/send；listener 写回 3 后的新 hook 会合法扣掉
   这 3。实际包和最终 snapshot 与源码顺序吻合，未发现无限递归或外层覆盖内层状态。
4. `PsiEnergyRuntime.java:89` 的 server/EntityPlayerMP guard 与
   `PsiPlayerProperties.java:67` 的 save guard 保留客户端本地语义。
   批准的 remote fixture 检查 native attack 返回 false 且不变，再反射调用实际变换
   的 native damageEntity；它没有调用 callback，也不能推出正常客户端 attack 扣能。
5. `NetworkPlayerPsiSync.java:27` 仍只发给 owner；既有
   `LegacyEnergyNetworkScenarios.java:610` 使用原生 NetworkManager、
   NetHandlerPlayServer、NetworkDispatcher 与实际 SimpleNetworkWrapper pipeline，
   没有替换成 recorder。新矩阵遍历其他 owner 的剩余 outbound，约束串包。
   `Psi.java:34` 的 preInit 先注册 lifecycle、初始化 network；early hook 在缺失 IEEP
   时直接返回，不在 bootstrap 时主动初始化能量或网络。
6. `build.gradle.kts:51` 只给 MCP fixture 提供 RFG 生成的 SRG→MCP 文件；
   `LegacyDamageHookBootstrap.java:61` 的 PREINIT dev remapper 是测试适配。
   生产 refmap 仍包含 damageEntity→func_70665_d、getAbsorptionAmount→func_110139_bj。
   一个 required PREINIT 配置与 manifest 的 core-plugin/TweakClass/MixinConfigs 均存在。
7. 锁文件保留所有旧 configuration/module/version 对，仅增加既有 UniMixins 的
   compile/AP 使用及精确 AP transitives；verification metadata 增加精确 SHA256，
   没有移除/放宽 verification 或 locking，平台版本未改变。测试的 forkEvery=1、
   maxParallelForks=1、16m/128m 和原生 FML streams/Log4j hooks 未改变。
8. 按批准的平台原生行为核对了 GTNHLib0.11.52 与 GTNHExtLib1.0.5 的 manifest、
   实际 URL/class-origin 日志及 native loader 的 checksum bytecode。Java17 manifest
   分别请求 java-api1.3.5/2.0.1，实际添加 URL 选择 2.0.1-downgraded-17，与文档吻合；
   只有 deploader/fastutil 代表类被记录为来自新增 cache。loader 按
   sha512/sha256/sha1/md5 尝试 sidecar，mismatch 拒绝、缺失 checksum 可 warning 后
   继续；manifest 无内嵌 expected hash。记录的本地 SHA256 是观察身份，不能替代
   upstream trust anchor，Gradle offline 也不约束此 resolver。文档没有掩盖这些限制，
   因而不把批准的版本选择重新列为未授权升级或新增阻断问题。
9. 计划中的独立网络场景文件最终合并到新的 Matrix 并复用原 transport helper，
   launcher 使用 damage-hook 场景分支保留原 run 入口；两项属于合理的局部组织调整。
   原网络 fixture 未膨胀、既有场景没有隐藏新行为。未增加盔甲 DAMAGE/ON_FIRE、
   施法、GUI、渲染等越界功能，5/173、36/38、3/16 的内容覆盖未虚增。

## 问题

### Critical（必须修复）

无。

### Important（应该修复）

无。

### Minor（非阻断）

1. **新增启动 fixture 对允许的 ERROR 尚无自动约束。**
   - File: `src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:66`
     和 `:68`；两条外层测试分别位于 `ManifestPsiDamageHookTest.java:15`、
     `PsiDamageHookTest.java:15`。
   - 问题：直接 acceptOptions 路径仍输出
     `MixinBootstrap.doInit() called during a tweak constructor!`，成功测试未自动限定
     这一条允许的诊断或拒绝其他新增 ERROR。控制者当前 XML 中 manifest-first 的
     `:48`、early-first 的 `:53` 各有且仅有这一条 ERROR。
   - 影响：后续若出现与断言覆盖无关的新启动错误，日志噪声会增加人工识别成本；
     这是诊断回归门控缺口。
   - 严重度判断：**当前不承重。** 本次有真实安装后的 no-op RED、manifest-first RED、
     定位变异失败，以及两种顺序的实际变换/健康/能量/包断言和字节码证据；
     当前结论不依赖“无 ERROR”假设。required hook 缺失或重复会由行为和变换检查
     暴露，且未把 fixture 等同实际 launch。
   - 建议：后续证据审计精确允许该条诊断，并让额外 ERROR 失败；保留原始输出，
     不删除 FML streams/Log4j hooks、不降低日志等级。

2. **不需要的可选反编译尝试产生成功日志噪声。**
   - File: `src/test/java/vazkii/psi/common/legacy/player/LegacyDamageHookBootstrap.java:41`；
     边界记录为 `docs/damage-hook-validation.md:126`。
   - 问题：class export 打开后仍触发缺失 Fernflower 的可选反编译探测。
     控制者两份新增 suite XML 的 `:6`–`:7` 均记录 optional Fernflower 加载失败及
     `NoClassDefFoundError: ...IResultSaver`。Netty direct-buffer fallback 分别位于
     `:172`/`:173`；控制者 full/output.log `:8`–`:10` 还保留既有 JDT/Spotless 提示。
   - 影响：可选工具缺失被混在成功运行中，增加阅读和自动诊断成本，不能称为输出
     零告警。后两类是已知平台/构建环境输出，不是本次生产失败。
   - 严重度判断：**当前不承重。** 缺的是可选反编译器，class export 与 javap 已实际
     使用；原生变换、实际网络解码和完整 build 的证据成立，没有实际内容被跳过。
   - 建议：后续关闭无用途的 optional decompile，保留 class export/javap；
     对其余已知输出精确记录或单独维护工具配置，不为消除噪声升级平台、扩大 heap
     或移除原生 hooks。

## 验证证据与本次只读复核

- 完整读取控制者 `evidence/controller/clean/command.json`、`exit.txt`、`output.log`
  与 `outputs-after-clean.json`：先执行 spotlessApply clean，exit0，四处
  main/downgraded/fixture/JAR 输出全部不存在。再完整读取同目录 `full/` 的命令、
  exit 和输出：`test --rerun build --offline --no-daemon --max-workers=1`，
  exit0，BUILD SUCCESSFUL，1m48s。环境为 JDK25.0.2 与既定 8m/64m Gradle options。
- 本次直接解析控制者 22 份原始 JUnit XML，结果为 **174 tests、
  0 failures/errors/skips**；把原始 testcase classname/name/count 与本阶段 controller
  baseline 的 172 项逐名比较，**172/172 保留，无差异**。两份新增 XML 各实际
  `Mixing EntityPlayerDamageMixin` 一次，`DAMAGE_CASE` 23 次（22 个受伤案例加
  未受伤的 transfer destination）。这些是复核控制者运行证据，未重复全量测试。
- 读取 controller `final-artifact.json`、locks 与 production metadata，核对
  36 个 CAD source/disk/JAR/HEAD 原字节、18 个 reference 源不变和生产 identity 记录。
  本次又直接打开实际最终 JAR，独立检查 **72/72 base classes major52**、
  **70 个 common/API/entry/loading/mixin 类无禁止的 client/LWJGL/GLStateManager
  直接符号**，三份 manifest/config/refmap 与 audit 完整匹配。
- 本次直接计算实际最终 JAR SHA256：
  `005bf631ac6497305e741a4fc6ac78a93bdc00963496df655d3c5bc95a0586bd`。
  它与 controller audit、阶段文档一致。实现者 full35 是另一个有单独身份的构建，
  不用其旧 hash 代替此成品。
- 本次对 controller 保留的
  `preserved-root-runtime/.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class`
  执行 javap，复核前述实际调用位置；其 SHA256 为
  `384cf5c0cc1dcc738d9735a1ba1196fb38284bb274cf4f226b9b01549c300b19`。
  同时读取 full35 的独立 javap，后者 class SHA256 为
  `0ed8dc1ac099af176496e026f1acd165c657860ee099ea204da2e6e8af3987c3`。
  不将两个不同运行的二进制身份混为一谈，也不把它们提交到源码。
- `git diff --check BASE..HEAD` 无输出；`git diff f3d9807..7584ed7 -- src build...`
  无输出，确认控制者构建后仅文档更新。HEAD 仍为指定的 `7584ed7`，
  生产/构建文件无未提交改动。最后 status 中的 untracked `docs/reviews/damage-hook/`
  已由控制者确认是其创建的归档 README，本审查未创建、读取或修改它。
  本审查唯一写入是本 ignored 报告；源码、索引、HEAD 和分支未改变。

## 建议与评估

**本阶段可以继续吗：是。**

精确时点、owner 身份、当前能量上限、原生副作用、真实 owner 包及嵌套 overload
都有实际变换和行为证据支撑；控制者已独立完成从输出不存在开始的完整回归与成品
核对，未发现需先修复的 Critical/Important。两个 Minor 可按 ledger 延期维护，
不需要为本阶段结论重跑完整测试。

接下来可按计划完成当前阶段的文本证据归档、SHA256 manifest 和 staged/HEAD blob
核验，并记录本次整体审查结论。实际游戏 launch、生产混淆路径、真实客户端、
专服、多人/reconnect、Angelica GL 和剩余完整内容仍未验收；本报告不作通过声明，
也不授权或要求合并、推送、发布。
