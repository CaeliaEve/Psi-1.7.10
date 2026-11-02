# Task 1 Report: 显式施法输入与可重入执行

## 状态

DONE

提交：`fe7b41f feat: pass native cast inputs into isolated executions (task 1)`

## 实现

- 新增 `SpellCastContext` 值对象，逐字采用任务简报指定的 `EMPTY`、`caster`、`focalPoint`、`loopcastIndex` 构造与 getter 契约。
- 为 `PieceBehavior.Execution` 新增默认 `castContext()`，外部/旧实现默认获得 `SpellCastContext.EMPTY`。
- `SpellExecutionContext` 每次执行保存自己的非空 `SpellCastContext`，并通过公共执行契约返回；结果网格、当前 Action、停止状态和 debug sink 仍属于单次执行。
- 为 `CompiledSpell` 新增 `execute(SpellCastContext, Consumer<String>)`；旧 `execute(Consumer<String>)` 保留并显式传入 `EMPTY`。Action 栈顺序、hash、参数解析和异常传播未改。
- 新增 `SpellCastContextTest`，通过 `SpellDocumentCodec.write/read` 的真实 round trip 和实际编译 Action 验证字面输入 `7`、`-3`、旧入口 `0`、同一 `CompiledSpell` 的嵌套执行、同一输入重复执行隔离以及显式 null 拒绝。registry 中的上下文读取行为只存在于测试。

## TDD 脚手架

在第一次行为 RED 前，仅加入了以下可编译声明：

- 完整的 `SpellCastContext` 值对象与 getter。
- `PieceBehavior.Execution.castContext()` 默认返回 `SpellCastContext.EMPTY`。
- 新 `CompiledSpell.execute(SpellCastContext, Consumer<String>)` overload 仅委托旧入口，完全忽略输入。

真正把输入保存到每次执行上下文并从 `castContext()` 返回的接线，只在有效 assertion RED 后实现。

测试编写前点名的破坏：

- 新 overload 忽略输入：字面 `7`、`-3` 会读成默认 `0`。
- 使用全局/共享上下文：嵌套 `-3` 执行会覆盖外层仍应为 `7` 的输入。
- 重用运行状态：同一输入反复执行会共享 stop、result 或 debug。
- 吞掉显式 null：null 会被静默替换为默认输入。

## RED 证据

### 不计入 RED 的搭建失败

命令：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-red -Mode focused -Tests '*SpellCastContextTest'
```

- Gradle 确实执行了 `:test`，XML 为 4 tests / 4 failures / 0 errors。
- 其中三个用例的 `failure.type` 是 `SpellCompilationException`，消息为 `psi.spellerror.notricks`；fixture 的上下文读取行为最初不是可执行 Trick，属于测试搭建错误，明确排除，不算 RED。
- `repeatedExecution...` 已出现 `AssertionFailedError`，但整次运行因上述搭建错误不作为正式 RED。
- 原始命令、输出、XML 和源码快照保留在 `evidence/task-1-red/`，未覆盖。

### 有效 assertion RED

修正 fixture 为真实可执行 Trick 后运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-red-assertion -Mode focused -Tests '*SpellCastContextTest'
```

- Gradle 输出包含 `> Task :test`。
- XML：4 tests / 4 failures / 0 errors，四项均为 `org.opentest4j.AssertionFailedError`。
- 显式 `7` 实际为 `0`；嵌套外层 `7` 实际为 `0`；重复执行结果预期 `7` 实际为 `0`；显式 null 预期抛出 `NullPointerException` 但未抛出。
- 失败原因正是输入尚未接线，未出现编译或环境错误。
- 原始证据：`evidence/task-1-red-assertion/`。

## GREEN 证据

最小接线后运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-green -Mode focused -Tests '*SpellCastContextTest'
```

- XML：4 tests / 0 failures / 0 errors / 0 skipped。
- `BUILD SUCCESSFUL`，原始证据：`evidence/task-1-green/`。

## 聚焦保护性变异与原字节恢复

变异前 `src/main/java/vazkii/psi/common/spell/CompiledSpell.java` SHA-256：

`0153E52D5E35B4D47E543737E1E39B7296320956D267C3A6302843E0A4D45775`

临时把新 overload 创建执行上下文时的输入改成 `SpellCastContext.EMPTY`，即故意忽略传入输入，然后运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-mutation-ignore-input -Mode focused -Tests '*SpellCastContextTest'
```

- XML：4 tests / 4 failures / 0 errors，四项均为 `AssertionFailedError`。
- 字面输入、嵌套、重复执行结果和 null 拒绝均抓住该变异。
- 原始证据：`evidence/task-1-mutation-ignore-input/`。

用反向补丁恢复后 SHA-256：

`0153E52D5E35B4D47E543737E1E39B7296320956D267C3A6302843E0A4D45775`

哈希完全一致，证明按原字节恢复。随后运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-green-restored -Mode focused -Tests '*SpellCastContextTest'
```

- XML：4 tests / 0 failures / 0 errors / 0 skipped。
- `BUILD SUCCESSFUL`，原始证据：`evidence/task-1-green-restored/`。

## 格式化与完整验证

第一次格式化命令：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-format -Mode format
```

stage runner 的单元素 `switch` 输出退化为 scalar string，导致 native splat 把 `spotlessApply` 按字符传给 Gradle，实际报 `Task 's' is ambiguous`。该运行不计格式化结果，原始记录保留在 `evidence/task-1-format/`。控制者随后仅把 runner 的赋值改为 `@(switch (...))` 强制参数数组，没有改生产代码。

修复 runner 后的唯一格式化运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-format-fixed -Mode format
```

- `spotlessApply` 与各语言 Apply task 成功，`BUILD SUCCESSFUL in 8s`。
- 原始证据：`evidence/task-1-format-fixed/`。

完整运行：

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-full -Mode full
```

- `BUILD SUCCESSFUL in 1m 49s`，30 actionable tasks（11 executed, 19 up-to-date）。
- XML：28 suites，208 tests，0 failures，0 errors，0 skipped，208 个唯一测试名称。
- 新 `SpellCastContextTest`：4 tests；旧测试：204 tests。
- 与 `evidence/controller/baseline.json` 逐名和次数比较：204 个旧测试名称缺失 0、次数变化 0。
- baseline 中 43 个既有测试源文件逐个 SHA-256 比较：变化 0；未修改任何旧测试断言。
- 构建 JAR 已由 runner 保存，SHA-256：`3C8BAF01721A72450F964E777A65499C411E0A1FAE115EAAB68795154ADECF9B`。
- 控制者独立审计 `evidence/controller/task-1-audit.json`：208 tests / 28 suites 全通过；旧 204 名称/次数和 43 个旧测试源原字节保留；JAR 79 个 major 52 类、77 个 common 类安全；36 个资源、64 个参考输入、6 个平台/锁文件和本任务 5 个源快照均一致。
- 原始输出、XML、快照、problems report、generated manifest 和 JAR：`evidence/task-1-full/`。
- 保留的既有告警原文：`Recommend replacing '4.19.0' with '4.19' for Eclipse JDT`；`'indentWithSpaces' is deprecated, use 'leadingTabsToSpaces' in your gradle build script instead.`；以及每个 JVM 的 `Picked up JAVA_TOOL_OPTIONS: -Xms8m -Xmx64m -XX:+UseSerialGC`。未关闭日志或 hooks 消噪。

## 修改文件

- `src/main/java/vazkii/psi/common/spell/SpellCastContext.java`（新增）
- `src/main/java/vazkii/psi/common/spell/PieceBehavior.java`
- `src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java`
- `src/main/java/vazkii/psi/common/spell/CompiledSpell.java`
- `src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java`（新增）

## 自审

- 完整性：覆盖简报要求的构造/getter、显式输入、旧入口默认值、嵌套可重入、重复执行隔离和 null 拒绝。
- 范围：仅修改简报列出的四个生产文件和一个新增测试文件；没有改 registry 默认数量、平台、依赖、heap/fork、hooks、旧测试或 CAD JSON。
- 状态隔离：`SpellCastContext` 只保存传入引用和值，不读取或缓存实时玩家状态；每次 execute 都新建执行上下文。
- 算法保持：执行 Action 的数组、栈顺序、结果写入、stop 分支、current 清理、hash 与参数语义未改。
- 质量：`git diff --check` 通过；格式化、聚焦测试和完整 test/build 均通过。

## 疑虑

无实现正确性疑虑。唯一异常是 stage runner 的 format 单元素参数 bug；控制者已做最小数组强制修复，失败与修复后的原始证据均保留。
