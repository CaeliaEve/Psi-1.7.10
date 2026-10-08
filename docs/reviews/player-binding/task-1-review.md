### 规格合规性

- ✅ 任务 1 符合规格。审查对象为 `9c8ae9e5d80f59a2a03f2a6032031f4f5f045277..2f05da153288c93c5de5189c7b0620e883f45aec`，仅六个任务源文件；未将任务 2 的属性 getter/生命周期注册算作遗漏。依据：`task-1-brief.md:48`、`task-1-review-package.md:6`。
- ✅ 真实 `IExtendedEntityProperties`、精确注册键与顶层存档键、独立状态、weak owner 均落实；`init` 只校验并绑定玩家，不读取 inventory/profile，也不重置状态。依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:12`、`:14`、`:16`、`:27`、`:35`。
- ✅ canonical typed compound 优先，legacy 各层都先检查真实 compound 类型，全部缺失/错类型时替换为 fresh 状态；save 仅覆盖顶层 `PsiData`。六锚点、未知根/嵌套扩展、宿主字段与旧路径保留、输入/输出隔离有直接断言。依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:40`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:33`、`:65`、`:105`。
- ✅ package-private mutable customData 入口懒初始化，公开 accessor 仍复制，properties 不缓存另一份 compound；state setter 替换后 getter 跟随当前 state。依据：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:52`、`:55`；`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:58`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:173`、`:201`。
- ✅ `copyFrom` 深复制并保留目标 owner，attach 幂等且拒绝错类型/意外后缀，get 只查询；两个真实玩家的双向 energy/nested customData 隔离及旧玩家 lookup 后 owner 不倒退有直接断言。依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:61`、`:65`、`:81`、`:85`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:60`、`:82`、`:88`、`:121`、`:128`。
- ✅ fixture 使用真实 common World/SaveHandler/WorldSettings/WorldProviderSurface/Profiler/ChunkProviderFlat 及真实 EntityPlayer；没有现代仿真或 client-only 构造器。依据：`src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java:31`、`:33`、`:43`、`:54`、`:57`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:14`。
- ✅ launcher 使用实际 runtime URLs，非 URL loader 时读取 `java.class.path`，并检查实际 code-source 成员；官方 transformer、Forge/MC 与生产/场景加载使用同一 LaunchClassLoader，JUnit/opentest4j 向外委派，普通 Psi 类排除 ASM5 转换。无参事件构造与独立 ListenerList 被断言；反射桥转交实际 assertion cause，finally 恢复 Launch globals/context loader，try-with-resources 关闭 loader。依据：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:22`、`:31`、`:43`、`:52`、`:60`、`:65`、`:68`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:27`、`:30`、`:34`。
- ✅ FMLInjectionData 官方 build/data → Loader.injectData；Bootstrap 采用控制器已裁定的 null modController 原版命名空间，随后真实 LoadController/DummyModContainer 提供事件上下文，没有修改 MinecraftDummyContainer metadata。实际 `Blocks.fire == minecraft:fire` 和不存在大写注册键均被断言。依据：`task-1-brief.md:78`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:38`、`:45`、`:47`、`:50`、`:51`、`:55`。
- ✅ TDD 证据分清缺类 RED 与行为 RED：缺类 XML 为明确 ClassNotFoundException assertion；实际行为 RED 为 6 项中 5 项 AssertionFailedError，独立环境项通过。环境/编译异常没有冒充行为 RED。依据：`evidence/task1-01-missing-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:5`；`evidence/task1-07-behavior-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`、`:5`、`:19`、`:36`、`:38`、`:54`、`:68`。
- ✅ 保存的最终 13 个原始 suite header 合计 141 tests，全部 failures/errors/skipped=0；任务新增 6 项与原有 state 7 项均通过，最终 native exit=0，build/Spotless/checkstyle 实际完成。产物证据由控制器独立检查，34 个 runtime base classes 为 major 52，SHA256 为 `9892e5d2e4c98c5cb87e4e27c6a994401f0063681c5cf2accb2002ae404464dd`。依据：`evidence/task1-14-full-test-build-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`、`evidence/task1-14-full-test-build-xml/TEST-vazkii.psi.common.legacy.player.PlayerPsiStateTest.xml:2`，该目录其余 11 个 XML 各自 `:2`；`evidence/task1-14-full-test-build.exit:1`、`evidence/task1-14-full-test-build.log:65`、`:77`、`:80`、`:82`、`:84`；`evidence/controller-task-1-inspection.json:88`、`:93`、`:125`。
- ⚠️ 完整 173 内容范围/Angelica 强依赖的既有整体验收不能由这六个源文件 diff 单独重新证明；本任务未改构建、锁或 verification，沿用先前接受的基线。真实类/存档 JUnit 和元数据上下文补齐也不等于客户端或专服启动。依据：`task-1-brief.md:13`、`:16`、`:78`；`task-1-review-package.md:6`；`evidence/controller-task-1-inspection.json:126`。

### 优点

- 存储实现较小且职责集中：NBT 边界先做类型检查，load 一次替换状态，customData 使用唯一内部入口，copy 和 owner 绑定相互独立；避免了旧 NBT getter 的错类型异常与缓存失步。依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:40`、`:58`、`:61`；`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:55`。
- 测试检验真实行为并证明断言敏感度：shallow copy/public mutable getter 变体触发玩家 energy、owner/public customData 隔离断言；rebinding get 变体明确触发旧 owner 回退断言。最终 XML 中六项均执行，system-out/system-err 为空，没有 registrant ERROR 被隐藏为成功。依据：`evidence/task1-10-copy-mutation-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:6`、`:26`；`evidence/task1-10-copy-mutation-red-xml/TEST-vazkii.psi.common.legacy.player.PlayerPsiStateTest.xml:9`；`evidence/task1-11-get-mutation-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:5`；`evidence/task1-14-full-test-build-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:4`、`:10`、`:11`。
- 外层反射桥、Forge/FML bootstrap、真实 World/Player fixture 和 properties contract 测试职责分离，新增文件没有把产品逻辑塞进加载脚手架。依据：`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:16`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:26`；`src/test/java/vazkii/psi/common/legacy/player/LegacyPlayerFixture.java:22`；`src/test/java/vazkii/psi/common/legacy/player/PsiPlayerPropertiesTest.java:33`。

### 问题

#### Critical（必须修复）

- 无。任务内存储、owner、复制及真实 fixture 要求均有实现与行为证据；依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:27`、`:40`、`:61`、`:81`；`evidence/task1-14-full-test-build-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`。

#### Important（应当修复）

- 无。未发现漏掉的任务 1 需求、不可接受的别名共享、异常吞没或假测试；依据：`src/main/java/vazkii/psi/common/legacy/player/PlayerPsiState.java:52`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureLauncher.java:65`；`src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java:82`、`:121`；mutation XML 证据见上述优点。

#### Minor（独立延期事项）

- 最终输出仍有既有 Eclipse JDT 版本建议与 Spotless `indentWithSpaces` 弃用提示，因此不能描述为 warning-free。这些不由本次六源文件改动引入，保留已有独立延期处理，不阻断任务 1。依据：`evidence/task1-14-full-test-build.log:7`、`:8`、`:9`；`task-1-review-package.md:6`。
- 已有 LWJGL verification-writer 限制继续独立延期；本任务未改锁/verification，审查未重跑 writer，不能把该限制写成已修复。依据：`task-1-report.md:54`；`task-1-review-package.md:6`。该项是既有边界记录，不是新增代码缺陷。

### 评估

**任务质量：通过。** 精确接口、typed 存档兼容、弱 owner/只读查找与复制隔离均落实；真实 Forge fixture 行为、实际行为 RED、mutation 和最终 GREEN 相互印证。依据：`src/main/java/vazkii/psi/common/legacy/player/PsiPlayerProperties.java:40`、`:61`、`:81`；`evidence/task1-07-behavior-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`；`evidence/task1-11-get-mutation-red-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:5`；`evidence/task1-14-full-test-build-xml/TEST-vazkii.psi.common.legacy.player.PsiPlayerPropertiesTest.xml:2`。

