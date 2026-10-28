package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;

/** Literal expectations through native damage, armor, Forge events and owner transport. */
public final class LegacyDamageHookMatrix {

    public static void run(File directory) throws Exception {
        try (Context context = new Context(directory)) {
            context.fresh("basic_owner_network")
                .hit(4F, 600, 16F);
            mitigation(context);
            gates(context);
            identities(context);
            client(context);
            overload(context);
        }
    }

    private static DamageSource source() {
        return new DamageSource("psi_matrix");
    }

    private static void mitigation(Context c) throws Exception {
        // Catches reading incoming rather than already mitigated damage.
        Case blocking = c.fresh("blocking");
        ItemStack sword = new ItemStack(Items.iron_sword);
        blocking.player.setItemInUse(sword, 72000);
        assertTrue(blocking.player.isBlocking());
        blocking.hit(4F, 750, 17.5F);

        Case armor = c.fresh("vanilla_armor");
        ItemStack chest = new ItemStack(Items.diamond_chestplate);
        armor.player.inventory.armorInventory[2] = chest;
        armor.hit(4F, 728, 17.28F);
        assertSame(chest, armor.player.inventory.armorInventory[2]);
        assertEquals(1, chest.getItemDamage());

        Case special = c.fresh("special_armor");
        ItemStack custom = new ItemStack(new SpecialArmor(0.375));
        special.player.inventory.armorInventory[0] = custom;
        special.hit(4F, 750, 17.5F);
        assertEquals(1, custom.getItemDamage());

        Case complete = c.fresh("special_absorbs_all");
        ItemStack all = new ItemStack(new SpecialArmor(1));
        complete.player.inventory.armorInventory[0] = all;
        assertTrue(complete.player.attackEntityFrom(source(), 4F));
        complete.unchanged(20F);
        assertEquals(4, all.getItemDamage());

        Case resistance = c.fresh("resistance");
        resistance.player.addPotionEffect(new PotionEffect(Potion.resistance.id, 100, 0));
        assertTrue(
            resistance.channel.readOutbound() instanceof net.minecraft.network.play.server.S1DPacketEntityEffect);
        assertNull(resistance.channel.readOutbound());
        resistance.hit(4F, 680, 16.8F);

        Case enchantment = c.fresh("armor_resistance_enchantment");
        ItemStack boots = new ItemStack(Items.leather_boots);
        boots.addEnchantment(net.minecraft.enchantment.Enchantment.protection, 1);
        enchantment.player.inventory.armorInventory[0] = boots;
        enchantment.player.addPotionEffect(new PotionEffect(Potion.resistance.id, 100, 0));
        assertTrue(
            enchantment.channel.readOutbound() instanceof net.minecraft.network.play.server.S1DPacketEntityEffect);
        assertNull(enchantment.channel.readOutbound());
        enchantment.hit(4F, 706, 17.05088F);
        assertEquals(1, boots.getItemDamage());

        // Catches injecting after absorption rather than before it, including full absorption.
        Case absorption = c.fresh("partial_absorption");
        absorption.player.setAbsorptionAmount(3F);
        absorption.hit(4F, 600, 19F);
        assertEquals(0F, absorption.player.getAbsorptionAmount());
        Case fullyAbsorbed = c.fresh("full_absorption");
        fullyAbsorbed.player.setAbsorptionAmount(5F);
        fullyAbsorbed.hit(4F, 600, 20F);
        assertEquals(1F, fullyAbsorbed.player.getAbsorptionAmount());

        // Catches bypassing the real hurt modifier or applying it after blocking.
        Case modified = c.fresh("hurt_modifier_then_blocking");
        modified.player.setItemInUse(new ItemStack(Items.iron_sword), 72000);
        HurtListener listener = new HurtListener(modified.player, 6F, false);
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            modified.hit(4F, 650, 16.5F);
            assertEquals(1, listener.calls);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    private static void gates(Context c) throws Exception {
        // Catches charging canceled/zero events, immunity, or rounded-zero deductions.
        for (boolean cancel : new boolean[] { true, false }) {
            Case test = c.fresh(cancel ? "canceled" : "zero_hurt");
            HurtListener listener = new HurtListener(test.player, 0, cancel);
            MinecraftForge.EVENT_BUS.register(listener);
            try {
                assertTrue(test.player.attackEntityFrom(source(), 4F));
                assertEquals(1, listener.calls);
                test.unchanged(20F);
            } finally {
                MinecraftForge.EVENT_BUS.unregister(listener);
            }
        }
        Case immune = c.fresh("invulnerable");
        immune.player.capabilities.disableDamage = true;
        assertFalse(immune.player.attackEntityFrom(source(), 4F));
        immune.unchanged(20F);

        Case rounded = c.fresh("rounded_zero");
        assertTrue(rounded.player.attackEntityFrom(source(), 0.001F));
        rounded.unchanged(19.999F);
        Case empty = c.fresh("empty_energy");
        empty.data.state()
            .availablePsi(0);
        assertTrue(empty.player.attackEntityFrom(source(), 4F));
        empty.unchanged(16F, 0);

        // Catches charging the CAD, overdrawing current energy, or recursively overloading incoming damage.
        Case capped = c.fresh("current_energy_cap");
        ItemStack cad = LegacyCADItemScenarios.cad();
        LegacyCADItemScenarios.raw(cad, 10);
        capped.player.inventory.mainInventory[0] = cad;
        capped.data.state()
            .availablePsi(3);
        capped.hit(4F, 0, 16F, 3);
        assertEquals(10, LegacyCADItemScenarios.raw(cad));

        // Catches hard-coding total capacity instead of reading the player's live attribute.
        Case capacity = c.fresh("live_capacity");
        capacity.player.getEntityAttribute(PsiPlayerAttributes.TOTAL_PSI)
            .setBaseValue(2500);
        capacity.hit(4F, 800, 16F);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, IExtendedEntityProperties> properties(EntityPlayer player) throws Exception {
        Field field = Entity.class.getDeclaredField("extendedProperties");
        field.setAccessible(true);
        return (Map<String, IExtendedEntityProperties>) field.get(player);
    }

    private static void identities(Context c) throws Exception {
        // Catches attach-on-read, unsafe casts, and rebinding an already transferred owner's properties.
        Case absent = c.fresh("missing_properties");
        properties(absent.player).remove(PsiPlayerProperties.KEY);
        assertTrue(absent.player.attackEntityFrom(source(), 4F));
        assertNull(absent.player.getExtendedProperties(PsiPlayerProperties.KEY));
        absent.unchanged(16F);

        Case wrong = c.fresh("foreign_properties");
        properties(wrong.player).remove(PsiPlayerProperties.KEY);
        IExtendedEntityProperties foreign = new ForeignProperties();
        wrong.player.registerExtendedProperties(PsiPlayerProperties.KEY, foreign);
        assertTrue(wrong.player.attackEntityFrom(source(), 4F));
        assertSame(foreign, wrong.player.getExtendedProperties(PsiPlayerProperties.KEY));
        wrong.unchanged(16F);

        Case old = c.fresh("old_owner");
        Case fresh = c.fresh("transferred_owner");
        fresh.player.clonePlayer(old.player, true);
        assertSame(old.data, PsiPlayerProperties.get(fresh.player));
        assertTrue(old.player.attackEntityFrom(source(), 4F));
        assertSame(fresh.player, old.data.boundPlayer());
        old.unchanged(16F);
        assertEquals(20F, fresh.player.getHealth());
        assertFalse(
            fresh.player.getEntityData()
                .hasKey(EntityPlayer.PERSISTED_NBT_TAG));
        assertNull(fresh.channel.readOutbound());
    }

    private static void overload(Context c) throws Exception {
        // Catches suppressing the installed incoming hook during overload, or moving prepare/send/save across hurt.
        final Case test = c.fresh("nested_overload");
        test.data.state()
            .availablePsi(20);
        final List<String> events = new ArrayList<String>();
        OverloadListener listener = new OverloadListener(test, events);
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            PsiEnergyRuntime.deduct(test.data, 100, 7, true, false, false, NetworkPlayerPsiSync.INSTANCE);
            assertEquals(1, events.size());
            assertEquals(19.36F, test.player.getHealth(), 0.00001F);
            assertEquals(
                0,
                test.data.state()
                    .availablePsi());
            assertEquals(
                20,
                test.data.state()
                    .regenCooldown());
            assertTrue(
                test.data.state()
                    .overflowed());
            deduction(test.channel, 3, 0, 20, true);
            FMLProxyPacket overflow = (FMLProxyPacket) test.channel.readOutbound();
            assertNotNull(overflow);
            try {
                assertEquals(
                    2,
                    overflow.payload()
                        .readUnsignedByte());
                assertTrue(
                    overflow.payload()
                        .readBoolean());
                assertEquals(
                    0,
                    overflow.payload()
                        .readableBytes());
            } finally {
                overflow.payload()
                    .release();
            }
            deduction(test.channel, 20, 0, 20, false);
            assertNull(test.channel.readOutbound());
            NBTTagCompound saved = saved(test.player);
            assertEquals(0, saved.getInteger("availablePsi"));
            assertEquals(20, saved.getInteger("regenCd"));
            assertTrue(saved.getBoolean("overflowed"));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    private static void client(Context c) throws Exception {
        // Catches server persistence/network side effects leaking into local native mitigation.
        Case test = c.fresh("remote_native_damage");
        World world = test.player.worldObj;
        world.isRemote = true;
        try {
            assertFalse(test.player.attackEntityFrom(source(), 4F));
            test.unchanged(20F);
            java.lang.reflect.Method damage = EntityPlayer.class
                .getDeclaredMethod("damageEntity", DamageSource.class, float.class);
            damage.setAccessible(true);
            damage.invoke(test.player, source(), 4F);
            assertEquals(
                600,
                test.data.state()
                    .availablePsi());
            assertEquals(
                20,
                test.data.state()
                    .regenCooldown());
            assertEquals(16F, test.player.getHealth());
            assertFalse(
                test.player.getEntityData()
                    .hasKey(EntityPlayer.PERSISTED_NBT_TAG));
            assertNull(test.channel.readOutbound());
        } finally {
            world.isRemote = false;
        }
    }

    static NBTTagCompound saved(EntityPlayer player) {
        return player.getEntityData()
            .getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
            .getCompoundTag("PsiData");
    }

    private static void deduction(EmbeddedChannel channel, int previous, int current, int cooldown, boolean shatter) {
        FMLProxyPacket packet = (FMLProxyPacket) channel.readOutbound();
        assertNotNull(packet, "deduction must traverse native owner transport");
        try {
            ByteBuf wire = packet.payload();
            assertEquals(1, wire.readUnsignedByte());
            assertEquals(previous, wire.readInt());
            assertEquals(current, wire.readInt());
            assertEquals(cooldown, wire.readInt());
            assertEquals(shatter, wire.readBoolean());
            assertEquals(0, wire.readableBytes());
        } finally {
            packet.payload()
                .release();
        }
    }

    private static final class Context implements AutoCloseable {

        final EntityPlayerMP first;
        final List<Case> cases = new ArrayList<Case>();

        Context(File directory) {
            first = LegacyEnergyServerFixture.player(directory);
        }

        Case fresh(String name) throws Exception {
            System.out.println("DAMAGE_CASE " + name);
            EntityPlayerMP player = cases.isEmpty() ? first
                : new EntityPlayerMP(
                    first.mcServer,
                    (WorldServer) first.worldObj,
                    new GameProfile(UUID.randomUUID(), name),
                    new net.minecraft.server.management.ItemInWorldManager(first.worldObj));
            Field protection = EntityPlayerMP.class.getDeclaredField("field_147101_bU");
            protection.setAccessible(true);
            protection.setInt(player, 0);
            Case result = new Case(player);
            cases.add(result);
            return result;
        }

        public void close() {
            for (Case test : cases) {
                assertNull(test.channel.readOutbound(), "another player's damage must not send this owner a packet");
                test.channel.finish();
            }
        }
    }

    private static final class Case {

        final EntityPlayerMP player;
        final PsiPlayerProperties data;
        final EmbeddedChannel channel;

        Case(EntityPlayerMP player) throws Exception {
            this.player = player;
            data = PsiPlayerProperties.get(player);
            data.state()
                .availablePsi(1000);
            player.setHealth(20F);
            channel = LegacyEnergyNetworkScenarios.transport(player);
        }

        void hit(float amount, int energy, float health) {
            hit(amount, energy, health, 1000);
        }

        void hit(float amount, int energy, float health, int previous) {
            assertTrue(player.attackEntityFrom(source(), amount));
            assertEquals(health, player.getHealth(), 0.00001F);
            assertEquals(
                energy,
                data.state()
                    .availablePsi());
            assertEquals(
                20,
                data.state()
                    .regenCooldown());
            assertFalse(
                data.state()
                    .overflowed());
            assertEquals(energy, saved(player).getInteger("availablePsi"));
            assertEquals(20, saved(player).getInteger("regenCd"));
            deduction(channel, previous, energy, 20, true);
            assertNull(channel.readOutbound(), "incoming damage must not produce overflow or duplicate deduction");
        }

        void unchanged(float health) {
            unchanged(health, 1000);
        }

        void unchanged(float health, int energy) {
            assertEquals(
                energy,
                data.state()
                    .availablePsi());
            assertEquals(
                0,
                data.state()
                    .regenCooldown());
            assertFalse(
                data.state()
                    .overflowed());
            assertEquals(health, player.getHealth(), 0.00001F);
            assertFalse(
                player.getEntityData()
                    .hasKey(EntityPlayer.PERSISTED_NBT_TAG));
            assertNull(channel.readOutbound());
        }
    }

    public static final class OverloadListener {

        final Case test;
        final List<String> events;

        OverloadListener(Case test, List<String> events) {
            this.test = test;
            this.events = events;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            if (event.entityLiving != test.player) return;
            events.add("hurt");
            assertEquals("psi_overload", event.source.damageType);
            assertEquals(0.64F, event.ammount);
            assertEquals(
                0,
                test.data.state()
                    .availablePsi());
            assertEquals(
                7,
                test.data.state()
                    .regenCooldown());
            assertFalse(
                test.data.state()
                    .overflowed());
            assertFalse(
                test.player.getEntityData()
                    .hasKey(EntityPlayer.PERSISTED_NBT_TAG));
            assertNull(test.channel.readOutbound());
            test.data.state()
                .availablePsi(3);
            test.data.state()
                .regenCooldown(9);
        }
    }

    public static final class HurtListener {

        final EntityPlayer target;
        final float amount;
        final boolean cancel;
        int calls;

        HurtListener(EntityPlayer target, float amount, boolean cancel) {
            this.target = target;
            this.amount = amount;
            this.cancel = cancel;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent event) {
            if (event.entityLiving != target) return;
            calls++;
            event.ammount = amount;
            event.setCanceled(cancel);
        }
    }

    private static final class SpecialArmor extends Item implements ISpecialArmor {

        final double ratio;

        SpecialArmor(double ratio) {
            this.ratio = ratio;
            setMaxDamage(100);
        }

        public ArmorProperties getProperties(EntityLivingBase entity, ItemStack stack, DamageSource source,
            double damage, int slot) {
            return new ArmorProperties(1, ratio, 10000);
        }

        public int getArmorDisplay(EntityPlayer player, ItemStack stack, int slot) {
            return 0;
        }

        public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {
            stack.damageItem(damage, entity);
        }
    }

    private static final class ForeignProperties implements IExtendedEntityProperties {

        public void saveNBTData(NBTTagCompound tag) {}

        public void loadNBTData(NBTTagCompound tag) {}

        public void init(Entity entity, World world) {}
    }
}
