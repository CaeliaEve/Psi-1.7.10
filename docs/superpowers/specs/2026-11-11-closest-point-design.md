# Closest To Point 最小移植设计（formal）

2026-11-11。Motion 已于 b509781157f5e4d58d8c10ca1660a1022a8839ad 实际关闭。
完整 Psi 110 移植、路线 A、旧版替代接口及 Angelica 必需依赖继续有效。
本批交付 psi:operator_closest_to_point；Source 主目录只读。
实际BASE为c2824c7e357b25ba007d46fb469434fc9150a12a，Task1为d3b4fb42f938f5d2286cb16b23e21b8e57e556e8，Task2及产物生产HEAD为cccd142c82c9fdcec4b0e4c69a28a2f06e946bcb。
两个任务与整批独立审查均新增C0/I0/M0；六方法和唯一正式末包已实际通过，完整Sable及游戏/Angelica验收仍开放。

## 方案与边界

采用既有 ListSpellPieces 的 Operator/param 和注册链，以原始坐标欧氏距离平方替代 Source 的 Sable sublevel 距离。完整 Sable 子空间几何仍未验收。
另选新 SpatialHelper 层或调用 Entity.getDistanceSq 会扩张本批接口或引入可覆写行为；使用旧 Vec3 则带来方向、精度和阈值差异，本批均不采用。
不修改 Wrapper、Compiler、Execution、EntitySpellPieces、玩家生命周期、渲染和构建体系。

## 行为契约

- OPERATOR、Entity 结果，仅 complexity1。
- 声明参数依次为 position:Vector3、target:EntityListWrapper；均 required/nonconstant/default OFF。
- 执行读取 target 然后 position，各一次；保留读取异常原对象。不调用 required()，不增加 NULL_VECTOR/零向量检查。
- null wrapper 仍先读 position，之后在迭代处 NPE。空 wrapper 抛 NULL_TARGET，不访问 context、focalPoint 或坐标。
- 非空循环每轮先读取 execution.castContext().focalPoint().worldObj，再读取 position 三分量及实体原始 posX/Y/Z。World 局部值保留 Source 世界求值时点；路线 A 中不参与计算。
- 距离为 dx*dx+dy*dy+dz*dz；初值 Double.MAX_VALUE，严格 < 才更新。平局保持迭代首项；正常 wrapper 已按 ID 稳定排序并保留重复项。
- 返回原实体引用；不增加眼高、存活、caster 或维度过滤，不调用可覆写 getDistanceSq。
- NaN、Inf、有限运算溢出和恰 MAX_VALUE 均不胜出；有限候选仍可胜出，不能整表提前拒绝。无人胜出抛 NULL_TARGET。
- 不修改列表、输入向量或实体。任意 Iterable/null 实体的 Source helper 说明不扩为本地新公开 API，不加反射测试接口。

## 精确交付范围

仅允许以下9路径；设计/计划和实际验证文档另由 root 管理。

```text
src/main/java/vazkii/psi/common/spell/base/ListSpellPieces.java
src/test/java/vazkii/psi/common/spell/ListSpellPiecesTest.java
src/test/java/vazkii/psi/common/legacy/player/LegacyEntitySpellPiecesTest.java
src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java
src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java
src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java
src/main/resources/assets/psi/lang/en_US.lang
src/main/resources/assets/psi/lang/zh_CN.lang
src/main/resources/assets/psi/textures/spell/operator_closest_to_point.png
```

## Programmer

Catalog 仅新增一行 operator_closest_to_point/entity/BLUE/YELLOW，放在旧数字区间之后；subList(30,57) 不变。
两参数均 IN/OFF，position BLUE0x2A55D2，target YELLOW0xD2CC2A。
复制一张 Source 原 PNG；两语各追加名称、描述、psi.spellparam.position 三个 Source 原值，旧字节保持完整前缀。
Panel 生产不改。in:entity/in:list 各新增该项；受影响 listInputs 使用完整 ID，out:list/in:number 不增加。
Root 已由实际80项与排序规则推导预期81entries/84choices/pages25/25/25/9；页首 connector/floor/subtract/loopcast_index，ClosestPoint 全局16。
末页 loopcast_index/saved_vector/sneak_status/time/debug/delay/die/evaluate/save_vector；五 action 索引4..8，向前回绕 loopcast_index。已由实际四个客户端相关方法的 GREEN XML 验证，详见[验证记录](../../closest-point-validation.md)。

## 最小验证与边界

Task1 一个新普通方法 closestPointKeepsSourceContractAndReadOrder 和原 nativeReadersObserveLiveServerEntities 原位扩展。
普通方法复用 Input/failure/nullTarget，覆盖元数据、参数、读取顺序/次数和异常、null wrapper、空列表/null或零position。
原 native 仅修改现有 nativeEntityReaders 方法体及必要 imports；保留 loader/bootstrap/分派/类级 helper/清理。允许一个方法内匿名 Execution 做输入和 context 读取标记，不新增 fixture/服务器/世界或 native @Test。
真实图通过原 codec/compiler，closest position=BOTTOM,target=RIGHT；外 list_add target=RIGHT,list=BOTTOM，内 add target=RIGHT,list=OFF；vector_construct 全 OFF 为原点。
同一 MP/item 核原始坐标非眼高、实时变化、非零有限 point、平局引用、输入无修改。异常/IEEE 只用局部输入验证：空表不碰context、非空每轮世界优先、nullposition/nullfocal、坏候选在有限候选之前/之后、有限实体配坏position、溢出和恰MAX_VALUE。数值构造必须先独立断言等于MAX_VALUE。改动实体坐标在 finally 恢复。
Task2 一个新资源方法与原 Catalog 总数方法、原 Panel 两方法，合计最多6个不同成功方法。资源方法不重复搭图。
预算：List生产<=40/0，普通测试<=65/0；native<=120/0，包含为非零point和独立position边界新增的必要断言；Catalog1/0，资源测试含原总数替换<=46/1，Panel<=20/15；每lang3key及一PNG。若格式化超额先精简。
所有命令沿用原四环境、offline/no-daemon/max-workers1；不改 build/deps/locks/verification/heap/fork/native hooks/shared fixtures，不跑旧全套或重跑无变化成功项。
最终唯一正式 reobfJar 必须在独立审查后由root执行，实际验 Java8/MR、common/API隔离、Source资源和无测试分发；游戏/持续server/多人/GL/fonts/Angelica、M1/M2及完整Psi仍开放。

独立设计、工具、任务与整批审查完整原文已保存在本批ignored证据目录并由root全文读取。实际末包退出0/9s，检查155 base/130commonAPIentry/99MR/96Source资源与9GREEN字节。七docs收口另做独立审查；完整目标继续，下一批为六Nearby选择器。文档提交后不重跑本批audit/test/package。
