1. **账本混淆 source equality 与 hash** —— **ADDRESSED**。`.superpowers/sdd/2026-10-06-psi-legacy-compiler/progress.md:36` 明确追加纠正历史第13行而没有改写历史：equals 限制同 class、坐标及 canonical NBT，hashCode 仅为 `Objects.hash(x, y, toNBT())`，不得补 class 因子。`docs/parity-status.md:50`、`docs/compiler-validation.md:81` 同样准确；与直接读取的 `E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/spell/SpellPiece.java:437`、`:441`、`:446` 一致。已修正文档精度缺陷，未声称实际 raw/canonical sibling 排列差异消失。

2. **固定工具链 JDT/Spotless 弃用提示** —— **ADDRESSED（文档披露与延期要求）**。`docs/compiler-validation.md:69` 明确输出不是无警告，记录 JDT 4.19.0 → 4.19 和 indentWithSpaces 弃用，并把 GTNH conventions/formatter 更新及锁、实际测试发现、降级产物重验交给独立维护任务。`docs/reviews/compiler/evidence/task4-18-full-test-build-final.log:7`、`:8`、`:9` 及 `docs/reviews/foundation/foundation-review.md:34` 支持该处置。**实际维护项仍存在且延期，未被修复**；本轮要求是准确记录和保持工具链，不是升级格式器。

3. **LWJGL timestamp/SNAPSHOT 身份与全配置 verification writer 限制** —— **ADDRESSED（证据与延期要求）**。`docs/compiler-validation.md:70`、`:73`、`:75` 保留 SNAPSHOT/限定配置 timestamp 归一化、精确构件 SHA-256、writer 限制和 strict verification，要求后续更新核对实际锁定 JAR/精确哈希，并排除以本地 Angelica-master 接口存在性替代构件/运行后端证据。与 `docs/build-baseline.md:66`、`docs/reviews/foundation/foundation-review.md:28`、`docs/angelica-hud-backport-notes.md:15`、`:24` 一致。**实际维护项仍存在且延期，未被修复**；普通严格构建通过不等于全配置 writer 已恢复。

## 修复 diff 里的新破坏

无。新增 Critical 0 / Important 0 / Minor 0。

## 范围外的观察

无新增观察。既有 raw/canonical sibling 顺序、全部173组件/当前内容、世界/CAD/Programmer及真实运行门控在 `docs/compiler-validation.md:83`、`:89`、`:95` 和 `docs/parity-status.md:53`、`:58` 保留，不作为本轮新发现或已完成项目。

## 实际检查

- 一次完整读取提供的 compiler-fix1-review-package.md：base `cf4ba3b7e4dbf5761b1e30f9311d4aa18c244c0c` → head `ddc2b6ccd6691983611b11c0b80b376223649c60`，仅两个文档、111新增/1删除；未重新取得 Git diff，未重审未修改生产代码。完整读取 brief、实现报告及原整体结论；ignored progress.md 的第36行追加纠正为唯一 diff 外聚焦核实。
- `docs/compiler-validation.md:13` 至 `:23` 的五行为及未知ID存储/编译边界与原已接受审查/任务报告一致；未将其扩大为完整内容或游戏运行。
- 新只读 XML 汇总命令 exit 0：九 suites、tests=100、failures/errors/skipped=0，与 controller-task-4-inspection.json:3 一致。未运行任何测试或构建。
- 新只读 SHA-256 与 ZIP 类头检查命令 exit 0：实际运行 JAR hash 为 `15dba9bba5b871dfb86c131defe7a38f8a6d8d27dde5cfc408e08bd4525d308a`，29 个 Psi base classes 全为 major 52，与 `docs/compiler-validation.md:31` 至 `:40` 及 controller-task-4-inspection.json:64、:95、:96 一致。common isolation 使用原已接受控制者证据，不宣称本轮新增隔离扫描或游戏启动。
- 最终日志 :54 确认 :test 实际执行；:42、:45、:46、:59、:64 至 :80 为编译、JAR、降级/重混淆、格式及 Checkstyle UP-TO-DATE；:84、:85 为成功与1 executed/28 up-to-date，.exit 为0。`docs/compiler-validation.md:42` 至 `:53` 精确区分新测试与已有产物复用。
- 检查历史日志 task4-12:49、:51（jsr305下载），task4-13:9、:10（强制实际格式执行），task4-14:42（格式后编译），task4-15:45、:54、:77（实际JAR/测试而Checkstyle失败），task4-17:276、:279、:280、:499（parent元数据恢复及两Checkstyle实际执行）。与 task-4-report.md:101、:112、:115、:117、:130、:143 及新文档 :57 至 :65 一致；未把配置/cache失败当 TDD RED。
- 只读链接审计 exit 0：两个文档全部15个链接目标存在，包括控制者未暂存的 docs/reviews/compiler/ 档案。未将该档案暂存状态误写为本轮提交内容。
- 新文档 :89 至 :93 保留真实 Codec 在不可信包编译前的结构/方向验证契约，:95 至 :102 保留完整内容、进度、能量、服务端扣能及客户端/专服/多人/Angelica组合实际运行验收。原工具链未出现在修复diff内；本轮未修改代码、Git索引、HEAD、分支或其他文档，只写本复审报告。

## 结论

**本轮修复：所有发现的文档修正/证据与延期要求均 ADDRESSED，无新的 Critical/Important 破坏。** 未解决承重问题 0；未解决本轮文档要求 0；仍实际存在的继承非阻断维护项 2。两个延期项不妨碍进入已批准的独立玩家能量计算与持久化计划，继续维持锁定工具链和严格依赖验证。本结论不代表完整排列语义、全部173组件或游戏运行已验收。
