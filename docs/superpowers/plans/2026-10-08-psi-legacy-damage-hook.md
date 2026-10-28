# 精确受伤扣能实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 让原生 Forge 1.7.10 玩家伤害流程在减伤后、吸收前按现代 Psi 行为扣能、保存并向正确玩家同步。

**架构：** 在 EntityPlayer.damageEntity 首次读取吸收量前注入窄 Mixin，把当时的伤害参数交给既有 PsiEnergyRuntime.damage。桥接只查询已经注册且绑定当前玩家的属性，不创建、重绑或转移属性。通过真实 UniMixins/LaunchWrapper 变换原生 EntityPlayer 后运行集成测试。

**技术栈：** Forge 10.13.4.1614、GTNH conventions 2.0.27、UniMixins 0.3.1、Java 8 成品、JDK 25 构建、JUnit 5。

## 全局约束

- 工程 E:/codex/Psi-1.7.10，分支 port/legacy-foundation；已批准路线 A、完整移植、Angelica 必需依赖。
- 保留现有 172 个测试的名称和数量；原有无 Mixin fixtures 只验证独立 API，新的伤害集成必须实际安装钩子。
- 不更改参考 Psi/Angelica 源，不重编码 36 个 CAD JSON，不升级平台依赖，不关闭或放宽 dependency verification/locking。
- 保留 forkEvery=1、maxParallelForks=1、16m/128m 测试 heap；不删除原生 Log4j hooks/FML streams，不扩大 heap。
- 成品基础 Psi 类全部 major52；common/API/entry/loading/mixin 不直接引用 client、LWJGL 或 Angelica GLStateManager。
- 钩子只处理玩家，不改变原生伤害值、健康损失、吸收、盔甲磨损、取消或 invulnerability 流程。
- 扣能取 Forge hurt modifiers、blocking、普通/特殊盔甲、药水/附魔减伤之后、absorption 之前的浮点伤害，沿用 double 0.02、当前玩家能量限额、cd20、sync=true、shatter=true。
- 属性缺失、类型不符或 boundPlayer() != 当前受伤玩家时早退，不 attach/init/rebind，不误扣转移后的宿主。
- 客户端沿用本地扣能语义，不发送服务器包、不写服务器持久快照。
- 不实现空的盔甲 DAMAGE/ON_FIRE 事件、施法、GUI、渲染或其他术式；完整移植尚未完成。
- 不推送、合并或发布，不把受控 fixtures 称为实际客户端/专服/多人验收。

## 文件职责

- 创建 src/main/java/vazkii/psi/mixins/EntityPlayerDamageMixin.java：唯一精确伤害注入。
- 创建 src/main/java/vazkii/psi/common/legacy/player/PsiDamageHook.java：属性身份门控及既有运行时/网络调用。
- 创建 src/main/java/vazkii/psi/common/legacy/loading/PsiEarlyMixinLoader.java：FML/UniMixins early loader，确保 EntityPlayer 首次加载前注册。
- 创建 src/main/resources/mixins.psi.json：required=true、JAVA_8、生产 refmap、明确注入数量；early loader 与配置共同保证两侧安装。
- 修改 gradle.properties：usesMixins=true、mixinsPackage=mixins、coreModClass=common.legacy.loading.PsiEarlyMixinLoader；其余平台版本保持。
- 必要时修改 build.gradle.kts、gradle.lockfile、gradle/verification-metadata.xml：annotation processor/refmap 与确有需要的新依赖；基于实际解析校验。
- 创建 src/test/java/vazkii/psi/common/legacy/player/PsiDamageHookTest.java：外层 JUnit 行为入口。
- 创建 LegacyDamageHookBootstrap.java（release8）：在目标首次加载前启动真实 UniMixins，使用生产 early loader/config/refmap。
- 创建 LegacyDamageHookScenarios.java：原生伤害、减伤、身份和过载顺序。
- 创建 LegacyDamageHookNetworkScenarios.java：实际 SimpleNetworkWrapper/Forge 通道到所属玩家的编码载荷。
- 修改 LegacyForgeFixtureLauncher.java：增加显式 runWithDamageHook 入口，保留既有 run 入口；共同 URL 收集仅做必要复用。
- 修改 LegacyForgeFixtureRuntime.java：新增 damage-hook- 场景路由；不改既有场景语义。
- 仅必要时提取原 LegacyEnergyNetworkScenarios 的原生网络测试 helper 到独立 release8 fixture；不重构生产网络。
- 更新 docs/damage-hook-validation.md、docs/progress.md、docs/parity-status.md：最终验收事实和边界。

## 验证环境

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
```

每次 RED/GREEN 保存完整命令、环境、exit、输出、XML，以及当次全部相关源码/config/build 文件快照至本计划 workspace/evidence。编译错误、缺类或启动失败不是行为 RED。

## 任务 1：原生减伤后受伤扣能与真实启动链

**文件：** 上述生产钩子、early loader、Mixin/config/build、fixtures/tests、阶段文档。生产文件约束从本任务与全局约束一起读取，不读取整段历史。

### 已验证接口与源顺序

```java
PsiEnergyRuntime.damage(PsiPlayerProperties properties, float amount, PlayerPsiSync sync);
NetworkPlayerPsiSync.INSTANCE;
PsiPlayerProperties.KEY;
properties.boundPlayer();
```

PsiPlayerProperties.get(player) 是纯查询，缺失或错误类型会抛 IllegalStateException；桥接可先查询 player.getExtendedProperties(KEY) 并检查类型/owner，不能借 attach 容错。

现代参考：Fabric/src/main/java/vazkii/psi/fabric/mixin/MixinLivingEntityDamage.java 与 Xplat 的 PlayerDataHandler.onEntityDamage/PlayerData.damage。旧平台的权威源：build/rfg/minecraft-src/java/net/minecraft/entity/player/EntityPlayer.java、EntityLivingBase.java、net/minecraftforge/common/ISpecialArmor.java。

原生 EntityPlayer.damageEntity 调用顺序：ForgeHooks.onLivingHurt → 非 unblockable 的 blocking → ArmorProperties.ApplyArmor → applyPotionDamageCalculations → 保存减伤后 float → 首次 getAbsorptionAmount → 吸收与健康。玩家覆写此方法，不能仅注入 EntityLivingBase。

### 步骤

- [x] **1. 先写原生行为测试与启动 fixture。** 测试通过实际 attackEntityFrom 进入原生 EntityPlayer.damageEntity；不覆写 attackEntityFrom/damageEntity，不合成事件替代原生伤害，不直接调用注入 callback。Mixin 启动必须在 fixture/runtime/EntityPlayer 首次加载之前发生。

```java
// 示例核心断言；fixture 创建真实 WorldServer 和原生 EntityPlayerMP。
properties.state().availablePsi(1000);
player.setHealth(20F);
assertTrue(player.attackEntityFrom(new DamageSource("psi_test"), 4F));
assertEquals(600, properties.state().availablePsi());
assertEquals(16F, player.getHealth());
assertEquals(20, properties.state().regenCooldown());
assertEquals(600, player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
    .getCompoundTag("PsiData").getInteger("availablePsi"));
```

示例 NBT 字段必须从既有 PlayerPsiState.write 的实际 schema 核对后使用。测试 expected 由原生源手算字面值，不调用生产扣能计算器推导 expected。

- [x] **2. 完成最小启动脚手架并取得真正 assertion RED。** 可以先放空桥接/无行为注入签名让正式 Mixin 启动成功；先有测试且保存此源码状态。记录处理器、生成 JSON/refmap、manifest、early loader、Proxy 的真实链。普通类 annotation、手动 callback、仅检查 JSON 不算安装验证。

```powershell
./gradlew.bat test --tests '*PsiDamageHookTest' --rerun --offline --no-daemon --max-workers=1
```

核心 RED 预期：正确安装的原生流程仍保留 1000，而测试要求 600；健康仍为 16。若平台启动失败，独立保存诊断，先修启动再取得此 RED。使用必要新构件时允许联网正常更新精确锁/校验，不升级旧构件；ASM-debug-all 5.0.4 是 conventions 开启 Mixin 时的真实请求，不能随意替换。

- [x] **3. 实现最小生产钩子。** 注入参数读取的是同一方法已经被减伤覆盖的 float，明确 require=1、expect=1、allow=1；最终以变换后实际方法证明参数与位置正确。

```java
@Mixin(EntityPlayer.class)
public abstract class EntityPlayerDamageMixin {
    @Inject(method = "damageEntity(Lnet/minecraft/util/DamageSource;F)V",
        at = @At(value = "INVOKE", target =
            "Lnet/minecraft/entity/player/EntityPlayer;getAbsorptionAmount()F", ordinal = 0),
        require = 1, expect = 1, allow = 1)
    private void psi$damage(DamageSource source, float amount, CallbackInfo ci) {
        PsiDamageHook.onPlayerDamage((EntityPlayer) (Object) this, amount);
    }
}
```

```java
public static void onPlayerDamage(EntityPlayer player, float amount) {
    IExtendedEntityProperties registered = player.getExtendedProperties(PsiPlayerProperties.KEY);
    if (!(registered instanceof PsiPlayerProperties)) return;
    PsiPlayerProperties properties = (PsiPlayerProperties) registered;
    if (properties.boundPlayer() != player) return;
    PsiEnergyRuntime.damage(properties, amount, NetworkPlayerPsiSync.INSTANCE);
}
```

Mixin 和桥接引用保持 Java8/两侧安全；不加载 client 类。early loader 实现 IFMLLoadingPlugin 与 IEarlyMixinLoader，返回该生产 config 与唯一 mixin 名，空 transformer/setup/accessTransformer 项。不要引入无用途的 plugin 或独立 Mixin source set。核对 conventions 配置和 UniMixins 的实际 early prepare 行为并记录。

- [x] **4. 按 TDD 补齐精确时机与身份场景。** 每个新测试先写清它能抓的现实破坏；在绿灯后需要用聚焦变异验证的，保存变异源码和失败输出。原生 source 手工核对盔甲/药水/附魔浮点截断期望，报告中给计算过程。

必需可观察行为矩阵：

| 场景 | 必需断言 |
| --- | --- |
| 普通 damage4，总量5000，当前1000 | 扣400→600；health20→16；cd20；持久快照 |
| blocking damage4 | reduced2.5；扣250→750；health17.5 |
| 普通盔甲 | 使用真实 ItemArmor；按减伤值扣能；健康和真实 stack 磨损保持 |
| ISpecialArmor | 使用具体原生 armor fixture；非简单 vanilla armor 点数；扣减伤值、磨损；完全抵消时不扣不设cd不发包 |
| resistance/enchantment | 真实 PotionEffect 与真实 enchant NBT；固定随机种子（如原生附魔机制需要）；手算 reduced 浮点和截断；避免测试 getter 自己 |
| absorption | damage4/absorption3 仍扣400，health19/absorption0；全吸收也扣能 |
| hurt modifier/cancel | 真实 MinecraftForge.EVENT_BUS listener 修改 event amount；按修改后再减伤；cancel/amount0 不扣不设cd不发包 |
| invulnerability | 原生 player.attackEntityFrom 返回 false；不扣不保存不发包 |
| 能量限额/CAD | current3/damage4 只扣3；不消耗电池、不递归过载；0与扣能舍入为0保持状态 |
| 缺/错误属性、旧宿主 | 真实无属性/foreign IEEP/转移后的旧玩家伤害不创建属性，不重绑，不改新宿主状态；原生健康变化照常 |
| 客户端 | remote 世界的原生玩家伤害本地能量变化符合现代语义；不写服务器 snapshot、不发服务器包 |
| 实际 owner 网络 | 使用真实 SimpleNetworkWrapper/FML outbound/native handlers，解码 deduction：1000→600、cd20、shatter=true；无 overflow；另一个玩家无包 |
| 过载及事件顺序 | 实际 PsiEnergyRuntime.deduct 触发 native psi_overload；在 LivingHurt listener 中可观察 prepare后 state；listener 将能量改3时原生 incoming hook 合法扣这3，再完成 outer overflow/send/save；明确实际嵌套包顺序，最终持久状态，无无限递归 |

已有无钩子 overload fixtures 继续作为既有 API 测试；新增 overload integration 必须真的安装钩子，不能为了沿用旧3/9预期而隐藏钩子。测试分组限于新 fixtures，不膨胀原793行网络 fixture。

- [x] **5. 运行 targeted GREEN 后完整回归和 build。** 保存最新源码快照与 XML。无需每次编辑完整回归；提交前一次完整。格式化配置必须继续适配当前纯 Java 工程。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --tests '*PsiDamageHookTest' --rerun --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
```

对比基线 XML 保留全部172测试。检查成品 Mixin/refmap/manifest 的生产映射与 early discovery 入口；保留实际变换后的 EntityPlayer 输出作为本地二进制证据及 hash，不将其与 Minecraft 类提交进仓库。

- [x] **6. 自审、文档与提交。** 报告细分：RED/GREEN行为证据、Mixin启动与配置链、原生计算期望、过载顺序、新构件变动、测试数量、成品验证边界。仅改进度中已实际通过部分；173术式/36组件/3消息计数不因此虚增。

```powershell
git add gradle.properties build.gradle.kts gradle.lockfile gradle/verification-metadata.xml src docs/damage-hook-validation.md docs/progress.md docs/parity-status.md
git commit -m 'feat: deduct Psi after native player damage mitigation'
```

只暂存真实改动及文本，不添加导出的 Minecraft class、jar或heap dump。将报告写入 task-1-report.md；回传 DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED、提交、测试一句话与疑虑。

## 控制者验收与收尾

- [x] 从 dispatch BASE 到实现 HEAD 生成 diff 包，独立任务规格/质量审查。
- [x] 修复发现必须交实现者，聚焦验证、修复 diff 与定向复审。
- [x] 独立执行 spotlessApply clean；确认 production/downgrade 输出不存在，再 test --rerun build。
- [x] 核对 major52、common/client隔离、36资源 source/disk/JAR/HEAD 原字节、现代参考源未变、config/refmap/manifest、172测试保留。
- [x] 整体审查本阶段全部变化及跨阶段能量/network边界，处理承重发现。
- [x] 归档本计划原始文本证据与 SHA-256 manifest，验证 staged/HEAD Git blob；二进制保持本地并记录hash。保留旧工作区和有唯一二进制证据的新工作区。
- [x] 记录最终jar hash、审查结论和仍未验收的实际游戏路径，不称完整移植已完成。
