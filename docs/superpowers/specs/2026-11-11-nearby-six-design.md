# Nearby 六项选择器移植设计（formal）

2026-11-11。Closest To Point 已于1e58484129eb21f467c559c4b6d24b69569363da实际关闭；原产物生产HEAD仍为cccd142c82c9fdcec4b0e4c69a28a2f06e946bcb。本批沿用已批准的完整Psi110移植、路线A、Angelica必需和旧版替代接口，不重复询问既定授权。

## 方案与范围

选定：新增既有common.spell.base包中的NearbySpellPieces，以一个私有Nearby行为和六个短Predicate共享参数、metadata和查询；BasicSpellPieces注册链增加一次调用。相比把六份算法复制到EntitySpellPieces，集中实现更便于保持相同的过滤顺序。相比新增公开SpatialHelper/SpellCastContext查询层，本批私有旧世界适配不扩张API。

六个真实ID均为psi:selector_nearby_加items、living、players、falling_blocks、animals、enemies。Vehicles、Projectiles另批，不能用IProjectile冒充完整投射物分类。本批不改已有Entity/List/Context行为、wrapper、compiler、Execution、生命周期、渲染、build/deps/locks/verification/heap/fork/native hooks或共享fixtures。

## Source契约和路线A

- SELECTOR，EntityListWrapper结果，evaluate返回null；只有complexity1。
- 声明position:Vector3、radius:Number，均optional、默认OFF；position nonconstant，radius requiresConstant。Catalog颜色BLUE0x2A55D2/GREEN0x3ED22A，均IN。
- metadata先增加complexity，再读radius evaluation；null默认64，只有<=0抛psi.spellerror.nonpositivevalue并保留组件坐标。允许正小数/大于64/NaN；不取整、不钳位、不吞evaluation异常。
- 执行先取得cast context并急切由focal原始坐标构造默认position，然后position→radius各读取一次。null或SpellRuntimeException回退；其他异常原样传播。radius默认64，真实Execution对Number NaN/Inf的SRE也回退64，Vector3坏分量不自动回退。
- 默认位置不含眼高。参数读取后，用当时focal世界及原始坐标检查查询点平方距离<=32*32；失败抛psi.spellerror.outsideradius。必须使用!(distance<=1024)拒绝NaN，不能写distance>1024。null focal在任何参数读取前失败；超范围查询点在caster世界查询前失败。
- AABB各轴position±Math.min(radius,64)，只钳盒半径。查询caster.getEntityWorld().selectEntitiesWithinAABB(Entity.class,area,selector)，使用真实World/Chunk/实体boundingBox路径，不遍历loadedEntityList，不用selectAnything附加存活检查。
- 短路过滤顺序：非null→分类→不等于caster→不等于focal→L1<=原始radius→候选到当时focal的平方距离<=1024。保留L1前候选world求值、查询点三坐标、候选原始位置的顺序；最终半径先读取候选三坐标，再读focal world及新鲜位置。不把focal快照缓存给所有过滤。
- 路线A中L1=|dx|+|dy|+|dz|，平方距离=dx*dx+dy*dy+dz*dz；世界求值保留，但不做现代Sable子空间变换或维度movementFactor。完整Sable几何仍开放。非正运行半径不新增guard，旧AABB异常边界不冒称完整现代等价。
- 结果经既有EntityListWrapper.make按ID稳定排序，保留原引用和重复项；无结果为空wrapper，不抛nulltarget、不要求EMPTY同一对象。无额外存活、碰撞、可见性、骑乘或维度过滤，输入不变。

分类适配为旧平台对应家族，不能冒称现代新增实体名册：

| 后缀 | 旧平台谓词 |
|---|---|
| items | EntityItem |
| living | EntityLivingBase，包括玩家 |
| players | EntityPlayer，包括MP |
| falling_blocks | EntityFallingBlock |
| animals | (EntityAnimal或EntityWaterMob)且非IMob |
| enemies | IMob，包括不继承EntityMob的Slime等 |

不能用IAnimals代替animals：IMob、Ambient/Bat也实现该接口。

## 路径和Programmer

仅允许15个交付路径，文档另由root管理：

```text
src/main/java/vazkii/psi/common/spell/base/NearbySpellPieces.java
src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java
src/test/java/vazkii/psi/common/spell/CompileConstantsTest.java
src/test/java/vazkii/psi/common/legacy/player/LegacyEntitySpellPiecesTest.java
src/main/java/vazkii/psi/client/programmer/ProgrammerPieceCatalog.java
src/test/java/vazkii/psi/client/programmer/ProgrammerPieceCatalogTest.java
src/test/java/vazkii/psi/client/gui/ProgrammerPiecePanelTest.java
src/main/resources/assets/psi/lang/en_US.lang
src/main/resources/assets/psi/lang/zh_CN.lang
src/main/resources/assets/psi/textures/spell/selector_nearby_items.png
src/main/resources/assets/psi/textures/spell/selector_nearby_living.png
src/main/resources/assets/psi/textures/spell/selector_nearby_players.png
src/main/resources/assets/psi/textures/spell/selector_nearby_falling_blocks.png
src/main/resources/assets/psi/textures/spell/selector_nearby_animals.png
src/main/resources/assets/psi/textures/spell/selector_nearby_enemies.png
```

Catalog末尾追加六行entity_list_wrapper/BLUE/GREEN，旧顺序及subList(30,57)不变；原PNG逐字节复制。每语只追加14个Source原键值：十二名称/描述、psi.spellparam.radius、psi.spellerror.outsideradius；position/nonpositivevalue复用，旧lang完整字节前缀保留。

实际81条Catalog及Panel构造/排序规则已推导prepared/panel-expectation.json：新增后87entries/90choices，25/25/25/15页；page-first仍connector/floor/subtract/loopcast_index，ClosestPoint仍全局16。末页loopcast_index、六nearby按animals/enemies/falling_blocks/items/living/players、saved_vector/sneak_status/time、五action；action下标10..14，向前回绕loopcast_index。首稿预设排序候选保留在panel-expectation-v1.json，正式候选已按实际四预设先入列修正。

in:entity/in:list/out:list以外的旧断言只修改实际受影响项；新项只增加Number/Vector输入与list结果，in:entity/in:list不增加，out:list需六完整ID，不能拼旧operator前缀。Panel生产不改。

## 最小验证与预算

Task1新增CompileConstantsTest.nearbySelectorsKeepSourceMetadataContract；首个真实ID断言取得RED。复用该文件现有piece/number/spell/roundTrip/error工具，不新增共享fixture。六项共同表验证kind/结果/参数/optional/constant/OFF/evaluate/complexity，metadata半径共同只测一次：null、正小数、大半径、NaN、0/-0/负值和error坐标；编译期evaluation异常原对象传播，radius拒绝非constant Number。

原nativeReadersObserveLiveServerEntities仅在nativeEntityReaders原方法体及imports扩展；不改loader/bootstrap/分派/helper/类级状态，不新增native@Test/服务器/世界。一张真实codec/compiler图验证默认raw focal及wrapper消费，真实Number非有限读取回退；同一实体集合表驱动六分类，共同几何只测items一次。使用player、独立player、item/focal item、falling block、pig、squid、slime、bat，验证caster/focal排除、空结果、ID顺序和原引用。共同几何包括(4,4,0)半径6的L1排除、查询点32边界和超界/NaN、position与radius的SRE回退及unchecked传播、急切默认位置、显式非零position、64/80过滤区别、32实体边界；输入/实体不变。

真实chunk登记只用现有world的getChunkFromChunkCoords/addEntity/removeEntity；不测spawn生命周期、不tick。保存实际登记Chunk并finally移出；跨chunk/Y段移动前移出后重登。MP坐标和addedToChunk/chunkCoordX/Y/Z必须保存恢复；removeEntity不恢复这些字段，不能假定它会恢复。新建局部实体也finally清除索引，不污染后续既有native检查。不改World.MAX_ENTITY_RADIUS。

Task2新增ProgrammerPieceCatalogTest.nearbySelectorsExposeSourceResourcesAndTypes，以首个缺失Catalog真实ID取得RED，六行资源/原文表和共同参数检查不重复搭图；原总数方法81→87，原Panel两方法只改out:list和分页受影响常量。总计最多6个不同成功方法。

| 路径 | 新增/删除上限 |
|---|---:|
| NearbySpellPieces | 180/0 |
| BasicSpellPieces | 1/0 |
| CompileConstantsTest | 110/0 |
| 原native test | 240/0，含imports |
| Catalog | 6/0 |
| CatalogTest（含总数） | 111/1 |
| PanelTest | 30/20 |
| 两lang | 各14key，原前缀完整 |
| PNG | 六原文件 |

只有相关新普通/原native和四客户端方法GREEN，不跑旧全套、不重复无变化成功项。每次Gradle均显式JAVA_HOME=E:/codex/.tools/java/jdk-25.0.2、JAVA_TOOL_OPTIONS=-Xms8m -Xmx64m -XX:+UseSerialGC、GRADLE_USER_HOME=C:/Users/Caelia/.gradle、GRADLE_RO_DEP_CACHE=E:/codex/Thalia/Thalia/.gradle-run/caches；offline/no-daemon/max-workers1。root为唯一写者/Gradle/HEAD/index/打包者，子代理只读候选与独立审查。

保存前批9份真实GREEN、4XML与原artifact JSON绑定cccd142；设计审查和两docs提交后捕获真实BASE、保护文件/21Source引用/lang旧字节/继承untracked。独立任务与整批报告必须原样保存回读；root-only工具另独立核边界。只有审查后唯一reobfJar，实际检Java8/MR、common/API隔离、Source资源、无测试分发及SHA。七docs另审查提交/ledger关闭后不重跑该批。失败、缓存、产物和.mixin.out保留；游戏/持续server/多人/GL/fonts/Angelica、完整Sable/Eidos、M1/M2和完整Psi仍开放。不开游戏、不下载JAR/ZIP/mappings、不push/merge/release。

## 实际交付记录

生产提交为 Task1 24994857f4361f68b81fb3a301b34ea3fe3adc80、
Task2 ba245e376e0995b3a510437b4cb6a0afc211bd42；formal BASE 为
6206559b3902fb5cee8f81ac038b00bff8206883。十五paths/七Java，文本+496/-9和六原PNG，
全部在预算内；六个不同成功方法通过，设计/工具/任务/整批独立审查均新C0/I0/M0。
唯一reobfJar实际exit0/10s，157 Java8 base、132 common/API/entry、
101 Java21 variants、102 Source/live/JAR资源一致；7473保护文件/21Source零漂移。
当前覆盖87/173、Catalog87/choices90、pages25/25/25/15。
产物SHA为4B82D3C2C33B4175CFFEF26688B07E8FF101F4EB1B48B46A3E080FB97429DBC1。
完整实际证据见docs/nearby-six-validation.md及本批root-final，后续文档提交不改变产物HEAD。
七docs独立审查通过C0/I0/M0；实际关闭HEAD记录于本批closure-ledger.md。完整Psi目标继续active。
