# 数值术式及编辑器目录移植设计

2026-11-11。路线 A、全部内容和持续实施已获批准。本段紧接
Programmer TESR，只增加源数值组件及其实际可选目录。

## 范围与结构

新增二十四个确定性 Number 操作符和三个数学常量，共二十七个行为。
已有 operator_sum、constant_number 不重复计数。由 30/173 推进到
57/173；CAD 36/38、消息 4/16 不变。目录/图标不单独计行为。
随机、wrapper、控制流均另有来源语义，继续列入完整移植待办。

使用既有 PieceBehavior、SpellCompiler、SpellExecutionContext 和真实
NBT 文档，不加现代 API 模拟层。集中小型 stateless
NumberSpellPieces 注册函数/参数；Gamma 原算法放原包名
api/internal/math/Gamma.java。BasicSpellPieces 仅新增一次 register。
无需改编译器/执行器/共享 Vector3 或既有 vector/context 行为。
相较每项一个重复类，这与当前 VectorSpellPieces 一致；
相较直接只复制图标，这提供真实服务器施法执行能力。

## 精确新增行为

所有操作符 Kind.OPERATOR、结果 Double、复杂度+1，其余 metadata
不增加。参数全为 Number、requiresConstant=false；? 表示可关闭。
表中参数省略 psi.spellparam.，颜色 R/G/B/Y 与来源一致。

| ID 后缀（均 psi:operator_） | 参数顺序/颜色 | 来源计算 |
| --- | --- | --- |
| subtract | number1 R, number2 G, number3? G | a-b-c，c缺省0 |
| multiply | number1 G, number2 G, number3? G | a*b*c，c缺省1 |
| divide | number1 R, number2 G, number3? Y | c接入时a/(b*c)，否则a/b；b或接入c为0抛dividebyzero |
| integer_divide | 同divide | 同分母；b或接入c的doubleValue或intValue为0均抛dividebyzero；q<0用ceil，否则floor |
| modulus | number1 R, number2 G | new BigDecimal(a).remainder(new BigDecimal(b)).doubleValue；b=0抛dividebyzero |
| min | number1 G, number2 G, number3? G | min(a,min(b,c))，c缺省Double.MAX_VALUE |
| max | 同min | max(a,max(b,c))，c缺省NEGATIVE_INFINITY |
| absolute | target B | Math.abs |
| inverse | target B | 1/d，d=0抛dividebyzero |
| extract_sign | target B | Math.signum，含负零；不造signum别名 |
| square | number G | d*d |
| cube | number G | d*d*d |
| power | base G, power R | Math.pow，无额外域检查 |
| root | number G, root R | base<0且r%2==0抛nthroot；否则pow(base,1/r) |
| square_root | number G | d<0抛negativenumber；否则sqrt |
| log | target B, base? R | 负target/base抛negativenumber；log10(d)，接base时除以log10(base) |
| ceiling | number G | Math.ceil |
| floor | number G | Math.floor |
| round | number G | (double)Math.round |
| gamma_function | number1 G | d<=0抛nonpositivevalue；否则原Gamma.gamma |
| sin | target B | Math.sin，弧度 |
| cos | target B | Math.cos，弧度 |
| asin | target B | 超出[-1,1]抛outsidetrigdomain；否则asin，弧度 |
| acos | target B | 同域检查；acos，弧度 |

psi:constant_pi/e/tau 分别返回 Math.PI/Math.E/2*Math.PI，
Kind.CONSTANT、Double、无参数/metadata、无 numberInput。
现有常量编译接口的扩展会随 wrapper/metadata 消费者完成；
本段不把缺失的 wrapper 编译期上界契约伪装成已移植。

来源相对根 Xplat/src/main/java/vazkii/psi/：
common/spell/operator/number/、其 trig/、common/spell/constant/，
精确类名/引用见 prepared/number-preflight.md。
Gamma 移植完整纯 Java 源、分段、系数及 logGamma，保留来源注释，
不换依赖或只支持阶乘。

## 不改变的数值边界

整除小数绝对值<1的除数也会报除零；不纠正来源行为。
除法不改为连续除法，也不检查分母乘积上/下溢。
负奇数根、负底数非整数幂、log(0)/底1保留 NaN/Infinity，
由后继取参数时的既有 nan 检查拒绝，不在保存输出时提前拒绝。
取整/符号保留半值、负值和负零语义。模数保留 binary-double
BigDecimal 构造，不改字符串构造、floorMod 或正模。
Log必须先读取target并判断负值，再读取可选base；不能统一预读所有
参数而改变错误优先级。log(-1,Gamma(172))应抛negativenumber；
Gamma的Infinity先保存在依赖结果中，Log判负后不消费base。
测试常量保留显式的至多五字符输入文本（如1e308、.0001、-0），
不通过Double.toString生成超过既有输入长度的字符串。

## 编辑器与资源

ProgrammerPieceCatalog 显式加入二十七项，参数顺序/颜色来自表，
可关闭/constant 规则继续由真实 behavior 提供。YELLOW=0xD2CC2A。
增加27个原图标，原字节复制；不生成替代图。
两语言各追加54条来源名称/描述、base/power/root三参数、
negativenumber/nthroot/nonpositivevalue/outsidetrigdomain四错误，
共61条必要键。所有源中文存在，无新翻译；已有语言行不变，
中文自动命名间距旧 Minor 不在本段顺手修掉。

修复已发现的直接目录问题：inputTypeKey 只检查 Double.class，
实际数值参数却为 Number.class，被误归为 vector3。
改用 Number.class.isAssignableFrom(requiredType)，保留 Any/Vector，
同时修复 in:number 搜索和实际 GUI 参数类型提示。
不改 GUI/共享 renderer/TESR/布局，也不伪造 behavior 的参数类型。

57项目录提供60choices（connector四预设），25/25/10三页。
仅更新两个直接受影响旧测试的目录/分页/排序断言，保留其原先
搜索、回绕、独立 numeric choice、codec 和默认值行为覆盖。
不能为了维持旧测试而隐藏新组件。

## 验证及限制

两个顺序实现任务：common二十七项；真实目录/资源/Number筛选。
每任务独立审查，始终单生产者/Gradle执行者。
common新增一个不超过三个@Test的表驱动测试类：真实源注册、
原生NBT往返、真实编译/执行、Double结果/metadata、可选和区别性
数值边界/错误；不建模拟执行器、共享fixture或排列组合测试。
目录在既有Panel测试加一个 Number 类型/真实搜索行为测试，
先证实原映射 RED，再扩展目录并跑两个受影响类的 GREEN。
不重跑历史服务端、vector/context、GUI/模型/TESR或全套测试。

root最后一次reobfJar、检查新旧类Java8、common常量池、
27图标source/live/JAR hash、语言增量与原行保存、新测试不入包。
不改build/依赖/锁/heap/fork/native hooks，不下载/游戏启动/
push/merge/release，不删除证据。保留旧测试保护的唯一例外是
明确列出的两个目录测试，不涉及其他旧测试或共享fixture。
构建/纯行为通过不等于游戏编辑/施法、字体或Angelica后端实机验收。
