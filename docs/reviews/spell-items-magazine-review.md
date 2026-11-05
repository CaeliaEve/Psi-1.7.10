# 术式物品与 CAD 弹仓阶段审查记录

审查日期：2026-11-05。独立整体审查通过，**没有未解决的 Critical /
Important**；一项既有构建工具维护 Minor 延期处理。

## 审查范围

- 审查者：`/root/spell_storage_stage_review`。
- BASE：`5c2d15c8217aee4e386efed416b312c8fec6c626`。
- HEAD：`90af8ffddbd7d92dcbde4e6c6586650f0ac98523`。
- 生产验证点：`5e2f528f0955e4995027313e028819f27b409d92`；此后仅文档收尾。
- 范围：普通术式子弹、存储盘、拆栈编程、清空反馈、CAD 弹仓及选择存档。

审查对照设计、完整阶段 diff、任务及定向修复报告、控制者验证记录。
审查者没有重复运行测试、构建或旧阶段产物审计。

## 结论与修复

术式编码在修改 NBT 和减少子弹栈之前完成，失败保留原状态；库存满时
使用原生掉落路径。弹仓容量读取实时 SOCKETS，最多 12 槽，缩容保留
隐藏子弹。原生 ItemStack NBT 读写两端显式复制，避免共享可变数据。

清空反馈问题已修复：服务端播放音效，客户端挥手，两类物品共用 helper。
既有单场景完成真实 RED/GREEN，定向复审通过；受控逻辑侧不代表客户端启动。

弹仓任务初始 RED 实为 `IllegalArgumentException`，原报告的错误描述已更正。
调整既有断言顺序后的单场景补充 RED/GREEN 与原始记录一并保留，
不将补充重建视为首次合规 TDD。

物品测试中直接二次注册的局部盲点，已由弹仓测试仅经真实 `Psi.preInit`
的下游存取链覆盖，无需追加场景。任务及两项定向修复均已通过独立审查。

## 验证证据

控制者实际执行 **31 suites / 219 tests / 0 failures / 0 errors / 0 skipped**，
保留原 213 项测试；本阶段只新增 6 个顶层原生行为场景。
重载 CAD 原生 NBT 后，选中术式经真实编译器执行，结果为 `4.0`。

首次整包命令在测试与组装后因离线缺少锁定的 Checkstyle 依赖而 exit 1。
在线仅补齐缓存并通过 Checkstyle 后，离线 build 以 exit 0 完成，
测试为 UP-TO-DATE，没有重复执行完整套件或改动依赖、锁和验证设置。

实际 JAR 的 89 个基础类和 52 个原生 fixture 类均为 Java8；
资源及受保护文件核对通过。JAR SHA-256：
`1F3823EE60764AE9F700B9F993E7F7FB4C80FD14EE20DBF624686293278CEB35`。

详细命令、结果和能力边界见
[阶段验证记录](../spell-items-magazine-validation.md)。
原始完整审查、日志、XML、账本及独立产物副本保留在本地
`.superpowers/sdd/2026-11-02-psi-legacy-spell-items-magazine/`，
完整审查文件为 `final-stage-review.md`。

## 延期项与验收边界

唯一非阻断 Minor 是既有 Eclipse JDT 版本格式建议及 Spotless
`indentWithSpaces` 弃用提示，留待独立构建维护。重复环境变量输出、
Netty 信息和构建脚本更新通知不作为新的正确性缺陷。

本阶段接受不代表游戏可玩闭环。CAD 右键施法、费用、Programmer、
特殊子弹以及实际客户端、服务端、多人和 Angelica 渲染仍待实现或验收。
术式行为覆盖仍为 **30/173**，CAD 部件 **36/38**，消息 **3/16**。
现有分支与工作区保留。
