package vazkii.psi.client.programmer;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.base.BasicSpellPieces;

class ProgrammerPieceCatalogTest {

    @Test
    void eidosChangelogDisplaysItsVectorEvaluationType() {
        ProgrammerPieceCatalog.Entry entry = ProgrammerPieceCatalog.create().byId("psi:selector_eidos_changelog");
        assertEquals(Vector3.class, entry.evaluationType());
        assertEquals("psi.datatype.vector3", entry.evaluationTypeKey());
    }

    @Test
    void nearbySelectorsExposeSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertNotNull(catalog.byId("psi:selector_nearby_items"));
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] rows = {
            { "items", "7b4611a4fdd0c1e2c44da9e09d25e222f4cdecf6319dc006fe3cfca9d2170716", "Selector: Nearby Items",
                "选择符:附近物品", "Selects items near the given position", "获取指定位置附近的物品" },
            { "living", "cda5048843c1c41d3693c6206c6b65f7a1fc3265d6b192c244aaa119ce95050e", "Selector: Nearby Living",
                "选择符:附近生物", "Selects living beings near the given position", "获取指定位置附近的生物" },
            { "players", "9519b095249683ce8878e60effb62fca3efa56fa6b9f010d7129696527171993", "Selector: Nearby Players",
                "选择符:附近玩家", "Selects players near a given position", "获取指定位置附近的玩家" },
            { "falling_blocks", "6c54b93268711062471b6adc8aaa78c9db58afe14450f8dfdfb0c5d8691405b0",
                "Selector: Nearby Falling Blocks", "选择符:附近下落方块", "Selects falling blocks near a given position",
                "获取指定位置附近的下落中的方块" },
            { "animals", "78629c755531e23fe6bfce7b8b54088a7275cbfa86d93eaefcd2ae3dd6ef296d", "Selector: Nearby Animals",
                "选择符:附近动物", "Selects animals near the given position", "获取指定位置附近的动物" },
            { "enemies", "1d3541c76d7dde8612f0230ca7859c8627ba590c3f3089cd7f90c3b7742b7ff0", "Selector: Nearby Enemies",
                "选择符:附近敌对生物", "Selects enemies near the given position", "获取指定位置附近的敌对生物" },
            { "vehicles", "5984bbe065cc54cf8d388d4f999632a8acbc7574d652a04f6f68c02fae6e1cd5",
                "Selector: Nearby Rideables", "选择符:附近可骑乘实体", "Selects rideable entities near a given position",
                "获取指定位置附近可骑乘的实体" } };
        String[] names = { "position", "radius" };
        Class<?>[] types = { Vector3.class, Number.class };
        int[] colors = { 0x2A55D2, 0x3ED22A };
        for (String[] row : rows) {
            String suffix = "selector_nearby_" + row[0];
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + suffix);
            assertNotNull(entry);
            assertEquals("psi:" + suffix, entry.id());
            assertEquals(PieceBehavior.Kind.SELECTOR, entry.kind());
            assertEquals(EntityListWrapper.class, entry.evaluationType());
            assertEquals("psi.datatype.entity_list_wrapper", entry.evaluationTypeKey());
            String name = "psi.spellpiece." + suffix;
            assertEquals(name, entry.nameKey());
            assertEquals(name + ".desc", entry.descriptionKey());
            assertFalse(entry.numberInput());
            PieceDocument fresh = entry.newPiece();
            List<ProgrammerPieceCatalog.Parameter> parameters = entry.parameters();
            assertEquals(2, parameters.size());
            for (int index = 0; index < names.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = parameters.get(index);
                SpellParameter semantics = parameter.semantics();
                assertEquals("psi.spellparam." + names[index], semantics.name());
                assertEquals(types[index], semantics.requiredType());
                assertTrue(semantics.canDisable());
                assertEquals(index == 1, semantics.requiresConstant());
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
                assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
            }
            assertEquals("psi:textures/spell/" + suffix + ".png", entry.iconPath());
            assertIconHash(row[1], "/assets/psi/textures/spell/" + suffix + ".png", entry.iconPath());
            assertEquals(row[2], english.getProperty(name));
            assertEquals(row[3], chinese.getProperty(name));
            assertEquals(row[4], english.getProperty(name + ".desc"));
            assertEquals(row[5], chinese.getProperty(name + ".desc"));
        }
        String[][] text = { { "psi.spellparam.radius", "Radius", "半径" }, { "psi.spellerror.outsideradius",
            "ERROR: Spell target is outside maximum 32 block radius.", "错误:术式的目标超出了32格半径限制。" } };
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]));
            assertEquals(row[2], chinese.getProperty(row[0]));
        }
    }

    @Test
    void potionTricksExposeSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] rows = {
            { "trick_speed", "af75d77e8741af5fab64172bce75440ad9dc28e584df319783ee660f8ba1b2ca", "Trick: Speed",
                "启动式:速度", "Applies a Speed effect", "赋予速度效果" },
            { "trick_haste", "467650997e6f87868133ef3d16b7aac14b76e7cf645684e0df09bf85003055f1", "Trick: Haste",
                "启动式:急迫", "Applies a Haste effect", "赋予急迫效果" },
            { "trick_strength", "1fe6152179af4eaad1f7db4b12252947d9b954036e8f05086bfac95d38008a0b", "Trick: Strength",
                "启动式:力量", "Applies a Strength effect", "赋予力量效果" },
            { "trick_jump_boost", "9a914ca33562917f75848683dcbe4aa4b022e3c0d1aed3d658d54027e99ed8a8",
                "Trick: Jump Boost", "启动式:跳跃提升", "Applies a Jump Boost effect", "赋予跳跃提升效果" },
            { "trick_water_breathing", "e0efeb55a3c5bafdc45f07415c2d205683c761d5eacd2f97d105bd463e6645f9",
                "Trick: Water Breathing", "启动式:水肺", "Applies a Water Breathing effect", "赋予水下呼吸效果" },
            { "trick_fire_resistance", "120c2f559c19ed152ae54859c1ad356e3a1908478cb15cfcb70c2b8392d4812f",
                "Trick: Fire Resistance", "启动式:抗火", "Applies a Fire Resistance effect", "赋予抗火效果" },
            { "trick_invisibility", "df42b1d5e03de6036b575a586541fd92dd836c81cae6b80a3c9bd09b820450dd",
                "Trick: Invisibility", "启动式:隐形", "Applies an Invisibility effect", "赋予隐身效果" },
            { "trick_regeneration", "930d796c60aed45b6a05eb9be7011ca29a8ab3dfe2ae52e36d50756a9e707fcc",
                "Trick: Regeneration", "启动式:再生", "Applies a Regeneration effect", "赋予再生效果" },
            { "trick_resistance", "17bf866b5fe71bd05917a83bf3d1c38bc7589682a8a67ed91ae0e2faa128d66c",
                "Trick: Resistance", "启动式:抗性", "Applies a Resistance effect", "赋予抗性效果" },
            { "trick_night_vision", "237fd5c943f8c651ad1c7b86ac25b0e40bebea4cdec42d03537f5ba08bfb6b69",
                "Trick: Night Vision", "启动式:夜视", "Applies a Night Vision effect", "赋予夜视效果" },
            { "trick_wither", "6f1d0274258959c17b7681c5791c5f1a65ca815b0f49df023c4ee2d00342ddb0", "Trick: Wither",
                "启动式:凋零", "Applies a Wither effect", "赋予凋零效果" },
            { "trick_slowness", "ba02328a48a649bab7def5bac3a5ac1d4dc3d7dd579df0772a7ab43c43507467", "Trick: Slowness",
                "启动式:缓慢", "Applies a Slowness effect", "赋予缓慢效果" },
            { "trick_weakness", "8697e0826fb5d3538b3b9b3256f6e3301c575ac861f71fd1277f15c6bbf192e4", "Trick: Weakness",
                "启动式:虚弱", "Applies a Weakness effect", "赋予虚弱效果" } };
        for (String[] row : rows) {
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
            assertNotNull(entry, row[0]);
            assertEquals(PieceBehavior.Kind.TRICK, entry.kind());
            assertEquals(Void.class, entry.evaluationType());
            assertEquals("psi.datatype.void", entry.evaluationTypeKey());
            boolean power = !Arrays
                .asList("trick_water_breathing", "trick_fire_resistance", "trick_invisibility", "trick_night_vision")
                .contains(row[0]);
            assertEquals(
                power ? 3 : 2,
                entry.parameters()
                    .size());
            int[] colors = power ? new int[] { 0xD2CC2A, 0xD22A2A, 0x2A55D2 } : new int[] { 0xD2CC2A, 0x2A55D2 };
            for (int i = 0; i < colors.length; i++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(i);
                assertEquals(colors[i], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
                assertEquals(
                    SpellParameter.Side.OFF,
                    parameter.semantics()
                        .side(entry.newPiece()));
            }
            assertEquals("psi:textures/spell/" + row[0] + ".png", entry.iconPath());
            assertIconHash(row[1], "/assets/psi/textures/spell/" + row[0] + ".png", entry.iconPath());
            assertEquals(row[2], english.getProperty(entry.nameKey()));
            assertEquals(row[3], chinese.getProperty(entry.nameKey()));
            assertEquals(row[4], english.getProperty(entry.descriptionKey()));
            assertEquals(row[5], chinese.getProperty(entry.descriptionKey()));
        }
    }

    @Test
    void entityLookOperatorsExposeSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] rows = {
            { "look", "58b842a2aa46efcceb5517e733076ca3be513d092f226fed39586c002f2e68eb", "Operator: Entity Look",
                "运算符:实体视线", "Gets an Entity's look vector", "获取一个实体的视线矢量" },
            { "axial_look", "a36096c004fde8674b45100998bd10c9ed523cd65c1bd13112b4b02c16e42a8e",
                "Operator: Entity Axial Look", "运算符:实体轴向视线", "Gets an Entity's look vector, aligned to an axis",
                "获取一个实体的视线矢量，与某一轴对齐" } };
        for (String[] row : rows) {
            String suffix = "operator_entity_" + row[0];
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + suffix);
            assertNotNull(entry, suffix);
            assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
            assertEquals(Vector3.class, entry.evaluationType());
            assertEquals("psi.datatype.vector3", entry.evaluationTypeKey());
            assertEquals(
                1,
                entry.parameters()
                    .size());
            ProgrammerPieceCatalog.Parameter target = entry.parameters()
                .get(0);
            assertEquals(
                "psi.spellparam.target",
                target.semantics()
                    .name());
            assertEquals(
                Entity.class,
                target.semantics()
                    .requiredType());
            assertFalse(
                target.semantics()
                    .canDisable());
            assertFalse(
                target.semantics()
                    .requiresConstant());
            assertEquals(
                SpellParameter.Side.OFF,
                target.semantics()
                    .side(entry.newPiece()));
            assertEquals(0xD2CC2A, target.color());
            assertEquals(ProgrammerPieceCatalog.Arrow.IN, target.arrow());
            assertEquals("psi:textures/spell/" + suffix + ".png", entry.iconPath());
            assertIconHash(row[1], "/assets/psi/textures/spell/" + suffix + ".png", entry.iconPath());
            assertEquals(row[2], english.getProperty(entry.nameKey()));
            assertEquals(row[3], chinese.getProperty(entry.nameKey()));
            assertEquals(row[4], english.getProperty(entry.descriptionKey()));
            assertEquals(row[5], chinese.getProperty(entry.descriptionKey()));
        }
    }

    @Test
    void closestLineExposesSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog.Entry entry = ProgrammerPieceCatalog.create()
            .byId("psi:operator_closest_to_line");
        assertNotNull(entry);
        assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
        assertEquals(Entity.class, entry.evaluationType());
        assertEquals("psi.datatype.entity", entry.evaluationTypeKey());
        PieceDocument fresh = entry.newPiece();
        String[] names = { "ray_start", "ray_end", "list" };
        Class<?>[] types = { Vector3.class, Vector3.class, EntityListWrapper.class };
        int[] colors = { 0xD22A2A, 0x2A55D2, 0x3ED22A };
        assertEquals(
            3,
            entry.parameters()
                .size());
        for (int i = 0; i < names.length; i++) {
            ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                .get(i);
            assertEquals(
                "psi.spellparam." + names[i],
                parameter.semantics()
                    .name());
            assertEquals(
                types[i],
                parameter.semantics()
                    .requiredType());
            assertEquals(colors[i], parameter.color());
            assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            assertEquals(
                SpellParameter.Side.OFF,
                parameter.semantics()
                    .side(fresh));
        }
        assertIconHash(
            "28d9efcbf86fe8e1b3d43b5f234e49dc4c872d3536c33a0158e1a135eafebe48",
            "/assets/psi/textures/spell/operator_closest_to_line.png",
            entry.iconPath());
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] text = { { entry.nameKey(), "Operator: Closest To Line", "运算符:离线最近" },
            { entry.descriptionKey(), "Select the closest entity to the line segment", "获取离指定线段最近的实体" },
            { "psi.spellparam.ray_start", "Ray Start", "射线起点" }, { "psi.spellparam.ray_end", "Ray End", "射线终点" },
            { "psi.spellerror.nullvector", "ERROR: Spell Operation Vector is non existent or null.",
                "错误:术式运算矢量不存在或无效." } };
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]));
            assertEquals(row[2], chinese.getProperty(row[0]));
        }
    }

    @Test
    void closestPointExposesSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog.Entry entry = ProgrammerPieceCatalog.create()
            .byId("psi:operator_closest_to_point");
        assertNotNull(entry);
        assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
        assertEquals(Entity.class, entry.evaluationType());
        assertEquals("psi.datatype.entity", entry.evaluationTypeKey());
        String name = "psi.spellpiece.operator_closest_to_point";
        assertEquals(name, entry.nameKey());
        assertEquals(name + ".desc", entry.descriptionKey());
        PieceDocument fresh = entry.newPiece();
        assertFalse(entry.numberInput());
        List<ProgrammerPieceCatalog.Parameter> parameters = entry.parameters();
        assertEquals(2, parameters.size());
        String[] names = { "position", "target" };
        Class<?>[] types = { Vector3.class, EntityListWrapper.class };
        int[] colors = { 0x2A55D2, 0xD2CC2A };
        for (int index = 0; index < names.length; index++) {
            ProgrammerPieceCatalog.Parameter parameter = parameters.get(index);
            SpellParameter semantics = parameter.semantics();
            assertEquals("psi.spellparam." + names[index], semantics.name());
            assertEquals(types[index], semantics.requiredType());
            assertFalse(semantics.canDisable());
            assertFalse(semantics.requiresConstant());
            assertEquals(colors[index], parameter.color());
            assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
        }
        assertEquals("psi:textures/spell/operator_closest_to_point.png", entry.iconPath());
        assertIconHash(
            "930677b0d992a2b239d1489958e77c862f9bd5f1976d2709ad86c4bc965216b5",
            "/assets/psi/textures/spell/operator_closest_to_point.png",
            entry.iconPath());
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] text = { { name, "Operator: Closest to Point", "运算符:离点最近" },
            { name + ".desc", "Gets the closest entity in a list to a point", "从列表中获取距离某一点最近的实体" },
            { "psi.spellparam.position", "Position", "位置" } };
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]));
            assertEquals(row[2], chinese.getProperty(row[0]));
        }
    }

    @Test
    void entityMotionExposesSourceResourcesAndTypes() throws Exception {
        ProgrammerPieceCatalog.Entry entry = ProgrammerPieceCatalog.create()
            .byId("psi:operator_entity_motion");
        assertNotNull(entry);
        assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
        assertEquals(Vector3.class, entry.evaluationType());
        assertEquals("psi.datatype.vector3", entry.evaluationTypeKey());
        String name = "psi.spellpiece.operator_entity_motion";
        assertEquals(name, entry.nameKey());
        assertEquals(name + ".desc", entry.descriptionKey());
        PieceDocument fresh = entry.newPiece();
        NBTTagCompound data = fresh.data();
        assertEquals("psi:operator_entity_motion", data.getString("key"));
        assertFalse(entry.numberInput());
        assertFalse(data.hasKey("constantValue"));
        List<ProgrammerPieceCatalog.Parameter> parameters = entry.parameters();
        assertEquals(1, parameters.size());
        ProgrammerPieceCatalog.Parameter parameter = parameters.get(0);
        SpellParameter semantics = parameter.semantics();
        assertEquals("psi.spellparam.target", semantics.name());
        assertEquals(Entity.class, semantics.requiredType());
        assertFalse(semantics.canDisable());
        assertFalse(semantics.requiresConstant());
        assertEquals(0xD2CC2A, parameter.color());
        assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
        assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
        assertEquals("psi:textures/spell/operator_entity_motion.png", entry.iconPath());
        assertIconHash(
            "0f170c00fc0621d3a503d537fef7676879e9741db44c5088c135212dfc671b63",
            "/assets/psi/textures/spell/operator_entity_motion.png",
            entry.iconPath());
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        assertEquals("Operator: Entity Motion", english.getProperty(name));
        assertEquals("Gets an Entity's motion vector", english.getProperty(name + ".desc"));
        assertEquals("运算符:实体运动", chinese.getProperty(name));
        assertEquals("获取一个实体的运动矢量", chinese.getProperty(name + ".desc"));
    }

    @Test
    void vectorPiecewiseMinMaxExposeSourceResourcesAndTypes() throws Exception {
        assertNotNull(
            ProgrammerPieceCatalog.create()
                .byId("psi:operator_vector_piecewise_minimum"));
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        String[][] rows = {
            { "operator_vector_piecewise_minimum", "6781964bad81079c3717342eff8896be935125cc98b9987776a066d7ca700c94",
                "Operator: Vector Piecewise Minimum", "运算符:矢量分段最小值",
                "Constructs a vector from the smallest of each component of the inputs", "通过输入矢量各个对应参数的最小值构建矢量" },
            { "operator_vector_piecewise_maximum", "0b1c1c7ed69fc6bf2abc63baf608d6e703222780da5d60674df39bf0330e409c",
                "Operator: Vector Piecewise Maximum", "运算符:矢量分段最大值",
                "Constructs a vector from the biggest of each component of the inputs", "通过输入矢量各个对应参数的最大值构建矢量" } };
        for (String[] row : rows) {
            String suffix = row[0];
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + suffix);
            assertNotNull(entry);
            assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
            assertEquals(Vector3.class, entry.evaluationType());
            assertEquals("psi.datatype.vector3", entry.evaluationTypeKey());
            assertEquals("psi.spellpiece." + suffix, entry.nameKey());
            assertEquals("psi.spellpiece." + suffix + ".desc", entry.descriptionKey());
            PieceDocument fresh = entry.newPiece();
            assertEquals(
                entry.id(),
                fresh.data()
                    .getString("key"));
            assertFalse(entry.numberInput());
            assertFalse(
                fresh.data()
                    .hasKey("constantValue"));
            assertEquals(
                2,
                entry.parameters()
                    .size());
            for (int index = 0; index < 2; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                SpellParameter semantics = parameter.semantics();
                assertEquals("psi.spellparam.vector" + (index + 1), semantics.name());
                assertEquals(Vector3.class, semantics.requiredType());
                assertFalse(semantics.canDisable());
                assertFalse(semantics.requiresConstant());
                assertEquals(0x3ED22A, parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
                assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
            }
            assertIconHash(row[1], "/assets/psi/textures/spell/" + suffix + ".png", entry.iconPath());
            assertEquals(row[2], english.getProperty(entry.nameKey()));
            assertEquals(row[3], chinese.getProperty(entry.nameKey()));
            assertEquals(row[4], english.getProperty(entry.descriptionKey()));
            assertEquals(row[5], chinese.getProperty(entry.descriptionKey()));
        }
    }

    @Test
    void listSelectionPiecesExposeSourceResourcesAndTypes() throws Exception {
        assertNotNull(
            ProgrammerPieceCatalog.create()
                .byId("psi:operator_random_entity"));
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        Class<?> wrapper = EntityListWrapper.class;
        Object[][] rows = {
            { "operator_random_entity", Entity.class, "entity", new int[] { 0xD2CC2A },
                "35081c50ac074185c297ede08dda87beb9b33d665f7ee346a8ebf34784edc331" },
            { "operator_list_remove", wrapper, "entity_list_wrapper", new int[] { 0x2A55D2, 0xD2CC2A },
                "aab29ad4e57bc7b2aeb99de17956b5a67cb523ecb34cbed864dff59c45073491" } };
        for (Object[] row : rows) {
            String suffix = (String) row[0];
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + suffix);
            assertNotNull(entry);
            assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
            assertEquals(row[1], entry.evaluationType());
            assertEquals("psi.datatype." + row[2], entry.evaluationTypeKey());
            assertEquals("psi.spellpiece." + suffix, entry.nameKey());
            assertEquals("psi.spellpiece." + suffix + ".desc", entry.descriptionKey());
            PieceDocument fresh = entry.newPiece();
            NBTTagCompound data = fresh.data();
            assertEquals(entry.id(), data.getString("key"));
            assertFalse(entry.numberInput());
            assertFalse(data.hasKey("constantValue"));
            List<ProgrammerPieceCatalog.Parameter> parameters = entry.parameters();
            int[] colors = (int[]) row[3];
            assertEquals(colors.length, parameters.size());
            boolean random = suffix.equals("operator_random_entity");
            for (int index = 0; index < parameters.size(); index++) {
                ProgrammerPieceCatalog.Parameter parameter = parameters.get(index);
                SpellParameter semantics = parameter.semantics();
                assertEquals("psi.spellparam." + (index == 0 ? "target" : "list"), semantics.name());
                assertEquals(random || index == 1 ? wrapper : Entity.class, semantics.requiredType());
                assertFalse(semantics.canDisable());
                assertFalse(semantics.requiresConstant());
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
                assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
            }
            assertIconHash((String) row[4], "/assets/psi/textures/spell/" + suffix + ".png", entry.iconPath());
        }
        String[][] text = { { "operator_random_entity", "Operator: Random Entity", "运算符:随机实体" },
            { "operator_random_entity.desc", "Gets a random entity from a list", "从列表中随机获取一个实体" },
            { "operator_list_remove", "Operator: Remove From List", "运算符:移出列表" },
            { "operator_list_remove.desc", "Removes target entity from a list", "将指定实体移出列表" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty("psi.spellpiece." + row[0]));
            assertEquals(row[2], chinese.getProperty("psi.spellpiece." + row[0]));
        }
    }

    @Test
    void listPiecesExposeSourceResourcesAndWrapperTypes() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        Class<?> wrapper = EntityListWrapper.class;
        Object[][] rows = {
            { "add", wrapper, "entity_list_wrapper", "target,list", new int[] { 0x2A55D2, 0xD2CC2A },
                "fe6c17480b42f4b48b28f9879207c99efc4c3ded4b945df4b5fd06dffc815162" },
            { "union", wrapper, "entity_list_wrapper", "list1,list2", new int[] { 0x2A55D2, 0xD22A2A },
                "bac3c861e70a2b76183591cecc656b9b181c71343f983ad1b498c3e1406669ac" },
            { "intersection", wrapper, "entity_list_wrapper", "list1,list2", new int[] { 0x2A55D2, 0xD22A2A },
                "5569ea8ae90d447a97408d771a0ef0f4efd52f44d6f073248d129604cc49b8c1" },
            { "exclusion", wrapper, "entity_list_wrapper", "list1,list2", new int[] { 0x2A55D2, 0xD22A2A },
                "1db54ad746d551c930070f0ab441b8e7f37dbfdb8317f7b09be634f1eccbf12e" },
            { "size", Double.class, "double", "list", new int[] { 0xD22A2A },
                "91041a21c6a6ca37882908da09afddfb3950acd83e2216c0cacf3d83b156658e" },
            { "index", Entity.class, "entity", "list,number", new int[] { 0x2AD0D2, 0x752AD2 },
                "00c9759ad2feeeb5f7b4d79cee8f7fb809cac2808b26a3975c5e31909e840cde" } };
        for (Object[] row : rows) {
            String suffix = "operator_list_" + row[0];
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + suffix);
            assertNotNull(entry);
            assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
            assertEquals(row[1], entry.evaluationType());
            assertEquals("psi.datatype." + row[2], entry.evaluationTypeKey());
            assertEquals("psi.spellpiece." + suffix, entry.nameKey());
            assertEquals("psi.spellpiece." + suffix + ".desc", entry.descriptionKey());
            PieceDocument fresh = entry.newPiece();
            NBTTagCompound data = fresh.data();
            assertFalse(entry.numberInput());
            assertFalse(data.hasKey("constantValue"));
            String[] names = ((String) row[3]).split(",");
            int[] colors = (int[]) row[4];
            List<ProgrammerPieceCatalog.Parameter> parameters = entry.parameters();
            assertEquals(names.length, parameters.size());
            for (int index = 0; index < names.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = parameters.get(index);
                SpellParameter semantics = parameter.semantics();
                Class<?> required = names[index].equals("target") ? Entity.class
                    : names[index].equals("number") ? Number.class : wrapper;
                assertEquals("psi.spellparam." + names[index], semantics.name());
                assertEquals(required, semantics.requiredType());
                assertEquals(row[0].equals("add") && index == 1, semantics.canDisable());
                assertFalse(semantics.requiresConstant());
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
                assertEquals(SpellParameter.Side.OFF, semantics.side(fresh));
            }
            assertIconHash((String) row[5], "/assets/psi/textures/spell/" + suffix + ".png", entry.iconPath());
        }
        String[][] text = { { "spellpiece.operator_list_add", "Operator: Add To List", "运算符:加入列表" },
            { "spellpiece.operator_list_add.desc", "Adds target entity to a list", "将指定实体加入列表" },
            { "spellpiece.operator_list_union", "Operator: List Concatenation", "运算符:合并列表" },
            { "spellpiece.operator_list_union.desc", "Makes a list with all items from either list", "将两个列表合并为一个" },
            { "spellpiece.operator_list_intersection", "Operator: List Intersection", "运算符:列表求交" },
            { "spellpiece.operator_list_intersection.desc", "Makes a list with all items that are in both lists",
                "求两个列表的交集" },
            { "spellpiece.operator_list_exclusion", "Operator: List Exclusion", "运算符:列表求差" },
            { "spellpiece.operator_list_exclusion.desc",
                "Makes a list with all items that are in the first list but not the second",
                "返回从第一个列表中除去第二个列表中的元素的结果" },
            { "spellpiece.operator_list_size", "Operator: List Size", "运算符:列表大小" },
            { "spellpiece.operator_list_size.desc", "Gets the number of entities in a list", "获取列表中元素的数量" },
            { "spellpiece.operator_list_index", "Selector: Indexed Element", "选择符:元素索引" },
            { "spellpiece.operator_list_index.desc", "Selects an entity from an entity list with a given index",
                "从实体列表中获取指定索引的实体" },
            { "spellparam.list", "List", "列表" }, { "spellparam.list1", "List A", "列表A" },
            { "spellparam.list2", "List B", "列表B" }, { "datatype.entity_list_wrapper", "Entity List", "实体列表" },
            { "spellerror.out_of_bounds", "ERROR: The provided index is not within the range of the list",
                "错误：提供的索引不在列表范围内" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty("psi." + row[0]));
            assertEquals(row[2], chinese.getProperty("psi." + row[0]));
        }
    }

    @Test
    void entityReadersExposeActualBehaviorAndSourceResources() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertNotNull(catalog.byId("psi:operator_entity_position"));
        assertNotNull(catalog.byId("psi:operator_entity_height"));
        assertNotNull(catalog.byId("psi:operator_entity_health"));
        Object[][] rows = {
            { "operator_entity_position", Vector3.class, "vector3",
                "57ae8adba5dd01b99e408c07465a738f5647369dfd20d9142b52cd5fa00746ba" },
            { "operator_entity_height", Double.class, "double",
                "6198eba06aab532eb336c612a66f50b57d2ae03f50acff3d49f304ffe4693826" },
            { "operator_entity_health", Double.class, "double",
                "9594dd47718b0081f37d84a48f510d7183d9ed75684c440cf1eaebd73d655596" } };
        for (Object[] row : rows) {
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
            assertEquals(PieceBehavior.Kind.OPERATOR, entry.kind());
            assertEquals(row[1], entry.evaluationType());
            assertEquals("psi.datatype." + row[2], entry.evaluationTypeKey());
            assertEquals(
                1,
                entry.parameters()
                    .size());
            ProgrammerPieceCatalog.Parameter target = entry.parameters()
                .get(0);
            assertEquals(
                "psi.spellparam.target",
                target.semantics()
                    .name());
            assertEquals(
                Entity.class,
                target.semantics()
                    .requiredType());
            assertFalse(
                target.semantics()
                    .canDisable());
            assertFalse(
                target.semantics()
                    .requiresConstant());
            assertEquals(0xD2CC2A, target.color());
            assertEquals(ProgrammerPieceCatalog.Arrow.IN, target.arrow());
            assertEquals(
                SpellParameter.Side.OFF,
                target.semantics()
                    .side(entry.newPiece()));
            assertFalse(entry.numberInput());
            assertFalse(
                entry.newPiece()
                    .data()
                    .hasKey("constantValue"));
            assertIconHash((String) row[3], "/assets/psi/textures/spell/" + row[0] + ".png", entry.iconPath());
            ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
            SpellDocument graph = new SpellDocument("entity catalog", new UUID(0, 97));
            graph.put(0, 1, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
            graph.put(1, 1, entry.withParameter(entry.newPiece(), 0, SpellParameter.Side.RIGHT));
            graph.put(
                2,
                1,
                catalog.byId("psi:selector_focal_point")
                    .newPiece());
            assertDoesNotThrow(
                () -> new SpellCompiler(BasicSpellPieces.registry())
                    .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(graph))));
        }
        String[][] text = { { "psi.spellpiece.operator_entity_position", "Operator: Entity Position", "运算符:实体位置" },
            { "psi.spellpiece.operator_entity_position.desc", "Gets an Entity's position", "获取一个实体的位置" },
            { "psi.spellpiece.operator_entity_height", "Operator: Entity Height", "运算符:实体高度" },
            { "psi.spellpiece.operator_entity_height.desc", "Gets an entity's height", "获取指定实体的高度" },
            { "psi.spellpiece.operator_entity_health", "Operator: Entity Health", "运算符:实体生命值" },
            { "psi.spellpiece.operator_entity_health.desc", "Gets an entity's current health percentage",
                "获取指定实体当前生命值百分比" },
            { "psi.spellerror.nulltarget", "ERROR: Spell Entity target is non existent.", "错误:术式目标实体不存在." } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
    }

    @Test
    void memoryPiecesExposeActualBehaviorAndSourceResources() throws Exception {
        assertNotNull(
            ProgrammerPieceCatalog.create()
                .byId("psi:selector_saved_vector"));
        assertNotNull(
            ProgrammerPieceCatalog.create()
                .byId("psi:trick_save_vector"));
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        for (boolean writer : new boolean[] { false, true }) {
            String id = writer ? "trick_save_vector" : "selector_saved_vector";
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + id);
            assertEquals(writer ? PieceBehavior.Kind.TRICK : PieceBehavior.Kind.SELECTOR, entry.kind());
            assertEquals(writer ? Void.class : Vector3.class, entry.evaluationType());
            assertEquals(writer ? "psi.datatype.void" : "psi.datatype.vector3", entry.evaluationTypeKey());
            assertFalse(entry.numberInput());
            assertFalse(
                entry.newPiece()
                    .data()
                    .hasKey("constantValue"));
            assertEquals(
                writer ? 2 : 1,
                entry.parameters()
                    .size());
            for (int index = 0; index < entry.parameters()
                .size(); index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    index == 0 ? "psi.spellparam.number" : "psi.spellparam.target",
                    parameter.semantics()
                        .name());
                assertEquals(
                    index == 0 ? Number.class : Vector3.class,
                    parameter.semantics()
                        .requiredType());
                assertFalse(
                    parameter.semantics()
                        .canDisable());
                assertEquals(
                    index == 0,
                    parameter.semantics()
                        .requiresConstant());
                assertEquals(
                    SpellParameter.Side.OFF,
                    parameter.semantics()
                        .side(entry.newPiece()));
                assertEquals(index == 0 ? 0x2A55D2 : 0xD22A2A, parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            }
            assertIconHash(
                writer ? "5d7e7905cf03e0ad6f4b59ec0efb387b1a920dc1149fd19279d4d0e5613b2ff6"
                    : "f5c9aa82dc226265d46d8d25f240282d9b8bb28e16097ffaea5419d898b85e88",
                "/assets/psi/textures/spell/" + id + ".png",
                entry.iconPath());
            SpellDocument spell = new SpellDocument("memory catalog", new UUID(0, writer ? 96 : 95));
            PieceDocument connected = entry.withParameter(entry.newPiece(), 0, SpellParameter.Side.TOP);
            if (writer) {
                connected = entry.withParameter(connected, 1, SpellParameter.Side.LEFT);
                spell.put(
                    0,
                    1,
                    catalog.byId("psi:operator_vector_construct")
                        .newPiece());
            } else {
                ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
                spell.put(0, 1, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
            }
            spell.put(1, 1, connected);
            PieceDocument number = catalog.byId("psi:constant_number")
                .newPiece();
            NBTTagCompound data = number.data();
            data.setString("constantValue", "1.5");
            spell.put(1, 0, number.withData(data));
            SpellCompilationException error = assertThrows(
                SpellCompilationException.class,
                () -> new SpellCompiler(BasicSpellPieces.registry())
                    .compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell))));
            assertEquals("psi.spellerror.nonpositiveinteger", error.getMessage());
            assertEquals(1, error.x());
            assertEquals(1, error.y());
        }
        String[][] text = { { "psi.spellpiece.selector_saved_vector", "Selector: Saved Vector", "选择符:读取矢量" },
            { "psi.spellpiece.selector_saved_vector.desc", "Selects a saved vector from CAD Memory",
                "从CAD内存中读取一个储存的矢量" },
            { "psi.spellpiece.trick_save_vector", "Trick: Save Vector", "启动式:储存矢量" },
            { "psi.spellpiece.trick_save_vector.desc", "Saves a vector to CAD Memory", "将一个矢量存入CAD的内存中" },
            { "psi.spellerror.memoryoutofbounds", "ERROR: Memory access out of bounds.", "错误:内存访问越界." },
            { "psi.spellerror.lockedmemory", "ERROR: Memory slot is locked.", "错误:内存槽位被锁定." } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
    }

    @Test
    void errorCatcherExposesActualBehaviorAndSourceResources() throws Exception {
        assertNotNull(
            ProgrammerPieceCatalog.create()
                .byId("psi:error_catch"));
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        ProgrammerPieceCatalog.Entry catcher = catalog.byId("psi:error_catch");
        assertEquals(PieceBehavior.Kind.ERROR_HANDLER, catcher.kind());
        assertEquals(Void.class, catcher.evaluationType());
        assertEquals("psi.datatype.void", catcher.evaluationTypeKey());
        assertFalse(catcher.numberInput());
        assertFalse(
            catcher.newPiece()
                .data()
                .hasKey("constantValue"));
        assertEquals(
            2,
            catcher.parameters()
                .size());
        String[] names = { "target", "fallback" };
        int[] colors = { 0x664000, 0x767676 };
        for (int index = 0; index < names.length; index++) {
            ProgrammerPieceCatalog.Parameter parameter = catcher.parameters()
                .get(index);
            assertEquals(
                "psi.spellparam." + names[index],
                parameter.semantics()
                    .name());
            assertEquals(
                SpellParameter.Any.class,
                parameter.semantics()
                    .requiredType());
            assertFalse(
                parameter.semantics()
                    .canDisable());
            assertFalse(
                parameter.semantics()
                    .requiresConstant());
            assertEquals(
                SpellParameter.Side.OFF,
                parameter.semantics()
                    .side(catcher.newPiece()));
            assertEquals(colors[index], parameter.color());
            assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
        }
        assertIconHash(
            "b7ecd16c303c63363ad906ae53ee183964d1a89497c6d9cc358b9e2dba40037e",
            "/assets/psi/textures/spell/error_catch.png",
            catcher.iconPath());
        String[][] text = { { "psi.spellpiece.error_catch", "Error catcher", "错误捕获符" },
            { "psi.spellpiece.error_catch.desc", "Replaces errors with another value", "用指定值替换错误" },
            { "psi.spellparam.fallback", "Fallback", "后退" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
        ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
        ProgrammerPieceCatalog.Entry divide = catalog.byId("psi:operator_divide");
        ProgrammerPieceCatalog.Entry number = catalog.byId("psi:constant_number");
        SpellDocument spell = new SpellDocument(
            "catch catalog",
            UUID.fromString("90a0d700-2c9d-4eae-8b85-ce74f44baf8e"));
        spell.put(0, 2, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(
            1,
            2,
            divide.withParameter(
                divide.withParameter(divide.newPiece(), 0, SpellParameter.Side.TOP),
                1,
                SpellParameter.Side.BOTTOM));
        NBTTagCompound one = number.newPiece()
            .data();
        one.setString("constantValue", "1");
        spell.put(
            1,
            1,
            number.newPiece()
                .withData(one));
        spell.put(1, 3, number.newPiece());
        spell.put(
            2,
            2,
            catcher.withParameter(
                catcher.withParameter(catcher.newPiece(), 0, SpellParameter.Side.LEFT),
                1,
                SpellParameter.Side.RIGHT));
        NBTTagCompound seven = number.newPiece()
            .data();
        seven.setString("constantValue", "7");
        spell.put(
            3,
            2,
            number.newPiece()
                .withData(seven));
        assertEquals(Collections.singletonList("7.0"), output(spell, BasicSpellPieces.registry()));
    }

    @Test
    void executionControlsExposeActualBehaviorAndSourceResources() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertNotNull(catalog.byId("psi:error_suppressor"));
        assertNotNull(catalog.byId("psi:trick_die"));
        assertNotNull(catalog.byId("psi:trick_evaluate"));
        assertNotNull(catalog.byId("psi:operator_random"));
        Object[][] entries = {
            { "error_suppressor", PieceBehavior.Kind.MODIFIER, Void.class, "void", new String[0], new Class<?>[0],
                new int[0], "26fe0bee0ee14ed5167382e21d9fec4f517644e31a515dbb034929ee5fa66d14" },
            { "trick_die", PieceBehavior.Kind.TRICK, Void.class, "void", new String[] { "target" },
                new Class<?>[] { Number.class }, new int[] { 0x2A55D2 },
                "128dbf0d0fdc3a55f558c5af0646378180d2a828b186d34203b2405813566b49" },
            { "trick_evaluate", PieceBehavior.Kind.TRICK, Void.class, "void", new String[] { "target" },
                new Class<?>[] { SpellParameter.Any.class }, new int[] { 0x2A55D2 },
                "0e9c2d989c6a21faba259c87f7c385984b4c741c64955dfface2798717f4afca" },
            { "operator_random", PieceBehavior.Kind.OPERATOR, Double.class, "double", new String[] { "max", "min" },
                new Class<?>[] { Number.class, Number.class }, new int[] { 0x2A55D2, 0xD22A2A },
                "fa9669bf351cdf327f14965bbc77a5daeb1ad5949d5cbb5d751edd8077267077" } };
        for (Object[] row : entries) {
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
            assertEquals(row[1], entry.kind());
            assertEquals(row[2], entry.evaluationType());
            assertEquals("psi.datatype." + row[3], entry.evaluationTypeKey());
            String[] names = (String[]) row[4];
            Class<?>[] types = (Class<?>[]) row[5];
            int[] colors = (int[]) row[6];
            assertEquals(
                names.length,
                entry.parameters()
                    .size());
            for (int index = 0; index < names.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    "psi.spellparam." + names[index],
                    parameter.semantics()
                        .name());
                assertEquals(
                    types[index],
                    parameter.semantics()
                        .requiredType());
                assertEquals(
                    names[index].equals("min"),
                    parameter.semantics()
                        .canDisable());
                assertFalse(
                    parameter.semantics()
                        .requiresConstant());
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            }
            assertIconHash((String) row[7], "/assets/psi/textures/spell/" + row[0] + ".png", entry.iconPath());
        }
        String[][] text = { { "psi.spellpiece.error_suppressor", "Error Suppressor", "错误消除符" },
            { "psi.spellpiece.error_suppressor.desc", "Suppresses errors thrown by the spell", "消除魔法式产生的错误" },
            { "psi.spellpiece.trick_die", "Trick: Die", "启动式:终结" },
            { "psi.spellpiece.trick_die.desc", "Stops spell execution if target is within (-1, 1) exclusive",
                "如果输入值处于(-1, 1)区间内则停止魔法式的执行" },
            { "psi.spellpiece.trick_evaluate", "Trick: Evaluate", "启动式:求值" },
            { "psi.spellpiece.trick_evaluate.desc", "Evaluates a value. Does nothing with it", "对指定目标求值，不作任何改变" },
            { "psi.spellpiece.operator_random", "Operator: Random", "运算符:随机" },
            { "psi.spellpiece.operator_random.desc", "Random between 0 and the given number (exclusive)",
                "返回在下限(默认为 0) 与给定上限(不包含) 之间随机生成的数值" },
            { "psi.spellparam.max", "Max", "最大" }, { "psi.spellparam.min", "Min", "最小" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
        ProgrammerPieceCatalog.Entry evaluate = catalog.byId("psi:trick_evaluate");
        ProgrammerPieceCatalog.Entry die = catalog.byId("psi:trick_die");
        ProgrammerPieceCatalog.Entry random = catalog.byId("psi:operator_random");
        ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
        PieceDocument number = catalog.byId("psi:constant_number")
            .newPiece();
        NBTTagCompound data = number.data();
        data.setString("constantValue", "1");
        SpellDocument spell = new SpellDocument(
            "execution catalog",
            UUID.fromString("b8becb0f-ceac-43c4-94f6-a6fe36b1c767"));
        spell.put(0, 0, evaluate.withParameter(evaluate.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(
            1,
            0,
            catalog.byId("psi:selector_loopcast_index")
                .newPiece());
        spell.put(0, 1, die.withParameter(die.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(
            1,
            1,
            catalog.byId("psi:constant_pi")
                .newPiece());
        spell.put(0, 2, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(1, 2, random.withParameter(random.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(2, 2, number.withData(data));
        spell.put(
            0,
            3,
            catalog.byId("psi:error_suppressor")
                .newPiece());
        assertEquals(Collections.singletonList("0.0"), output(spell, BasicSpellPieces.registry()));
    }

    @Test
    void wrapperAndDelayExposeActualBehaviorAndSourceResources() throws Exception {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        assertNotNull(catalog.byId("psi:constant_wrapper"));
        assertNotNull(catalog.byId("psi:trick_delay"));
        Object[][] entries = {
            { "constant_wrapper", PieceBehavior.Kind.CONSTANT, Double.class, "double",
                new String[] { "target", "constant" }, new boolean[] { false, true }, new int[] { 0xD22A2A, 0x3ED22A },
                "cc4ddfc757cb87ead34d19d65f6f153aa9df7d24727440ba51c519188b646ac3" },
            { "trick_delay", PieceBehavior.Kind.TRICK, Void.class, "void", new String[] { "time" },
                new boolean[] { true }, new int[] { 0x2A55D2 },
                "9484a1f43b8ad12737637d0f6dfd1227b6a5a58bf4576f877c86b126fdfbc5a8" } };
        for (Object[] row : entries) {
            ProgrammerPieceCatalog.Entry entry = catalog.byId("psi:" + row[0]);
            assertEquals(row[1], entry.kind());
            assertEquals(row[2], entry.evaluationType());
            assertEquals("psi.datatype." + row[3], entry.evaluationTypeKey());
            assertFalse(entry.numberInput());
            assertFalse(
                entry.newPiece()
                    .data()
                    .hasKey("constantValue"));
            String[] names = (String[]) row[4];
            boolean[] constants = (boolean[]) row[5];
            int[] colors = (int[]) row[6];
            assertEquals(
                names.length,
                entry.parameters()
                    .size());
            for (int index = 0; index < names.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    "psi.spellparam." + names[index],
                    parameter.semantics()
                        .name());
                assertEquals(
                    Number.class,
                    parameter.semantics()
                        .requiredType());
                assertFalse(
                    parameter.semantics()
                        .canDisable());
                assertEquals(
                    constants[index],
                    parameter.semantics()
                        .requiresConstant());
                assertEquals(
                    SpellParameter.Side.OFF,
                    parameter.semantics()
                        .side(entry.newPiece()));
                assertEquals(colors[index], parameter.color());
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow());
            }
            assertIconHash((String) row[7], "/assets/psi/textures/spell/" + row[0] + ".png", entry.iconPath());
        }
        String[][] text = { { "psi.spellpiece.constant_wrapper", "Constant: Wrapper", "常量:封装" },
            { "psi.spellpiece.constant_wrapper.desc", "A wrapper for a constant for stat calculation",
                "将一个变量封装为常量以用于属性计算" },
            { "psi.spellpiece.trick_delay", "Trick: Sleep", "启动式:休眠" },
            { "psi.spellpiece.trick_delay.desc", "Delays the spell for the amount of ticks passed in", "延迟术式指定tick时间" },
            { "psi.spellparam.constant", "Constant", "常量" }, { "psi.spellparam.time", "Time", "时间" },
            { "psi.spellerror.nonpositiveinteger", "A Number Parameter that needs to be a positive integer isn't",
                "指定的参数必须是一个正整数" } };
        Properties english = language("en_US");
        Properties chinese = language("zh_CN");
        for (String[] row : text) {
            assertEquals(row[1], english.getProperty(row[0]), row[0]);
            assertEquals(row[2], chinese.getProperty(row[0]), row[0]);
        }
    }

    @Test
    void freshSourceDefaultsCompileAfterConnectionAndEditsRespectStoredKeyPriority() throws IOException {
        ProgrammerPieceCatalog catalog = ProgrammerPieceCatalog.create();
        PieceRegistry registry = BasicSpellPieces.registry();
        List<Properties> languages = Arrays.asList(language("en_US"), language("zh_CN"));
        assertNotNull(catalog);
        assertEquals(
            173,
            catalog.all()
                .size());
        Set<String> ids = new HashSet<>();
        for (ProgrammerPieceCatalog.Entry entry : catalog.all()) {
            assertTrue(ids.add(entry.id()), "duplicate catalog behavior");
            PieceBehavior actual = registry.resolve(entry.id());
            assertNotNull(actual, entry.id());
            assertEquals(actual.kind(), entry.kind());
            assertEquals(actual.evaluationType(), entry.evaluationType());
            assertEquals(
                actual.parameters()
                    .size(),
                entry.parameters()
                    .size());
            String suffix = entry.id()
                .substring("psi:".length());
            assertEquals("psi.spellpiece." + suffix, entry.nameKey());
            assertEquals(entry.nameKey() + ".desc", entry.descriptionKey());
            assertEquals("psi:textures/spell/" + suffix + ".png", entry.iconPath());
            try (InputStream icon = getClass().getResourceAsStream("/assets/psi/textures/spell/" + suffix + ".png")) {
                assertNotNull(icon, entry.iconPath());
            }
            for (Properties language : languages) {
                assertNotNull(language.getProperty(entry.nameKey()), entry.nameKey());
                assertNotNull(language.getProperty(entry.descriptionKey()), entry.descriptionKey());
                assertNotNull(language.getProperty(entry.evaluationTypeKey()), entry.evaluationTypeKey());
            }
            assertEquals("psi:constant_number".equals(entry.id()), entry.numberInput());
            PieceDocument first = entry.newPiece();
            PieceDocument second = entry.newPiece();
            assertNotSame(first, second);
            NBTTagCompound initial = first.data();
            assertEquals(entry.id(), initial.getString("key"));
            assertEquals(
                !entry.parameters()
                    .isEmpty(),
                initial.hasKey("params"));
            assertEquals(entry.numberInput(), initial.hasKey("constantValue"));
            for (int index = 0; index < actual.parameters()
                .size(); index++) {
                SpellParameter parameter = actual.parameters()
                    .get(index);
                SpellParameter described = entry.parameters()
                    .get(index)
                    .semantics();
                assertEquals(parameter.name(), described.name());
                assertEquals(parameter.requiredType(), described.requiredType());
                assertEquals(parameter.canDisable(), described.canDisable());
                assertEquals(parameter.requiresConstant(), described.requiresConstant());
                for (Properties language : languages) {
                    assertNotNull(language.getProperty(parameter.name()), parameter.name());
                }
                String key = "_" + parameter.name()
                    .substring("psi.spellparam.".length());
                assertTrue(
                    initial.getCompoundTag("params")
                        .hasKey(key));
                assertEquals(SpellParameter.Side.OFF, parameter.side(first));
            }
            initial.setString("comment", "detached change");
            assertFalse(
                first.data()
                    .hasKey("comment"));
            if (!actual.parameters()
                .isEmpty()) {
                PieceDocument edited = entry.withParameter(first, 0, SpellParameter.Side.TOP);
                assertEquals(
                    SpellParameter.Side.TOP,
                    actual.parameters()
                        .get(0)
                        .side(edited));
                assertEquals(
                    SpellParameter.Side.OFF,
                    actual.parameters()
                        .get(0)
                        .side(second));
                assertEquals(
                    SpellParameter.Side.OFF,
                    actual.parameters()
                        .get(0)
                        .side(entry.newPiece()));
            }
        }
        for (String id : new String[] { "trick_add_motion", "trick_mass_add_motion" }) {
            ProgrammerPieceCatalog.Entry motion = catalog.byId("psi:" + id);
            int[] colors = { 0xD2CC2A, 0x3ED22A, 0xD22A2A };
            for (int i = 0; i < 3; i++) assertEquals(
                colors[i],
                motion.parameters()
                    .get(i)
                    .color());
        }
        for (String id : new String[] { "trick_blink", "trick_mass_blink" }) {
            ProgrammerPieceCatalog.Entry blink = catalog.byId("psi:" + id);
            assertEquals(
                0xD2CC2A,
                blink.parameters()
                    .get(0)
                    .color());
            assertEquals(
                0xD22A2A,
                blink.parameters()
                    .get(1)
                    .color());
        }
        assertEquals(
            0xD2CC2A,
            catalog.byId("psi:trick_mass_exodus")
                .parameters()
                .get(0)
                .color());
        assertEquals(
            0x3ED22A,
            catalog.byId("psi:trick_mass_exodus")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            0xD22A2A,
            catalog.byId("psi:trick_mass_exodus")
                .parameters()
                .get(2)
                .color());
        assertEquals(
            0xD2CC2A,
            catalog.byId("psi:trick_ignite")
                .parameters()
                .get(0)
                .color());
        assertEquals(
            0xD22A2A,
            catalog.byId("psi:trick_ignite")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            0xD2CC2A,
            catalog.byId("psi:trick_smelt_item")
                .parameters()
                .get(0)
                .color());
        assertEquals(
            0x2A55D2,
            catalog.byId("psi:selector_nearby_smeltables")
                .parameters()
                .get(0)
                .color());
        assertEquals(
            0x3ED22A,
            catalog.byId("psi:selector_nearby_smeltables")
                .parameters()
                .get(1)
                .color());
        for (String id : new String[] { "trick_overgrow", "trick_till", "trick_explode", "trick_smelt_block",
            "trick_break_block", "trick_break_in_sequence", "trick_smelt_block_sequence", "trick_till_sequence",
            "trick_place_block", "trick_place_in_sequence", "trick_switch_target_slot" }) {
            assertEquals(
                0x2A55D2,
                catalog.byId("psi:" + id)
                    .parameters()
                    .get(0)
                    .color());
        }
        assertEquals(
            0xD22A2A,
            catalog.byId("psi:trick_explode")
                .parameters()
                .get(1)
                .color());
        for (String id : new String[] { "trick_break_in_sequence", "trick_smelt_block_sequence", "trick_till_sequence",
            "trick_place_in_sequence" }) {
            assertEquals(
                0x3ED22A,
                catalog.byId("psi:" + id)
                    .parameters()
                    .get(1)
                    .color());
            assertEquals(
                0xD22A2A,
                catalog.byId("psi:" + id)
                    .parameters()
                    .get(2)
                    .color());
        }
        assertEquals(
            0x2AD0D2,
            catalog.byId("psi:trick_place_in_sequence")
                .parameters()
                .get(3)
                .color());
        for (String id : new String[] { "trick_place_block", "trick_switch_target_slot" }) assertEquals(
            0x3ED22A,
            catalog.byId("psi:" + id)
                .parameters()
                .get(1)
                .color());
        assertEquals(
            0xD22A2A,
            catalog.byId("psi:trick_change_slot")
                .parameters()
                .get(0)
                .color());
        assertEquals(
            0x2A55D2,
            catalog.byId("psi:selector_item_presence")
                .parameters()
                .get(0)
                .color());
        for (String id : new String[] { "trick_conjure_block", "trick_conjure_light",
            "trick_conjure_block_sequence" }) {
            int[] colors = id.endsWith("sequence") ? new int[] { 0x2A55D2, 0x3ED22A, 0xD22A2A, 0x752AD2 }
                : new int[] { 0x2A55D2, 0xD22A2A };
            for (int i = 0; i < colors.length; i++) assertEquals(
                colors[i],
                catalog.byId("psi:" + id)
                    .parameters()
                    .get(i)
                    .color());
        }
        // Source ID, parameter order and arrow colors for the 27 additions.
        Object[][] numericEntries = {
            { "operator_subtract", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0x3ED22A } },
            { "operator_multiply", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_divide", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0xD2CC2A } },
            { "operator_integer_divide", "number1,number2,number3", new int[] { 0xD22A2A, 0x3ED22A, 0xD2CC2A } },
            { "operator_modulus", "number1,number2", new int[] { 0xD22A2A, 0x3ED22A } },
            { "operator_min", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_max", "number1,number2,number3", new int[] { 0x3ED22A, 0x3ED22A, 0x3ED22A } },
            { "operator_absolute", "target", new int[] { 0x2A55D2 } },
            { "operator_inverse", "target", new int[] { 0x2A55D2 } },
            { "operator_extract_sign", "target", new int[] { 0x2A55D2 } },
            { "operator_square", "number", new int[] { 0x3ED22A } },
            { "operator_cube", "number", new int[] { 0x3ED22A } },
            { "operator_power", "base,power", new int[] { 0x3ED22A, 0xD22A2A } },
            { "operator_root", "number,root", new int[] { 0x3ED22A, 0xD22A2A } },
            { "operator_square_root", "number", new int[] { 0x3ED22A } },
            { "operator_log", "target,base", new int[] { 0x2A55D2, 0xD22A2A } },
            { "operator_ceiling", "number", new int[] { 0x3ED22A } },
            { "operator_floor", "number", new int[] { 0x3ED22A } },
            { "operator_round", "number", new int[] { 0x3ED22A } },
            { "operator_gamma_function", "number1", new int[] { 0x3ED22A } },
            { "operator_sin", "target", new int[] { 0x2A55D2 } }, { "operator_cos", "target", new int[] { 0x2A55D2 } },
            { "operator_asin", "target", new int[] { 0x2A55D2 } },
            { "operator_acos", "target", new int[] { 0x2A55D2 } }, { "constant_pi", "", new int[0] },
            { "constant_e", "", new int[0] }, { "constant_tau", "", new int[0] } };
        Set<String> numericIds = new HashSet<>();
        for (Object[] row : numericEntries) {
            String id = "psi:" + row[0];
            assertTrue(numericIds.add(id));
            ProgrammerPieceCatalog.Entry entry = catalog.byId(id);
            assertNotNull(entry, id);
            assertEquals("psi.datatype.double", entry.evaluationTypeKey(), id);
            String names = (String) row[1];
            String[] parameters = names.isEmpty() ? new String[0] : names.split(",");
            int[] colors = (int[]) row[2];
            assertEquals(
                parameters.length,
                entry.parameters()
                    .size(),
                id);
            for (int index = 0; index < parameters.length; index++) {
                ProgrammerPieceCatalog.Parameter parameter = entry.parameters()
                    .get(index);
                assertEquals(
                    "psi.spellparam." + parameters[index],
                    parameter.semantics()
                        .name(),
                    id);
                assertEquals(
                    Number.class,
                    parameter.semantics()
                        .requiredType(),
                    id);
                assertEquals(colors[index], parameter.color(), id);
                assertEquals(ProgrammerPieceCatalog.Arrow.IN, parameter.arrow(), id);
            }
        }
        assertEquals(27, numericIds.size());
        assertEquals(
            numericIds,
            catalog.all()
                .subList(42, 69)
                .stream()
                .map(ProgrammerPieceCatalog.Entry::id)
                .collect(Collectors.toSet()));
        for (Properties language : languages) {
            for (String error : Arrays.asList("negativenumber", "nthroot", "nonpositivevalue", "outsidetrigdomain")) {
                assertNotNull(language.getProperty("psi.spellerror." + error), error);
            }
        }
        assertNull(catalog.byId("foreign:future_piece"));
        assertNotNull(catalog.byId("psi:trick_place_block"));
        assertEquals(
            "psi.datatype.player",
            catalog.byId("psi:selector_caster")
                .evaluationTypeKey());
        assertEquals(
            "psi.datatype.any",
            catalog.byId("psi:connector")
                .evaluationTypeKey());
        assertEquals(
            "psi.datatype.any",
            catalog.byId("psi:cross_connector")
                .evaluationTypeKey());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.IN,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(0)
                .arrow());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.NONE,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(1)
                .arrow());
        assertEquals(
            ProgrammerPieceCatalog.Arrow.NONE,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(3)
                .arrow());
        assertEquals(
            0xA0A0A0,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            0xA040FF,
            catalog.byId("psi:cross_connector")
                .parameters()
                .get(3)
                .color());
        assertEquals(
            0x2AD0D2,
            catalog.byId("psi:operator_vector_rotate")
                .parameters()
                .get(1)
                .color());
        assertEquals(
            4,
            catalog.connectorPresets()
                .size());
        // One representative preset; no complete direction matrix.
        ProgrammerPieceCatalog.ConnectorPreset top = catalog.connectorPresets()
            .get(0);
        assertEquals(SpellParameter.Side.TOP, top.side());
        assertEquals("psi:connector", PieceRegistry.id(top.newPiece()));
        assertEquals(
            1,
            top.newPiece()
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            0,
            top.entry()
                .newPiece()
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));

        ProgrammerPieceCatalog.Entry debug = catalog.byId("psi:trick_debug");
        ProgrammerPieceCatalog.Entry number = catalog.byId("psi:constant_number");
        assertSame(debug, catalog.byId("_trick_debug"));
        assertThrows(
            UnsupportedOperationException.class,
            () -> catalog.all()
                .clear());
        assertThrows(
            UnsupportedOperationException.class,
            () -> catalog.connectorPresets()
                .clear());
        assertThrows(
            UnsupportedOperationException.class,
            () -> debug.parameters()
                .clear());
        assertThrows(
            IllegalArgumentException.class,
            () -> debug.withParameter(number.newPiece(), 0, SpellParameter.Side.TOP));
        assertThrows(
            IndexOutOfBoundsException.class,
            () -> debug.withParameter(debug.newPiece(), 2, SpellParameter.Side.TOP));
        assertEquals(
            0,
            debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.OFF)
                .data()
                .getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            "0",
            number.newPiece()
                .data()
                .getString("constantValue"));
        SpellDocument spell = new SpellDocument("catalog", UUID.fromString("19bc8534-ff55-4e72-9f3a-201601291846"));
        spell.put(4, 4, debug.withParameter(debug.newPiece(), 0, SpellParameter.Side.RIGHT));
        spell.put(5, 4, number.newPiece());
        assertEquals(Collections.singletonList("0.0"), output(spell, registry));

        // A real loaded entry has conflicting full/short keys and extensions at every level.
        NBTTagCompound root = SpellDocumentCodec.write(spell);
        root.setString("rootAddon", "root preserved");
        NBTTagCompound savedEntry = root.getTagList("spellList", 10)
            .getCompoundTagAt(0);
        savedEntry.setString("entryAddon", "entry preserved");
        NBTTagCompound loadedData = savedEntry.getCompoundTag("data");
        loadedData.setString("pieceAddon", "piece preserved");
        loadedData.getCompoundTag("params")
            .setInteger("psi.spellparam.target", 2);
        loadedData.getCompoundTag("params")
            .setInteger("_foreign", 3);
        SpellDocument loaded = SpellDocumentCodec.read(root);
        PieceDocument original = loaded.get(4, 4);
        loaded.put(4, 4, debug.withParameter(original, 0, SpellParameter.Side.TOP));
        loaded.put(5, 4, null);
        loaded.put(4, 3, number.newPiece());
        NBTTagCompound editedData = loaded.get(4, 4)
            .data();
        assertEquals(
            1,
            editedData.getCompoundTag("params")
                .getInteger("psi.spellparam.target"));
        assertEquals(
            4,
            editedData.getCompoundTag("params")
                .getInteger("_target"));
        assertEquals(
            3,
            editedData.getCompoundTag("params")
                .getInteger("_foreign"));
        assertEquals(
            SpellParameter.Side.BOTTOM,
            registry.resolve(original)
                .parameters()
                .get(0)
                .side(original));
        NBTTagCompound encoded = SpellDocumentCodec.write(loaded);
        assertEquals("root preserved", encoded.getString("rootAddon"));
        NBTTagList entries = encoded.getTagList("spellList", 10);
        // Codec writes x then y; number (4,3) precedes debug (4,4).
        assertEquals(
            "entry preserved",
            entries.getCompoundTagAt(1)
                .getString("entryAddon"));
        assertEquals(
            "piece preserved",
            entries.getCompoundTagAt(1)
                .getCompoundTag("data")
                .getString("pieceAddon"));
        assertEquals(Collections.singletonList("0.0"), output(loaded, registry));
    }

    private static void assertIconHash(String expected, String resourcePath, String iconPath) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream icon = ProgrammerPieceCatalogTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(icon, iconPath);
            byte[] buffer = new byte[1024];
            for (int read; (read = icon.read(buffer)) != -1;) {
                digest.update(buffer, 0, read);
            }
        }
        StringBuilder hash = new StringBuilder();
        for (byte value : digest.digest()) {
            hash.append(String.format("%02x", value & 0xff));
        }
        assertEquals(expected, hash.toString(), iconPath);
    }

    private static List<String> output(SpellDocument spell, PieceRegistry registry) {
        List<String> output = new ArrayList<>();
        new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(spell)))
            .execute(output::add);
        return output;
    }

    private static Properties language(String locale) throws IOException {
        Properties language = new Properties();
        try (InputStream resource = ProgrammerPieceCatalogTest.class
            .getResourceAsStream("/assets/psi/lang/" + locale + ".lang")) {
            assertNotNull(resource, locale);
            language.load(new InputStreamReader(resource, StandardCharsets.UTF_8));
        }
        return language;
    }
}
