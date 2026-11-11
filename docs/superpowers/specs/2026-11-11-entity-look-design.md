# Entity Look / Axial Look 旧版移植设计

2026-11-11。批准路线 A、完整 Psi 110 目标、Angelica 必需依赖继续。
上一批已关闭；本批基线 0c88b4140516230b5bcb9715e0c0eaf94ffe18fb。

复用 EntitySpellPieces.Operator 注册两个 Vector3 运算符：
psi:operator_entity_look、psi:operator_entity_axial_look。
两者仅 target:Entity/YELLOW，必填、非常量、默认 OFF，complexity1。
只读取一次 target，null 抛 NULL_TARGET；保留参数读取异常，不访问 castContext。

Entity Look 对 EntityArrow、EntityThrowable、EntityFireball、EntityFishHook、
EntityFireworkRocket、EntityFallingBlock 及其子类返回新 Vector3(motionX,Y,Z)；
不归一、不除0.3，不拒绝非有限值。单纯实现 IProjectile 的外部实体不扩入这张
旧原生映射表。其余实体使用现代视线。Axial Look 对所有实体都使用视线。

视线用 rotationPitch；CommonProxy.entityViewYaw(Entity) 对 LivingBase 取
rotationYawHead，其他取 rotationYaw。ClientProxy 仅对未乘骑 EntityPlayerSP
返回身体 yaw；乘骑及其他类型调用 super。EntitySpellPieces 通过已初始化
Psi.proxy 获取 yaw，common 不引用任何客户端类；不增加新的 provider 框架。
旧 getLookVec/getLook 无法保留该差异。原现代代码 getViewVector 为 final。

p=pitch*(float)(PI/180.0)，y=-yaw*(float)(PI/180.0)，
分别用旧 MathHelper 同构的 float 查表 sin/cos；结果
(sin(y)*cos(p), -sin(p), cos(y)*cos(p)) 先做 float 运算再拓宽为 double。
保留负零和 NaN/Inf 角度的查表行为，不改成 Math.sin/cos、不做有限性筛选。

轴向复现 Direction.getNearest(float,float,float)：默认 NORTH，
best=Float.MIN_VALUE，按 DOWN/UP/NORTH/SOUTH/WEST/EAST 六轴完整 float 点积
严格 > 更新，返回新 Vector3(integer offsets)。使用私有方向常量数组，
不依赖可被其他模组修改的 ForgeDirection.VALID_DIRECTIONS。
全零视线回退 NORTH；轴向始终来自视线而非 motion。

固定版本证据：1.21.1 反编译镜像 commit
23503d052e5d897ae45c743dd671dd567b0e3f41 的 Entity、LivingEntity、
LocalPlayer、Mth、Direction 原始文本已保存并由 root 读取。
旧 MathHelper 查表初始化/索引一致。该镜像不是官方签名源码。

Catalog 末尾追加两项 vector3/YELLOW；复制原两PNG，双语各四个原名称/描述。
预计91行为/173、91entries/94choices，页25/25/25/19；不是完整Mod完成率。

仅12个实现/测试/资源路径（本批 baseline.json）和本批文档。
Root 唯一写者及 Gradle/Git执行者，子代理只读审查。
不改 build/deps/locks/verification/heap/fork/native hooks/共享 fixtures。
不开游戏、不下载JAR/ZIP/mappings、不push/merge，所有失败证据和 .mixin.out 保留。
