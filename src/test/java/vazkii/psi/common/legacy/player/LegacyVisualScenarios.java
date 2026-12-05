package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.gtnewhorizon.gtnhlib.client.model.loading.TexHelper.BaseCheckedTex;

import vazkii.psi.Psi;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.client.ClientProxy;
import vazkii.psi.client.core.handler.ColorizerTextures;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.block.BlockCADAssembler;
import vazkii.psi.common.block.BlockConjured;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemExosuitSensor;
import vazkii.psi.common.item.ItemSpellBullet;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.item.component.ItemCADColorizer;
import vazkii.psi.common.spell.SpellDocument;

public final class LegacyVisualScenarios {

    private static final String ITEMS = "/assets/psi/textures/items/";
    private static final String[] BULLETS = { "spell_bullet", "spell_bullet_projectile", "spell_bullet_loop",
        "spell_bullet_circle", "spell_bullet_grenade", "spell_bullet_charge", "spell_bullet_mine" };
    private static final int[] SENSOR_TINTS = { 0xFF1E13, 0xFFEC13, 0xFF8CC5, 0xBC650F, 0x1350FF };
    private final ClientProxy client = new ClientProxy();
    private final TextureMap items;

    private LegacyVisualScenarios() {
        items = new TextureMap(1, "textures/items");
        new ColorizerTextures().stitch(new TextureStitchEvent.Pre(items));
    }

    public static void run(String scenario) throws Exception {
        CommonProxy previous = Psi.proxy;
        ModCADComponents.register();
        ModSpellItems.register();
        LegacyVisualScenarios visuals = new LegacyVisualScenarios();
        Psi.proxy = visuals.client;
        try {
            switch (scenario) {
                case "visual-sensors":
                    visuals.sensorsUseTwoPassesWithDistinctTintedCores();
                    break;
                case "visual-bullets":
                    visuals.everyBulletUsesItsOwnActiveSpriteOnlyWhileProgrammed();
                    break;
                case "visual-bullet-animation":
                    visuals.animatedBulletSpritesKeepValidFrameMetadata();
                    break;
                case "visual-helmet":
                    visuals.helmetTintTracksInstalledSensorAndClearsWhenItIsRemoved();
                    break;
                case "visual-cad":
                    visuals.cadKeepsUntintedAssemblyAndUsesCurrentColorOnlyForItsAccent();
                    break;
                case "visual-blocks":
                    visuals.blockRenderingKeepsThePedestalModeAndConjuredParticleSprite();
                    break;
                case "visual-angelica-atlas":
                    visuals.angelicaTestSpriteUsesTheBlockAtlasPrefix();
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
        } finally {
            Psi.proxy = previous;
        }
    }

    private void sensorsUseTwoPassesWithDistinctTintedCores() throws Exception {
        IIcon frame = assertStitched("exosuit_sensor");
        IIcon core = assertStitched("exosuit_sensor_overlay");
        ItemExosuitSensor[] sensors = sensors();
        for (int i = 0; i < sensors.length; i++) {
            ItemExosuitSensor sensor = sensors[i];
            ItemStack stack = new ItemStack(sensor);
            assertTrue(sensor.requiresMultipleRenderPasses());
            assertEquals(2, sensor.getRenderPasses(0));
            assertSame(frame, sensor.getIconFromDamage(0));
            assertSame(frame, sensor.getIcon(stack, 0));
            assertSame(core, sensor.getIconFromDamageForRenderPass(0, 1));
            assertSame(core, sensor.getIcon(stack, 1));
            assertEquals(0xFFFFFF, sensor.getColorFromItemStack(stack, 0));
            assertEquals(SENSOR_TINTS[i], sensor.getColorFromItemStack(stack, 1));
        }
        ItemExosuitSensor sensor = sensors[0];
        sensor.registerIcons(items);
        Psi.proxy = new CommonProxy();
        assertEquals("psi:sensor_heat", sensor.getIconFromDamage(0).getIconName());
        assertSame(sensor.getIconFromDamage(0), sensor.getIconFromDamageForRenderPass(0, 1));
    }

    private void everyBulletUsesItsOwnActiveSpriteOnlyWhileProgrammed() throws Exception {
        ItemSpellBullet[] bullets = { ModSpellItems.SPELL_BULLET, ModSpellItems.SPELL_BULLET_PROJECTILE,
            ModSpellItems.SPELL_BULLET_LOOP, ModSpellItems.SPELL_BULLET_CIRCLE, ModSpellItems.SPELL_BULLET_GRENADE,
            ModSpellItems.SPELL_BULLET_CHARGE, ModSpellItems.SPELL_BULLET_MINE };
        SpellDocument spell = new SpellDocument("Icon test", UUID.randomUUID());
        for (int i = 0; i < bullets.length; i++) {
            ItemSpellBullet bullet = bullets[i];
            String baseName = BULLETS[i];
            IIcon active = assertStitched(baseName + "_active");
            bullet.registerIcons(items);
            ItemStack stack = new ItemStack(bullet);
            IIcon inactive = bullet.getIconFromDamage(0);
            assertEquals("psi:" + baseName, inactive.getIconName());
            assertSame(inactive, bullet.getIconIndex(stack));
            assertSame(inactive, bullet.getIcon(stack, 0));
            ISpellAcceptor.acceptor(stack).setSpell(null, spell);
            assertSame(active, bullet.getIconIndex(stack));
            assertSame(active, bullet.getIcon(stack, 0));
            assertSame(active, bullet.getIcon(stack, 0, null, null, 0));
            Psi.proxy = new CommonProxy();
            assertSame(inactive, bullet.getIconIndex(stack), "Atlas fallback");
            Psi.proxy = client;
            ItemSpellDrive.setSpell(stack, null);
            assertSame(inactive, bullet.getIconIndex(stack));
        }
    }

    private void animatedBulletSpritesKeepValidFrameMetadata() throws Exception {
        for (String name : new String[] { "spell_bullet_loop_active", "spell_bullet_mine_active" }) {
            BufferedImage image = image(name);
            try (InputStreamReader reader = new InputStreamReader(resource(ITEMS + name + ".png.mcmeta"),
                StandardCharsets.UTF_8)) {
                int imageFrames = image.getHeight() / image.getWidth();
                assertEquals(0, image.getHeight() % image.getWidth(), name);
                assertTrue(imageFrames > 1, name);
                int seen = 0;
                for (JsonElement frame : new JsonParser().parse(reader).getAsJsonObject()
                    .getAsJsonObject("animation").getAsJsonArray("frames")) {
                    int index = frame.isJsonObject() ? frame.getAsJsonObject().get("index").getAsInt() : frame.getAsInt();
                    assertTrue(index >= 0 && index < imageFrames, name);
                    seen |= 1 << index;
                }
                assertEquals((1 << imageFrames) - 1, seen, name);
            }
        }
    }

    private void helmetTintTracksInstalledSensorAndClearsWhenItIsRemoved() throws Exception {
        IIcon base = assertStitched("psimetal_exosuit_helmet");
        IIcon visor = assertStitched("psimetal_exosuit_helmet_sensor");
        ItemPsimetalExosuitHelmet helmet = new ItemPsimetalExosuitHelmet(ItemArmor.ArmorMaterial.IRON, 0);
        helmet.registerIcons(items);
        ItemStack stack = new ItemStack(helmet);
        assertTrue(helmet.requiresMultipleRenderPasses());
        assertEquals(2, helmet.getRenderPasses(0));
        assertSame(base, helmet.getIconFromDamage(0));
        assertSame(base, helmet.getIconFromDamageForRenderPass(0, 1));
        assertHelmetPasses(helmet, stack, base, base, 0xFFFFFF);
        ItemExosuitSensor[] sensors = sensors();
        for (int i = 0; i < sensors.length; i++) {
            helmet.setSensor(stack, new ItemStack(sensors[i]));
            assertHelmetPasses(helmet, stack, base, visor, SENSOR_TINTS[i]);
        }
        Psi.proxy = new CommonProxy();
        assertHelmetPasses(helmet, stack, base, base, 0xFFFFFF);
        Psi.proxy = client;
        helmet.setSensor(stack, null);
        assertHelmetPasses(helmet, stack, base, base, 0xFFFFFF);
    }

    private void cadKeepsUntintedAssemblyAndUsesCurrentColorOnlyForItsAccent() throws Exception {
        IIcon assembly = assertStitched("cad_assembly_iron");
        IIcon overlay = assertStitched("cad_color");
        ItemCAD cad = new ItemCAD();
        ItemStack stack = new ItemStack(cad);
        assertTrue(cad.requiresMultipleRenderPasses());
        assertEquals(2, cad.getRenderPasses(0));
        assertSame(assembly, cad.getIconFromDamage(0));
        assertSame(assembly, cad.getIcon(stack, 0));
        assertSame(overlay, cad.getIcon(stack, 1));
        assertEquals(0xFFFFFF, cad.getColorFromItemStack(stack, 0));
        assertEquals(0x13C5FF, color(cad, stack));
        for (String name : new String[] { "iron", "gold", "psimetal", "ebony_psimetal", "ivory_psimetal",
            "creative" }) {
            String key = "cad_assembly_" + name;
            cad.setCADComponent(stack, new ItemStack(ModCADComponents.get(key)));
            assertSame(assertStitched(key), cad.getIcon(stack, 0));
            assertSame(overlay, cad.getIcon(stack, 1));
        }

        float[] time = { 0F };
        Psi.proxy = new CommonProxy() {
            @Override
            public float colorizerTime() {
                return time[0];
            }

            @Override
            public IIcon cadIcon(ItemStack component, int pass) {
                return client.cadIcon(component, pass);
            }
        };
        ItemCADColorizer blue = (ItemCADColorizer) ModCADComponents.get("cad_colorizer_blue");
        ItemStack dye = new ItemStack(blue);
        cad.setCADComponent(stack, dye);
        assertNotEquals(0x13C5FF, color(cad, stack));
        assertEquals(blue.getColor(dye) & 0xFFFFFF, color(cad, stack));
        for (String name : new String[] { "cad_colorizer_psi", "cad_colorizer_rainbow" }) {
            ItemCADColorizer dynamic = (ItemCADColorizer) ModCADComponents.get(name);
            ItemStack colorizer = new ItemStack(dynamic);
            cad.setCADComponent(stack, colorizer);
            time[0] = 0F;
            int first = color(cad, stack);
            time[0] = 30F;
            assertNotEquals(first, color(cad, stack));
            assertEquals(dynamic.getColor(colorizer) & 0xFFFFFF, color(cad, stack));
            assertSame(overlay, cad.getIcon(stack, 1));
            assertEquals(0xFFFFFF, cad.getColorFromItemStack(stack, 0));
        }
    }

    private void blockRenderingKeepsThePedestalModeAndConjuredParticleSprite() throws Exception {
        BlockCADAssembler assembler = new BlockCADAssembler();
        assertFalse(assembler.isOpaqueCube());
        assertFalse(assembler.renderAsNormalBlock());
        assertEquals(new BlockProgrammer().getRenderType(), assembler.getRenderType());

        BlockConjured conjured = new BlockConjured();
        TextureMap blockAtlas = blockAtlas();
        conjured.registerBlockIcons(blockAtlas);
        IIcon particle = conjured.getIcon(0, BlockConjured.SOLID);
        assertNotNull(particle);
        assertEquals("psi:psidust_block", particle.getIconName());
        try (InputStream input = resource("/assets/psi/textures/blocks/psidust_block.png")) {
            assertNotNull(ImageIO.read(input));
        }
        assertSame(particle, conjured.getIcon(1, BlockConjured.LIGHT));
        assertEquals(-1, conjured.getRenderType());
        IIcon icon = assertStitched("exosuit_sensor");
        new ColorizerTextures().stitch(new TextureStitchEvent.Pre(blockAtlas));
        assertSame(icon, client.sensorIcon(0), "Block atlas stitch must not replace item sprites");
    }

    private void angelicaTestSpriteUsesTheBlockAtlasPrefix() throws Exception {
        TextureMap blocks = blockAtlas();
        String key = "angelica:test_block";
        AtlasSprite intended = new AtlasSprite(key);
        AtlasSprite unrelated = new AtlasSprite("psi:blocks/cad_assembler_side");
        blocks.setTextureEntry(key, intended);
        blocks.setTextureEntry(unrelated.getIconName(), unrelated);
        items.setTextureEntry(key, new AtlasSprite(key));
        ColorizerTextures handler = new ColorizerTextures();
        handler.fixAngelicaTestBlock(new TextureStitchEvent.Pre(items));
        handler.fixAngelicaTestBlock(new TextureStitchEvent.Pre(blocks));
        assertTrue(intended.nhlib$hasBase());
        assertSame(intended, blocks.getTextureExtry(key));
        assertFalse(unrelated.nhlib$hasBase());
        assertFalse(((BaseCheckedTex) items.getTextureExtry(key)).nhlib$hasBase());
        try (InputStream input = resource("/assets/angelica/textures/blocks/test_block.png")) {
            assertNotNull(ImageIO.read(input));
        }
    }

    private static TextureMap blockAtlas() {
        // A real block atlas constructor needs a running Minecraft renderer.
        return new TextureMap(2, "textures/blocks") {
            @Override
            public int getTextureType() {
                return 0;
            }
        };
    }

    private static final class AtlasSprite extends TextureAtlasSprite implements BaseCheckedTex {

        private boolean hasBase;

        AtlasSprite(String name) {
            super(name);
        }

        @Override
        public void nhlib$setHasBase(boolean hasBase) {
            this.hasBase = hasBase;
        }

        @Override
        public boolean nhlib$hasBase() {
            return hasBase;
        }
    }

    private static ItemExosuitSensor[] sensors() {
        return new ItemExosuitSensor[] { ModSpellItems.SENSOR_HEAT, ModSpellItems.SENSOR_LIGHT,
            ModSpellItems.SENSOR_STRESS, ModSpellItems.SENSOR_TRIGGER, ModSpellItems.SENSOR_WATER };
    }

    private static void assertHelmetPasses(ItemPsimetalExosuitHelmet helmet, ItemStack stack, IIcon base, IIcon layer,
        int color) {
        assertSame(base, helmet.getIcon(stack, 0));
        assertSame(layer, helmet.getIcon(stack, 1));
        assertEquals(0xFFFFFF, helmet.getColorFromItemStack(stack, 0));
        assertEquals(color, helmet.getColorFromItemStack(stack, 1));
    }

    private IIcon assertStitched(String name) throws Exception {
        assertNotNull(image(name), name);
        IIcon icon = ColorizerTextures.get("psi:" + name);
        assertNotNull(icon, name);
        assertEquals("psi:" + name, icon.getIconName());
        assertSame(items.registerIcon("psi:" + name), icon);
        return icon;
    }

    private BufferedImage image(String name) throws Exception {
        try (InputStream input = resource(ITEMS + name + ".png")) {
            return ImageIO.read(input);
        }
    }

    private InputStream resource(String path) {
        InputStream stream = getClass().getResourceAsStream(path);
        assertNotNull(stream, path);
        return stream;
    }

    private static int color(ItemCAD cad, ItemStack stack) {
        return cad.getColorFromItemStack(stack, 1) & 0xFFFFFF;
    }
}
