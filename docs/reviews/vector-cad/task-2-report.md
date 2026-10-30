# Task 2 报告：真实 CAD 时间、记忆与玩家 tick

## 结果

- 状态：`DONE`
- dispatch BASE：`9e653b17542e71506173328aa4623c84b7d0809d`
- 提交：`afa4b256cb0b9d12444e8b6d5a3c5237ed392dbe` (`feat: persist CAD vector memory and ordered player clock`)
- 完整验收：26 suites / 193 tests / 0 failures / 0 errors / 0 skipped；基线 25 suites / 191 tests 的全部既有名称、数量和断言保留，新增 `PsiCADMemoryTest` 2 tests。
- 完整证据：`evidence/task-2/full-test-build-20261030-165322-478/`，`exit.txt` 为 `exit=0`，包含 26 个当次 XML、完整命令/环境/原输出、BASE 和 10 个实际修改源码的完整快照。

## 实现范围

- 新增 `ICADData` 六方法契约与绑定真实 `ItemStack` 的 `LegacyCADData`。
- 使用 root `time`、既有 root `storedPsi`、root `storedVectorN` compound 的 `x/y/z` double；读取不分配 NBT。
- `setTime` / `setBattery` 同值不分配、不写入；负 memory index 抛 `IndexOutOfBoundsException`，null vector 抛 `NullPointerException`，两类非法 setter 均在任何 NBT 修改前失败。
- 缺失向量每次返回独立 `Vector3.zero.copy()`；保存输入和读取结果均按 primitive 值隔离；`ItemStack.copy()` 与真实 NBT 压缩字节 write/load 往返后互不影响。
- `ItemCAD` 新增 time/memory 公共接口及 private `getCADData` adapter；既有 battery 方法未改写为 adapter，以保留原有算术、事件次数和零值写入副作用。
- memory capacity 来自 `SAVED_VECTORS`；`-1` 精确映射 `255`，含 creative assembly 且无 socket 的真实路径；非法 public access 抛 `psi.spellerror.memoryoutofbounds` 且不写 NBT。
- `PsiAPI.canCADBeUpdated`：null false；`openContainer == null` true；否则唯一 CAD slot `< 9`，因此源查询的 `-1` 返回 true，但玩家 tick 因没有唯一 CAD 仍跳过；1.7.10 armor 36..39 不视为 offhand。
- `PsiPlayerGameplay` 仅在原生 FML `END` player tick 中先递增允许更新的唯一 CAD 时间，再运行既有 `PsiEnergyRuntime.tick`；PRE 不变，server/client 均执行时间，重复注册不 double tick，未增加计时网络包。

## TDD 与证据

每个目录都由 `run-task-2.ps1` 创建，清空旧测试 XML，保存 `BASE.txt`、`command-environment.txt`、`exit.txt`、`output.txt`、当次 XML、runner 及所有实际修改源码快照。统一环境：

```text
JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC
Gradle: --offline --no-daemon --max-workers=1
```

1. `evidence/task-2/red-memory-tick-20261030-163256-736/`
   - 命令：`./gradlew.bat test --tests *PsiCADMemoryTest --rerun --offline --no-daemon --max-workers=1`
   - `exit=1`，无 XML；无效 setup run。桩误用 `vazkii.psi.common.spell.Vector3`，编译报 12 个找不到符号。改为 Task 1 已有 `vazkii.psi.api.internal.Vector3`；此运行不计行为 RED。
2. `evidence/task-2/red-memory-tick-assertion-20261030-163400-848/`
   - 同上聚焦命令。
   - 有效 RED：2 tests / 2 failures / 0 errors / 0 skipped。
   - NBT/time：`expected <1> but was <0>`；tick gate：`expected <true> but was <false>`。两者均经过注册后的真实 CAD、真实 ItemStack 和 release-8 Forge fixture，属于预期 assertion failure。
3. `evidence/task-2/green-memory-tick-20261030-163641-163/`
   - 同上聚焦命令。
   - `exit=1`，无 XML；failed setup。首次实现漏掉 `PsiPlayerGameplay` 的 `ItemStack` import，编译失败；补 import 后继续，不计 GREEN。
4. `evidence/task-2/green-memory-tick-2-20261030-163729-474/`
   - 同上聚焦命令。
   - `exit=1`，2 tests / 2 failures / 0 errors。测试 subscriber 是 private nested class，Forge 1.7.10 event bus 反射调用失败，异常记录又触发未初始化 `FMLRelaunchLog.side`，表面为 NPE。仅将两位测试 listener 改为与既有 fixture 相同的 `public static final`；生产实现未因此改变。
5. `evidence/task-2/green-memory-tick-3-20261030-164004-106/`
   - 同上聚焦命令。
   - `exit=1`，2 tests / 1 failure / 0 errors；tick 测试已通过，NBT 隔离断言 `expected <1.25> but was <-1.0>`。
   - 原因是测试将 `stack.writeToNBT` 得到的同一 compound 直接传给 `loadItemStackFromNBT`，1.7.10 在该调用方式下共享 nested tag；修改 restored stack 因而也修改测试的原对象。按既有 battery fixture 改为真实 `writeCompressed` → byte array → `readCompressed` → `loadItemStackFromNBT` 存盘往返。只修正测试输入路径，生产代码未为该失败放宽。
6. `evidence/task-2/green-memory-tick-4-20261030-164212-910/`
   - 同上聚焦命令。
   - `exit=0`，2 tests / 0 failures / 0 errors / 0 skipped，首次行为 GREEN。
7. `evidence/task-2/mutation-no-default-copy-20261030-164525-690/`
   - 命令：`./gradlew.bat test --tests *PsiCADMemoryTest.cadDataPersistsTimeBatteryAndIsolatedVectorMemory --rerun --offline --no-daemon --max-workers=1`
   - 将缺失向量返回值变异为共享 `Vector3.zero`；`exit=1`，1 test / 1 assertion failure / 0 errors，`expected <0.0> but was <12.0>`。恢复 `.copy()`。
8. `evidence/task-2/mutation-unbounded-minus-one-20261030-164658-358/`
   - 同一 NBT 聚焦命令。
   - 将 capacity `-1` 变异为 `Integer.MAX_VALUE`；`exit=1`，1 test / 1 assertion failure / 0 errors，`expected <255> but was <2147483647>`。恢复 `0xFF`。
9. `evidence/task-2/mutation-clock-after-energy-20261030-164841-340/`
   - 命令：`./gradlew.bat test --tests *PsiCADMemoryTest.nativePlayerTicksGateAndOrderTheCadClockBeforeEnergy --rerun --offline --no-daemon --max-workers=1`
   - 将 incrementTime 移到能量 tick 之后；`exit=1`，1 test / 1 assertion failure / 0 errors，Regen listener 观察到 `expected <1> but was <0>`。恢复先时钟、后能量。
10. `evidence/task-2/green-restored-after-mutations-20261030-165011-345/`
    - 命令：完整 `PsiCADMemoryTest` 聚焦命令。
    - `exit=0`，2 tests / 0 failures / 0 errors / 0 skipped，证明三项变异全部恢复。
11. `evidence/task-2/format-20261030-165255-181/`
    - 命令：`./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1`
    - `exit=0`，`BUILD SUCCESSFUL in 7s`。
12. `evidence/task-2/full-test-build-20261030-165322-478/`
    - 命令：`./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1`
    - `exit=0`，`BUILD SUCCESSFUL in 1m 37s`；30 actionable tasks（13 executed、17 up-to-date）。
    - 26 suites / 193 tests / 0 failures / 0 errors / 0 skipped；`PsiCADMemoryTest` 2/2 通过，前 191 项全部保留。

## 测试覆盖的具体契约

- time 默认 0 且不分配 root；increment 为 1；`Integer.MAX_VALUE + 1` wrap 到 `Integer.MIN_VALUE`。
- direct `ICADData` time/battery 同值不写；负 slot get/set、null set 原子失败。
- addon `CADStatEvent` capacity 2：slot 0/1 可用、-1/2 拒绝；capacity -1：254 可用、255 拒绝；capacity 0：无可用；creative assembly 无 socket 路径同样得到 255。
- 未存储的合法高位读取返回独立零向量且不写 NBT；输入对象、读取结果、stack copy、压缩 NBT 往返均隔离。
- 保留 addon、`psi:cad_components`、`storedPsi`、其他 `storedVector7`；读取 legacy root `time` 和 vector compound。
- 真正 `FMLCommonHandler.instance().onPlayerPreTick/onPlayerPostTick`：hotbar END +1/PRE 不变；inventory 17 在非 null container 不变、null 时 +1；armor 36 不冒充 offhand；两个 CAD 都不变；server/client 都递增；null/no CAD 安全；重复 `preInit` 不 double tick。
- `RegenPsiEvent` listener 在事件内已观察 time=1 并取消恢复；取消不撤销 time，玩家能量保持不变，证明时钟在能量事件前。

## 自审与平台边界

- `git diff --check` 与 staged diff check 均无错误。
- `ICADData`、`LegacyCADData`、`ICAD`、`ItemCAD`、`PsiAPI`、`PsiPlayerGameplay` 的 downgraded class 均为 major version 52。
- 新增/修改 common、API、entry 代码无 `net.minecraft.client`、LWJGL、GLSM/GLStateManager 符号。
- `maxParallelForks=1`、`forkEvery=1`、test 16m/128m、`JAVA_TOOL_OPTIONS` 8m/64m、依赖锁和 strict build 流程未改。
- 36 个 CAD JSON、Task 1 Vector3/Quat、参考工程、控制者账本/audit/其他计划文档均未修改；未启动 Task 3。
- 未移植 1.7.10 不存在的原生 offhand slot 40，也未把 armor 36..39 当副手；Backhand 仍属后续范围。

## 已知日志与疑虑

- 测试 stderr 保留既有 Netty `PlatformDependent` direct-buffer 信息；Gradle 配置输出保留 Eclipse JDT 建议、`indentWithSpaces` deprecated 和 problems report 链接。完整 build 为 exit 0，无测试/编译/checkstyle/spotless 失败。
- 完整 build 后曾短暂观察到未跟踪 `.mixin.out/class/net/minecraft/entity/player/EntityPlayer.class`；删除命令被执行策略拒绝且未执行。最终检查时该临时目录已不存在，`git status --short` 为空，提交严格只有 `src`。无剩余已知疑虑。
