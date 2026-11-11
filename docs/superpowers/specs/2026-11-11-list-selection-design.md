# 实体列表选择与移除正式设计

状态：本批已实际关闭；2026-11-11。下文保留准备与正式交接语境，末尾实际验收优先。工作根 E:/codex/Psi-1.7.10；source 根 E:/codex/Psi-master/Xplat/src/main 只读。此轮仅准备 design-draft.md、plan-draft.md、design-preparation-report.md。这是既有列表 family 的 bounded 扩展；用户/root 已指定写未来草稿，沿用完整移植、路线A、旧版替代、Angelica必需及持续推进授权，不重复提问。技能的默认正式docs/commit/实施交接不适用于本轮仅ignored草稿的明确范围。

## 启动硬前置

必须等 memory → entity-readers(position/height/health) → list(add/union/intersection/exclusion/size/index) 三批各自实际整体关闭，root 重新交接真实完整40位正式BASE、真实production HEAD/artifact、实际Catalog/Panel GREEN XML与四份GREEN源码原bytes/hash后，才可正式化/执行。本轮没有创建 BASE/prepared/XML/results。前批三个草稿及root-decisions仍是future规格，不能写成当前已交付。

仅读取 memory/prepared/preceding-source 的旧稳定Catalog/Panel用于静态排序；其64 entries /67 choices是快照事实。加memory两ID、entity三ID、list六ID后75/78，再加本批77/80均为条件投影，实际新BASE必须再核。不将common计数当整mod进度。

## 三种方案

| 方案 | 可行性与取舍 |
|---|---|
| 推荐：在未来已有ListSpellPieces注册两行为，EntityListWrapper只补withRemoved | 复用真实类型、既有参数/metadata/原生观察；新能力小，不引入架构接点 |
| 将两行为各置独立PieceBehavior类，仍复用原wrapper | 行为可保持一致，但两个短lambda不值得增加文件与重复descriptor；不采用 |
| common小批先交付，客户端两项另排一批 | 技术可行，但拉长可用性闭环并重复交接；本批保留两顺序Task完成common与展示 |

不引入新family/wrapper/Execution能力；不改Basic注册接点、Compiler、Context、CAD、共享fixture/loader、Panel生产。前置真正交付时，ListSpellPieces应已由Basic注册；届时这里只扩展其register。

## 来源契约

source两组件完整相对目录为java/vazkii/psi/common/spell/operator/entity/；精确定位：PieceOperatorRandomEntity.java:32–49、PieceOperatorListRemove.java:32–52。wrapper为java/vazkii/psi/api/spell/wrapper/EntityListWrapper.java:94–98；java/vazkii/psi/common/lib/LibPieceNames.java:75,78；java/vazkii/psi/common/spell/base/ModSpellPieces.java:120–121,126–127。类都继承PieceOperator:17,21–32：OPERATOR、复杂度+1、evaluate=null，无额外cost/potency/projection。

| 真实ID | 声明参数顺序与raw类型 | required/constant/颜色 | 返回raw type /显示type |
|---|---|---|---|
| psi:operator_random_entity | psi.spellparam.target: EntityListWrapper | canDisable=false；requiresConstant=false；YELLOW 0xD2CC2A | net.minecraft.entity.Entity /entity |
| psi:operator_list_remove | 1. psi.spellparam.target: net.minecraft.entity.Entity；2. psi.spellparam.list: EntityListWrapper | 均false/false；依次BLUE 0x2A55D2、YELLOW 0xD2CC2A | vazkii.psi.api.spell.wrapper.EntityListWrapper /entity_list_wrapper |

两者参数箭头IN，默认OFF；runtime required与默认OFF不同层次，不改source默认值。source的现代Entity仅局部映射为1.7.10 Entity；wrapper复用前批真实raw type，不用List/Set/Object替代。

random：先读取target wrapper，直接size；空列表先抛psi.spellerror.nulltarget，非空才ThreadLocalRandom.current().nextInt(size)，返回get(index)的原Entity引用。singleton结果确定；不克隆、不归一化、不用world.rand/既有number random替换，不新增统计概率断言。来源没有显式null wrapper guard，不能擅自把其NPE转换为nulltarget。

remove：先execution.parameter(target)并cast，再parameter(list)并cast，之后才target==null检查，再withRemoved。第二读取的异常优先于target null错误；不调用前批required(target)提前检查、不用optionalList吞list异常。withRemoved复制ArrayList、List.remove(Object)仅移除第一个equals匹配、新wrapper保留剩余次序和原Entity引用；输入列表不变、目标缺失仍返回新wrapper。make允许重复；不能用exclusion或ID二分替换。1.7.10 Entity.java:239–246原生equals/hashCode按entityId；不强制identity equals。wrapper iterator本来可修改，不趁机改不可变。

## 资源与排序

两原PNG按bytes复制，不重新编码。两lang各只追加下列4个实际缺key，保留变更前原bytes完整前缀；前批已有target/list/entity/entity_list_wrapper/nulltarget只核原值，不重复写。

| 完整key | EN source原值 | CN source原值 |
|---|---|---|
| psi.spellpiece.operator_random_entity | Operator: Random Entity | 运算符:随机实体 |
| psi.spellpiece.operator_random_entity.desc | Gets a random entity from a list | 从列表中随机获取一个实体 |
| psi.spellpiece.operator_list_remove | Operator: Remove From List | 运算符:移出列表 |
| psi.spellpiece.operator_list_remove.desc | Removes target entity from a list | 将指定实体移出列表 |

Catalog仅两add行：random显示entity、YELLOW；remove显示entity_list_wrapper、BLUE/YELLOW。source两类无getSortingName override；SpellPiece:291–300使用翻译名。稳定旧Catalog sortingName对connector/cross给00000000000、suppressor给00000000001，其余translate(nameKey)。测试下列key->key oracle与实际语言排序要区分，不能硬编码locale无关序号。

从稳定快照64实际ID逐行提取，加已审三集合（memory=selector_saved_vector,trick_save_vector；entity=operator_entity_position,height,health；list=add,union,intersection,exclusion,size,index对应完整operator_list_前缀），按Panel的四connector preset→其余entry、稳定sortingName排序、PAGE_SIZE=25重算：

| 条件状态 | entries/choices | 页0首/末 | 页1首/末 | 页2首/末 | 页3首/末、数量 |
|---|---|---|---|---|---|
| 稳定快照事实 | 64/67 | connector /operator_log | operator_max /operator_vector_multiply | operator_vector_negate /trick_evaluate | 无 |
| 三批前置全交付的投影 | 75/78 | connector /operator_gamma_function | operator_integer_divide /operator_vector_construct | operator_vector_cross_product /trick_delay | trick_die /trick_save_vector，3 |
| 再完成本批的投影 | 77/80 | connector /operator_gamma_function | operator_integer_divide /operator_sum | operator_vector_absolute /selector_time | trick_debug /trick_save_vector，5 |

其余页均25项；所有索引零起。本批投影新增remove全局31=页1/6；random_entity全局42=页1/17。原list_add/exclusion/index/intersection仍全局27/28/29/30；size31→32（页1/7）、union32→33（页1/8）。原root41→43（页1/18）。debug73→75（页2/23→页3/0）、delay74→76（页2/24→页3/1）、die75→77（页3/0→2）、evaluate76→78（页3/1→3）、save_vector77→79（页3/2→4）。constant_number仍页0/7。所有>=31旧项按remove插入先+1；原>=41旧项再因random_entity插入+1。

旧Panel仅原两个方法内改受影响页常数/选择索引、以及两项新增类型搜索结果断言：既有in:list从6→8（两新项均输入wrapper），out:list从4→5（新增remove）；保留既有entity/number搜索断言。可在同两项断言核random输出entity、remove输出wrapper并确定list搜索的成员集合；不新增Panel方法/helper，不改Panel生产。

## 文件与diff配额

Task1仅4个在前置满足时应已交付的文件：wrapper（+≤10行）、ListSpellPieces（+≤45）、ListSpellPiecesTest（+≤50）、LegacyListPieceScenarios（+≤75），合计新增≤180行、删除≤15行。普通两个既有@Test原位扩展，方法数不变；native唯一业务helper.run原位扩展，业务helper数和Legacy测试方法数不变。LegacyListPiecesTest只运行不修改。native复用同player/entities/loader，无新server/实体/fixture/业务helper。

Task2仅7路径：Catalog（最多两add行）、en_US.lang/zh_CN.lang（各最多4key）、两PNG、旧CatalogTest/旧PanelTest；测试合计新增≤80行（Catalog≤60，Panel≤20）、删除≤15行。Catalog新增唯一1@Test，无新测试helper；Panel无新方法。无新Java文件；两PNG是唯一新资源文件。超额先精简或交root修正式配额，不能分拆新fixture绕额度。

## 验证闭环

Task1扩展既有普通契约方法，首句先assertNotNull(random真实ID)形成唯一缺ID RED；此时不引用缺withRemoved。随后扩展原两普通方法契约/读取顺序，native同一业务helper添加一段singleton→random sameRef→remove empty且original保留→empty random nulltarget短链；用既有left/right同ID实体和重复列表合并首个equals删除/剩余引用顺序断言。只跑现有普通类+原生类GREEN，不新增Legacy壳/复制loader。

Task2新增一个Catalog方法以真实缺CatalogID RED，扩展同方法检查两项元数据、双语、两PNG原hash；Panel原方法仅索引/两项in-out断言。只跑Catalog/Panel旧类GREEN。每任务一次RED与必要GREEN，实际失败另attempt保留；成功同源码不重复跑。实际XML整数计数只能从未来运行产生，方法计数投影不得冒充tests。原告警完整保留并说明是否既有。

root独占一次末包与Angelica必要集成审计。当前仅静态草稿检查，不证明测试、构建或游戏成功。具体TDD命令、四env与证据规则见plan；source独立hash与target快照blob分表见preparation-report。


## 2026-11-11 实际正式交接

memory、entity和六list均已实际整体关闭。六list docs关闭HEAD为7781ba322ef14828d008f7ba25a749991e2eee30；原production/artifact HEAD为842173c7bd2796ec3fe900b27e1467f50df2dad7。原artifact JSON逐bytes继承，JAR SHA ABF7F6594046C195607A73F1955FFD5FEB7987D58C593A34604F0E2933912CD4；155 base52/130commonAPIentry/99MR65/90resources。最后真实Catalog7/Panel2 XML均全0，对应四份GREEN原bytes已逐路径hash及无-w Git blob绑定原production HEAD；prepared不改原身份。

实际75/173common、75Catalog/78choices、25/25/25/3，两个selection ID尚缺。现有wrapper/family、两个普通方法和native helper已按原签名复核，可原位扩展。候选实施后77/80、25/25/25/5；in:list8/out:list5，in:entity因译名匹配从9至11；这是新行为预期，真实结果由实际GREEN证明。native复用原low/left/right，新增容器[low,left,right,left]删除right后必须[low,right,left]，可区分首个equals与identity/全删，保持原容器。root为唯一生产/Gradle/HEAD/index执行者，子代理只读协作；不重跑前批成功测试/末包。正式BASE为本spec/plan提交后的真实40位HEAD，随后仅一次capture。

## 2026-11-11 实际验收

正式BASE e80219da1d3c63b0a98918c39b3836ca6cbdf916；Task1 dbd27bb6485ced1839cb826c54aa1bac2a429954；Task2/原artifact HEAD 6580ef11ecd0c8a843bfecbd1fc3caef7b45c203。两任务和整批独立审查新C0/I0/M0；13不同方法实际通过。Task1首次GREEN编译失败保留，green-2通过；Task2唯一GREEN通过。实际77/173common、77/80目录/选择、25/25/25/5分页。唯一末包exit0/10s，155base52/130commonAPIentry/99MR65/92resources，7450protected/16Source与11GREEN路径通过；SHA256 1FC36234F5ED1BD7CD319FB126C0CCAED044C59A574AC4D1E1D373800A49906A。详见docs/list-selection-validation.md；游戏/Angelica及继承M1/M2仍open，完整移植继续。
