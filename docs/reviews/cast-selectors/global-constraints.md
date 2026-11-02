## 全局约束

- 工程 E:/codex/Psi-1.7.10；源参考 E:/codex/Psi-master 与 Angelica 参考只读。保持 port/legacy-foundation，不 push/merge/release，不删除 workspace/原始证据。
- 严格匹配 Psi110 七个源选择器的参数、返回类型、complexity1 和有符号数值。潜行返回0，未潜行返回1；施法者电池读取 OVERFLOW 容量而非 storedPsi。
- 新入口不得缓存实时玩家状态、使用全局当前玩家或客户端 singleton。保留原 execute(Consumer)；不同/嵌套执行的结果、current、stop、debug 相互独立。
- 原有204测试逐名/次数/断言保留；36个CAD JSON原字节保留。平台、依赖锁、strict verification、heap/fork、原生日志/Mixin hooks 不改。
- 默认registry从23变30；36/38部件、3/16消息不变。受控原生fixture不是游戏启动或Angelica渲染验收。
- 先保存真实assertion RED，再实现、GREEN、聚焦变异与原字节恢复；每次运行保留命令/环境/exit/完整输出/XML/源码快照。不得覆盖原始失败。
- 每任务先独立规格/质量审查再进入下一任务，结束后整体审查。控制者最终分别执行 spotlessApply clean 和 test --rerun build，并审计实际JAR与归档文本Git blobs。

