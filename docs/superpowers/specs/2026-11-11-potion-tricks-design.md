# Potion tricks 旧版整组移植设计

2026-11-11。沿用已批准路线A、完整Psi110目标、Angelica必需依赖。
上批已实际交付Look/AxialLook；当前基线23d2b871fbe86fe5c8af64629583de83d230b3b6。

一次移植全部13项：speed/haste/strength/jump_boost/water_breathing/
fire_resistance/invisibility/regeneration/resistance/night_vision/wither/slowness/weakness。
统一PotionSpellPieces行为+显式注册表；无需13份重复实现。
TRICK/Void，complexity1、projection1。target:Entity/YELLOW必填非常量；
power:Number/RED和time:Number/BLUE必填常量，均OFF。
water_breathing/fire_resistance/invisibility/night_vision完全省略power，内部用1。

metadata先基础stats，再读power（如有）、time，两项读完后统一正整数校验；
null/<=0/非精确int报带格坐标nonpositiveinteger。普通P按double
multiplySafe(time,power,power,5)转int；strength/regeneration/resistance按
multiplySafe(power,power,power,time,5)；wither在普通P后做int*4。
依次addPotency(20+P)、addCost(40+(int)multiplySafe(P*5))；
P*5、*4、+20/+40保留int环绕，multiplySafe仅在每个后续因子后检查
(int)value<0或==MAX_INT；无后续因子不检查。全局SpellMetadata不改。
直接窄化的字面边界：普通(1,200000000)→1000000020/705032744，
Wither(1,220000000)→105032724/525163560。

执行target读取→verifyEntity→Living检查→32格范围→power（如有）→time。
用doubleValue再int窄化：duration=max(1,(int)time)*20；
amplifier=max(0,(int)power-1)或0。保留int环绕、不额外加过滤。
调用原生EntityLivingBase.addPotionEffect(new PotionEffect(...))；
原生合并、属性修正及MP的S1D同步由旧版API承载，无新Psi消息。

新增小型ISpellImmune接口/静态检查：
先复现现代portal硬规则。Throwable恒允许（仍查提供者）；
FishHook/Dragon/Wither恒拒绝；其他要求ridingEntity==null、isEntityAlive，
Living再要求!isPlayerSleeping。不用旧isRiding或泛化IBossDisplayData。
硬拒绝后才读取IEEP key psi:spell_immune：实现ISpellImmune时用该对象，
否则回退实体自身接口。IEEP优先是明确旧平台策略，不是现代原生双通道规则；
不OR合并，显式false可覆盖接口fallback，不能覆盖portal硬拒绝。
未来SpellCircle采用自身接口。无通用provider注册框架、缓存或新mixin。
SpellCastContext增加verifyEntity和isInRadius(Entity)：
null目标先NULL_TARGET，免疫IMMUNE_TARGET；
范围null=false、caster/focal身份=true，其他为focal世界求值后原坐标平方距离<=1024。
沿用路线A旧坐标替代，不新增dimension/alive等范围过滤。

原13PNG、双语26个名称/描述；缺失共享参数/错误文本从原资源追加。
Catalog显式颜色/参数；预计104/173行为、104entries107choices、25/25/25/25/7页。
该数不是完整Mod完成率。

验证复用原nativeReader及CAD success场景，无新fixture/loader/hooks。
13项真实CAD表驱动施法→原始metadata→实际扣费→原生效果实例及S1D包。
免疫/范围/read-order只用原nativeReader局部代表；纯编译覆盖4种算术及常量错误。
仅必要定向方法，失败才补跑。不修改构建/依赖/锁/校验/内存/共享fixtures；
不开游戏、不下载二进制、不push/merge；root唯一写者/Gradle执行者。
