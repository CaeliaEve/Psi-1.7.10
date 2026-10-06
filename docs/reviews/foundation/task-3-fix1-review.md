### 各条发现的结论

- **`shift` 越界提前返回，掩盖后续组件的非法 `params`** —— ADDRESSED。`src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:53,68-81` 现在记录越界并继续扫描，每个非空组件先验证参数，完整扫描后才返回 `false`；新增组合测试覆盖“早期越界、后期非法类型”并断言字段错误及网格不变（`src/test/java/vazkii/psi/common/legacy/spell/SpellGridTransformsTest.java:132-146`）。

### 修复 diff 里的新破坏

- 无。修复只推迟越界结果的返回；合法目的格仍写入临时网格，任何越界或字段错误发生时都不会调用 `replaceGrid`（`src/main/java/vazkii/psi/common/legacy/spell/SpellGridTransforms.java:68-85`）。
- 已核对实现者报告的证据：新增测试先以断言失败转红（`.superpowers/sdd/2026-10-06-psi-legacy-foundation/evidence/task-3-review1-red.log:49-52`），定向测试和完整测试执行成功、严格构建成功（`task-3-review1-directed.log:46-49`、`task-3-review1-test.log:46-49`、`task-3-review1-build.log:75-79`）；三份最终 XML 共 24 项、零失败/错误/跳过（`task-3-review1-transform-results.xml:2`、`task-3-review1-codec-results.xml:2`、`task-3-review1-mod-results.xml:2`）。未重复运行测试。

### 范围外的观察

- 无新增。此前已登记的构建告警仍为 deferred minor，本轮修复未涉及构建配置（`.superpowers/sdd/2026-10-06-psi-legacy-foundation/task-3-review.md:25`）。

### 结论

**本轮修复：** 所有发现均已解决，无新的 Critical/Important 破坏。
