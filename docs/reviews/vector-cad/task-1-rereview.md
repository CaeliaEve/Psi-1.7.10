- **计划强制保留的 equals/hashCode 契约风险及消费者约束** —— ADDRESSED（已解决）。控制者已明确选择兼容性例外；Vector3 公共 Javadoc 明示 signed-zero 相等但 hash 可不同、NaN 非自反，并禁止作为 hash-map key/hash-set 元素（src/main/java/vazkii/psi/api/internal/Vector3.java:27、:29）；继续禁止依赖这些边界的查找/去重语义并要求独立快照复制分量（同文件:32）。task-1-report.md:75、:79 记录兼容性裁决及当前 Quat、后续 CAD primitive NBT/术式值运算的使用边界。此结论表示原发现要求的裁决和约束已落实，不表示底层契约缺陷已消失；无需违反已批准规格暗改源算法。

### 修复 diff 里的新破坏

- 无。一次完整读取 task-1-fix-1.diff：31104551cf58d08ed232eb39e14a2a521a7706f0 → 9e653b17542e71506173328aa4623c84b7d0809d，仅 Vector3 类 Javadoc 增加 10 行，方法体、测试及消费者均无修改。

### 实际检查

- 完整阅读定向复审提示词、task-1-brief.md、task-1-review.md、task-1-report.md（含末尾修复节）及修复 diff；未重新执行 Git 命令、未广泛爬库或复审未改方法体。
- 核对本轮保存证据 evidence/task-1/review-contract-docs-20261030-161443-379/：BASE.txt 为指定修复基线，exit.txt 为 exit=0，output.txt:125 为 BUILD SUCCESSFUL in 49s；三份 XML 实际汇总 Vector3Test 11、QuatTest 5、VectorMinecraftAdapterTest 1，共 17，failures/errors/skipped 全为 0，与 task-1-report.md:85、:89 的聚焦命令及结果一致。文档修复没有引出需额外运行测试的问题，未重跑全量或聚焦测试。
- 阅读本轮 self-review-output.txt：保存的消费者搜索只列出 Vector3 自身与 Quat 的轴工厂/旋转签名，与报告中的当前消费者说明一致；保存的 git diff --check 结果为 exit=0。此处核对的是已保存证据，没有另行执行搜索或 Git 检查。

### 范围外的观察

- 原 Minor 日志噪声继续保留为延后项，非本轮待核实 Important，亦非本次文档修复引入；task-1-report.md:81 明确保留既有原始 output/XML、日志与 hooks。本轮没有新增范围外发现。

### 结论

- **本轮修复：所有待核实发现均已解决，无新的 Critical/Important 破坏。** 原 Important 通过明确接受兼容性例外并公开约束消费者得到处置；原 Minor 仍留待整体审查。
