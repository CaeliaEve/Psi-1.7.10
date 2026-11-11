# 三个 Entity 纯读取组件实现计划

> **面向 AI 代理的工作者：** 正式派发后使用 superpowers:executing-plans，或经 root 显式调度的 superpowers:subagent-driven-development 逐任务实施。步骤使用复选框。本文件为正式计划；具体生产/Gradle/HEAD/index权限由root逐任务独占派发。

**目标：** 移植三个来源真实 Entity reader 和 Programmer 原图文，保留 raw Float、玩家局部位置公式与原错误边界。

**架构：** 独立 EntitySpellPieces 注册器共用一个必选非 constant Entity target；Basic 只加一次注册，异常类补 NULL_TARGET。无新 Execution API，全局 Vector3 与执行框架保持既有合同。

**技术栈：** Forge1.7.10、Java8发行字节码、JUnit5、真实 NBT codec/compiler、现有 Legacy 官方 transformer/真实 MP fixture、offline Gradle；Angelica必需。

---

2026-11-11，Asia/Hong_Kong。工作根 `E:/codex/Psi-1.7.10`；source根 `E:/codex/Psi-master/Xplat/src`只读；全部exec `login:false`。正式设计为 `docs/superpowers/specs/2026-11-11-entity-readers-design.md`。原准备期d0f48c4保留历史身份，不代替正式BASE；独立设计/计划审计C0/I0/M0已接受，既有持续授权覆盖。

## 实际前置交接

memory已由docs收口 `affc4419cc1246fda33cdc0b6164a5704053cd91` 整体关闭；原production/artifact HEAD保持 `62fc1e8fb00a803580e298eb2ac2e703aa49835e`。实际common66/173、Catalog66/choices69，最后真实Catalog5/Panel2 XML全部0；四GREEN原bytes已逐一绑定原HEAD。实际JAR为150base52/125commonAPIentry/95MR65/81匹配资源，SHA256 `7D1F85D5A0CD6CE96AD0EF5B5BC684EE4A58FC72E030C183157CAAB0FE81EBC3`。既有memory成功测试/末包不重跑。九个所需API blob与原artifact相同，三新ID/NULL_TARGET和语言键仍缺失。以下准备期d0f48c4仅为历史静态阅读对象；正式BASE由含本设计/计划的新commit确定并捕获，原artifact身份不改为docsBASE。


## 派发前置、配额与环境

- [x] root 先整体关闭 memory（及其 execution-control/catch 前置），交接新的40位 BASE、真实 common/目录/choices、最后 Catalog/Panel XML 的 tests/failures/errors/skipped 及 XML/源码 hash。若前置按契约交付，投影 common66→69、entries66→69、choices69→72；先核事实，禁止拿候选数当已交付。
- [x] root 据未来 BASE 定向重核 API/三ID仍缺/目录排序/NULL_TARGET与语言键，再正式化设计、计划。Task1 固定增量审查通过后才派 Task2；单一生产实现者、单一 Gradle 执行者，root 最后一次末包。
- [x] 每任务保存 BASE/allowed paths、source hash、RED/GREEN 源码 hash、精确命令/完整 log/exit/原告警和实际 XML；GREEN覆盖前先保留RED XML。实际证据写未来 task1/{red,green}、task2/{red,green}、root-final；本准备不创建这些证据目录。

禁止改 Compiler/CompiledSpell/SpellCastContext/SpellContext/SpellExecutionContext/Execution、Vector3/CAD/PsiAPI、其他已交付behavior、共享fixture/launcher、build/依赖/verification/locks/heap/fork/nativehooks；Panel生产仅允许Task2的Entity类型分支，不改搜索/分页算法。不启动游戏、服务器线程或端口，不下载、不删证据、不 push/merge/release。Spotless若触allowed之外，保留诊断交root，不 reset 他人改动。成功同源码不重跑旧套件。

沿固定四项环境，不改内存或构建配置：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

## Task1：三个真实 behavior 和最少原生读取验证

恰 **5路径，3生产+2新测试，全部Java**：

1. 创建 `src/main/java/vazkii/psi/common/spell/base/EntitySpellPieces.java`。
2. 修改 `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`：一次注册。
3. 修改 `src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java`：NULL_TARGET常量。
4. 创建 `src/test/java/vazkii/psi/common/spell/EntitySpellPiecesTest.java`：恰1个普通@Test。
5. 创建 `src/test/java/vazkii/psi/common/legacy/player/LegacyEntitySpellPiecesTest.java`：恰1个@Test、同文件Runtime/loader小utility、一个nativeEntityReaders业务helper。

- [x] **1.1 定点核来源。** 读取 source 三个 PieceOperatorEntity 类、PieceOperator父类、ParamEntity/SpellParam、真实注册和原资源；核 preparation-report 的路径/hash。目标仅读 root 新固定BASE。保留现代float签名及legacy MP/base fixture的区别；不下载新依赖、不改全局adapter。

- [x] **1.2 唯一缺ID assertion RED。** 此时只创建普通类首方法，引用原有 API，不引用 EntitySpellPieces 或新异常常量；不创建Legacy类以免其先加载环境。首实际断言：

```java
@Test
void sourceEntityReadersCompileWithExactContracts() {
    PieceRegistry registry = BasicSpellPieces.registry();
    assertNotNull(registry.resolve("psi:operator_entity_position"), "missing source operator_entity_position");
    assertNotNull(registry.resolve("psi:operator_entity_height"), "missing source operator_entity_height");
    assertNotNull(registry.resolve("psi:operator_entity_health"), "missing source operator_entity_health");
}
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.common.spell.EntitySpellPiecesTest.sourceEntityReadersCompileWithExactContracts'
```

必须真实因第一条 position 缺ID assertion失败，保存 XML/log/exit/hash 后才实现。编译或环境失败不是 RED，不先写 stub、不跑多条RED。

- [x] **1.3 实现小注册器和两个最小接点。** 新文件完整结构如下，导入仅JDK、net.minecraft.entity三类、现有Vector3与spell模型：

```java
package vazkii.psi.common.spell.base;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;

public final class EntitySpellPieces {
    private static final String TARGET = "psi.spellparam.target";
    private static final List<SpellParameter> PARAMETERS =
        Collections.singletonList(new SpellParameter(TARGET, Entity.class, false, false));
    private EntitySpellPieces() {}

    static void register(PieceRegistry registry) {
        registry.register("psi:operator_entity_position", new Operator(Vector3.class, target -> {
            Vector3 result = Vector3.fromEntity(target);
            if (target instanceof EntityPlayer) result.add(0D, target.getEyeHeight(), 0D);
            return result;
        }));
        registry.register("psi:operator_entity_height", new Operator(Double.class, target -> target.height));
        registry.register("psi:operator_entity_health", new Operator(Double.class, target -> {
            if (!(target instanceof EntityLivingBase))
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            EntityLivingBase living = (EntityLivingBase) target;
            return living.getHealth() / living.getMaxHealth();
        }));
    }

    private static final class Operator implements PieceBehavior {
        private final Class<?> type;
        private final Function<Entity, Object> operation;
        private Operator(Class<?> type, Function<Entity, Object> operation) {
            this.type = type;
            this.operation = operation;
        }
        public Kind kind() { return Kind.OPERATOR; }
        public Class<?> evaluationType() { return type; }
        public List<SpellParameter> parameters() { return PARAMETERS; }
        public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {
            metadata.addComplexity(1);
        }
        public Object execute(PieceDocument piece, Execution execution) {
            Entity target = (Entity) execution.parameter(TARGET);
            if (target == null) throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            return operation.apply(target);
        }
    }
}
```

Basic.registry保留所有未来前置注册，只加一次 `EntitySpellPieces.register(registry);`。异常类只加 `public static final String NULL_TARGET = "psi.spellerror.nulltarget";`。height lambda在Function<Entity,Object>语境装箱Float，health两float运算后装箱Float；不cast double、不乘100、不clamp、不检查isDead。参数实体类型由编译器保证，不新增raw错误输入转换。

- [x] **1.4 补齐同一个普通方法的真实codec/compiler合同。** 类内小文档utility使用下列已存在 API（Legacy同文件可复用形状，不能跨loader共享业务对象）：

```java
private static PieceDocument piece(String suffix, Object... parameters) {
    NBTTagCompound data = new NBTTagCompound();
    data.setString("key", "psi:" + suffix);
    NBTTagCompound params = new NBTTagCompound();
    for (int i = 0; i < parameters.length; i += 2)
        params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
    data.setTag("params", params);
    return new PieceDocument(data);
}
private static SpellDocument graph(String reader) {
    SpellDocument doc = new SpellDocument("entity readers", new UUID(0, 95));
    doc.put(0, 1, piece("trick_debug", "target", 4));
    doc.put(1, 1, piece(reader, "target", 4));
    doc.put(2, 1, piece("selector_focal_point"));
    return doc;
}
private static CompiledSpell compile(SpellDocument doc) {
    return new SpellCompiler(BasicSpellPieces.registry())
        .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(doc)));
}
```

首三个RED断言保留。同方法加本批有限合同循环，读者+focal selector各complexity1，Debug0；不误写单组件bandwidth3：

```java
String[] readers = { "operator_entity_position", "operator_entity_height", "operator_entity_health" };
Class<?>[] types = { Vector3.class, Double.class, Double.class };
for (int i = 0; i < readers.length; i++) {
    PieceBehavior behavior = registry.resolve("psi:" + readers[i]);
    assertEquals(PieceBehavior.Kind.OPERATOR, behavior.kind());
    assertEquals(types[i], behavior.evaluationType());
    assertEquals(1, behavior.parameters().size());
    SpellParameter target = behavior.parameters().get(0);
    assertEquals("psi.spellparam.target", target.name());
    assertEquals(Entity.class, target.requiredType());
    assertFalse(target.canDisable());
    assertFalse(target.requiresConstant());
    CompiledSpell compiled = compile(graph(readers[i]));
    assertEquals(2, compiled.metadata().complexity());
    assertEquals(3, compiled.metadata().bandwidth());
    assertEquals(0, compiled.metadata().potency());
    assertEquals(0, compiled.metadata().cost());
    assertEquals(0, compiled.metadata().projection());
}
```

只取position图做两个必要编译边界：

```java
SpellDocument unset = graph("operator_entity_position");
unset.put(1, 1, piece("operator_entity_position"));
SpellCompilationException off = assertThrows(SpellCompilationException.class, () -> compile(unset));
assertEquals("psi.spellerror.unsetparam", off.getMessage());
assertEquals(1, off.x()); assertEquals(1, off.y());
SpellDocument wrong = graph("operator_entity_position");
wrong.put(2, 1, piece("constant_number"));
SpellCompilationException invalid = assertThrows(SpellCompilationException.class, () -> compile(wrong));
assertEquals("psi.spellerror.invalidparam", invalid.getMessage());
assertEquals(1, invalid.x()); assertEquals(1, invalid.y());
```

不用null-caster执行正常图，不测已有SpellParameter泛化矩阵，不增加第二普通方法。

- [x] **1.5 唯一Legacy入口：沿现有loader utility，真实MP/EntityItem。** 新类在legacy.player同包、`@TempDir File directory`、唯一@Test `nativeReadersObserveLiveServerEntities`只调用同文件`run(directory)`。以固定 `LegacyWrapperDelayTest.run` 79-138行的最小utility为基准复制loader设置（不是其paid/Delay业务）：收集psi.fixture.classes/main、父URLClassLoader或java.class.path和本类code source，验证PlayerPsiState/EntityPlayer/IExtendedEntityProperties/LaunchClassLoader来源存在；保存Launch.classLoader/home/blackboard及线程context；新LaunchClassLoader排除org.junit./org.opentest4j.，注册官方EventSubscriptionTransformer；只反射调用本类`$Runtime.run(File)`，unwrap InvocationTargetException；try-with-resource关闭loader，finally恢复全部四项。所有类名替换为LegacyEntitySpellPiecesTest，不能调用旧scenario或改共享launcher。child完整入口只有：

```java
public static final class Runtime {
    public static void run(File directory) throws Exception {
        LegacyForgeFixtureRuntime.run("environment", directory);
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        nativeEntityReaders(directory);
    }
    // nativeEntityReaders及piece/graph/compile/断言utility均在同一Runtime内。
}
```

build既有`**/Legacy*.java`规则自动把本类/Runtime编为Java8，无build改动。一个业务helper的具体流程：

```java
private static void nativeEntityReaders(File directory) {
    EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
    double maxBase = player.getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue();
    float initialHealth = player.getHealth();
    try {
        EntityItem item = new EntityItem(player.worldObj, 4D, 5D, 6D, new ItemStack(Items.stick));
        CompiledSpell position = compile(graph("operator_entity_position"));
        CompiledSpell height = compile(graph("operator_entity_height"));
        CompiledSpell health = compile(graph("operator_entity_health"));
        SpellCastContext mp = new SpellCastContext(player, player, 0);
        SpellCastContext dropped = new SpellCastContext(player, item, 0);
        assertEquals(0F, player.yOffset);
        assertEquals(1.62F, player.getEyeHeight());
        player.setPosition(1D, 64D, -2D);
        Vector3 first = (Vector3) result(position, mp);
        assertVector(first, 1D, 64D + (double) player.getEyeHeight(), -2D);
        first.x = 99D; first.y = 99D;
        assertEquals(1D, player.posX); assertEquals(64D, player.posY);
        player.setPosition(2D, 65D, -3D);
        Vector3 second = (Vector3) result(position, mp);
        assertNotSame(first, second);
        assertVector(second, 2D, 65D + (double) player.getEyeHeight(), -3D);
        Vector3 itemFirst = (Vector3) result(position, dropped);
        assertVector(itemFirst, item.posX, item.posY, item.posZ);
        itemFirst.z = 99D;
        assertEquals(6D, item.posZ);
        item.setPosition(-4D, 8D, 9D);
        Vector3 itemSecond = (Vector3) result(position, dropped);
        assertNotSame(itemFirst, itemSecond);
        assertVector(itemSecond, -4D, 8D, 9D);

        Object playerHeight = result(height, mp);
        assertEquals(Float.class, playerHeight.getClass());
        assertEquals(Float.valueOf(player.height), playerHeight);
        Object itemHeight = result(height, dropped);
        assertEquals(Float.class, itemHeight.getClass());
        assertEquals(Float.valueOf(item.height), itemHeight);
        player.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20D);
        player.setHealth(7F);
        Object ratio = result(health, mp);
        assertEquals(Float.class, ratio.getClass());
        assertEquals(Float.valueOf(7F / 20F), ratio);
        player.setHealth(11F);
        assertEquals(Float.valueOf(11F / 20F), result(health, mp));
        SpellCastContext absent = new SpellCastContext(player, null, 0);
        for (CompiledSpell reader : new CompiledSpell[] { position, height, health })
            assertEquals("psi.spellerror.nulltarget",
                assertThrows(SpellRuntimeException.class, () -> result(reader, absent)).getMessage());
        assertEquals("psi.spellerror.nulltarget",
            assertThrows(SpellRuntimeException.class, () -> result(health, dropped)).getMessage());

        SpellDocument finite = new SpellDocument("finite consumer", new UUID(0, 96));
        finite.put(0, 1, piece("trick_debug", "target", 4));
        finite.put(1, 1, piece("operator_absolute", "target", 4));
        finite.put(2, 1, piece("operator_entity_health", "target", 4));
        finite.put(3, 1, piece("selector_focal_point"));
        CompiledSpell consumer = compile(finite);
        player.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(0D);
        player.setHealth(0F);
        assertEquals("psi.spellerror.nan",
            assertThrows(SpellRuntimeException.class,
                () -> consumer.execute(mp, ignored -> {})).getMessage());
    } finally {
        try {
            player.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(maxBase);
            player.setHealth(initialHealth);
        } finally {
            try {
                net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            } finally {
                LegacyEnergyServerFixture.cleanup();
            }
        }
    }
}
private static Object result(CompiledSpell compiled, SpellCastContext cast) {
    return compiled.execute(cast, ignored -> {}).result(1, 1);
}
private static void assertVector(Vector3 vector, double x, double y, double z) {
    assertEquals(x, vector.x); assertEquals(y, vector.y); assertEquals(z, vector.z);
}
```

SharedMonsterAttributes.maxHealth本地范围允许0；getHealth/getMaxHealth均final float，setHealth走原平台clamp，不反射伪造数据。有限性图health缓存发生在absolute消费之前；只有此一个0/0边界，不扩NaN/Infinity矩阵。正常raw Float从成功会话读取，不用声明类型推断。

整个helper只用同MP/server+同item，直接真实compiled入口和debug回调；无paid CAD/bullet/transport/channel/listener/registered ticks、无第二业务helper、无生产getter/反射queue。player-only源公式的全部客户端/pose几何不由该server fixture关闭。fixture创建失败保留log交root，不扩heap/改fixture/降级基础player。

- [x] **1.6 两新类一次聚焦GREEN与5路径交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.common.spell.EntitySpellPiecesTest' --tests 'vazkii.psi.common.legacy.player.LegacyEntitySpellPiecesTest'
git diff --check
```

读取实际XML tests/failures/errors/skipped与hash；普通恰1/Legacy恰1是配额，不写预计总数代替XML。保存五路径hash/完整log/exit/原告警/Spotless范围、真实MP/Float/错误证据。建议commit `feat: port source entity position height and health readers`，只显式stage这5路径。root审固定增量通过才派Task2，Task1本身不宣称整批关闭。

## Task2：三个目录项、原PNG/双语与旧目录测试

恰 **9路径，4Java+5资源**：

1. 修改 `src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java`。
2. 修改 `src/main/resources/assets/psi/lang/en_US.lang`。
3. 修改 `src/main/resources/assets/psi/lang/zh_CN.lang`。
4. 创建 `src/main/resources/assets/psi/textures/spell/operator_entity_position.png`。
5. 创建 `src/main/resources/assets/psi/textures/spell/operator_entity_height.png`。
6. 创建 `src/main/resources/assets/psi/textures/spell/operator_entity_health.png`。
7. 修改 `src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java`。
8. 修改 `src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java`。
9. 修改 `src/main/java/vazkii/psi/client/gui/ProgrammerPiecePanel.java`：仅Entity输入类型分支。

- [x] **2.1 唯一缺目录RED。** 旧Catalog类只新增一个方法，首断言缺position目录；不改旧总数，不加Panel方法/额外RED：

```java
@Test
void entityReadersExposeActualBehaviorAndSourceResources() throws Exception {
    ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
    assertNotNull(catalog.byId("psi:operator_entity_position"));
    assertNotNull(catalog.byId("psi:operator_entity_height"));
    assertNotNull(catalog.byId("psi:operator_entity_health"));
}
```

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest.entityReadersExposeActualBehaviorAndSourceResources'
```

保存第一条缺目录assertion实际失败的log/exit/XML/hash，环境/编译失败不算RED。

- [x] **2.2 加目录与原资源。** Catalog仅追加：

```java
add(entries, registry, "operator_entity_position", "vector3", YELLOW);
add(entries, registry, "operator_entity_height", "double", YELLOW);
add(entries, registry, "operator_entity_health", "double", YELLOW);
```

root定点核实Panel.inputTypeKey的原回退会将这三个Entity target当vector3，GuiProgrammer:882复用它显示tooltip，因此本次窄扩大Panel生产权限：仅导入`net.minecraft.entity.Entity`，在Any分支之后、原vector3返回之前加：

```java
if (Entity.class.isAssignableFrom(parameter.requiredType())) return "psi.datatype.entity";
```

原Number/Any逻辑和搜索/分页算法保持；GuiProgrammer不改。固定两语已有`psi.datatype.entity=Entity`/`实体`，且与source一致，复用原值。futurelist在本entity分支之后再加其wrapper分支，本批不提前实现。

三图从 `E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/` 按同名复制到目标 `src/main/resources/assets/psi/textures/spell/`，用原字节：

```powershell
Copy-Item -LiteralPath 'E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/operator_entity_position.png' -Destination 'E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/operator_entity_position.png'
Copy-Item -LiteralPath 'E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/operator_entity_height.png' -Destination 'E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/operator_entity_height.png'
Copy-Item -LiteralPath 'E:/codex/Psi-master/Xplat/src/main/resources/assets/psi/textures/spell/operator_entity_health.png' -Destination 'E:/codex/Psi-1.7.10/src/main/resources/assets/psi/textures/spell/operator_entity_health.png'
```

source/target逐图SHA-256核对design三hash及16×16；不重编码。两lang各加七个原值，保留所有前置语言行、复用已有target/type：

```properties
# en_US.lang
psi.spellpiece.operator_entity_position=Operator: Entity Position
psi.spellpiece.operator_entity_position.desc=Gets an Entity's position
psi.spellpiece.operator_entity_height=Operator: Entity Height
psi.spellpiece.operator_entity_height.desc=Gets an entity's height
psi.spellpiece.operator_entity_health=Operator: Entity Health
psi.spellpiece.operator_entity_health.desc=Gets an entity's current health percentage
psi.spellerror.nulltarget=ERROR: Spell Entity target is non existent.
```

```properties
# zh_CN.lang
psi.spellpiece.operator_entity_position=运算符:实体位置
psi.spellpiece.operator_entity_position.desc=获取一个实体的位置
psi.spellpiece.operator_entity_height=运算符:实体高度
psi.spellpiece.operator_entity_height.desc=获取指定实体的高度
psi.spellpiece.operator_entity_health=运算符:实体生命值
psi.spellpiece.operator_entity_health.desc=获取指定实体当前生命值百分比
psi.spellerror.nulltarget=错误:术式目标实体不存在.
```

- [x] **2.3 补同一个Catalog方法与旧Panel常数。** Catalog一个三行合同表：suffix、declared type、display type、PNG hash；逐项核OPERATOR、唯一Entity target、required/nonconstant、YELLOW/IN、fresh默认OFF、无constantValue/numberInput，复用旧assertIconHash/language utility核三图和七键每语原值。用Entry.withParameter按(0,1)DebugRIGHT、(1,1)readerRIGHT、(2,1)focal建立三幅图，经真实codec/compiler只编译；不虚构caster执行、不加第二Catalog方法/新fixture/通用框架。

```java
Object[][] rows = {
    { "operator_entity_position", Vector3.class, "vector3",
        "57ae8adba5dd01b99e408c07465a738f5647369dfd20d9142b52cd5fa00746ba" },
    { "operator_entity_height", Double.class, "double",
        "6198eba06aab532eb336c612a66f50b57d2ae03f50acff3d49f304ffe4693826" },
    { "operator_entity_health", Double.class, "double",
        "9594dd47718b0081f37d84a48f510d7183d9ed75684c440cf1eaebd73d655596" }
};
for (Object[] row : rows) {
    ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
    assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
    assertEquals(row[1], entry.evaluationType());
    assertEquals("psi.datatype." + row[2], entry.evaluationTypeKey());
    assertEquals(1, entry.parameters().size());
    ProgrammerPieceCatalog.Parameter target = entry.parameters().get(0);
    assertEquals("psi.spellparam.target", target.semantics().name());
    assertEquals(Entity.class, target.semantics().requiredType());
    assertFalse(target.semantics().canDisable());
    assertFalse(target.semantics().requiresConstant());
    assertEquals(0xD2CC2A, target.color());
    assertEquals(ProgrammerPieceCatalog.Arrow.IN, target.arrow());
    assertEquals(SpellParameter.Side.OFF, target.semantics().side(entry.newPiece()));
    assertFalse(entry.numberInput());
    assertFalse(entry.newPiece().data().hasKey("constantValue"));
    assertIconHash((String) row[3], "/assets/psi/textures/spell/" + row[0] + ".png", entry.iconPath());
    ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
    SpellDocument graph = new SpellDocument("entity catalog", new UUID(0, 97));
    graph.put(0, 1, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
    graph.put(1, 1, entry.withParameter(entry.newPiece(), 0, SpellParameter.Side.RIGHT));
    graph.put(2, 1, catalog.byId("psi:selector_focal_point").newPiece());
    assertDoesNotThrow(() -> new SpellCompiler(BasicSpellPieces.registry())
        .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(graph))));
}
String[][] text = {
    { "psi.spellpiece.operator_entity_position", "Operator: Entity Position", "运算符:实体位置" },
    { "psi.spellpiece.operator_entity_position.desc", "Gets an Entity's position", "获取一个实体的位置" },
    { "psi.spellpiece.operator_entity_height", "Operator: Entity Height", "运算符:实体高度" },
    { "psi.spellpiece.operator_entity_height.desc", "Gets an entity's height", "获取指定实体的高度" },
    { "psi.spellpiece.operator_entity_health", "Operator: Entity Health", "运算符:实体生命值" },
    { "psi.spellpiece.operator_entity_health.desc", "Gets an entity's current health percentage",
        "获取指定实体当前生命值百分比" },
    { "psi.spellerror.nulltarget", "ERROR: Spell Entity target is non existent.", "错误:术式目标实体不存在." }
};
Properties english = language("en_US");
Properties chinese = language("zh_CN");
for (String[] row : text) {
    assertEquals(row[1], english.getProperty(row[0]), row[0]);
    assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
}
```

按未来BASE重新提取ID集合与sortingName，记录实际entries/choices。固定63+catch+memory2+entity3的独立Python静态输出是69/72、25/25/22；三entity global19/20/21（第1页local19/20/21），页2首integer_divide global25、max28/min29；页3首vector_extract_z global50、negate53/normalize54、saved64、debug67/delay68/die69/evaluate70/save71（第3页local17/18/19/20/21）。末save→extract_z→save回绕。0..11与number7不变，numeric2.5额外choice仍0。

旧Panel的`numericInputTypesDriveActualNumberSearch`保留已有numeric-only全页搜索、sum存在/vector_sum排除；其translator加`if (key.equals("psi.datatype.entity")) return "entity";`，原方法末尾补一次正反行为，不新增方法/矩阵：

```java
assertEquals("psi.datatype.entity", ProgrammerPiecePanel.inputTypeKey(
    catalog.byId("psi:operator_entity_position").parameters().get(0).semantics()));
panel.search("in:entity");
assertEquals(Arrays.asList("psi:operator_entity_health", "psi:operator_entity_height",
    "psi:operator_entity_position"), panel.visible().stream()
        .map(choice -> choice.entry().id()).collect(Collectors.toList()));
```

上述精确三项同时排除数值与vector组件，限本批三ID，不做全目录快照。旧selection方法只更新受影响的数字和首末项：memory候选末页19→22，页2首max→integer_divide，页3首negate→extract_z，debug14→17/delay15→18/die16→19/evaluate17→20/save18→21。保留fresh NBT/default/reset与debug-delay选择职责，不新增方法/72项全快照或扩大Panel生产权限。

旧Catalog总数以root真实前置加3；旧XML方法数以root实际XML加本批一个方法为对照，但最终只报告新运行实数。未来BASE若不同，重算上述oracle，不填预计测试数冒充事实。

- [x] **2.4 两个直接旧类一次GREEN与9路径交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests 'vazkii.psi.client.programmer.ProgrammerPieceCatalogTest' --tests 'vazkii.psi.client.gui.ProgrammerPiecePanelTest'
git diff --check
```

不重复Task1或旧历史套件。保存九路径hash、三source/target PNG hash、十四两语值/旧行及原entity类型两语值保留、实际XML tests/failures/errors/skipped/hash、log/exit/原告警和Spotless范围。建议commit `feat: expose source entity readers in the Programmer`，只显式stage这9路径；root独立审固定增量。

## Root唯一末包、静态审计与收口

- [x] root核两任务固定增量、5+9 allowed、GREEN源码hash一致、RED真实assertion/失败尝试均保留；成功同源码不重跑。最后只执行一次：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

- [x] 保存log/exit/JAR副本/hash。静态ZIP/class审计 EntitySpellPieces及nested、Basic/异常类major52，无测试类；common无新增客户端符号/Execution API，原Vector3/CAD/owner/Delay/catch和前置目录/图文/语言/TESR保留。source/target/JAR三图三方hash相等、双语十四值逐字、前置语言行保留。Angelica必需声明与GLStateManager路线保持。
- [x] root据真实新BASE/XML/产物更新正式记录；前置一致时才可记录common69/173、entries69/choices72。读到真实MP/原生Float与错误证据，不以静态公式或Optional代替运行事实。游戏/持续server/GL/字体/Angelica联调/预测及全部客户端/pose几何仍open，不把common进度等同全模组完成。

## 草稿自检

两个顺序任务5+9=14路径/9Java/5资源，普通1@Test/Legacy1@Test、旧Catalog增1方法、旧Panel不增方法。RED只含已有API；Source→参数/metadata/Float/null/MP局部位置→最小图→资源/排序/Entity类型显示与搜索均有落点。Panel生产只有真实Entity输入类型分支；无新Execution/fixture/getter/付费延迟场景/矩阵。未来BASE/XML/唯一末包与游戏风险均有明确交接门限，本草稿没有实施或测试结果。

## 实际阶段收口

2026-11-11：正式BASE3733ea5f8b6b587717938d19f2ebd9956293f13d；Task1 0a1795c6bbe9124d69388edaccbefe73b641aa3e，Task2/实际artifact HEAD 0edb675870e1af408d24d899f7969ebd8e3627dd。三份独立审查均新增C0/I0/M0，原始报告保留。真实两GREEN为普通1/native1/Catalog6/Panel2全0，共10不同方法；成功同源码和历史套件未重跑。唯一末包exit0/10s，实际152base52/127commonAPIentry/97MR65/84资源，14GREEN/7426保护/15Source门限通过。SHA256 AD15A698DA2D87ACF8B2957AE1394E0688A8B386A14CFE1F3684EFA9E52D5D91。当前实际common69/173、Catalog69/choices72、25/25/22；CAD36/38、消息4/16。证据见docs/entity-readers-validation.md和docs/reviews/entity-readers-review.md。继承M1/M2、全客户端/pose几何及游戏/持续server/GL/字体/Angelica/registrytie/Dieprediction保持open。以下未来表述保留原设计语境；本收口以实际结果为准。
