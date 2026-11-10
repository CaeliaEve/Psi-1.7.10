# Programmer 屏幕与共享绘制实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 逐任务实现此计划，步骤使用复选框跟踪。沿用已批准路线 A 和持续实施授权。

**目标：** 两项交付完成真实共享绘制/源资源与普通激活打开的Programmer GuiScreen，并保留独立会话权限和源交互。

**架构：** Task 1的包内SpellRenderLayout计算真实renderer使用的几何，保留一个纯数据行为测试。Task 2的纯数据ProgrammerPiecePanel负责搜索/分页/选择，真实GuiScreen持文本框并统一经session变更/发送；另一个真实目录/NBT测试保护面板。两项各独立审查，固定整个diff后整体审查，不增第三实现任务。

**技术栈：** Forge1.7.10、原生NBT/GuiScreen、LWJGL键鼠、Angelica2.2.29公开GLSM、JDK25构建/Java8发行字节码、JUnit5。

---

## 执行门禁与固定环境

仓库 `E:/codex/Psi-1.7.10`，分支 `port/legacy-foundation`；所有exec `login:false`。
前置Editor为e861a41，ClientSession为966ab61，PieceCatalog为0abec5e。
前置阶段整体审查接受后，由root记录本段固定BASE并逐任务给GO。

规格为 `docs/superpowers/specs/2026-11-11-programmer-screen-design.md`。
本计划工作区为 `.superpowers/sdd/2026-11-11-programmer-screen/`；
源行为/API/32PNG/152语言键清单在该工作区
`prepared/source/API-evidence.md`、`prepared/renderer-task-draft.md`、
`prepared/screen-task-draft.md`、`prepared/layout-handoff.md`。
准备稿是来源交接，不能代替实现或执行证据；本计划的明确签名与约束优先。
本段恰好两个新顶层测试类、各恰好一个@Test。

唯一生产实现者、唯一Gradle执行者；独立审查用gpt-6.1-sol。不改旧测试/sharedfixture、
build、依赖/锁/verification、heap/fork/native hooks；不下载，不push/merge/release，
不删除二进制、证据、workspace、缓存或`.mixin.out`。
`E:/codex/Psi-master`、`E:/codex/ae2/GTNH/Angelica-master`只读。
不重跑235项服务端验收，不重开客户端构造/缓存调查。

每次Gradle命令由唯一执行者在相同环境运行，下面赋值不是新设置方案：

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

实际执行证据放root给定的该阶段ignored证据目录：每次命令保存完整log、exit、
新鲜JUnit XML、相关live源hash；保存RED前测试与GREEN测试比较，避免测试弱化。
所有准备报告不是RED/GREEN，不回填或重建实现前证据。

## 两任务文件结构

| 任务 | 创建/修改文件 | 责任 |
| --- | --- | --- |
| 1 创建 | `src/main/java/vazkii/psi/client/render/spell/SpellRenderLayout.java` | 包内只读几何，真实renderer直接消费 |
| 1 创建 | `src/main/java/vazkii/psi/client/render/spell/SpellPieceRenderer.java` | 共享文档/单格绘图、GL保护，和屏幕无耦合 |
| 1 创建 | `src/test/java/vazkii/psi/client/render/spell/SpellRenderLayoutTest.java` | 恰好一个@Test，真实NBT邻边/connector/NONE场景 |
| 1 复制/合并 | `src/main/resources/assets/psi/textures/gui/programmer.png`、`textures/spell/`中清单31PNG；`lang/en_US.lang`、`lang/zh_CN.lang` | 总32源PNG、152源英文键/148已有源中文键、4缺中文补译及3本地新键 |
| 2 创建 | `src/main/java/vazkii/psi/client/gui/ProgrammerPiecePanel.java` | 纯数据面板，无GuiTextField、Minecraft或GL依赖 |
| 2 创建 | `src/main/java/vazkii/psi/client/gui/ProgrammerSideButton.java` | 原生8px方向按钮图/颜色，动作由屏幕守卫 |
| 2 创建 | `src/main/java/vazkii/psi/client/gui/GuiProgrammer.java` | 真正屏幕、文本焦点、session生命周期/统一变更/编译/tooltip/NBT IO |
| 2 修改 | `src/main/java/vazkii/psi/common/CommonProxy.java`、`src/main/java/vazkii/psi/client/ClientProxy.java`、`src/main/java/vazkii/psi/common/block/BlockProgrammer.java` | 普通remote激活分流与无client类型的proxy边界 |
| 2 创建 | `src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java` | 恰好一个@Test，真实目录搜索/页2选择/独立数值NBT |

验证文档由root收尾到正式docs；不是第三实现任务。不重新实现Editor、NumberInput、
session、catalog、Codec、Transforms、服务器队列/消息；不新增Container、open消息或ACK。

## Task 1：真实共享renderer、几何与源资源

- [x] **1.1 固定只含数据的最小API，创建无行为声明。**

  采用`prepared/layout-handoff.md`的包内Cell/Arrow/Line。先让cell返回非null Cell和两个非null空列表；
  数据载体正常存字段但不计算任何布局。不得先复制完整布局后再声称RED。
  Cell/Arrow/Line列表不可变；图标/数字/comment不属于helper。

```java
// 包内；Cell/Arrow/Line是不可变数据载体，字段访问签名如下。
static Cell cell(SpellDocument document, ProgrammerPieceCatalog catalog,
                 int x, int y, boolean inGrid) {
    return new Cell(Collections.emptyList(), Collections.emptyList());
}
// Cell.arrows(): List<Arrow>; Cell.lines(): List<Line>
// Arrow.side(): Side; color(): int; x()/y(): float
// Line.side(): Side; color(): int
```

- [x] **1.2 写一个真实数据行为@Test，首个缺失行为必须是箭头数断言。**

  测试类同包。imports使用JUnit Assertions、java.util、Collectors、真实NBT/文档/目录/Side；
  不new Minecraft，不调用GL/compile/execute，不使用fixture launcher。
  以下put、arrows、lines仅是本测试的数据构造/元组读取私有方法，不含布局公式。

```java
@Test
void sharedEdgesAndNoneChannelsKeepSourceGeometry() {
    ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
    SpellDocument spell = new SpellDocument("layout",
        UUID.fromString("a0640c70-66e4-4028-a21a-f291d3a25c7e"));
    put(catalog, spell, "psi:operator_sum", 1, 1, RIGHT, RIGHT, OFF);
    put(catalog, spell, "psi:operator_vector_sum", 2, 1, LEFT, LEFT, LEFT);
    put(catalog, spell, "psi:cross_connector", 4, 3, RIGHT, RIGHT, LEFT, LEFT);
    put(catalog, spell, "psi:operator_sum", 5, 3, LEFT, LEFT, OFF);
    put(catalog, spell, "psi:connector", 7, 6, TOP);
    put(catalog, spell, "psi:cross_connector", 6, 6, TOP, RIGHT, BOTTOM, OFF);
    spell = SpellDocumentCodec.read(SpellDocumentCodec.write(spell));
    NBTTagCompound before = SpellDocumentCodec.write(spell);
    SpellRenderLayout.Cell first = SpellRenderLayout.cell(spell, catalog, 1, 1, true);
    assertNotNull(first);
    assertNotNull(first.arrows());
    assertEquals(2, first.arrows().size()); // stub RED: expected 2, actual 0
    assertEquals(Arrays.asList(
        Arrays.asList(RIGHT, 0x3ED22A, 13F, 6F),
        Arrays.asList(RIGHT, 0x3ED22A, 13F, 8F)), arrows(first));
    assertEquals(Arrays.asList(
        Arrays.asList(LEFT, 0x3ED22A, -5F, 0F),
        Arrays.asList(LEFT, 0x3ED22A, -5F, 2F),
        Arrays.asList(LEFT, 0x3ED22A, -5F, 4F)),
        arrows(SpellRenderLayout.cell(spell, catalog, 2, 1, true)));
    assertEquals(Arrays.asList(
        Arrays.asList(RIGHT, 0xA0A0A0, 13F, 8F),
        Arrays.asList(LEFT, 0xA040FF, -5F, 4F)),
        arrows(SpellRenderLayout.cell(spell, catalog, 4, 3, true)));
    assertEquals(Arrays.asList(
        Arrays.asList(LEFT, 0x3ED22A, -5F, 0F),
        Arrays.asList(LEFT, 0x3ED22A, -5F, 4F)),
        arrows(SpellRenderLayout.cell(spell, catalog, 5, 3, true)));
    assertEquals(Arrays.asList(
        Arrays.asList(TOP, 0xFFFFFF), Arrays.asList(LEFT, 0xFFFFFF)),
        lines(SpellRenderLayout.cell(spell, catalog, 7, 6, true)));
    assertEquals(Arrays.asList(
        Arrays.asList(RIGHT, 0xA0A0A0), Arrays.asList(RIGHT, 0xA0A0A0),
        Arrays.asList(LEFT, 0xA040FF), Arrays.asList(LEFT, 0xA040FF)),
        lines(SpellRenderLayout.cell(spell, catalog, 4, 3, true)));
    assertEquals(Arrays.asList(
        Arrays.asList(TOP, 0xA0A0A0), Arrays.asList(RIGHT, 0xA0A0A0),
        Arrays.asList(BOTTOM, 0xA040FF)),
        lines(SpellRenderLayout.cell(spell, catalog, 6, 6, true)));
    SpellRenderLayout.Cell preview = SpellRenderLayout.cell(spell, catalog, 7, 6, false);
    assertEquals(Collections.emptyList(), arrows(preview));
    assertEquals(Collections.singletonList(Arrays.asList(TOP, 0xFFFFFF)), lines(preview));
    assertEquals(before, SpellDocumentCodec.write(spell));
}

private static void put(ProgrammerPieceCatalog catalog, SpellDocument spell,
                        String id, int x, int y, SpellParameter.Side... sides) {
    ProgrammerPieceCatalog.Entry entry = catalog.byId(id);
    PieceDocument piece = entry.newPiece();
    for (int i = 0; i < sides.length; i++) piece = entry.withParameter(piece, i, sides[i]);
    spell.put(x, y, piece);
}
private static List<List<Object>> arrows(SpellRenderLayout.Cell cell) {
    return cell.arrows().stream().map(a -> Arrays.<Object>asList(
        a.side(), a.color(), a.x(), a.y())).collect(Collectors.toList());
}
private static List<List<Object>> lines(SpellRenderLayout.Cell cell) {
    return cell.lines().stream().map(a -> Arrays.<Object>asList(
        a.side(), a.color())).collect(Collectors.toList());
}
```

  四个cross通道线中的重复条目有意保留。7,6的LEFT线来自6,6的NONE to1；
  不是根据箭头列表补线。期望是字面量，不能在测试里重写公式生成。

- [x] **1.3 唯一Gradle者运行定向RED，检查JUnit实际结果。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*SpellRenderLayoutTest'
```

  必须1 test / 1 failure，首个行为失败expected2/actual0；0 errors/0 skipped。
  若编译/类加载/启动失败，先修窄链接再重取此RED；它们不算行为RED。
  保留stub/helper/test源hash和XML；本任务不打包。

- [x] **1.4 实现真实布局，并创建实际消费它的renderer。**

  helper按renderer草案的源公式算邻边index/count/percent和minX/minY；
  读Parameter.semantics().side，不重写full/short优先级/方向变换表。
  NONE不占箭头槽，但参数实际side仍供普通connector邻格输入判断。
  unknown/空格两个空列表；inGrid=false无参数箭头，仅connector本体线。

```java
public final class SpellPieceRenderer {
    public static void draw(SpellDocument document, ProgrammerPieceCatalog catalog);
    public static void drawPiece(SpellDocument document, int x, int y,
                                 ProgrammerPieceCatalog catalog, boolean inGrid);
}
// drawPiece实际消费同一几何结果；不另算一次箭头位置。
SpellRenderLayout.Cell cell = SpellRenderLayout.cell(document, catalog, x, y, inGrid);
for (SpellRenderLayout.Line line : cell.lines()) drawConnectorLine(line);
for (SpellRenderLayout.Arrow arrow : cell.arrows()) drawParameterArrow(arrow);
// 私有方法drawConnectorLine(Line)、drawParameterArrow(Arrow)只提交既定UV/颜色图元。
```

  顺序：icon16×16→connector/number→params→comment；逐格18px。
  TextureManager直接bind目录PNG路径；unknown灰底“?”，不推导未知图标/参数，不改文档。
  number显示fallback0与整数缩放不写回NBT；comment画programmer的(150,184,6,6)角标。
  源PNG/箭头UV和特殊connector四分图以API-evidence/renderer草案为准。

  GL实现必须实际存在：GLSM捕获matrixMode→MODELVIEW push；
  attrib覆盖实际改的enable/current/colorbuffer/depth/texture/lighting，
  所有每格/数字缩放均try/finally配对pop，finally恢复attrib和原mode。
  texture/font/tessellator副作用处于保护内；不改projection、active unit或Java lightmap缓存。
  不导入Angelica内部pipeline，不取screen/session/tile。

- [x] **1.5 复制32张源PNG并合并本屏语言；核对源/目标hash。**

  路径逐项取source/API-evidence的32行PNG清单，不用整个源资源树覆盖目标。
  包含30目录图标、connector_lines、programmer，原样复制并保留许可。
  源152英文键、148中文已存在键逐键转到1.7.lang，保留已有非本屏内容和格式参数；
  缺中文4键以及3本地新键用证据表（player的中文为“玩家”）。版本不可比提示两语言按证据适配，
  不把原英文previous-version断言原样用于当前移植版本。
  help枚举0…13、16…22，跳过上传/Reddit14/15；不加ctrl_for_stats空提示。
  保存32对hash及语言来源/补译差异，不能声称152个中文原文都存在。

- [x] **1.6 同次格式化与定向GREEN，再独立任务审查，不打包。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*SpellRenderLayoutTest'
```

  预期1 test / 0 failures / 0 errors / 0 skipped；此结果仅布局，不是GL实机通过。
  Task1验收hash在此次格式化后记录，避免Task2才首次格式化导致已验收Task1无意义变更；
  格式化不得留下旧测试/sharedfixture或无关文件变更。
  独立审查固定Task1 diff、源PNG对hash、语言键与RED/GREEN证据，分别核对规格和质量；
  Critical/Important修复后仅重跑受影响定向测试并复审。确认renderer确实消费helper，
  不是只为测试加的代码。由root记录Task1接受commit；不启动第二生产实现者。
  `git diff --check`后只stage本任务两生产类、单测试与清单资源/语言，提交
  `feat: render spell documents through Angelica with source assets`。
  报告保存到本计划工作区`task-1-report.md`，回传提交、实际测试数、疑虑并释放权。

## Task 2：真实GuiScreen、纯数据面板与普通激活

- [x] **2.1 固定纯数据面板API，先给非null空列表stub。**

  构造仅存catalog和Function翻译器，不做任何筛选/排序行为。
  visible返回Collections.emptyList；page/pageCount/cursor可为0；
  selected/selectVisible在无选项时null是合法结果。Choice先只声明接口，避免伪造piece。
  屏幕自己持GuiTextField，把text传search，不把GL/UI对象注入面板。

```java
public final class ProgrammerPiecePanel {
    public ProgrammerPiecePanel(ProgrammerPieceCatalog catalog,
                                Function<String, String> translate);
    public void search(String query);
    public List<Choice> visible();
    public int page();
    public int pageCount();
    public int cursor();
    public void turnPage(int delta);
    public void moveCursor(int delta);
    public Choice selectVisible(int index); // 当前页索引；更新cursor，越界返回null
    public Choice selected();               // Enter；page*25+cursor
    public interface Choice {
        ProgrammerPieceCatalog.Entry entry();
        PieceDocument newPiece();
    }
}
// RED阶段visible的唯一行为：
public List<Choice> visible() { return Collections.emptyList(); }
```

- [x] **2.2 写一个真实目录/NBT@Test，首个行为失败必须25对0。**

  Identity-key翻译器按key排序，4个connector预设稳定放最前，随后constant/cross；
  19个operator后第26项是selector_caster，末项trick_debug。以下期望是手推字面量，
  不能通过同一生产sort生成期望。

```java
@Test
void visiblePageSelectionAndSearchKeepFreshNumericChoices() {
    ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
    ProgrammerPiecePanel panel = new ProgrammerPiecePanel(catalog, key -> key);
    assertNotNull(panel.visible());
    assertEquals(25, panel.visible().size()); // stub RED: expected 25, actual 0
    assertEquals(2, panel.pageCount());
    assertEquals(Arrays.asList("psi:connector", "psi:connector", "psi:connector",
        "psi:connector", "psi:constant_number", "psi:cross_connector"),
        panel.visible().subList(0, 6).stream().map(c -> c.entry().id())
            .collect(Collectors.toList()));
    assertEquals(TOP, catalog.byId("psi:connector").parameters().get(0)
        .semantics().side(panel.visible().get(0).newPiece()));
    panel.turnPage(1);
    assertEquals(1, panel.page());
    assertEquals(8, panel.visible().size());
    assertEquals("psi:selector_caster", panel.selected().entry().id());
    assertEquals("psi:trick_debug", panel.selectVisible(7).entry().id());
    assertEquals("psi:trick_debug", panel.selected().entry().id());
    panel.moveCursor(1);
    assertEquals("psi:selector_caster", panel.selected().entry().id());
    panel.moveCursor(-1);
    assertEquals("psi:trick_debug", panel.selected().entry().id());
    String name = "psi.spellpiece.constant_number";
    panel.search(name + "_"); // full-name前缀：不能访问length或length+1
    assertEquals(0, panel.page());
    assertEquals(0, panel.cursor());
    assertEquals(1, panel.visible().size());
    assertEquals("psi:constant_number", panel.selected().entry().id());
    panel.search("_" + name); // full-name后缀：不能charAt(-1)
    assertEquals(1, panel.visible().size());
    assertEquals("psi:constant_number", panel.selected().entry().id());
    panel.search("_"); // 无实际查询词：空结果，不能越界
    assertEquals(Collections.emptyList(), panel.visible());
    assertNull(panel.selected());
    panel.search("2.5");
    ProgrammerPiecePanel.Choice numeric = panel.selected();
    assertNotNull(numeric);
    assertEquals("psi:constant_number", numeric.entry().id());
    assertEquals("2.5", numeric.newPiece().data().getString("constantValue"));
    SpellDocument spell = new SpellDocument("panel",
        UUID.fromString("aefb9db0-bc1f-4614-ac59-250a1987f5dc"));
    spell.put(0, 0, numeric.newPiece());
    assertEquals("2.5", SpellDocumentCodec.read(SpellDocumentCodec.write(spell))
        .get(0, 0).data().getString("constantValue"));
    assertEquals("0", catalog.byId("psi:constant_number").newPiece()
        .data().getString("constantValue"));
    panel.search("");
    assertEquals(25, panel.visible().size());
    assertEquals(0, panel.page());
    assertEquals(0, panel.cursor());
    assertEquals("0", panel.visible().get(4).newPiece().data().getString("constantValue"));
    assertEquals("2.5", numeric.newPiece().data().getString("constantValue"));
}
```

  一方法包含页2Enter/可见点击、Tab前后环绕、full-name前后_边界、孤立_、
  数字查询独立NBT与恢复0。没有完整方向矩阵、反射map、假目录或UI mock。

- [x] **2.3 唯一Gradle者取得真实断言RED。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerPiecePanelTest'
```

  预期1 test / 1 failure / 0 errors / 0 skipped，expected25/actual0。
  catalog前置缺失或null dereference不算RED；先修实际链接，不能弱化断言。

- [x] **2.4 实现面板的实际数据流，供屏幕直接消费。**

  catalog.all排除裸connector，插入4presets，共33不可变Choice描述；newPiece每次调用真实工厂，
  number查询用独立descriptor保存文字，不修改catalog模板。无查询按translate(nameKey)稳定排序，
  同名connector保留TOP/BOTTOM/LEFT/RIGHT原顺序。search重置page/cursor；visible取页切片，
  selected/selectVisible统一按page*25+cursor，turnPage夹有效页且换页重置cursor=0，
  moveCursor在当页循环；空结果page/cursor均0、selected为null。

  搜索trim/lowercase(ROOT)，多词全匹配，源权重以PiecePanelWidget:327–443为准；
  in:用number/vector3/any的参数类型本地化，out:用evaluationTypeKey，@用namespace，
  has:按源文本包含；name_/_name的完整边界与短串安全处理，孤立_无匹配；
  合法≤5字符数字查询将独立constant预设置首，清查询自动恢复工厂0。
  不调用compile/execute，不增加可用性/教程进度/registry event的伪适配。

- [x] **2.5 接真实屏幕与激活，签名与数据变更保持窄边界。**

```java
// CommonProxy为空server实现，不含client类型：
public void openProgrammer(World world, EntityPlayer player, TileProgrammer tile) {}
// ClientProxy override同签名；验证mc当前连接/world/player、loaded同tile后：
mc.displayGuiScreen(new GuiProgrammer(new ProgrammerClientSession(
    mc.getNetHandler().getNetworkManager(), world, player, tile),
    ProgrammerPieceCatalog.create(), tile.xCoord, tile.yCoord, tile.zCoord));
// 屏幕构造器：
public GuiProgrammer(ProgrammerClientSession session, ProgrammerPieceCatalog catalog,
                     int x, int y, int z);
// side button只携带参数index/side和颜色；screen actionPerformed执行真正变更：
ProgrammerSideButton(int id, int x, int y, int parameterIndex,
                     SpellParameter.Side side, int color);
```

  BlockProgrammer在drive早返/acceptor programming分流之后仅remote普通分支调用proxy；
  server保留beginEditing/S35，普通S35不打开屏幕。screen本地panel构造传
  `key -> I18n.format(key)`，持自己的searchField，面板不持任何GUI对象。
  新screen使用已构造session一次；resize仅重建控件，不换草稿/历史。
  x/y/z仅是捕获坐标标签，不提供编辑授权，不扩大session接口或直接写tile。

  屏幕私有变更尾部签名可固定为以下两方法，不新增命令框架：

```java
private boolean replace(SpellDocument next) {
    Minecraft now = Minecraft.getMinecraft();
    if (now.getNetHandler() == null) { refreshSession(); return false; }
    boolean changed = session.replace(now.getNetHandler().getNetworkManager(),
        now.theWorld, now.thePlayer, next);
    if (changed) afterChange();
    return changed;
}
private void afterChange() {
    refreshDraftFieldsAndCompile();
    Minecraft now = Minecraft.getMinecraft();
    if (now.getNetHandler() == null) { refreshSession(); return; }
    MessageSpellModified message = session.editMessage(
        now.getNetHandler().getNetworkManager(), now.theWorld, now.thePlayer);
    if (message != null) PsiNetwork.channel().sendToServer(message);
}
```

  refreshSession为screen私有方法，用当前manager（允许null）/world/player调用session.refresh，
  INVALID仅currentScreen==this时displayGuiScreen(null)；
  refreshDraftFieldsAndCompile仅同步本地控件并重编译session.document副本，不重新替换文档。
  undo/redo经session当前身份方法返回true才接afterChange。

- [x] **2.6 完成真实屏幕交互与本地反馈。**

  具体坐标/输入分支按screen-task-draft逐项落地，不能仅贴背景：
  主体174×184/内边距7、9×9/18px、16px图标；名称20、注释500；
  panel100×125夹屏幕内、5×5、25+8页。grid调用Task1.draw，预览调用drawPiece(false)。
  文本框拥有输入/剪贴板组合键；comment Enter/Esc→当前文本框→panel导航→NumberInput→全局键。
  数字Ctrl/Alt不得输入；Backspace先按数字真实变化消费，再考虑删格。

  实现copy/cut/paste/delete/清空、undo/redo、注释、1–4+方向、OFF合法按钮、
  普通箭头选格、Shift箭头空格补connector、Ctrl平移、Ctrl+Shift旋转/镜像；
  每次只构造一次保扩展草稿并session.replace；参数交目录withParameter，
  full-key优先由现有语义保证；清空保UUID/root、复制保entry/piece扩展。
  鼠标用当次缩放坐标，先排负坐标，panel外点关闭并消费；滚轮保留release/drag路径。

  updateScreen及每次操作refresh，WAITING禁止文档动作；BROWSING可看/选择/编译/导出/help，
  所有修改/导入/发送禁用；owner撤权保草稿，身份失效终态只关自己；
  doesGuiPauseGame=false，Keyboard repeat实际initGui/onGuiClosed配对，不借库存键关闭。

  Shift导出真实Codec NBT；导入先原文JsonToNBT，语法失败再旧序号兼容，
  root compound与Codec完整验证成功才一次replace，错误保历史。
  缺模组/不可比版本诚实提示，未知组件保留；本地compile只看结果不execute，
  失败key+x/y/红!!，disabled/locked的%s由错误格组件名补齐；
  metadata/CAD限制/实际cost/CAD tooltip用现有API。
  tooltip有name/desc、Shift参数/类型、Alt选格、分号注释及help有效条目；
  不显示空统计/教程/分享入口、不写“已保存”。

- [x] **2.7 定向GREEN、自审与代码提交。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPiecePanelTest'
```

  预期1 test / 0 failures / 0 errors / 0 skipped。
  Task1未变则不重跑其测试。`git diff --check`后只stage本任务三个新生产类、
  三个既有接线文件与单测试，提交
  `feat: open and edit Programmer spells through a guarded legacy screen`。
  报告保存到本计划工作区`task-2-report.md`；实际运行记录追加同一报告，完成后释放权。

- [x] **2.8 唯一Gradle者尝试现有固定offline runClient，记录真实启动结果。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 runClient
```

  不加新JVM/heap/native参数，不下载/改build，不把启动失败当成TDD RED或通过。
  以非阻塞session观察：若客户端成功打开，按screen草案六组实际操作记录截图/文字/日志，
  重点普通激活分流、焦点/数字、页2选择、剪贴板/中文/scale、owner/连接/维度失效、
  后绘图颜色/alpha/depth恢复；不以纯数据测试替代。退出客户端保留log和exit。
  若失败记录完整命令/exit/首个异常/日志路径与实际依赖就绪情况；只定位首因，
  受禁止项限制不能安全修复时，保留具体“未实机验收”清单并继续可独立交付源码。
  历史hs_err与run目录简略都不充当本次启动结果，不另造launcher/fixture。
  完成上述实际运行记录后提交完整Task2报告，root对固定diff做独立规格/质量审查：
  核对真实面板被屏幕消费、common无client链接、发送守卫、源交互覆盖与缺失项。
  修复Critical/Important后仅按影响重跑定向测试并复审；root记录Task2接受commit。

- [x] **2.9 固定整个阶段diff，整体审查后唯一打包。**

  root固定Task1+Task2 BASE..HEAD及证据；独立整体审查核对跨任务消费/API/输入权限/GL恢复，
  Critical/Important处理完再作最终产物验证。没有第三实现任务；
  若整体修复改变代码/测试，只对受影响新测试复验，不扩大至235项旧验收。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

  本阶段唯一一次调用reobfJar；先前任何任务/RED/GREEN不得带打包任务。
  保留两任务各自新鲜测试XML（共2、失败/错误/跳过均0），不为打包重复已通过测试。
  保存live源hash和产物
  `build/libs/psi-1.7.10-0.1.0-foundation.jar`的hash/副本，不覆盖/删除旧证据。
  用已有ZIP/class header检查方法核对所有基础class major52，
  包含SpellPieceRenderer、SpellRenderLayout及nested数据类、GuiProgrammer、PiecePanel/Choice、
  SideButton，32目标PNG与源hash相同，新增语言键在JAR内；排除测试类进入发行JAR。
  这证明产物/字节码与资源，不证明实机GL/多玩家通过。

  可直接用下列只读.NET检查，不另启动Java：

```powershell
Add-Type -AssemblyName System.IO.Compression.FileSystem
$jarPath = (Resolve-Path 'build/libs/psi-1.7.10-0.1.0-foundation.jar').Path
$zip = [System.IO.Compression.ZipFile]::OpenRead($jarPath)
try {
    $baseClasses = @($zip.Entries | Where-Object {
        $_.FullName.EndsWith('.class') -and -not $_.FullName.StartsWith('META-INF/versions/')
    })
    foreach ($entry in $baseClasses) {
        $reader = [System.IO.BinaryReader]::new($entry.Open())
        try { $header = $reader.ReadBytes(8) } finally { $reader.Dispose() }
        if ($header.Length -ne 8 -or ($header[0..3] -join ',') -ne '202,254,186,190' -or
            ([int]$header[6] * 256 + $header[7]) -ne 52) {
            throw "Not Java8 base bytecode: $($entry.FullName)"
        }
    }
    $requiredClasses = @(
        'vazkii/psi/client/render/spell/SpellPieceRenderer.class',
        'vazkii/psi/client/render/spell/SpellRenderLayout.class',
        'vazkii/psi/client/render/spell/SpellRenderLayout$Cell.class',
        'vazkii/psi/client/render/spell/SpellRenderLayout$Arrow.class',
        'vazkii/psi/client/render/spell/SpellRenderLayout$Line.class',
        'vazkii/psi/client/gui/GuiProgrammer.class',
        'vazkii/psi/client/gui/ProgrammerPiecePanel.class',
        'vazkii/psi/client/gui/ProgrammerPiecePanel$Choice.class',
        'vazkii/psi/client/gui/ProgrammerSideButton.class')
    foreach ($name in $requiredClasses) {
        if ($null -eq $zip.GetEntry($name)) { throw "Missing class: $name" }
    }
    foreach ($name in @('SpellRenderLayoutTest.class','ProgrammerPiecePanelTest.class')) {
        if (@($zip.Entries | Where-Object { $_.FullName.EndsWith('/' + $name) }).Count) {
            throw "Test class in distribution: $name"
        }
    }
    $evidencePath = '.superpowers/sdd/2026-11-11-programmer-screen/prepared/source/API-evidence.md'
    $manifest = Get-Content -LiteralPath $evidencePath -Raw
    $pngMatches = [regex]::Matches($manifest,
        '(?m)^\| (textures/[^|]+\.png) \| [^|]+ \| ([0-9A-F]{64}) \|')
    if ($pngMatches.Count -ne 32) { throw 'Incomplete PNG manifest' }
    foreach ($row in $pngMatches) {
        $entry = $zip.GetEntry('assets/psi/' + $row.Groups[1].Value)
        if ($null -eq $entry) { throw "Missing PNG: $($row.Groups[1].Value)" }
        $stream = $entry.Open()
        $sha = [System.Security.Cryptography.SHA256]::Create()
        try { $actual = [Convert]::ToHexString($sha.ComputeHash($stream)) }
        finally { $stream.Dispose(); $sha.Dispose() }
        if ($actual -ne $row.Groups[2].Value) { throw "PNG hash mismatch: $($entry.FullName)" }
    }
    $keyBlock = [regex]::Match($manifest, '(?s)### 152.*?```text\r?\n(.*?)\r?\n```')
    if (-not $keyBlock.Success) { throw 'Missing source language manifest' }
    $keys = @($keyBlock.Groups[1].Value -split '\r?\n') + @(
        'psimisc.programmer_waiting','psimisc.unsupported_piece','psi.spellerror.unknown_piece')
    foreach ($locale in @('en_US','zh_CN')) {
        $entry = $zip.GetEntry('assets/psi/lang/' + $locale + '.lang')
        if ($null -eq $entry) { throw "Missing language: $locale" }
        $reader = [System.IO.StreamReader]::new($entry.Open(), [System.Text.Encoding]::UTF8)
        try { $text = $reader.ReadToEnd() } finally { $reader.Dispose() }
        foreach ($key in $keys) {
            if ($text -notmatch ('(?m)^' + [regex]::Escape($key) + '=')) {
                throw "Missing localized key: $locale/$key"
            }
        }
    }
} finally { $zip.Dispose() }
Get-FileHash -LiteralPath $jarPath -Algorithm SHA256
```

  root报告两个任务与整体审查结果、实际客户端观察/首个异常、未验收项和最终固定hash；
  保持30/173行为、36/38 CAD、4/16消息不变，不宣称完整Programmer/模型/TESR/
  教程/分享/magical模式或所有Angelica后端完成。
