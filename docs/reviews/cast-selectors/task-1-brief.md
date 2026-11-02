## Task 1: 显式施法输入与可重入执行

**修改/新增：** src/main/java/vazkii/psi/common/spell/SpellCastContext.java、
PieceBehavior.java、SpellExecutionContext.java、CompiledSpell.java；
src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java。
工作目录 E:/codex/Psi-1.7.10；读取当前 workspace 的 global-constraints.md 和 run-evidence.ps1。
不读其他计划 workspace。不得改其他生产逻辑或已有测试断言。

- [ ] **1. 先写测试和最小 API 声明。** 新输入类只保存值与提供 getter，
执行器新 overload 在 RED 阶段只调用旧入口，不传入输入；默认 castContext() 先返回 EMPTY。
这些无行为接线的声明只为测试编译，报告中列明。真正的执行输入传递必须在 RED 后实现。

```java
public final class SpellCastContext {
    public static final SpellCastContext EMPTY = new SpellCastContext(null, null, 0);
    private final EntityPlayer caster;
    private final Entity focalPoint;
    private final int loopcastIndex;
    public SpellCastContext(EntityPlayer caster) { this(caster, caster, 0); }
    public SpellCastContext(EntityPlayer caster, Entity focalPoint, int loopcastIndex) {
        this.caster = caster;
        this.focalPoint = focalPoint;
        this.loopcastIndex = loopcastIndex;
    }
    public EntityPlayer caster() { return caster; }
    public Entity focalPoint() { return focalPoint; }
    public int loopcastIndex() { return loopcastIndex; }
}
// PieceBehavior.Execution:
default SpellCastContext castContext() { return SpellCastContext.EMPTY; }
// CompiledSpell: public SpellExecutionContext execute(SpellCastContext cast, Consumer<String> debug)
```

测试使用真实codec-round-trip文档和已编译 Action。可以在测试 registry 增加一个
读取 `execution.castContext().loopcastIndex()` 的行为，作为公共 Execution 扩展契约消费者，
不得增加生产测试专用术式。用字面序号7、-3分别执行同一CompiledSpell并核对结果/debug；
原入口随后仍是0。嵌套执行中用不同输入，外层继续读取仍为7，内层结果独立。
同一输入反复运行时 stop/result/debug 不共享；显式 null 输入拒绝。
编写测试前点名每项捕获的破坏（忽略输入、全局上下文覆盖、复用运行状态或吞掉null）。

- [ ] **2. 保存 assertion RED。**

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-red -Mode focused -Tests '*SpellCastContextTest'
```

必须读取XML确认失败由上下文未传递等实际断言引起，不能把编译/环境失败当RED。

- [ ] **3. 最小接线并 GREEN。** 每次创建新的 SpellExecutionContext 保存非null输入，
通过 castContext() 返回；旧入口传 EMPTY。不要改变执行栈、Action hash、参数和异常语义。

```java
public SpellExecutionContext execute(Consumer<String> debug) {
    return execute(SpellCastContext.EMPTY, debug);
}
// new overload starts with:
SpellExecutionContext context = new SpellExecutionContext(Objects.requireNonNull(cast, "cast"), debug);
```

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-green -Mode focused -Tests '*SpellCastContextTest'
```

- [ ] **4. 自审、验证和提交。** 聚焦修改：临时忽略传入输入，或使嵌套执行覆盖当前输入，
至少执行一个对应真实 assertion failure；按原字节恢复，记录恢复hash，再GREEN。
格式化后跑一次完整test/build，记录旧204名称/数量保留和告警。

```powershell
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-format -Mode format
& ./.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors/run-evidence.ps1 -Name task-1-full -Mode full
git add src
git commit -m 'feat: pass native cast inputs into isolated executions (task 1)'
```

报告写 task-1-report.md：RED/GREEN命令、XML数、快照、变异与恢复、
新API/文件、完整构建和未修改旧断言证据。只回传状态、commit、一行测试摘要和疑虑。

