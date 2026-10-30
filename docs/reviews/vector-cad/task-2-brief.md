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


## 前序任务接口与兼容性边界
Task1于3110455实现Vector3/Quat，9e653b1补充公共契约文档；方法体与测试保持源算法。Vector3(x,y,z)、copy()、public x/y/z已存在，使用primitive NBT按值隔离。源signed-zero/NaN equals/hash的例外保留，禁止以Vector3作hash key或依赖这类去重/查找；当前数学消费者没有这样使用。不要修改Task1数学/旧17测试。Task1现有full基线为25suites/191tests（包括原174），新增Task2测试后全部保留。

