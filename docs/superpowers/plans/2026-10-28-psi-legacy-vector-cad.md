# CAD 时钟、向量记忆与纯向量术式实现计划

> **面向 AI 代理的工作者：** 必需子技能：使用 superpowers:subagent-driven-development 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 为真实 CAD 增加玩家 tick 时间和向量记忆，并把 18 个纯向量组件接入既有 NBT→编译→执行流程。

**架构：** 先移植源 Vector3/Quat 算法和 1.7 类型转换，再以原生 ItemStack NBT 存储 CAD 数据。CAD 时钟沿用唯一 CAD 查询，在玩家 END tick 的能量处理之前更新。最后注册不依赖世界操作的向量组件，使用已有类型/参数/元数据/执行器，不复制另一套编译器。

**技术栈：** Forge 10.13.4.1614、GTNH conventions 2.0.27、Angelica 2.2.29 必需、UniMixins 0.3.1、Java8 基础成品/JDK25 构建。

## 设计决定

存储采用源 ItemCAD 已定义的历史字段 `time`、`storedPsi`、`storedVectorN`（x/y/z compound），无需迁移本工程已验收的电池/组件 NBT。读取不创建 NBT；写入只修改自己的字段，保留扩展和其他记忆。返回/输入的 mutable Vector3 与存储隔离。

不选择模拟现代 DataComponents/Codec，也不引入不必要的 ICADData 缓存。现代 Vector3 的 Codec/StreamCodec 字段由本阶段实际消费它的 CAD 原生 NBT 替代；尚无向量网络消息，不添加假现代编解码器。

18 个组件不包含 world raycast，亦不包含 source min/max 两个共享 Vector3.zero 的组件；这些仍是完整移植清单中的未完成项，不注册占位。该批使孤立行为覆盖从 5 增至 23，不代表世界施法或 GUI 已贯通。

## 全局约束

- 实际工程 E:/codex/Psi-1.7.10，分支 port/legacy-foundation，阶段基线 1131a406987aa13743c43546a8f9d6e56d572ee8；参考 E:/codex/Psi-master 与 E:/codex/ae2/GTNH/Angelica-master 只读。
- 用户批准路线 A、完整移植全部 Psi110 内容、Angelica 必需；本阶段结束不能声称完整移植完成。
- 保留已有174个测试的名称和数量、两种真实 Mixin 启动顺序和所有原生伤害/网络断言，不通过削弱旧断言解决新代码失败。
- 平台/依赖锁/strict verification 不变；所有新基础 Psi 类 major52，common/API/entry 无直接 client/LWJGL/GLSM 符号。
- 保留 maxParallelForks=1、forkEvery=1、16m/128m 测试 heap；不删除原生 FML streams/Log4j hooks，不扩大 heap。
- 保留36个 CAD JSON 的原始字节；不改参考源、不推送/合并/发布，不删除旧计划工作区。
- 每个任务先有真实 assertion RED，编译失败/缺类不能冒充行为 RED。每次运行独立目录，保存 command/env/exit/output/XML，以及当次修改的全部源/config/build快照和 dispatch BASE。未改文件由 BASE 提供，不重复复制整个工程。
- 纯数学/编译测试使用真实生产类和字面期望；原生 CAD/tick 测试复用当前 release8 Forge fixture，不以 mock transport/伪 Tick 方法替代原生入口。
- 一次只分派一个实现者，每任务独立规格/质量审查，全部任务后整体审查。控制者执行独立 clean/full/artifact 验收。
- 尽量只跑当前改动的聚焦测试；每任务提交前一次完整 test/build。新运行不得混入旧 XML 冒充该次证据。
- 不增加未实现的子弹、世界施法、护甲事件、GUI/渲染功能。CAD component/message 覆盖保持36/38、3/16。

## 验证环境

```powershell
$env:JAVA_HOME='E:/codex/.tools/java/jdk-25.0.2'
$env:PATH="$env:JAVA_HOME/bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS='-Xms8m -Xmx64m -XX:+UseSerialGC'
```

本计划 workspace：`.superpowers/sdd/2026-10-28-psi-legacy-vector-cad`。每任务报告 `task-N-report.md`，证据 `evidence/task-N/<unique-run>/`。实现者报告回传 DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED、提交、测试一句话及疑虑。

## 文件职责

- `api/internal/Vector3.java`、`Quat.java`：源向量/四元数行为和可用的原生类型转换；不装载客户端。
- `api/cad/ICADData.java`、`common/legacy/cad/LegacyCADData.java`：绑定一个实际 ItemStack 的时间、电池原始值及独立向量记忆存储。
- 修改 `api/cad/ICAD.java`、`common/item/ItemCAD.java`、`api/PsiAPI.java`、`common/legacy/player/PsiPlayerGameplay.java`：CAD 能力与源顺序的实际 FML tick。
- 修改 `common/spell/SpellRuntimeException.java`：本阶段实际使用的 memory/divide 错误 key 常量；不重构异常层。
- `common/spell/base/VectorSpellPieces.java`：18个源行为；可有小而清晰的 operator 基类/声明辅助，不用反射映射或大型 opcode interpreter。
- 修改 `BasicSpellPieces.registry()`：把该18个真实行为纳入默认 registry，既有5行为保留。
- 新增 `api/internal/Vector3Test.java`、`QuatTest.java`；`common/legacy/player/PsiCADMemoryTest.java`、`LegacyCADMemoryScenarios.java`；`common/spell/VectorSpellPiecesTest.java` 及必要聚焦测试工具。
- 修改 `LegacyForgeFixtureRuntime.java` 只添加 cad-memory 场景路由；既有网络 fixture 不膨胀。
- `docs/vector-cad-validation.md`、`docs/progress.md`、`docs/parity-status.md`：验收事实、源映射和剩余范围。

## 任务 1：向量与四元数行为

**创建：** src/main/java/vazkii/psi/api/internal/{Vector3,Quat}.java。
**测试：** src/test/java/vazkii/psi/api/internal/{Vector3Test,QuatTest}.java。
**原生 adapter 测试：** src/test/java/vazkii/psi/common/legacy/player/{VectorMinecraftAdapterTest,LegacyVectorAdapterScenarios}.java；修改 LegacyForgeFixtureRuntime 只路由 vector-adapters 场景。
**参考：** E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/api/internal/{Vector3,Quat}.java。完整阅读这两个源，不移植不存在的平台类。

- [ ] **1. 先写可运行的字面数学断言。** 若需先补无行为签名让测试编译，应保持无行为并保存快照；缺类不算最终 RED。

```java
Vector3 a = new Vector3(2, -3, 6);
Vector3 b = new Vector3(-1, 4, 2);
assertVector(1, 1, 8, a.copy().add(b));
assertVector(3, -7, 4, a.copy().subtract(b));
assertEquals(-2D, a.dotProduct(b));
assertVector(-30, -10, 5, a.copy().crossProduct(b));
assertEquals(7D, a.mag());
assertEquals(49D, a.magSquared());
assertVector(0, 0, 0, a.copy().project(new Vector3()));
```

覆盖 mutator 返回自身、copy/set 不别名、multiply/negate、zero normalize、isZero/isAxial、源 dot ±1 小误差夹取的开区间和普通非单位点积、非零投影。rotate 使用弧度，(1,0,0) 绕 (0,0,2) π/2→(0,1,0)，axis 不变；直接 Quat 旋转亦覆盖。保留源零轴数学结果，不悄悄换成 identity。toString 使用5位有效数字/HALF_UP，普通输入给字面结果；不增加全局 finite sanitize。

```java
Vector3 axis = new Vector3(0, 0, 2);
assertVectorClose(0, 1, 0, new Vector3(1, 0, 0).rotate(Math.PI / 2, axis), 1e-12);
assertVector(0, 0, 2, axis);
assertVectorClose(1, 2, 3, new Vector3(2, 4, 6).rotate(Math.PI / 2, new Vector3()), 1e-12);
```

- [ ] **2. 验证 RED，保存相关源码与输出。**

```powershell
./gradlew.bat test --tests '*Vector3Test' --tests '*QuatTest' --rerun --offline --no-daemon --max-workers=1
```

- [ ] **3. 实现源数学算法与 1.7 adapter。** 保留 public mutable x/y/z、public static final zero、源方法名/链式行为、equals/hashCode 算法。Vec3 对应 xCoord/yCoord/zCoord 和 createVectorHelper；BlockPos/Vec3i 对应 ChunkCoordinates，Direction 对应 ForgeDirection 的 offset 字段。toVec3i/toBlockPos 使用 MathHelper.floor_double，负小数必须向下取整。文档标明这种旧版类型替代，不引入 modern Codec/StreamCodec/BlockPos 类型。

```java
public Vector3 normalize() {
    double length = mag();
    if (length != 0) multiply(1 / length);
    return this;
}
public ChunkCoordinates toBlockPos() {
    return new ChunkCoordinates(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
}
```

Adapter 测试必须通过转换后的数值/独立对象可观察效果，不单测 trivially assigned getters。fromEntity 可复用已验收真实 fixture 场景或小的原生实体 fixture；不要伪造 Entity。

```java
// 在既有 LegacyForgeFixtureLauncher 的 vector-adapters 场景内使用实际 player。
player.setPosition(12.25, -8.5, 9.75);
assertVector(12.25, -8.5, 9.75, Vector3.fromEntity(player));
Vector3 position = new Vector3(-0.25, 2.75, -3.01);
ChunkCoordinates block = position.toBlockPos();
assertEquals(-1, block.posX);
assertEquals(2, block.posY);
assertEquals(-4, block.posZ);
```

- [ ] **4. GREEN、格式化、完整回归及提交。**

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src/main/java/vazkii/psi/api/internal src/test/java/vazkii/psi/api/internal
git commit -m 'feat: port source vector and quaternion math'
```

提交前自审，完整报告写 task-1-report.md；明确缺失的现代序列化 API 和旧版 adapter，不宣称术式已增加。

## 任务 2：真实 CAD 时间、记忆与玩家 tick

**创建：** api/cad/ICADData.java、common/legacy/cad/LegacyCADData.java；测试 PsiCADMemoryTest/LegacyCADMemoryScenarios。
**修改：** ICAD、ItemCAD、PsiAPI、PsiPlayerGameplay、SpellRuntimeException、LegacyForgeFixtureRuntime。
**依赖：** Task1的 public Vector3(double,double,double)、copy() 和 x/y/z。
**权威参考：** 现代 api/cad/ICAD.java、ICADData.java、common/core/handler/capability/CADData.java、common/item/data/CADDataValue.java、common/item/ItemCAD.java、common/core/handler/PlayerDataHandler.java、api/PsiAPI.java。

### 已裁定的旧版存储与接口

时间写 root `time`，电池原始值 root `storedPsi` 保持；向量写 root `storedVectorN` compound，三个 double 字段 x/y/z。LegacyCADData 只绑定传入的 ItemStack，不缓存数据；setTime/setBattery 值未变化时不得分配/写 NBT。getSavedVector 未存储时返回独立的 Vector3.zero.copy()；存储和读取双方隔离对象。

原始 ICADData 的负索引 get/set 抛 IndexOutOfBoundsException，null向量写入抛 NullPointerException，均不得留下部分NBT修改。无需为未使用的槽批量写零字段；读取不存在的非负槽即可按源返回独立默认向量。ItemCAD 公共接口仍用下述 SpellRuntimeException 表达容量边界。

ICADData 提供源六个方法：getTime/setTime/getBattery/setBattery/getSavedVector/setSavedVector。ItemCAD 增加源 ICAD 的 getTime/incrementTime/getMemorySize/setStoredVector/getStoredVector；getCADData 保持私有 helper。已有 battery 方法可以调用该 adapter，但原有算术、事件次数与只读行为必须不变，不顺便重写电池。

记忆容量来自 getStatValue(SAVED_VECTORS)；-1 对应255，其他值原样。index<0 或 index>=capacity 抛本工程既有 SpellRuntimeException，message为 `psi.spellerror.memoryoutofbounds`。没有 socket 的 stat=-1 按源也得到255，不擅自改成0。非法访问不得写 NBT。capability 内部 setter/read 的合法索引由 ItemCAD 公共入口把关，不增加 unrelated cap。

- [ ] **1. 写原生 CAD NBT/记忆断言并取得 RED。** 测试通过注册后的 ModCADItem.CAD 和实际 ItemStack/存取接口，检查 source time 默认、wrap、invalid slot、deep-copy 和无副作用。

```java
ItemStack cad = new ItemStack(ModCADItem.CAD);
assertEquals(0, ModCADItem.CAD.getTime(cad));
assertFalse(cad.hasTagCompound());
ModCADItem.CAD.incrementTime(cad);
assertEquals(1, ModCADItem.CAD.getTime(cad));
cad.getTagCompound().setInteger("time", Integer.MAX_VALUE);
ModCADItem.CAD.incrementTime(cad);
assertEquals(Integer.MIN_VALUE, ModCADItem.CAD.getTime(cad));
```

构建真实 socket/basic 和 addon CADStatEvent 改容量：capacity2时slot0/1可用，-1/2拒绝且正确key；capacity -1时254可用/255拒绝；capacity0无可用。读取未存的高位不得allocate NBT；set vec(1.25,-2.5,3.75)后改输入和读取结果，后续读取仍为原值；ItemStack.copy 与原生 writeToNBT/loadItemStackFromNBT 后隔离并保留数据。保留 root addon、component、storedPsi 和其他 storedVector 字段，覆盖legacy已有time/向量compound读取。不做没有消费方的现代 CapabilityData 整体迁移。

- [ ] **2. 接入源顺序时钟门控，并取得原生 FML tick 的 RED。** 新 PsiAPI.canCADBeUpdated：null player→false；openContainer==null→true；否则唯一 CAD slot<9（包括-1的源查询返回，但 tick 上层因无唯一 CAD跳过）。1.7.10 没有原生 offhand slot40，不把 armor slot36..39冒充副手；Backhand 集成仍未移植。

```java
if (event.phase != TickEvent.Phase.END || event.player == null) return;
ItemStack cad = PsiAPI.getPlayerCAD(event.player);
if (cad != null && PsiAPI.canCADBeUpdated(event.player)) {
    ((ICAD) cad.getItem()).incrementTime(cad);
}
PsiEnergyRuntime.tick(PsiPlayerProperties.get(event.player), NetworkPlayerPsiSync.INSTANCE);
```

测试使用真正 `FMLCommonHandler.instance().onPlayerPreTick(player)` / `onPlayerPostTick(player)` 触发原生 bus，不能直接调用 PsiPlayerGameplay.tick。hotbar唯一CAD END只+1，PRE不变；inventory17在非null container时不变、container=null时+1；armor槽不冒充副手；两个CAD都不变；server/client side均验证。RegenPsiEvent listener 读取已经+1的CAD时间并取消能量恢复，证明计时位于恢复事件前且取消不撤销时间；不引入新的计时网络包。注册重复不会double tick，既有 full sync/能量行为必须保持。

- [ ] **3. 实现数据与 tick 后运行 GREEN。**

```java
public int getMemorySize(ItemStack stack) {
    int count = getStatValue(stack, EnumCADStat.SAVED_VECTORS);
    return count == -1 ? 0xFF : count;
}
public void setStoredVector(ItemStack stack, int slot, Vector3 value) {
    if (slot < 0 || slot >= getMemorySize(stack)) {
        throw new SpellRuntimeException(SpellRuntimeException.MEMORY_OUT_OF_BOUNDS);
    }
    getCADData(stack).setSavedVector(slot, value);
}
```

```powershell
./gradlew.bat test --tests '*PsiCADMemoryTest' --rerun --offline --no-daemon --max-workers=1
```

- [ ] **4. 聚焦保护性变异、自审、完整 build 和提交。** 至少证明去掉返回 copy、容量-1按无界处理或把计时移到能量事件后会被相关测试抓住；恢复代码再GREEN，不扩大测试heap。完整报告 task-2-report.md 保存每种语义与旧平台offhand边界。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src
git commit -m 'feat: persist CAD vector memory and ordered player clock'
```

## 任务 3：18 个纯向量术式接入默认编译执行

**创建：** src/main/java/vazkii/psi/common/spell/base/VectorSpellPieces.java；src/test/java/vazkii/psi/common/spell/VectorSpellPiecesTest.java。
**修改：** BasicSpellPieces.registry；SpellRuntimeException 增加实际使用的 DIVIDE_BY_ZERO key。仅必要时拆分聚焦 operator 类，不改编译器架构。
**依赖：** Task1 Vector3/Quat 的源数学行为。Task2 不新增执行器上下文接口。

完整阅读参考 `common/spell/operator/vector/` 下列18类，以及 api/spell/piece/PieceOperator、api/spell/SpellPiece.getParamValue、SpellParam、LibPieceNames、ModSpellPieces 的对应声明。每个参数名、必需/可禁用、类型和复杂度都取这些源；不得根据文件名猜测。例如 magnitude/extract/signum 的参数是target，absolute是vector，planar-normal是vector1，rotate是vector/axis/angle，subtract与sum都有可选vector3。

| 源 class 后缀（PieceOperator 前缀） | 稳定 ID（psi:前缀） | 字面行为例子 |
| --- | --- | --- |
| VectorConstruct | operator_vector_construct | x2,y-3,z6→(2,-3,6)；所有方向OFF→新零向量 |
| VectorSum | operator_vector_sum | a(2,-3,6)+b(-1,4,2)→(1,1,8)；可选c(1,1,1)→(2,2,9) |
| VectorSubtract | operator_vector_subtract | a-b→(3,-7,4)；可选c→(2,-8,3) |
| VectorMultiply | operator_vector_multiply | a*2→(4,-6,12) |
| VectorDivide | operator_vector_divide | a/2→(1,-1.5,3)；±0→dividebyzero |
| VectorCrossProduct | operator_vector_cross_product | a×b→(-30,-10,5) |
| VectorNormalize | operator_vector_normalize | (3,4,0)→(.6,.8,0)，zero→zero |
| VectorNegate | operator_vector_negate | a→(-2,3,-6) |
| VectorMagnitude | operator_vector_magnitude | a→Double7 |
| VectorExtractX | operator_vector_extract_x | a→Double2 |
| VectorExtractY | operator_vector_extract_y | a→Double-3 |
| VectorExtractZ | operator_vector_extract_z | a→Double6 |
| VectorProject | operator_vector_project | a onto(0,2,0)→(0,-3,0)，zero-axis→zero |
| VectorDotProduct | operator_vector_dot_product | a·b→Double-2 |
| VectorRotate | operator_vector_rotate | (1,0,0),axis(0,0,2),angleπ/2→(0,1,0) |
| VectorAbsolute | operator_vector_absolute | a→(2,3,6) |
| VectorSignum | operator_vector_extract_sign | a→(1,-1,1) |
| PlanarNormalVector | operator_planar_normal_vector | a→(6,2,-3)，是坐标循环，不是几何平面叉积 |

18个均 Kind.OPERATOR、complexity1（源 PieceOperator 默认）；evaluationType 按返回值 Vector3/Double。每种变换不得修改输入，源该批使用copy/new；无需替min/max修source global-zero行为，因为这两个不在本任务注册范围。

- [ ] **1. 先写完整 codec→compiler→execute 行为测试。** 默认registry开始只有5种，缺失真实行为须造成 assertion RED；可先检查实际grid产生预期向量/Debug输出，不以注册count常量或源码字符串代替执行。

```java
// 通过真实 SpellDocumentCodec round-trip 后编译，Debug消费实际构造器结果。
spell.put(4, 4, piece("trick_debug", "_target", 4));
spell.put(5, 4, piece("operator_vector_construct", "_x", 1, "_y", 4, "_z", 2));
spell.put(5, 3, number("2"));
spell.put(6, 4, number("-3"));
spell.put(5, 5, number("6"));
assertEquals(Collections.singletonList("Vector[2, -3, 6]"), output(compileBasic(spell)));
```

按上述18个字面例子建立codec-round-tripped网格，不用mock Execution直接返回预置结果替代编译；必要测试用 source构造器/Number生成inputs，不新增生产测试专用 constant_vector。测试逐组件的参数声明与实际类型错误、缺少必需/启用的可选空输入错误、可选OFF默认、metadata复杂度/带宽、重复执行及结果/输入别名隔离。

- [ ] **2. 先保存 RED，再最小实现默认注册与行为。**

```java
// BasicSpellPieces.registry() existing five registrations stay.
VectorSpellPieces.register(registry);
```

```java
// Representative operator execute; actual parameter names/types come from each source.
Vector3 first = (Vector3) execution.parameter("psi.spellparam.vector1");
Vector3 second = (Vector3) execution.parameter("psi.spellparam.vector2");
return first.copy().crossProduct(second);
```

不要为向量添加全局 finite 检查。现代 SpellPiece.getParamValue 只检查 Number NaN/Infinity，现有 SpellExecutionContext.parameter 已实现；Vector3可包含非有限值，numeric extract/magnitude被下游消费时仍走现有Number错误。测试NaN/Infinity保留这一真实边界，不“改进”为不相同的语义。除零 message为 `psi.spellerror.dividebyzero`。

- [ ] **3. GREEN及保护性变异。** 对新默认registry的真实编译测试，去掉register、返回输入本身再mutate、颠倒叉积、角度错用度数、遗漏optional3、漏除零判断必须至少有对应断言失败；不要求每次全套跑。

```powershell
./gradlew.bat test --tests '*VectorSpellPiecesTest' --rerun --offline --no-daemon --max-workers=1
```

- [ ] **4. 自审、完整 build、文档和提交。** 若原有test真的断言旧registry总数，只为已批准的默认registry增长更新那一条预期，保留原测试名称/数量及真实旧行为断言。报告所有18个源→ID映射、参数/类型/metadata覆盖、非有限与别名边界、实际compiled结果。更新docs/vector-cad-validation.md、progress.md、parity-status.md，将23/173写为孤立行为，不冒充游戏中可编辑/解锁/施法。

```powershell
./gradlew.bat spotlessApply --offline --no-daemon --max-workers=1
./gradlew.bat test --rerun build --offline --no-daemon --max-workers=1
git add src docs/vector-cad-validation.md docs/progress.md docs/parity-status.md
git commit -m 'feat: execute source vector operators in legacy spell graphs'
```

## 控制者最终验收

- [ ] 每个任务独立规格/质量审查，处理Critical/Important；记下Minor供整体审查裁定。
- [ ] 单独 spotlessApply clean，确认产物目录消失，再test --rerun build；逐名保留174旧tests，新增测试全部执行。
- [ ] 实JAR基础major52、common隔离、36CAD资源原字节、参考源哈希与生产HEAD同一性；不改依赖图/校验。
- [ ] 整体审查全部阶段diff与CAD/tick/数学/编译边界；不重复全量测试，除非新发现确需验证。
- [ ] 归档本阶段原始文本记录与SHA256 manifest并核对staged/HEAD Git blobs；保留唯一二进制证据，不删除旧workspace。
- [ ] 记录最终artifact hash、已完成能力、23/173等实际覆盖和游戏/Angelica未验收范围；保持分支，不push/merge/release。
