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

## 任务 2：当前恢复分配规则

- [ ] 写缺类断言红灯，建立最小类型后写正常行为红灯，运行 `gradlew.bat test --tests '*PsiRegenerationTest' --offline`。
- [ ] 冷却为 1 的 fixture 在构造时变为 0，同 tick 恢复；冷却 2 变 1，无恢复。先计算 max(0,previousCooldown-1)。例如无 CAD、容量 5000、玩家 100、恢复率 25：冷却 1 输出 playerRegen=25、cadRegen=0。

```java
PsiRegeneration regen = new PsiRegeneration(5000, 100, 0, 0, false, 1, 25);
assertEquals(0, regen.getRegenCooldown());
assertEquals(25, regen.getPlayerRegen());
assertEquals(0, regen.getCadRegen());
```

- [ ] 验证默认 CAD 优先：电池缺口 1、恢复点 1→电池 1/玩家 0；恢复点 3→电池 1/玩家 1；电池缺口 100、恢复点 25→电池 12/玩家 0，cadRegenCost=25。保留 `min(regenLeft, deficit*2)` 与 `min(max(1,cost/2),deficit)` 的原边界，不用 regenRate/2 代替。
- [ ] 验证玩家优先与上限：玩家缺口 10、电池缺口 10、恢复点 25、regenCadFirst(false)→玩家 10/电池 7；maxPlayerRegen=3 改变剩余分配；maxCadRegen=0 禁止电池恢复。负恢复率不产生正恢复；每个修改方法重新计算，不累加先前结果。
- [ ] 验证清除过载：玩家和电池全满、正恢复点→willHealOverflow=true；玩家缺口恰好用完恢复点→false；玩家优先且 wasOverflowed=true 时，清除过载占用 1 个剩余恢复点，再给电池。
- [ ] 根据原源码补充修改顺序 fixture：先 setRegenCooldown(0) 产生结果，再 setRegenCooldown(2)，原 applyRegen 的早返回保留此前结果。保留并明确记录此源码语义，不能静默改变为清空。所有 getter 与修改方法有直接调用测试，不把取消功能冒充为本数值类能力。
- [ ] 实现分配规则；保存红绿证据，运行定向与完整 test/build，自审、独立审查后提交。

