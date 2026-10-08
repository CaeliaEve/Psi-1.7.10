package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class LegacyLifecycleScenarios {

    public static void run(String scenario, File directory) throws Exception {
        java.lang.reflect.Method preInit = vazkii.psi.Psi.class
            .getMethod("preInit", cpw.mods.fml.common.event.FMLPreInitializationEvent.class);
        assertNotNull(preInit.getAnnotation(cpw.mods.fml.common.Mod.EventHandler.class));
        preInit.invoke(
            new vazkii.psi.Psi(),
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        World world = LegacyPlayerFixture.world(directory);
        if (scenario.equals("lifecycle-attributes")) {
            ConstructionProbe probe = new ConstructionProbe();
            MinecraftForge.EVENT_BUS.register(probe);
            EntityPlayer player = LegacyPlayerFixture.player(world, "attributes");
            assertTrue(probe.sawEarlyPlayer, "actual constructor event precedes inventory/profile initialization");
            PsiPlayerProperties data = PsiPlayerProperties.get(player);
            assertSame(player, data.boundPlayer());
            assertEquals(
                0,
                data.state()
                    .availablePsi());
            assertEquals(
                0,
                data.state()
                    .regenCooldown());
            assertFalse(
                data.state()
                    .overflowed());
            assertEquals(5000, data.getTotalPsi());
            assertEquals(25, data.getRegenPerTick());
            assertAttribute(player, PsiPlayerAttributes.TOTAL_PSI, "psi.total_psi", 5000);
            assertAttribute(player, PsiPlayerAttributes.REGEN, "psi.regen", 25);
            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
                .setBaseValue(6000);
            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
                .setBaseValue(30);
            PsiPlayerAttributes.register(player);
            assertEquals(6000, data.getTotalPsi());
            assertEquals(30, data.getRegenPerTick());
            AttributeModifier capacity = new AttributeModifier(UUID.randomUUID(), "capacity", 0.5, 2);
            AttributeModifier regen = new AttributeModifier(UUID.randomUUID(), "regen", 2.75, 0);
            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
                .applyModifier(capacity);
            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
                .applyModifier(regen);
            PsiPlayerAttributes.register(player);
            assertEquals(9000, data.getTotalPsi());
            assertEquals(32, data.getRegenPerTick());
            assertSame(
                capacity,
                player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
                    .getModifier(capacity.getID()));
            player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
                .removeModifier(capacity);
            player.getEntityAttribute(PsiPlayerAttributes.REGEN)
                .removeModifier(regen);
            for (IAttribute attribute : new IAttribute[] { PsiPlayerAttributes.TOTAL_PSI, PsiPlayerAttributes.REGEN }) {
                player.getEntityAttribute(attribute)
                    .setBaseValue(-1);
                assertEquals(
                    0,
                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
                player.getEntityAttribute(attribute)
                    .setBaseValue((double) Integer.MAX_VALUE + 100);
                assertEquals(
                    Integer.MAX_VALUE,
                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
                player.getEntityAttribute(attribute)
                    .setBaseValue(12.9);
                assertEquals(
                    12,
                    attribute == PsiPlayerAttributes.TOTAL_PSI ? data.getTotalPsi() : data.getRegenPerTick());
            }
            assertEquals(
                0,
                data.state()
                    .availablePsi());
            PsiPlayerProperties unbound = new PsiPlayerProperties();
            assertEquals(5000, unbound.getTotalPsi());
            assertEquals(25, unbound.getRegenPerTick());
            assertEquals(5000, PsiPlayerAttributes.totalPsi(null));
            assertEquals(25, PsiPlayerAttributes.regenPerTick(null));
            net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(world);
            assertNull(item.getExtendedProperties(PsiPlayerProperties.KEY));
            net.minecraft.entity.monster.EntityZombie mob = new net.minecraft.entity.monster.EntityZombie(world);
            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
            assertNull(mob.getEntityAttribute(PsiPlayerAttributes.REGEN));
            MinecraftForge.EVENT_BUS.unregister(probe);
            MinecraftForge.EVENT_BUS.unregister(PsiPlayerLifecycle.INSTANCE);
            EntityPlayer unregistered = LegacyPlayerFixture.player(world, "unregistered");
            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI));
            assertNull(unregistered.getEntityAttribute(PsiPlayerAttributes.REGEN));
            assertEquals(5000, PsiPlayerAttributes.totalPsi(unregistered));
            assertEquals(25, PsiPlayerAttributes.regenPerTick(unregistered));
        } else {
            boolean transfer = scenario.equals("lifecycle-transfer");
            world.getGameRules()
                .setOrCreateGameRule("keepInventory", String.valueOf(scenario.equals("lifecycle-keep")));
            EntityPlayer oldPlayer = LegacyPlayerFixture.player(world, "old");
            EntityPlayer newPlayer = LegacyPlayerFixture.player(world, "new");
            PsiPlayerProperties oldData = PsiPlayerProperties.get(oldPlayer);
            NBTTagCompound tag = new NBTTagCompound();
            NBTTagCompound state = new NBTTagCompound();
            state.setInteger("availablePsi", 1234);
            state.setInteger("regenCd", 17);
            state.setBoolean("overflowed", true);
            state.setDouble("eidosAnchorX", 1.25);
            state.setDouble("eidosAnchorY", -2.5);
            state.setDouble("eidosAnchorZ", 3.75);
            state.setDouble("eidosAnchorPitch", -45.5);
            state.setDouble("eidosAnchorYaw", 120.25);
            state.setInteger("eidosAnchorTime", 97);
            NBTTagCompound extension = new NBTTagCompound();
            extension.setString("value", "future");
            state.setTag("external", extension);
            tag.setTag("PsiData", state);
            oldData.loadNBTData(tag);
            NBTTagCompound nested = new NBTTagCompound();
            nested.setInteger("addon", 8);
            oldData.getCustomData()
                .setTag("nested", nested);
            PlayerPsiState oldState = oldData.state();
            NBTTagCompound before = oldData.state()
                .write();
            newPlayer.clonePlayer(oldPlayer, transfer);
            PsiPlayerProperties newData = PsiPlayerProperties.get(newPlayer);
            assertSame(newPlayer, newData.boundPlayer());
            assertEquals(
                before,
                newData.state()
                    .write());
            assertEquals(
                1234,
                newData.state()
                    .availablePsi());
            assertEquals(
                17,
                newData.state()
                    .regenCooldown());
            assertTrue(
                newData.state()
                    .overflowed());
            NBTTagCompound copied = newData.state()
                .write();
            assertEquals(1.25, copied.getDouble("eidosAnchorX"));
            assertEquals(-2.5, copied.getDouble("eidosAnchorY"));
            assertEquals(3.75, copied.getDouble("eidosAnchorZ"));
            assertEquals(-45.5, copied.getDouble("eidosAnchorPitch"));
            assertEquals(120.25, copied.getDouble("eidosAnchorYaw"));
            assertEquals(97, copied.getInteger("eidosAnchorTime"));
            assertEquals(
                "future",
                copied.getCompoundTag("external")
                    .getString("value"));
            if (transfer) {
                assertSame(oldData, newData);
                assertSame(oldState, newData.state());
                assertSame(newData, PsiPlayerProperties.get(oldPlayer));
                assertSame(newPlayer, newData.boundPlayer());
            } else {
                assertNotSame(oldData, newData);
                assertNotSame(oldData.state(), newData.state());
                assertSame(oldPlayer, oldData.boundPlayer());
                newData.getCustomData()
                    .getCompoundTag("nested")
                    .setInteger("addon", 9);
                newData.state()
                    .availablePsi(100);
                assertEquals(
                    8,
                    oldData.getCustomData()
                        .getCompoundTag("nested")
                        .getInteger("addon"));
                assertEquals(
                    1234,
                    oldData.state()
                        .availablePsi());
                oldData.getCustomData()
                    .getCompoundTag("nested")
                    .setInteger("addon", 7);
                assertEquals(
                    9,
                    newData.getCustomData()
                        .getCompoundTag("nested")
                        .getInteger("addon"));
            }
        }
    }

    private static void assertAttribute(EntityPlayer player, IAttribute attribute, String name, double value) {
        assertEquals(name, attribute.getAttributeUnlocalizedName());
        assertEquals(value, attribute.getDefaultValue());
        assertEquals(
            value,
            player.getEntityAttribute(attribute)
                .getBaseValue());
        assertTrue(attribute.getShouldWatch());
        assertEquals(0, attribute.clampValue(-1));
        assertEquals(Integer.MAX_VALUE, attribute.clampValue((double) Integer.MAX_VALUE + 100));
    }

    public static final class ConstructionProbe {

        boolean sawEarlyPlayer;

        @SubscribeEvent
        public void constructing(EntityConstructing event) {
            if (event.entity instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) event.entity;
                assertNull(player.inventory);
                assertNull(player.getGameProfile());
                sawEarlyPlayer = true;
            }
        }
    }
}
