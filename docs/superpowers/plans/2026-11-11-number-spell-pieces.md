# 数值术式及编辑器目录实现计划

> **面向 AI 代理的工作者：** 使用 subagent-driven-development 顺序执行两任务；复选框跟踪。沿用已批准完整移植与持续实施授权。

**目标：** 新增27个可真实施法执行且可从Programmer选择的源数值组件，30→57/173。

**架构：** Stateless NumberSpellPieces/Gamma复用真实编译执行器；显式目录、原图标和两语文本供既有GUI/TESR消费；窄修Number输入类型分类。

**技术栈：** Forge1.7.10、原生NBT、既有PieceBehavior、JDK25构建/Java8发行、Angelica2.2.29。

---

## 全局边界

规格 `docs/superpowers/specs/2026-11-11-number-spell-pieces-design.md`。
本阶段工作区 prepared/number-preflight.md 含已读源码精确表/类路径/
27图标和语言、旧目录测试影响。原设计及准备的控制流讨论不扩大
本段严格27范围；random/wrapper/die/evaluate不注册、不计数。
一个生产实现者、一个Gradle执行者；每任务使用新gpt-6.1-sol/high
子代理，exec全login:false。仓库E:/codex/Psi-1.7.10、分支
port/legacy-foundation；来源E:/codex/Psi-master/Xplat/src只读。
不改build/依赖/锁/verification/heap/fork/native hooks、编译器、
执行器、共享fixture、既有vector/context、GUI/shared renderer/TESR。
仅Task2明确允许修改两个直接受影响旧目录测试。
不下载/游戏启动/push/merge/release，不删除任何既有证据/产物/
缓存/workspace/.mixin.out/。不重跑历史服务端或全套回归。

```powershell
$env:JAVA_HOME = 'E:/codex/.tools/java/jdk-25.0.2'
$env:JAVA_TOOL_OPTIONS = '-Xms8m -Xmx64m -XX:+UseSerialGC'
$env:GRADLE_USER_HOME = 'C:/Users/Caelia/.gradle'
$env:GRADLE_RO_DEP_CACHE = 'E:/codex/Thalia/Thalia/.gradle-run/caches'
```

root记录每任务BASE、独立审查固定增量、最后单次reobfJar和产物验证。
各实现者只读自己的task brief、规格和prepared，不读整个计划。
每次执行保存命令/log/exit/XML和对应源码hash；已通过的同一代码
不重复测试。现有构建告警保留并披露，不以测试成功宣称实机通过。

## Task 1：二十七个真实数值行为

允许文件：
新 `src/main/java/vazkii/psi/common/spell/base/NumberSpellPieces.java`、
新 `src/main/java/vazkii/psi/api/internal/math/Gamma.java`、
修改 `src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java`；
新 `src/test/java/vazkii/psi/common/spell/NumberSpellPiecesTest.java`。
错误用源完整key传给既有SpellRuntimeException即可，不改异常机制。
本任务不改目录/语言/图标/两个旧目录测试或root文档。
prepared中的早期“8类测试”及Basic/Vector/Context回归建议已由
本简报的至多三个@Test和以下两个聚焦命令取代，不执行旧建议。

- [x] **1.1 读来源及声明测试抓的缺失。**

  读规格精确27行表及prepared对应源类，保存这些源Java/Gamma和
  既有注册/编译/执行器的hash。保留sum及其余30行为。
  将测试要抓的错误明确写到报告：漏注册/结果或metadata错误、
  optional默认值错误、源域/整除/非有限消费顺序被“纠正”。

- [x] **1.2 写真实编译执行表并观察RED。**

  新测试类最多三个@Test，使用真实BasicSpellPieces.registry、
  SpellDocument/NBTTagCompound/SpellDocumentCodec往返、SpellCompiler
  和CompiledSpell.execute，读取真实context.result及错误key。
  不新建模拟执行器/参数mock/共享fixture；私有小型文档builder可用
  现有SpellFixtures.piece/spell，numeric value写constantValue。
  操作符置(4,4)，trick_debug置(4,5)用TOP连操作符；
  输入置(4,3)/(3,4)/(5,4)，分别TOP/LEFT/RIGHT，optional关闭为OFF。
  三个参数名及其顺序按规格，不全叫number1。
  固定常量直接置(4,4)被debug消费，无constantValue数据。
  输入使用显式至多五字符文本，例如1e308、.0001、-0、NaN；
  不用Double.toString把它们转成超长文本而意外读为零。

  第一张表覆盖27个新增ID每项至少一个真实结果及Double/metadata：

```text
subtract(9,2,3)=4      multiply(2,3,4)=24
divide(24,3,2)=4      integer_divide(-7,2)=-3
modulus(-7,3)=-1      min(4,-2,3)=-2      max(4,-2,7)=7
absolute(-3)=3        inverse(4)=.25     extract_sign(-0)=-0
square(-3)=9          cube(-2)=-8        power(2,3)=8
root(16,2)=4          square_root(9)=3   log(100)=2
ceiling(-1.2)=-1      floor(-1.2)=-2     round(-.5)=0
gamma_function(5)=24  sin(0)=0           cos(0)=1
asin(1)=1.5707963267948966              acos(-1)=3.141592653589793
constant_pi=3.141592653589793
constant_e=2.718281828459045
constant_tau=6.283185307179586
```

  每个Number参数type/optional/requiresConstant必须按规格，operator
  complexity=1、constant=0，cost/potency/projection=0。
  值容差根据源函数精度，负零另用raw bits，预期不得调用被测算法。
  不把执行器现有自动bandwidth计数误判为operator新增metadata。
  用很小的第二/三张表区别以下来源分支，避免每方向/每参数笛卡尔积：
  subtract/multiply/min/max第三项OFF与接入；
  divide/intdivide第三项与OFF；log底OFF与2；
  普通除法1e308/(1e308*1e308)=0；
  modulus(.3,.1)=.09999999999999998；
  round(.5)=1、负零sign；Gamma .0001/.5/12各算法段，
  .5期望1.772453850905516、12期望39916800（源近似容差）。
  Gamma小量用独立数学参考值相对容差1e-6，不复制helper公式。
  错误覆盖：inverse±0；divide第二/第三0；
  intdivide第二/第三±.5；modulus除0；sqrt(-1)；
  root(-8,2)；log负target/负base；Gamma0/负数；
  asin/acos越域；同一错误方法追加一张真实依赖图验证延后消费：
  log在(4,4)、debug在(4,5)、target=-1在(4,3)、
  Gamma在(3,4)且number1向LEFT连接(2,4)的172，log的base向LEFT。
  log(-1,Gamma(172))必须报negativenumber：Gamma先保存Infinity，
  Log判负后不读base，禁止统一输出finite gate或统一预读全部参数。
  root(-8,3)、power(-1,.5)、log(0)、
  log(2,1)、Gamma172由后继debug取参数时报nan。
  错误完整前缀psi.spellerror.，后缀按规格。

  实现前至少一个首要断言应为实际registry.resolve新增ID非null失败；
  不能以编译缺类或未捕获unknownpiece异常替代测试断言RED。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*NumberSpellPiecesTest'
```

  保留完整RED源/log/exit/XML；确认真实断言后实施。

- [x] **1.3 注册并实现来源算法。**

  新NumberSpellPieces沿用VectorSpellPieces的小型stateless behavior/
  immutable参数列表风格，真实注册规格24个operator及3个constant，
  由BasicSpellPieces.registry调用一次。不得覆盖sum或伪造返回类型。
  `execute`读取真实Execution.parameter，按规格逐个处理null optional、
  明确错误和Double返回，不加统一输出finite gate。
  为divide/intdivide/mod/root/log/Gamma留清楚的窄函数/分支，
  Log先读target并判负再读base，不能统一预读所有参数。
  不引入无消费者接口。Gamma完整移植源api/internal/math/Gamma.java，
  保留注释/系数/分段，格式化允许白空格变化，不加依赖。

- [x] **1.4 唯一聚焦GREEN、提交交接。**

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*NumberSpellPiecesTest'
```

  只跑新增类，不扩大历史套件。保存最终四源/hash/XML和完整告警。
  自审源边界、27唯一ID、原30注册保留、只改四允许文件；
  `git diff --check`，显式stage，提交
  `feat: port scalar number operators and mathematical constants`。
  报告task-1-report.md含RED/GREEN证据/源hash/全部文件/自审/限制，
  释放生产及Gradle权。root审规格+质量并解决真实问题后才Task2。

## Task 2：真实目录、来源资源和Number输入检索

允许文件：
`src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java`、
`src/main/java/vazkii/psi/client/gui/ProgrammerPiecePanel.java`、
`src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java`、
`src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java`、
两 `src/main/resources/assets/psi/lang/{en_US,zh_CN}.lang`、
27新 `src/main/resources/assets/psi/textures/spell/<新增IDpath>.png`。
共33文件，不改其他旧测试/fixture、common数值实现、GUI或GL。
Task1已交付27真实behavior和原Gamma；须读其报告接口/最终commit，
不重做其实现/测试。所有27数值参数requiredType为Number.class。
prepared的历史套件建议已撤回；仅执行本简报的RED与两类GREEN。

- [x] **2.1 真实Number映射/搜索先RED。**

  读prepared精确目录/颜色/语言及两个旧测试影响。保留既有测试
  原覆盖，仅在PanelTest新增一个@Test，实际取catalog中operator_sum
  的Number参数，断言inputTypeKey是psi.datatype.number；
  同测既有Vector参数为vector3、Any参数为any。
  创建真实ProgrammerPiecePanel，translator对datatype.number/any/vector3
  映射为number/any/vector，其余key原样；search("in:number")，
  断言真实可见项含operator_sum，所有可见项确实有Number参数，
  且结果不含无Number参数的operator_vector_sum。
  不用mock或GL。此时只测试新增方法，第一断言应expected number /
  actual vector3，证明旧分类错误。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 test --tests '*ProgrammerPiecePanelTest.numericInputTypesDriveActualNumberSearch'
```

  新方法精确名numericInputTypesDriveActualNumberSearch，保留RED
  源/log/exit/XML。旧目录断言此刻不更新，避免混合RED原因。

- [x] **2.2 接入27真实目录及源图文。**

  Catalog显式加27项，displayType double，colors/order按规格，
  YELLOW=0xD2CC2A；optional/constant从behavior消费。
  pi/e/tau numberInput=false，不写constantValue；
  constant_number原行为保留。Number类型分类只改：

```java
if (Number.class.isAssignableFrom(parameter.requiredType())) return "psi.datatype.number";
```

  保留Any/vector分支。复制精确27原PNG，保存source/live SHA256。
  从源en_us/zh_cn JSON只合并61必要键/语（prepared末表）：
  27名+27desc、base/power/root、四错误。已有行逐字保留、无重复键、
  无新增fallback译文、不顺手修旧中文自动命名Minor。
  保存122新增key/value来源表、两旧lang副本/hash和最终新值核对。

- [x] **2.3 更新直接受影响断言并聚焦GREEN。**

  CatalogTest数量30→57并保留逐entry真实契约；
  同一测试内核精确27新增ID/颜色顺序、原图标和两语所需key可用。
  Panel原测试pageCount=3；第一页前6=connector四次/e/number；
  第二页25、首multiply；第三页10、首vector_subtract、最后debug。
  把原debug选择/回绕验证移到第三页：index9 debug，前进回绕
  vector_subtract、后退回debug。清空搜索后的number改取index5。
  保留原首屏25、前后缀唯一搜索、空查询、2.5独立choice、
  codec回写、清空page/cursor/defaultValue和引用独立性断言。
  不做60项完整快照，不对e写伪constantValue。

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 spotlessApply test --tests '*ProgrammerPieceCatalogTest' --tests '*ProgrammerPiecePanelTest'
```

  预期仅这两类三@Test通过；不重跑Task1数字或其他旧测试。
  保存实际XML数量/源hash/日志/资源与语言来源核对；
  确认Spotless未改其他文件、`git diff --check`，显式33文件提交
  `feat: expose numeric spell pieces in the Programmer`。
  报告task-2-report.md写完整证据、自审和实机限制，释放权限。

- [x] **2.4 root审查、最终打包和记录。**

  独立Task2规格/质量审查后，整体审查本段两任务完整范围；
  确认实际行为57、choices60、源边界、Number检索、
  图文来源和新旧接缝，旧Minor不丢弃。
  root单次运行：

```powershell
./gradlew.bat --offline --no-daemon --max-workers=1 reobfJar
```

  ZIP/class-header核全部base class major52、Number/Gamma/TESR/旧
  屏幕运行时条目、新测试不入包、common无客户端符号；
  新27及旧45图文资源source/live/JAR hash，旧模型pack保留；
  两语61增量精确值与旧行保存、最终源码对应各GREEN hash。
  保留JAR副本/SHA256/日志和stage workspace，不重复成功构建。
  更新README/progress/parity、stage validation/review、正式复选框/
  ledger。计数57/173、36/38、4/16；仍不宣称实机或全移植完成。
