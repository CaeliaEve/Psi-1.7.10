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

## 任务 1：隔离的玩家存档状态

- [ ] 写缺类与初始值测试，运行 `gradlew.bat test --tests '*PlayerPsiStateTest' --offline` 保存预期红灯，再定义类并改用直接调用。

```java
PlayerPsiState state = new PlayerPsiState();
assertEquals(0, state.availablePsi());
assertEquals(0, state.regenCooldown());
assertFalse(state.overflowed());
```

- [ ] 写真实 NBT fixture：availablePsi=1234、regenCd=17、overflowed=true；六个锚点坐标/角度/时间字段以及 customData 和未知根字段均保留。读取再写回，按标签内容逐项断言；新增状态写出原已知标签默认值。
- [ ] 实现 read/write。原字段名为 availablePsi、regenCd、overflowed、eidosAnchorX/Y/Z、eidosAnchorPitch/Yaw、eidosAnchorTime、customData；锚点字段本计划仅存储，不注册空 Eidos 行为。已知能量字段更新覆盖旧值；其他原标签不因修改能量被丢弃。读取保留原 getInteger/getBoolean 默认读取语义，不以新格式标记替换旧字段。
- [ ] 写复制隔离测试：读入后修改输入根与嵌套 customData；修改 write() 输出；修改 copy() 的能量与 customData；各次修改均不能影响另一持有者。实现所有 NBT 边界深拷贝。临时施法上下文、扣能动画和循环状态不序列化。
- [ ] 运行定向测试、完整 `test build --offline`，检查 Java 8/common 隔离，自审、独立审查后提交。

## 来源与默认值补充

源码 `PlayerData.java:635-665` 将锚点 X/Y/Z/Pitch/Yaw 写成 Double，Time 写成 Int；
新增状态也写出这些已知锚点的零默认值。读取已有锚点字段后保留其数据，不能在
仅修改能量时把锚点重置为零。锚点仍只作为存档数据，没有新游戏行为。

`customData` 在原构造器中为 null，`writeToNBT` 仅在非 null 时写出；
`getCustomData`（原源码 617-621 行）会懒初始化空 CompoundTag；`readFromNBT`
即使标签缺失也通过 getCompound 得到非 null 的空 compound。保留这一区别：
新实例在首次读取/访问/设置 customData 前可以没有该标签；getter 返回独立的空
副本并初始化内部数据，读取缺省存档之后写回包含空 customData。最小状态 API
仍严格隔离所有 NBT 边界，不能用源 getter 的共享可变引用绕过深拷贝契约。
真实 PlayerData 扩展 API 的可修改 getCustomData 行为由后续玩家适配器接入。

