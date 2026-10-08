# Psi 1.7.10 第一阶段：玩家能量计算与持久状态计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法跟踪进度。

**目标：** 保留当前 Psi 的玩家能量存档、可修改恢复分配与扣能/过载计算，为真实 Forge 玩家属性和 CAD 接入提供经过行为验证的实现。

**架构：** 状态使用真实旧版 NBT，计算输入是当前容量、恢复率及电池数值快照。恢复分配保持原事件的可修改计算规则；扣能返回应当由服务端适配器应用的电池请求和伤害结果。此计划不注册无行为的 CAD，也不把数值测试称为游戏施法验证。

**技术栈：** 已锁定 Forge 1.7.10/Angelica 构建、NBTTagCompound、JUnit 5、Java 8 基础字节码。

## 前置条件与约束

- 基础编译器四项任务及整体审查通过后才执行。保留既有构建、锁与依赖校验，不提前修改 Psi 入口或玩家事件注册。
- 用户已批准的设计见 `docs/approved-design.md`；源码行为及真实 Forge 生命周期记录见 `docs/player-energy-backport-notes.md`。
- 来源根为 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`；行为基准为 `common/core/handler/PlayerData.java`、`api/cad/RegenPsiEvent.java` 与 `common/spell/PsiSpellCosts.java`。只移植本计划明确列出的能量逻辑，不建立现代 Minecraft API 仿真层。
- 持久化新玩家初始 availablePsi=0、regenCd=0、overflowed=false；属性适配器的原默认容量 5000、恢复率 25 在真实玩家绑定计划落实，不能把状态构造器写成初始满能量。
- 存档与计算不引用客户端、GLSM、LWJGL 或世界静态单例。世界伤害、同步、循环状态、死亡/维度绑定、真实 CAD 属性和全量扩展事件仍由接入计划验收。
- 每个任务保存红绿日志/XML。新增类先用反射缺类的明确断言失败，类存在后改为直接调用；已有行为先写失败测试。最终按真实测试结果和产物检查报告范围。

## 文件与接口

生产类均在 `src/main/java/vazkii/psi/common/legacy/player/`，测试位于对应 `src/test/java` 包。

| 文件 | 职责 |
|---|---|
| `PlayerPsiState.java` | 能量、冷却、过载、自定义数据及原存档扩展的隔离持有者 |
| `PsiRegeneration.java` | 当前恢复事件的可修改数值分配，不执行电池或玩家副作用 |
| `PsiEnergyDeduction.java` | 玩家先扣能、电池补足、冷却及过载结果计算 |
| `PlayerPsiStateTest.java` | 初始值、真实 NBT 往返、扩展与复制隔离 |
| `PsiRegenerationTest.java` | 冷却、单双恢复点、恢复顺序、限制、重复修改语义 |
| `PsiEnergyDeductionTest.java` | 电池请求、过载伤害、shatter、无限电池与伤害扣能 |

`PlayerPsiState` 的最小契约：构造器无参数；`availablePsi()` / `availablePsi(int)`、`regenCooldown()` / `regenCooldown(int)`、`overflowed()` / `overflowed(boolean)`；`read(NBTTagCompound)`、`write()` 返回独立 NBTTagCompound、`copy()`；`customData()` 返回独立副本、`customData(NBTTagCompound)` 隔离入参。这不是绑定 EntityPlayer 的完整 PlayerData API。

`PsiRegeneration(int playerCapacity, int playerPsi, int cadCapacity, int cadPsi, boolean wasOverflowed, int previousCooldown, int baseRegenRate)`。数值 getter 和修改方法采用源类名称：getPlayerPsiCapacity/getPlayerPsi/getCadPsiCapacity/getCadPsi/getBaseRegenRate/getPreviousRegenCooldown/wasOverflowed/getRegenRate/getRegenCooldown/getPlayerRegen/getCadRegen/getCadRegenCost/willHealOverflow/getMaxPlayerRegen/getMaxCadRegen/willRegenCadFirst；setRegenCooldown/addRegen/removeRegen/setMaxPlayerRegen/setMaxCadRegen/regenCadFirst。类本身不发布 Forge 事件、不处理取消；接入计划中的真实可取消事件持有并转发这个计算对象，取消时不应用其结果。

`PsiEnergyDeduction.deduct(PlayerPsiState state, int amount, int cooldown, int cadStoredPsi, IntUnaryOperator consumeBattery, boolean loopcasting, boolean shatter)` 返回不可变 `Result`：previousPsi/availablePsi/regenCooldown/batteryRequested/overflowRemaining/overflowDamage/becameOverflowed/skipped。电池函数入参是不足部分，返回未满足部分；只在不足且电池存在时调用。没有 CAD 使用 cadStoredPsi=0、consumeBattery=null；非 null 函数表示真实 CAD 存在，即使它的电池当前为 0，也应保留原消费查询。`damageDeduction(int totalPsi, int availablePsi, float damage)` 返回按原公式截断且不超过 availablePsi 的非负伤害扣能值。

## 任务 3：扣能、电池及过载结果

`Result.becameOverflowed` 表示本次扣能执行了原源码的非 shatter、正剩余过载分支，供服务端伤害/同步适配器使用；玩家此前已经 overflowed 时，再次触发该分支仍返回 true。短路、shatter 和无剩余过载返回 false，既有过载状态保留在 state。

- [ ] 写明确缺类失败，定义类型后用真实 PlayerPsiState 及简单电池数值 fixture 写行为红灯。运行 `gradlew.bat test --tests '*PsiEnergyDeductionTest' --offline`。
- [ ] 玩家 100、消耗 150、电池 20：玩家为 0，请求电池 50，电池函数消费 20 后返回 30，普通伤害为 30/125；循环为 30/50。冷却取既有与请求最大值。输出不足部分、伤害与新过载状态，state 与 Result 值一致。

```java
PlayerPsiState state = new PlayerPsiState();
state.availablePsi(100);
PsiEnergyDeduction.Result result = PsiEnergyDeduction.deduct(
    state, 150, 20, 20, requested -> requested - 20, false, false);
assertEquals(0, state.availablePsi());
assertEquals(50, result.batteryRequested());
assertEquals(30, result.overflowRemaining());
assertEquals(0.24F, result.overflowDamage(), 0.000001F);
assertTrue(state.overflowed());
```

- [ ] 验证 shatter=true：仍扣玩家/电池与更新冷却，但不制造新过载或伤害；既有 overflowed=true 不被扣能清除。电池足够与玩家足够的 fixture 不产生过载，玩家足够时不调用电池函数。
- [ ] 有 CAD（consumeBattery 非 null）且 cadStoredPsi=-1 时完整短路：玩家、冷却、过载均不变，不调用电池函数，Result.skipped=true。无 CAD（consumeBattery=null）时直接保留不足部分并计算过载，不尝试调用 null。电池容量 -1 的 tick 置满逻辑属于真实恢复适配器，不能误用为 storedPsi=-1 的同一判断。
- [ ] damageDeduction 使用 `(int)(totalPsi * 0.02 * damage)`，容量 5000/伤害 1.5→150；availablePsi=40 时结果 40；无正扣能时结果 0。真实伤害调用使用 cooldown=20、shatter=true，在玩家绑定计划接入。
- [ ] 扣能纯计算不调用 World、EntityPlayer.hurt/attackEntityFrom 或任何网络/客户端对象；Result 的 damage 只能由服务端接入层应用。测试可观察电池函数实际数值变化，不能仅断言调用次数。
- [ ] 保存红绿日志；完整 `gradlew.bat test build --offline`、产物检查及独立审查后提交。三项全部通过后做一次整体审查，更新状态与范围记录。

## 接入顺序与验收边界

本计划之后立即进入真实 Forge 玩家绑定与 CAD/网络闭环计划：IExtendedEntityProperties、两个事件总线、5000/25 可修改玩家属性、取消恢复事件、服务端 tick 与伤害、死亡深拷贝和维度转交、真实 CAD 电池与效率、SimpleNetworkWrapper 同步。该计划须使用已核对的 clonePlayer 实际语义，不能假设维度转交已经有两个独立属性对象。

完整移植仍覆盖全部当前内容和 173 个术式组件。数值结果、NBT 与构建通过不等于客户端、专服、多人或游戏施法通过。源整数极值、定义扩展及全部事件集成继续纳入最终验收，不能凭通常容量的 fixture 宣称所有配置组合已验证。
