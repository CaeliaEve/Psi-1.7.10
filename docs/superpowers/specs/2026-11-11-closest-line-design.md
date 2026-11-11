# Closest To Line 旧版移植设计

2026-11-11。继续用户已批准的路线 A、完整 Psi 110 内容和 Angelica 必需依赖。
本批只交付 psi:operator_closest_to_line；现代 Source 只读。基线 a979003。

复用 ListSpellPieces 的注册和 Operator，不新增几何框架。旧 MC Vec3.subtract
方向相反、长度经过 float；Psi Vector3.dotProduct 还有近 1 钳制，normalize
没有现代阈值。因此本术式使用局部 double 分量，避免改变共享向量 API。
相等端点复用私有 closestToPoint 重载；原最近点入口、读取顺序及空表错误保持。

- OPERATOR / Entity / complexity 1。ray_start:Vector3 RED、ray_end:Vector3 BLUE、
  list:EntityListWrapper GREEN，均必填、非常量、默认 OFF。
- 先读取并校验起点，再终点，再非 null 列表。任一端点 null 或三个分量为零
  抛 NULL_VECTOR（包含负零）；null 列表抛 NULL_TARGET。读取异常原对象传播。
- 空列表直接返回 null，且不访问 context/focal/world，即使端点相等。
- 非空且分量精确相等时复用最近点；其每候选世界读取及严格距离平方比较保留。
- 其他情况分别读取 focal.worldObj，再快照起点和终点；差为 end-start。
  长度是 Math.sqrt(double 平方和)，严格小于 1.0E-4 时方向为正零，
  否则每分量除以长度（不是乘倒数）。保留 IEEE NaN/Inf 行为，不加有限性过滤。
- 候选使用原始 posX/Y/Z；投影 <= 起点投影时距离到起点，>= 终点投影时
  距离到终点，其余为 (pos-start) cross direction 的长度。全部长度 double sqrt。
  初值 Double.MAX_VALUE、严格 <；平局保留列表首个原引用，无胜者抛 NULL_TARGET。
- 无眼高、存活、维度、范围额外筛选；不修改输入或实体。路线 A 使用旧世界欧氏坐标，
  完整 Sable 子空间支持仍开放。

现代归一化证据：1.21.1 反编译源码镜像 HIAS2GetDebbed/MinecraftDeobfuscated-Mojang，
commit 23503d052e5d897ae45c743dd671dd567b0e3f41，Vec3.java 67–70、148–149。
它是源码镜像，不是 Mojang 官方签名源。保存读取证据到本批 ignored 目录。

Programmer 末尾添加一行，不改 Panel 生产代码。复制原 PNG，双语各追加名称、描述、
ray_start、ray_end、nullvector 五个原值。保留旧语言字节前缀。
交付后行为 89/173、Catalog 89 项/92 choices、页 25/25/25/17；这不是完整 Mod 完成率。

仅修改 baseline.json 的十个代码/测试/资源路径，另更新本批规格、计划及进度文档。
Root 唯一写者/Gradle/Git执行者；子代理只读审查。不改 build/deps/locks/verification/
heap/fork/native hooks/共享 fixtures，不启动游戏，不下载 JAR/ZIP/mappings，不 push/merge。

实际实现/产物 HEAD 93859ae18f4d833e1105ca118550fd6a27376b7e；七方法与一次末包均通过，独立审查 C0/I0/M0。详见 [验证记录](../../closest-line-validation.md)。
