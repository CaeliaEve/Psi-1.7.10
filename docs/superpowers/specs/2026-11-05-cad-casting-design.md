# CAD 费用、服务端施法与编程设计

日期：2026-11-05。依据已批准的路线 A 和持续完整移植授权执行。
本规格是完整移植中的下一段，最终目标仍由 `docs/approved-design.md` 定义。

## 上下文与方案

当前已有原生玩家能量、CAD 属性与电池、弹仓、术式 NBT 和 30 个组件行为；
CAD 右键尚未接入执行。本段采用源码的费用、事件和容器分派顺序，
复用这些真实接口。直接在物品中混入编译/扣能会扩大 ItemCAD 的职责；
绕过容器直接执行则不能承接后续特殊子弹。因此采用一个窄的施法协调器，
与栈绑定的容器执行接口分开。

## 元数据与费用

在已有 SpellMetadata 上补齐源 EnumSpellStat、原始整数、double 倍率、
flag 和 errorsSuppressed。现有简便 getter/add 方法继续使用同一份数据。
getStat 按 Java double→int 截断；evaluateAgainst 对倍率结果向上取整，
逐项比较 COMPLEXITY/POTENCY/PROJECTION/BANDWIDTH，CAD 的 -1 表示无限。
COST 不参与 CAD 属性准入。整数加法溢出继续抛既有编译异常。

ItemCAD.getRealCost 保留源分支：无 CAD 返回原费用；EFFICIENCY=-1 返回 -1；
0 直接返回原费用；否则费用除以效率百分比，再乘容器费用倍率并截断。
施法中的 reservoir 在此结果后扣除并以零为下限。

## 服务端施法

可变 SpellContext 保存文档、已编译术式与当前玩家/焦点/loop 索引，
执行时转为已有不可变 SpellCastContext。编译仍使用真实默认 registry，
不增加空行为；不引入 UUID-only 缓存，避免编辑后误用旧术式。
普通子弹实现 castSpell，安全执行已编译术式，向施法者投递 Debug 聊天，
并捕获已知 SpellRuntimeException 反馈。其他未实现的预测/延迟功能不计入验收。

ItemCAD.cast 委托 common 协调器；仅服务端执行和扣能。检查真实玩家、
overflow、正可用能量、CAD 与有效术式，编译后检查属性，随后发布 Forge
可取消 PreSpellCastEvent。事件可更改 cost/cooldown/sound/particles、
spell 和 context。取消仅反馈 cancellationMessage，不扣费/执行/发后事件。
成功则先经 PsiEnergyRuntime 扣能并同步，再发声、分派容器，最后发 SpellCastEvent。
cost 为零不扣能、不发射击音；执行期已知术式错误保留已支付费用。

CAD.onItemRightClick 要求传入栈与整库存唯一 CAD 为同一实例，
从真实弹仓取当前子弹并调用上述路径。多 CAD/弱 CAD 的反馈使用源码翻译键。
FakePlayer、方括号名称及 ComputerCraft 名称按源规则拒绝。

## CAD 接受编程

ItemCAD 提供栈绑定 ISpellAcceptor，只作为 Programmer 接收端，不作为弹药。
getSpell/containsSpell 保留源 CADData 的默认空语义；
requiresSneakForSpellSet 返回 true。setSpell 取得当前子弹副本，
委托其真实 acceptor 后写回同一槽，成功后设置该玩家 CAD 物品十 tick 冷却。
没有有效子弹或编码失败均不设置冷却，不破坏原 CAD/术式。
冷却是玩家实例上的瞬时状态，不序列化/克隆；FML END 每 tick 减一，
START 不减；右键施法在冷却期间阻止，倒计时为零后恢复。
客户端不执行编程写入与权威施法，冷却展示/预测同步随后续 GUI/网络集成验收。

## 验证与边界

沿用现有 native Forge fixture，整个增量最多十个顶层行为测试，
只做必要 RED/GREEN 与一次最终完整构建。禁止新增文本扫描测试、
通用 mock 框架或变异矩阵；不修改平台、锁、依赖验证、heap/fork 与既有 hooks。
审查分任务及阶段整体进行；保留分支、证据、二进制和现有 .mixin.out/。

本段接入已实现组件的普通子弹施法，不代表完整玩法完成。
Programmer 方块/编辑 GUI、配方与空弹仓炼金、特殊子弹、预测/延迟/错误坐标消息、
解锁/禁用定义、Debug 标签颜色、粒子与 Angelica 实机验收仍由完整计划继续覆盖。
