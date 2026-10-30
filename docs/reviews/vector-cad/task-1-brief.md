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

