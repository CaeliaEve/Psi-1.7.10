# Nearby Rideables 旧版适配设计

2026-11-11。沿用已批准路线A、完整Psi110和Angelica必需依赖。前批Nearby六项关闭于
f499fdbf5cee731d0dfddf8e37853cb7d4262068；该批生产HEAD和JAR证据保留。

新增真实ID psi:selector_nearby_vehicles，显示名为 Source 的 Selector: Nearby Rideables。
选择现有Nearby私有行为增加一个分类谓词；不复制查询算法、不增加公共接口。
旧实体对应为 EntityMinecartEmpty、EntityBoat、isHorseSaddled() 的 EntityHorse、
getSaddled() 的 EntityPig。Source是具体Minecart而非总基类；
六种其他矿车不入选。每次查询读实时鞍状态，不附加驯服、乘客或存活条件。
共同参数/metadata/几何/错误顺序直接继承前批。Projectiles留待真实Psi实体层，
不能用空壳类或类名判断代替Psi投射物排除。完整Sable仍开放。

修改范围：NearbySpellPieces仅四imports和一个注册；
Catalog末尾一个entity_list_wrapper/BLUE/GREEN条目；
双语各两个Source原键，保留旧字节前缀；复制原PNG，
SHA256 5984BBE065CC54CF8D388D4F999632A8ACBC7574D652A04F6F68C02FAE6E1CD5。
不改Basic/共享查询/编译器/包装器/Panel生产/基础设施/构建配置。

验证复用六个现有方法，不增加@Test、fixture、helper或重复共同半径测试：
metadata suffixes表加vehicles；Catalog资源表加对应原文本/SHA行及总数87→88；
原native方法在六分类循环后局部创建普通矿车、船、马、type1..6矿车，
复用现有猪/世界/Execution，全部位于(9,64,8)。保存真实Chunk并finally移除，
恢复猪鞍状态，原六分类与后续几何断言不变。IDs为3000+i，原猪1995。
同一行为反复查询五组鞍状态FF/TF/TT/FT/FF，期望使用五个字面实体引用数组
（按猪、普通矿车、船、马的实际ID顺序），检测装卸鞍、缓存和过宽矿车分类。
原生后续图继续通过，证明清理未污染原断言。

Programmer为88 entries/91 choices，四页25/25/25/16；out:list12，
vehicles在players后、saved_vector前；action索引11..15；
页首/ClosestPoint全局16/回绕/数字区间和in:entity/in:list保持。
只更新两原Panel方法实际受影响值。

Root唯一写者/Gradle/Git/打包者，复用只读代理独立审查。
先写所有测试，运行metadata及Catalog资源方法RED（缺失真实ID），再实现；
单独spotlessApply后，唯一GREEN只运行下列六方法。若失败修复并用新目录留档。
每次Gradle显式四环境，offline/no-daemon/max-workers1：
JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2；
JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC；
GRADLE_USER_HOME=C:/Users/Caelia/.gradle；
GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches。
保存命令/log/exit/环境/XML/源码；固定BASE与实际生产HEAD，保护其余tracked文件、
继承.mixin.out和Source。独立代码审查通过再唯一reobfJar，检查实际Java8/MR、
common隔离、旧类保留、全部原资源+新增PNG、lang、pack及JAR SHA。
文档按实际证据更新并独立审查；不重跑无变化成功项。
游戏/持续server/多人/GL/fonts/Angelica、M1/M2、完整Psi仍开放。
不启动游戏、不下载JAR/ZIP/mappings、不push/merge/release。

## 实际实现与验证

生产HEAD 99aa014838bc26249f33d775b19ce8c350612e6c；九paths/六Java，+72/-10和一PNG。
RED2/2/0/0/16s，格式化0/7s，GREEN六原方法全0/23s；独立设计/代码审查C0/I0/M0。
唯一reobfJar0/10s，实际157 Java8/132 commonAPI/101 MR/103资源；产物SHA见validation。
产物检查修正内部类调试行号比较和一次脚本转义错误；失败记录保留，未重跑测试/打包。
六docs独立审查通过C0/I0/M0；实际关闭提交记录于本批closure-ledger.md。完整Psi目标active。
