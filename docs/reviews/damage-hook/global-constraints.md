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

