# 玩家能量迁移：源码行为记录

这是后续能量与玩家存储计划的输入，尚未实现或验证游戏行为。整体路线和完整内容范围仍以已批准设计为准。

## 来源

源码根为 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/`。

- `common/core/handler/PlayerData.java`：tick、扣能、溢出伤害与持久化。
- `api/cad/RegenPsiEvent.java`：冷却和恢复分配的实际算法。
- `common/attribute/base/ModAttributes.java`：默认容量 5000、每 tick 恢复 25。
- `common/spell/PsiSpellCosts.java`：CAD 效率与子弹消耗倍率。
- `common/core/handler/PlayerDataHandler.java`：登录、伤害、跳跃、维度事件。
- NeoForge/Fabric 的 `PsiPlayerDataStorageService`：均要求死亡时复制存储。

## 必须保留的行为

1. 新 `PlayerData` 的 availablePsi 为 0；不能未经依据改为初始满能量。容量与恢复率来自玩家属性，1.7.10 用真实属性或对应可配置规则，并保留扩展修改能力。
2. tick 先将超过当前容量的能量截断。CAD OVERFLOW 为 -1 时将玩家能量置满；CAD storedPsi 为 -1 时扣能直接返回。两处 -1 的含义和触发位置分别测试。
3. 恢复冷却先计算 `max(0, previousCooldown-1)`，值变成 0 的同一 tick 即恢复。取消恢复事件时不改变冷却、能量和电池。
4. 默认先恢复 CAD 电池，再恢复玩家。电池缺口每单位消耗 2 个恢复点，正数的单个恢复点仍可恢复 1 单位电池；不能直接以 `regenRate/2` 概括边界。
5. 玩家恢复后仍有正恢复点才清除 overflowed；如果此前处于过载，清除状态会消耗 1 个剩余恢复点。恢复顺序、上限和恢复率均可通过事件修改。
6. 扣能先从玩家减去消耗，冷却取现有值与请求值的最大值。不足部分由 CAD.consumePsi 消耗电池；剩余值仅在非 shatter 时造成伤害和设置过载。普通伤害量为 overflow/125，循环施法为 overflow/50，实际伤害只在服务端执行。
7. 受到伤害的扣能为 `int(totalPsi * 0.02 * damage)`，不超过当前 availablePsi；冷却为 20，shatter=true，避免再造成过载伤害。
8. 实际消耗：没有 CAD 或效率 0 时原值；效率 -1 返回 -1；其余为 `int(cost/(efficiency/100.0)*bulletModifier)`。子弹倍率只有符合原容器条件时适用。不能将 -1 当成普通负数扣能。

## 旧平台存储与同步

使用 IExtendedEntityProperties 注册并绑定玩家；实体构造、克隆、登入、重生、维度切换各有独立验证。读取旧 `PlayerPersisted/PsiData` 数据，不能把原版 transient loopcast/延迟上下文误当永久存档。

持久字段使用原标签：availablePsi、regenCd、overflowed、eidosAnchorX/Y/Z、eidosAnchorPitch/Yaw、eidosAnchorTime、customData。customData 和未识别扩展标签须深拷贝保留。Eidos 锚点不能在尚未接入其执行逻辑时被删除。

全量状态、扣能变化和过载事件使用服务端权威的 SimpleNetworkWrapper 消息；客户端 HUD 的 deductions/lastAvailablePsi 属于显示状态。网络包边界、游戏线程投递和重复执行在实际接入时验证。

## 后续测试输入

- 无 CAD 的容量截断、恢复、冷却 1→0、取消事件。
- 电池缺口 1 / 恢复点 1、3、25；玩家与电池恢复顺序及事件上限。
- 玩家 100、消耗 150、电池 20：玩家 0、电池 0、剩余伤害 30/125；循环为 30/50；shatter 不造成该伤害。
- 满电池、满玩家且 overflowed=true：仍有恢复点时清除过载。
- 死亡复制和存档重读保持自有进度/自定义数据，修改副本不影响旧玩家。
- 不依赖客户端类型的类加载与真实 Forge 事件注册；不能将隔离单元测试称为专服启动。

在编译器基础计划通过后，将以上记录细化成测试先行的独立实施计划；不提前注册空 CAD 或假施法效果。
