# Entity Motion 实现计划（formal）

> **面向 AI 代理的工作者：**使用既有 executing-plans、TDD 与 verification-before-completion 流程逐任务实现。Root 保持唯一生产写者、Gradle/HEAD/index 执行者。

**目标：**交付 Source Motion 的目标玩家差分与速度回退，并补齐单项 Programmer 展示。

**架构：**EntitySpellPieces 保留组件算法；PsiPlayerProperties 保存独立的两样本；PsiPlayerGameplay 负责 START 采样与维度清理。客户端沿用现有 Catalog、lang、PNG 和分页逻辑。

**技术栈：**现有 Java8 base、Forge1.7.10、JUnit、codec→compiler→execute 和 native fixture；构建配置不变。

### 正式化硬前置

- [x] 当前 vector 批真实整体关闭：f44621940028f327f569c5987646c43e955244a4。
- [x] Root 保存上一批原artifact JSON、九路径GREEN字节与三个实际XML，绑定原生产HEAD。
- [x] Root 将设计/计划作为正式文档保存，并在正式文档提交后捕获实际40位 BASE。
- [x] 基于该 BASE 记录上述11路径、非 allowed 保护项、原 lang 字节、Source 引用指纹与继承状态。
- [x] 从已关闭Catalog79与未改Panel规则重算预期：80entries/83choices/pages25/25/25/8；page-first为connector,operator_gamma_function,operator_sum,selector_saved_vector。这是预期，实际以未来XML为准。

### Task1：Motion、两样本与原生生命周期

文件为 allowed 前五项。

- [x] 新增普通方法 `entityMotionCompilesWithSourceContract`，首句先断言真实 ID：

```java
assertNotNull(
    BasicSpellPieces.registry().resolve("psi:operator_entity_motion"),
    "missing source operator_entity_motion");
```

在实现前运行该精确方法，取得缺失真实 ID 的 RED。

- [x] 在生产修改前完成同一普通方法和原 native 方法 `nativeReadersObserveLiveServerEntities` 的扩展测试。
- [x] 普通方法复用现有 graph/compile/piece，检查 kind/type、单目标参数、复杂度及真实图 metadata；默认 OFF 报 unsetparam、数字目标报 invalidparam。
- [x] Native 原方法及既有 Runtime helper 原位扩展，保留 loader/bootstrap 分派字节，不新增场景参数、native @Test 或新业务 helper。随扩展原方法一次执行既有三个 reader 的短观察，勿另外运行旧suite。
- [x] 在原 WorldServer/MP caster 中增加一个 `LegacyPlayerFixture.player(caster.worldObj, "motion-target")`，作为独立 target；不增加服务器或世界。
- [x] 用现有 graph→codec→compiler→execute 和 result/assertVector 核实以下行为，预期值使用字面量：

| 场景 | 必须捕获的破坏 |
|---|---|
| EntityItem 原生速度 `(0.3,-0.6,0.9)` → `(1,-2,3)`，结果修改后再次执行 | 漏缩放、返回共享向量、修改实体速度 |
| 玩家0/1样本使用同样速度回退 | 过早采用历史、用最新单样本 |
| START 在x=0和x=1采样；当前x=1.5 → x=5 | 用最新项、读 caster 历史、少除0.3 |
| 再 START 记录x=1.5；当前x=2.5 → x=5 | 两项不滚动、保留了错误旧项 |
| 相对较早样本的x差为3或6时回退，差1.5时采用5 | 把 `<10` 写成 `<=10`、漏大位移回退 |
| START 一次后执行 END 仍只有一个样本；第二次 START 才形成差分 | 在 END 采样；丢失原 END 能量流程 |
| 死亡 START 清空后留一项，随后第二次有效采样恢复差分 | 清空后提前返回、死亡轨迹继续累加 |
| 维度事件立即回退；下个 START 仍只有一项；世界维度标识变化也会重置 | 漏事件清理或漏 tick 维度检查 |
| 新实例 load、普通 Clone、transfer Clone 都不继承旧位置；同 owner 重复 attach 保持历史 | 将历史持久化/复制、transfer 换绑遗漏、每次 init 都清空 |
| null target | 漏已有 NULL_TARGET |

采样与 END 通过实际 FML bus；维度通过实际事件。END 使用非 MP target，避免新增网络连接 fixture。恢复世界 provider 的维度和改动的实体字段；沿用 RegionFileCache/LegacyEnergyServerFixture 清理。

- [x] 实现三个生产文件中的最小算法和状态。不增加完整 Eidos 字段或回溯接口。
- [x] 格式化后一次 Task1 GREEN，仅过滤一个新普通方法和一个原位扩展的 native 方法：

```text
vazkii.psi.common.spell.EntitySpellPiecesTest.entityMotionCompilesWithSourceContract
vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest.nativeReadersObserveLiveServerEntities
```

- [x] 保存真实日志、退出码、XML、源码字节及哈希；实际 XML 必须恰为这两个方法且无 failure/error/skip。
- [x] 固定 Task1 提交，完成独立审查后进入 Task2。

### Task2：Motion Catalog 与原资源

文件为 allowed 后六项。

- [x] 新增 `entityMotionExposesSourceResourcesAndTypes`，首句断言 Catalog 中缺失的真实 Motion ID；只运行此方法取得 RED。
- [x] 增加一条 Catalog、一张原 PNG、两份 lang 各两个精确键。
- [x] 同一新方法检查唯一项的类型、参数、颜色/箭头、OFF、名称/描述、原 PNG SHA；真实编译图已由Task1覆盖，不在资源方法重复搭图。
- [x] 现有 `freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority` 只修改总数。
- [x] 两条现有 Panel 方法只更新受影响的 entity 搜索结果及实际分页断言。
- [x] Task2 GREEN **只运行以下四个受影响方法**：

```text
vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.entityMotionExposesSourceResourcesAndTypes
vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority
vazkii.psi.client.gui.ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch
vazkii.psi.client.gui.ProgrammerPiecePanelTest.visiblePageSelectionAndSearchKeepFreshNumericChoices
```

这是必要配额：第二项含实际修改的 Catalog 总数，不能改完却不验证。无需运行其他旧 Catalog 方法或 native suite。

- [x] 保存四方法真实 XML与对应源码字节；独立审查固定 Task2 提交。

### Root 整体收尾

- [x] 核对11路径、旧资源/语言原字节、Source 指纹、两个 Task 的 GREEN 源码与固定提交。
- [x] 完成整体审查后，root 执行唯一正式末包；保存真实产物及留存副本 SHA。
- [x] 按既有规则验实际 JAR、base/MR 字节码、common/API 客户端隔离、无测试分发；只在真实输出支持后关闭批次。

所有 Gradle 命令继续明确设置原有四环境值、offline/no-daemon/max-workers1；不改变 build/deps/locks/heap/fork/hooks/fixture 类，不重跑无变化的成功场景。

## Root 2026-11-11 收敛决定（优先于原报告候选）

保留原loader与Runtime helper分派；不新增native@Test，只扩展已有唯一业务helper与原方法。Task1GREEN为一个新ordinary+一个扩展native；Task2仅四受影响方法，合计最多六个不同方法，实际tests取未来XML。正式格式化新增配额：EntitySpellPieces<=20行、Properties<=50行、Gameplay<=12行；普通测试<=45行、native新增<=140/删除<=5；Task2 Catalog仅1行、每lang2key、1原PNG、新资源方法<=45行，Panel原两方法新增<=20/删除<=15；独立设计审查已接受，如不能闭合先精简而非新fixture。root为唯一写者/Gradle/HEAD/index执行者，子代理只读；BASE在两文档提交后实际捕获，RED/GREEN/root-final必须按顺序执行。


独立future设计审查完整原文保留在ignored design-review.md。本批允许一个仅post真实START事件的方法内Consumer；阈值fallback循环加入NaN，不扩展测试方法数。Task2 Catalog测试总增量<=46（资源方法45+旧总数断言1）/删除<=1。此正式化阶段没有运行未来测试或包。


## 实际关闭记录

BASE8802a106a3a81c81091c211fd41006c50cb1c238；Task1/Task2固定提交与六个实际成功方法见[验证](../../entity-motion-validation.md)。唯一reobfJar在8119e1f65afe57ad10fbd010d5d46e22b00afc68退出0/10s；实际产物验收155 base/130commonAPIentry/99MR/95Source资源。独立审查新增C0/I0/M0。完整移植目标继续，下一项Closest To Point。文档收口后不重复运行本批audit/test/package。
