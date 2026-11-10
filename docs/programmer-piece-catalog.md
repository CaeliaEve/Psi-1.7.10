# Programmer 的30个真实行为来源表

2026-11-11；供已批准 Programmer 客户端目录使用，从已限定30项逐个核对本地行为与只读源类。
表中源类相对 E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi/common/spell/；保留原核对行号。
每行默认data写完整key；参数依表顺序写短键且值全部int 0（必填同样为0）；无参数不写params；只有constant_number写constantValue字符串0。空comment省略。
nameKey的descriptionKey为同一完整字符串再加.desc；两种语言中30项name与desc共120个键均已检查存在。图标30项均验证源文件与PNG签名；本地纹理尚未复制。

参数缩写N=Number，V=Vector3，A=Any；?表示canDisable=true，其余false；requiresConstant全部false。
R=D22A2A、G=3ED22A、B=2A55D2、C=2AD0D2、gray=767676、L1=A0A0A0、L2=A040FF。
所有箭头IN，唯cross_connector的to1、to2为NONE。分类与运行类型见表；结果显示类型键见表后映射。

| Stable ID | source nameKey | exact icon path | kind/runtime result | ordered params (default all 0) | source class:line |
| --- | --- | --- | --- | --- | --- |
| psi:constant_number | psi.spellpiece.constant_number | psi:textures/spell/constant_number.png | constant/Double | 无；constantValue="0" | constant/PieceConstantNumber:30 |
| psi:operator_sum | psi.spellpiece.operator_sum | psi:textures/spell/operator_sum.png | operator/Double | number1:N/G, number2:N/G, number3?:N/G | operator/number/PieceOperatorSum:29 |
| psi:trick_debug | psi.spellpiece.trick_debug | psi:textures/spell/trick_debug.png | trick/Void | target:A/B, number?:N/R | trick/PieceTrickDebug:32 |
| psi:connector | psi.spellpiece.connector | psi:textures/spell/connector.png | connector/Void | target:A/gray | other/PieceConnector:53 |
| psi:cross_connector | psi.spellpiece.cross_connector | psi:textures/spell/cross_connector.png | connector/Void | from1:A/L1, to1:A/L1, from2:A/L2, to2:A/L2 | other/PieceCrossConnector:32 |
| psi:operator_vector_construct | psi.spellpiece.operator_vector_construct | psi:textures/spell/operator_vector_construct.png | operator/Vector3 | x?:N/R, y?:N/G, z?:N/B | operator/vector/PieceOperatorVectorConstruct:30 |
| psi:operator_vector_sum | psi.spellpiece.operator_vector_sum | psi:textures/spell/operator_vector_sum.png | operator/Vector3 | vector1:V/G, vector2:V/G, vector3?:V/G | operator/vector/PieceOperatorVectorSum:30 |
| psi:operator_vector_subtract | psi.spellpiece.operator_vector_subtract | psi:textures/spell/operator_vector_subtract.png | operator/Vector3 | vector1:V/R, vector2:V/G, vector3?:V/G | operator/vector/PieceOperatorVectorSubtract:30 |
| psi:operator_vector_multiply | psi.spellpiece.operator_vector_multiply | psi:textures/spell/operator_vector_multiply.png | operator/Vector3 | vector1:V/R, number2:N/G | operator/vector/PieceOperatorVectorMultiply:30 |
| psi:operator_vector_divide | psi.spellpiece.operator_vector_divide | psi:textures/spell/operator_vector_divide.png | operator/Vector3 | vector1:V/R, number2:N/G | operator/vector/PieceOperatorVectorDivide:30 |
| psi:operator_vector_cross_product | psi.spellpiece.operator_vector_cross_product | psi:textures/spell/operator_vector_cross_product.png | operator/Vector3 | vector1:V/R, vector2:V/G | operator/vector/PieceOperatorVectorCrossProduct:29 |
| psi:operator_vector_normalize | psi.spellpiece.operator_vector_normalize | psi:textures/spell/operator_vector_normalize.png | operator/Vector3 | target:V/B | operator/vector/PieceOperatorVectorNormalize:28 |
| psi:operator_vector_negate | psi.spellpiece.operator_vector_negate | psi:textures/spell/operator_vector_negate.png | operator/Vector3 | target:V/B | operator/vector/PieceOperatorVectorNegate:28 |
| psi:operator_vector_magnitude | psi.spellpiece.operator_vector_magnitude | psi:textures/spell/operator_vector_magnitude.png | operator/Double | target:V/B | operator/vector/PieceOperatorVectorMagnitude:28 |
| psi:operator_vector_extract_x | psi.spellpiece.operator_vector_extract_x | psi:textures/spell/operator_vector_extract_x.png | operator/Double | target:V/B | operator/vector/PieceOperatorVectorExtractX:28 |
| psi:operator_vector_extract_y | psi.spellpiece.operator_vector_extract_y | psi:textures/spell/operator_vector_extract_y.png | operator/Double | target:V/B | operator/vector/PieceOperatorVectorExtractY:28 |
| psi:operator_vector_extract_z | psi.spellpiece.operator_vector_extract_z | psi:textures/spell/operator_vector_extract_z.png | operator/Double | target:V/B | operator/vector/PieceOperatorVectorExtractZ:28 |
| psi:operator_vector_project | psi.spellpiece.operator_vector_project | psi:textures/spell/operator_vector_project.png | operator/Vector3 | vector1:V/R, vector2:V/G | operator/vector/PieceOperatorVectorProject:29 |
| psi:operator_vector_dot_product | psi.spellpiece.operator_vector_dot_product | psi:textures/spell/operator_vector_dot_product.png | operator/Double | vector1:V/R, vector2:V/G | operator/vector/PieceOperatorVectorDotProduct:29 |
| psi:operator_vector_rotate | psi.spellpiece.operator_vector_rotate | psi:textures/spell/operator_vector_rotate.png | operator/Vector3 | vector:V/R, axis:V/C, angle:N/G | operator/vector/PieceOperatorVectorRotate:31 |
| psi:operator_vector_absolute | psi.spellpiece.operator_vector_absolute | psi:textures/spell/operator_vector_absolute.png | operator/Vector3 | vector:V/R | operator/vector/PieceOperatorVectorAbsolute:25 |
| psi:operator_vector_extract_sign | psi.spellpiece.operator_vector_extract_sign | psi:textures/spell/operator_vector_extract_sign.png | operator/Vector3 | target:V/B | operator/vector/PieceOperatorVectorSignum:28 |
| psi:operator_planar_normal_vector | psi.spellpiece.operator_planar_normal_vector | psi:textures/spell/operator_planar_normal_vector.png | operator/Vector3 | vector1:V/B | operator/vector/PieceOperatorPlanarNormalVector:28 |
| psi:selector_caster | psi.spellpiece.selector_caster | psi:textures/spell/selector_caster.png | selector/Player→本地EntityPlayer | 无 | selector/PieceSelectorCaster:19,24 |
| psi:selector_focal_point | psi.spellpiece.selector_focal_point | psi:textures/spell/selector_focal_point.png | selector/Entity | 无 | selector/PieceSelectorFocalPoint:18,24 |
| psi:selector_loopcast_index | psi.spellpiece.selector_loopcast_index | psi:textures/spell/selector_loopcast_index.png | selector/Double | 无 | selector/PieceSelectorLoopcastIndex:16,22 |
| psi:selector_sneak_status | psi.spellpiece.selector_sneak_status | psi:textures/spell/selector_sneak_status.png | selector/Double | 无 | selector/PieceSelectorSneakStatus:16,22 |
| psi:selector_time | psi.spellpiece.selector_time | psi:textures/spell/selector_time.png | selector/Double | 无 | selector/PieceSelectorTime:21,27 |
| psi:selector_caster_energy | psi.spellpiece.selector_caster_energy | psi:textures/spell/selector_caster_energy.png | selector/Double | 无 | selector/entity/PieceSelectorCasterEnergy:18,30 |
| psi:selector_caster_battery | psi.spellpiece.selector_caster_battery | psi:textures/spell/selector_caster_battery.png | selector/Double | 无 | selector/entity/PieceSelectorCasterBattery:21,36 |

结果显示键：Double→psi.datatype.double；Vector3→psi.datatype.vector3；trick/Void→psi.datatype.void；connector/Void→psi.datatype.any；selector_caster→psi.datatype.player（本地执行EntityPlayer）；selector_focal_point→psi.datatype.entity。参数类型键N/V/A分别psi.datatype.number/vector3/any。

四个connector预设（同一个psi:connector，既有name/desc/icon/type）：TOP _target=1、BOTTOM=2、LEFT=3、RIGHT=4；条目默认_target=0。Preset列表不新增稳定ID，不改变30行为计数。

图标路径使用PNG resource location；不要换成源atlas sprite的psi:spell/<suffix>。本目录不做TextureManager或图集访问。
