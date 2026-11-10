# Programmer 客户端会话与组件目录实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务执行，
> 按已批准路线 A 持续推进；每项真实 RED/GREEN、独立审查，步骤使用复选框。

**目标：** 提供来源可靠、保留草稿的客户端会话和只含实际行为的组件目录。

**架构：** tile 发布完整解析后的不可变 common 来源快照；
会话把身份/权限守卫与既有独立 Editor 组合，目录只给真实行为补显示元数据。
普通 GuiScreen 和发送/GL 接线留给随后屏幕任务。

**技术栈：** Forge1.7.10 NBT/S35/World/NetworkManager、既有编译器、
JUnit5、JDK25 构建与 Java8 分发。

## 全局约束

- 工作目录 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`。
  `E:/codex/Psi-master`、`E:/codex/ae2/GTNH/Angelica-master` 只读。
  规格 `docs/superpowers/specs/2026-11-11-programmer-client-data-design.md`。
- 子代理 `gpt-6.1-sol`，不用5.6；一个生产实现者、一个 Gradle。
  所有 exec 为 login:false；不重复询问已有路线与持续执行批准。
- 不改构建/依赖/锁/verification/heap/fork/native hooks/旧测试/shared fixture。
  本段恰好新增三个顶层测试；不建 mock、文本扫描、变异或方向矩阵。
  不重新运行235项服务端验收，不重启客户端构造或缓存调查。
- 固定 JAVA_HOME=`E:/codex/.tools/java/jdk-25.0.2`，
  JAVA_TOOL_OPTIONS=`-Xms8m -Xmx64m -XX:+UseSerialGC`，
  GRADLE_USER_HOME=`C:/Users/Caelia/.gradle`，
  GRADLE_RO_DEP_CACHE=`E:/codex/Thalia/Thalia/.gradle-run/caches`。
- 不 push/merge/release；保留证据、二进制、workspace 和 `.mixin.out/`。
  原生对象的受控 remote 条件只证明本组件的逻辑，不能记作真实游戏/多人验收。
- 没有新的消息、服务端容器、打开/保存 ACK 或内容行为。
  来源与文档原子提交；撤权保稿，身份失效终态 INVALID；S35 不自动开屏。
  目录只含30行为及同ID的4预设，33面板选项不等于新增行为。

## 文件职责

| 文件 | 职责 |
| --- | --- |
| main/.../common/block/tile/TileProgrammer.java | 来源快照及清理 |
| main/.../client/programmer/ProgrammerClientSession.java | 身份、权限、草稿会话及独立消息构造 |
| test/.../common/legacy/player/ProgrammerClientSessionTest.java | 两个顶层测试 |
| test/.../common/legacy/player/ProgrammerClientSessionFixtureLauncher.java | 独立 native 入口 |
| test/.../common/legacy/player/LegacyProgrammerClientSessionScenarios.java | 两项实际来源/会话场景 |
| main/.../client/programmer/ProgrammerPieceCatalog.java | 真实行为元数据、独立默认NBT、窄参数编辑 |
| test/.../client/programmer/ProgrammerPieceCatalogTest.java | 一个真实目录/编译行为测试 |

## Task 1: S35 来源与独立客户端会话

先读同目录 `session-handoff.md`、`global-constraints.md` 和正式规格。
`prepared/session/` 只有历史未运行草稿；核对签名后再提升到任务路径。

- [ ] **1. 提升两测试及最少无行为声明。**

```java
@Test void validatedS35PublishesCoherentSourceAndLoadClearsIt();
@Test void staleSourcesAndLifecycleChangesStopEditsWithoutDestroyingDraft();
public ClientSnapshot getClientSnapshot(); // TileProgrammer nested immutable API
public ProgrammerClientSession(NetworkManager connection, World world,
    EntityPlayer player, TileProgrammer tile);
public State refresh(NetworkManager connection, World world, EntityPlayer player);
public SpellDocument document();
public boolean replace(NetworkManager connection, World world, EntityPlayer player, SpellDocument next);
public boolean undo(NetworkManager connection, World world, EntityPlayer player);
public boolean redo(NetworkManager connection, World world, EntityPlayer player);
public MessageSpellModified editMessage(NetworkManager connection, World world, EntityPlayer player);
```

State 为 WAITING/BROWSING/EDITABLE/INVALID；ClientSnapshot 提供
manager/world/revision/editId/owner/document 的独立数据接口。
stub 返回 null/false/WAITING，不用占位异常制造 RED。
复用现有 environment bootstrap，不改共享 fixture。

- [ ] **2. 观察真实 RED 并归档。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerClientSessionTest'
```

必须因缺失来源/有效会话行为发生 assertion failure。编译、fixture 或环境错误
先解决，不算 RED；保存当时源码/XML/hash/log/exit，不能实现后重建证据。

- [ ] **3. 实现来源与会话。**

完整解析/深拷贝后发布来源；null-manager 成功包和 NBT载入/失效/卸载清来源，
失败包不改变文档、owner、UUID、revision、来源。
构造捕获 connection/world/player/tile/坐标；每次操作重验 loaded/live/channel/身份。
首次匹配来源初始化 Editor；后续 S35 不覆盖草稿，异主进入 BROWSING，
身份或已获得来源失效进入终态 INVALID。消息只构造独立载荷，不发送/确认保存。
不加入 Minecraft 单例、client world 类型或 GL。

- [ ] **4. 定向 GREEN、自审和提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerClientSessionTest' --tests '*ProgrammerTileTest' --tests '*ProgrammerEditorTest'
```

保存新鲜 XML/log/exit、完整源码和五文件 hash。原 tile 的 null-manager
解析行为继续成立，但不能提供可编辑来源。git diff --check 后只 stage 本任务五文件，
提交 `feat: guard Programmer drafts with native snapshot provenance`。
报告 `task-1-report.md`，明确实际数量、RED/GREEN 和受控逻辑侧边界。
独立规格/质量审查接受后才进入 Task2；本任务不打包、不重跑完整验收。

## Task 2: 实际行为目录及参数编辑

先读同目录 `catalog-handoff.md`、`global-constraints.md`，
正式 `docs/programmer-piece-catalog.md` 和 `prepared/catalog/` 草稿。
只实现目录与一个新测试，不改 Task1 或前序 Editor/registry/执行器。

- [ ] **1. 提升单个行为测试和无行为 API。**

```java
@Test void freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority();
public static ProgrammerPieceCatalog create();
public List<Entry> all();
public Entry byId(String id);
public List<ConnectorPreset> connectorPresets();
```

Entry 提供 id/nameKey/descriptionKey/iconPath/kind/evaluationType/evaluationTypeKey/
parameters/numberInput/newPiece/withParameter。
Parameter 包含现有 SpellParameter semantics、源 color 和 Arrow{IN,NONE}；
ConnectorPreset 提供 side/entry/newPiece。具体完整签名在 catalog-handoff.md。
无行为声明须让测试以实际目录/创建行为缺失的断言失败，而不是 NPE/UOE。
create 返回非 null 的空目录对象，all/presets 返回空列表，以缺失真实条目的断言证明 RED。

- [ ] **2. 运行真实 RED 并保留当时证据。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerPieceCatalogTest'
```

- [ ] **3. 按固定源表实现窄目录。**

create 通过公开 resolve 连接30行为；参数语义取现有有序列表，
只补显示/图标/颜色/箭头，列表不可变。每次创建独立 NBT，参数全 OFF、
number 默认0；四 connector 预设同一 ID，不创建新执行行为。
withParameter 编辑 full 键优先，保留其他键及扩展，用真实 withData；
未知 byId 返回 null，不重写未知组件或资源扫描扩充目录。

- [ ] **4. 定向 GREEN、唯一打包、自审和提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerEditorTest' reobfJar
```

保留新鲜 XML/log/exit/源码/hash；保存实际 JAR，核对新会话/快照/目录条目存在、
基础字节码 Java8，不把只存在的图标路径当纹理迁移。
git diff --check 后只 stage 本任务两个文件，提交
`feat: expose implemented spell pieces to the Programmer catalog`。
报告 `task-2-report.md`，不重跑本阶段 Task1 已验收的相同代码测试。

## 审查与继续

- [ ] 每任务独立规格/质量审查，无未解决承重问题。
- [ ] 对本阶段固定完整 diff 做整体集成审查；不重复已通过的测试。
- [ ] 更新实际能力、验证记录和证据指针，保留完整目标及真实游戏边界。
- [ ] 随后接实际 GuiScreen、源资源和 Angelica 共享绘制，不将本段计作完整 GUI。
