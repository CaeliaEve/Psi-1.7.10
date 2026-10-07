- **独立兄弟依赖输出测试缺失 —— ADDRESSED。** `src/test/java/vazkii/psi/common/spell/SpellCompilerTest.java:220`、`:226` 定义无依赖的两个独立常量，分别输出 `first`/`second` 并返回 11/23；`:237`、`:243`、`:244`、`:245` 让同一个消费者通过两个不同参数读取两个来源；`:247` 调用真实 `compile(...).execute(output::add)`。`:248` 至 `:252` 要求恰好三个消息、前两个同时包含两个来源、第三个为 `consumer:11:23`，因此两个来源必须均先于消费者，且结果对应正确，没有固定兄弟之间的排列，也没有断言内部栈结构。

### 修复 diff 里的新破坏

- 无。修复包仅在 `SpellCompilerTest.java:217` 至 `:253` 新增一项测试，没有生产代码改动；局部注册表、独立文档与输出列表不引入测试间状态共享。

### 实际检查

- 一次读完 `task-2-fix1-review-package.md` 的提交、stat 与完整上下文 diff，核对基线 `048efc112589a1be9e2322dc0b321b9e8008fe49`、Head `f292cc63bc406be4862f8a11a6e6f15ec1a81034` 的所述修复范围；未运行 Git 命令。
- 对照现有 fixture 的真实编译调用、参数构造、执行行为转发及方向映射，只读确认新增测试连接与断言含义；未复审未改生产逻辑。
- 读取保存的 mutation 红灯 XML：同名测试 1 项、1 失败，失败为 `assertTrue` 的来源先行检查；恢复绿灯 XML：同名测试 1 项、0 失败。日志行号 234 是格式化前的测试行号，当前来源先行检查在 `SpellCompilerTest.java:249`。
- 聚合保存的定向 XML：30 tests、0 failures/errors/skipped；全套 XML：72 tests、0 failures/errors/skipped。保存的定向与 build 日志均为 BUILD SUCCESSFUL；inspection JSON 与全套计数一致。未重跑 targeted mutation、测试套件或 build。

### 范围外的观察

- 无。

### 结论

- **本轮修复：所有原发现均已解决，无新的 Critical/Important 破坏。** 原发现 1 项 ADDRESSED；未解决 0 项；新增问题 0 项。
