### 各条发现的结论

- **`modVersion` 必填会拒绝原版记录** —— ADDRESSED。`SpellDocumentCodec.java:127-133` 继续要求 `modName`，只在 `modVersion` 存在时检查字符串类型；`SpellDocumentCodecTest.java:143-153` 对无版本记录执行读、写、再读并检查该字段仍缺失。
- **`write` 不验证公开构造的非法 `key`/`params`** —— ADDRESSED。`SpellDocumentCodec.java:99-104` 在写入条目前对组件数据调用与读取端相同的 `validatePiece`；`SpellDocumentCodecTest.java:208-223`、`SpellDocumentCodecTest.java:385-396` 覆盖非法 `key`、`params` 类型及超界方向并检查字段路径。

### 修复 diff 里的新破坏

- 无。`SpellDocumentCodec.java:99-104` 校验的是独立的组件 NBT 副本，验证通过后写入同一副本；`SpellDocumentCodec.java:127-133` 仅放宽缺失的版本字段，保留对已存在版本字段的类型检查。

### 范围外的观察

- 无。

### 结论

**本轮修复：** 所有发现均已解决，无新的 Critical/Important 破坏。`task-2-report.md:88-103` 点名新增的两项测试，记录了先红后绿及完整构建输出；其覆盖点与 `SpellDocumentCodecTest.java:143-153`、`SpellDocumentCodecTest.java:208-223` 一致，按要求未重跑同代码测试。
