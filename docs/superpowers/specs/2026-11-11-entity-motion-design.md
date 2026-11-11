# Entity Motion 最小移植设计（formal）

**状态：**2026-11-11，vector-piecewise 已于 f44621940028f327f569c5987646c43e955244a4 实际关闭；本批设计经独立审查 C0/I0/M0。既定完整移植、路线A、Angelica必需依赖与旧版替代接口继续有效。实际BASE为8802a106a3a81c81091c211fd41006c50cb1c238；Task1为3e7d953a6098cdd75e1ee7f31f0e4212064fe67a；Task2及正式产物生产HEAD为8119e1f65afe57ad10fbd010d5d46e22b00afc68。独立任务/整批审查均新增C0/I0/M0，六方法和唯一正式末包已通过。完整Eidos及游戏/Angelica验收仍开放。

**目标：**新增真实组件 `psi:operator_entity_motion`，包括其玩家历史分支和 Programmer 资源。仅实现当前 Motion 所需的两位置样本；完整 Eidos 轨迹及回溯另批交付。

### 方案比较

| 方案 | 结果与代价 |
|---|---|
| **两样本历史，推荐并已选定** | 保留 Motion 实际读取的最近两次位置，范围有限。需要接入 START、清理和换绑生命周期。 |
| 完整 Eidos 栈及运行时 | 可承载回溯，但连带锚点、瞬移、pop、回溯终止等行为，超出单组件批次。 |
| 仅原生速度回退 | 实现最少，但遗漏 Source 玩家位置差分，不能作为完整 Motion 交付。 |

### 组件契约与运行行为

复用现有 EntitySpellPieces 的 Operator，不新增编译器、Execution、注册体系或目标选择器。

- ID：`psi:operator_entity_motion`。
- Kind：OPERATOR；结果：Vector3；复杂度：1，其他开销不增加。
- 单参数 `psi.spellparam.target`，Entity、required、nonconstant，默认 OFF。
- Catalog 显示为 `psi.datatype.vector3`，target 为 YELLOW `0xD2CC2A`、IN。
- 参数读取一次；null 使用现有 `NULL_TARGET`。
- 对目标 EntityPlayer，查询**该目标玩家**的 PsiPlayerProperties。
- 存在倒数第二次位置时，计算新向量：

```java
Vector3 candidate = Vector3.fromEntity(target)
    .sub(penultimatePosition)
    .multiply(1.0 / 0.3);
```

仅 `candidate.mag() < 10` 时返回。等于10、大于10或比较为 false 的 NaN 均进入回退。没有额外有限数过滤。

回退为：

```java
return new Vector3(target.motionX, target.motionY, target.motionZ)
    .multiply(1.0 / 0.3);
```

两条路径均创建独立结果，不复用 Vector3.zero，不修改实体位置、速度或历史样本。位置采样使用原始 `posX/posY/posZ`，不额外加眼高。

### 两样本及生命周期

状态放在 PsiPlayerProperties，与持久化 PlayerPsiState 分离：

- 最近一次位置。
- 倒数第二次位置。
- 最近采样的维度标识，初始未设置。

Production 接口仅需“采样”“清空”“读取倒数第二项”。读取返回副本，避免把可变内部样本暴露给其他包。

**采样时点：**Source 的 MixinPlayer 在 `Player.tick` HEAD 调用 PlayerDataHandler；对应本地1.7.10 `EntityPlayer.onUpdate` 开头的 FML START。现有 PsiPlayerGameplay 加 START 分支采样并返回；原 END 的 CAD 时钟、能量与同步流程保留原顺序。Source 两侧都采样，因此不额外限定服务端。

**START 内顺序：**

1. 从绑定玩家的当前世界读取维度，旧版使用 `worldObj.provider.dimensionId`。
2. 若玩家不存活、首次采样或维度不同，先清空两项。
3. 将最近项移为倒数第二项。
4. 将当前位置复制为最近项。
5. 记录本次维度。

不能在死亡分支清空后提前 return：Source 清空后仍在非 reverting 分支 push，所以死亡 tick 结束应有一个样本、没有倒数第二项。连续死亡 tick 每次都清空再记录。复活后不额外发明一次清空。

**维度事件：**在现有 `dimension` 方法中先清历史，再执行原 full sync。事件清空后没有样本；下个 START 才产生第一项。保留 START 的维度检查，避免仅依赖事件。

**换绑与克隆：**

- 同一个 owner 重复 attach/init 不清历史。
- `init` 检测 owner 对象身份改变时，清两项并重置采样维度。
- 本地 `EntityPlayer.clonePlayer(true)` 会直接转移同一 extendedProperties，再 `init(newPlayer, world)`；必须覆盖这条路径。仅“不复制字段”不足。
- `copyFrom` 复制持久化状态时清接收方历史，保证普通 Clone 的新玩家没有旧轨迹。
- 新建 Properties 默认无样本；NBT 与网络快照均不加入历史。新实例 load 仅恢复原持久化字段。
- 无全局或 caster 共享历史表；任意目标玩家分别持有自己的两项。

不需要修改 PsiPlayerLifecycle；其原有 init/copyFrom 调用可以承载上述规则。

### 两样本是否改变当前 Motion

在相同的采样、清空和当前位置序列下，**两样本本身没有当前 Motion 可观察差异**：

Source 的 Motion 只检查 `size>=2` 并读取 `size-2`。Source 正常维护仅从最旧端删除、向最新端 push；两样本滚动始终保留其最后两项。任意次数的 Motion 读取均不修改 Source 栈。

这不是完整 Eidos 等价声明。Source 原栈稳定上限为601（先判断 `size>600` 再 push），且回溯会 pop、改变位置及停止正常 push。当前批没有 Eidos 回溯和锚点运行时；未来加入这些行为时必须扩展历史及对应生命周期。

### 精确 allowed paths

仅允许以下11个交付路径；正式 docs/evidence 路径由 root 的正式化阶段单独管理。

```text
E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/spell/base/EntitySpellPieces.java
E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java
E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/common/legacy/player/PsiPlayerGameplay.java
E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/spell/EntitySpellPiecesTest.java
E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/common/legacy/player/LegacyEntitySpellPiecesTest.java
E:/codex/Psi-1.7.10/src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java
E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java
E:/codex/Psi-1.7.10/src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java
E:/codex/Psi-1.7.10/src/main/resources/assets/psi/lang/en_US.lang
E:/codex/Psi-1.7.10/src/main/resources/assets/psi/lang/zh_CN.lang
E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/operator_entity_motion.png
```

不增加生产类、测试类、独立 fixture、loader、服务器或新的历史测试接口。

### Programmer 最小增量

Catalog 在现有 entity 三项之后增加一条：

```java
add(entries, registry, "operator_entity_motion", "vector3", YELLOW);
```

两份 lang 各追加两条 Source 原文：

```properties
psi.spellpiece.operator_entity_motion=Operator: Entity Motion
psi.spellpiece.operator_entity_motion.desc=Gets an Entity's motion vector
```

```properties
psi.spellpiece.operator_entity_motion=运算符:实体运动
psi.spellpiece.operator_entity_motion.desc=获取一个实体的运动矢量
```

复制唯一 Source 原 PNG。复用既有 Entity、Vector3、target、NULL_TARGET 资源。

Panel 生产代码不改。Catalog 的既有总数断言增加1；数字组件区间不受 entity 区域新增影响。两条 Panel 方法只修改受到新项影响的 entity 搜索列表和分页常量。已依据正式 BASE 重推实际数量、各页首项和选中下标，并由四个客户端相关方法的实际 GREEN XML 验证；具体结果见[验证记录](../../entity-motion-validation.md)。



## Root 正式化决定

以 plan 末尾最小范围与预算为准。允许一个方法内 Consumer<EntityPlayer> start，仅转发实际START事件；不新增class-level helper/fixture/loader。阈值循环同时包含NaN，验证严格小于比较失败时回退。正式化前已保存上一批九路径GREEN原字节、三个真实XML及原artifact JSON，均绑定原生产HEAD f42373983f48190da25812b16df03178f3269e6d；不重跑上一批。
