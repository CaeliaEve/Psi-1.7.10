package vazkii.psi.common.item.base;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.ItemDetonator;
import vazkii.psi.common.item.ItemChargeSpellBullet;
import vazkii.psi.common.item.ItemCircleSpellBullet;
import vazkii.psi.common.item.ItemExosuitController;
import vazkii.psi.common.item.ItemFlashRing;
import vazkii.psi.common.item.ItemGrenadeSpellBullet;
import vazkii.psi.common.item.ItemHeatExosuitSensor;
import vazkii.psi.common.item.ItemLightExosuitSensor;
import vazkii.psi.common.item.ItemLoopcastSpellBullet;
import vazkii.psi.common.item.ItemMineSpellBullet;
import vazkii.psi.common.item.ItemProjectileSpellBullet;
import vazkii.psi.common.item.ItemStressExosuitSensor;
import vazkii.psi.common.item.ItemSpellBullet;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.ItemTriggerExosuitSensor;
import vazkii.psi.common.item.ItemVectorRuler;
import vazkii.psi.common.item.ItemWaterExosuitSensor;

public final class ModSpellItems {

    public static final ItemSpellBullet SPELL_BULLET = new ItemSpellBullet();
    public static final ItemProjectileSpellBullet SPELL_BULLET_PROJECTILE = new ItemProjectileSpellBullet();
    public static final ItemLoopcastSpellBullet SPELL_BULLET_LOOP = new ItemLoopcastSpellBullet();
    public static final ItemCircleSpellBullet SPELL_BULLET_CIRCLE = new ItemCircleSpellBullet();
    public static final ItemGrenadeSpellBullet SPELL_BULLET_GRENADE = new ItemGrenadeSpellBullet();
    public static final ItemChargeSpellBullet SPELL_BULLET_CHARGE = new ItemChargeSpellBullet();
    public static final ItemMineSpellBullet SPELL_BULLET_MINE = new ItemMineSpellBullet();
    public static final ItemSpellDrive SPELL_DRIVE = new ItemSpellDrive();
    public static final ItemFlashRing FLASH_RING = new ItemFlashRing();
    public static final ItemDetonator DETONATOR = new ItemDetonator();
    public static final ItemVectorRuler VECTOR_RULER = new ItemVectorRuler();
    public static final ItemExosuitController EXOSUIT_CONTROLLER = new ItemExosuitController();
    public static final ItemLightExosuitSensor SENSOR_LIGHT = new ItemLightExosuitSensor();
    public static final ItemHeatExosuitSensor SENSOR_HEAT = new ItemHeatExosuitSensor();
    public static final ItemStressExosuitSensor SENSOR_STRESS = new ItemStressExosuitSensor();
    public static final ItemTriggerExosuitSensor SENSOR_TRIGGER = new ItemTriggerExosuitSensor();
    public static final ItemWaterExosuitSensor SENSOR_WATER = new ItemWaterExosuitSensor();
    private static boolean registered;

    private ModSpellItems() {}

    public static synchronized void register() {
        if (registered) return;
        register(SPELL_BULLET, "spell_bullet");
        register(SPELL_BULLET_PROJECTILE, "spell_bullet_projectile");
        register(SPELL_BULLET_LOOP, "spell_bullet_loop");
        register(SPELL_BULLET_CIRCLE, "spell_bullet_circle");
        register(SPELL_BULLET_GRENADE, "spell_bullet_grenade");
        register(SPELL_BULLET_CHARGE, "spell_bullet_charge");
        register(SPELL_BULLET_MINE, "spell_bullet_mine");
        register(SPELL_DRIVE, "spell_drive");
        register(FLASH_RING, "flash_ring");
        register(DETONATOR, "detonator");
        register(VECTOR_RULER, "vector_ruler");
        register(EXOSUIT_CONTROLLER, "exosuit_controller");
        register(SENSOR_LIGHT, "sensor_light");
        register(SENSOR_HEAT, "sensor_heat");
        register(SENSOR_STRESS, "sensor_stress");
        register(SENSOR_TRIGGER, "sensor_trigger");
        register(SENSOR_WATER, "sensor_water");
        registered = true;
    }

    private static void register(Item item, String path) {
        GameRegistry.registerItem(item.setCreativeTab(PsiCreativeTab.INSTANCE), path, "psi");
    }
}
