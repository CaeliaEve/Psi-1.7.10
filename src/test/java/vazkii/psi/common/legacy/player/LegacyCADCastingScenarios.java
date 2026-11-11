package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.InputStream;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StringTranslate;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellContext;

/** Real MP, transport, default compiler, stack magazine and transformed Forge events. */
public final class LegacyCADCastingScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
        PsiPlayerProperties data = PsiPlayerProperties.attach(player);
        data.state()
            .availablePsi(1000);
        ItemStack cad = ItemCAD
            .makeCAD(component("cad_assembly_iron"), component("cad_core_basic"), component("cad_socket_basic"));
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(bullet, debug("psi:selector_caster_energy"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        ISocketable.socketable(cad)
            .setSelectedSlot(1);
        ItemStack decoy = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(decoy, constantDebug("9"));
        ISocketable.socketable(cad)
            .setBulletInSocket(0, decoy);
        player.inventory.setInventorySlotContents(0, cad);
        EmbeddedChannel channel = LegacyEnergyNetworkScenarios.transport(player);
        Events events = new Events(player, data, cad);
        MinecraftForge.EVENT_BUS.register(events);
        try {
            if (scenario.endsWith("success")) success(player, data, cad, channel, events);
            else if (scenario.endsWith("denied")) denied(player, data, cad, channel, events);
            else if (scenario.endsWith("errors")) errors(player, data, cad, channel, events);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "CAD_CASTING_EVIDENCE " + scenario
                    + " native MP/chat/FML/Forge/IEEP; client: controlled logical side only");
        } finally {
            player.worldObj.isRemote = false;
            MinecraftForge.EVENT_BUS.unregister(events);
            channel.finish();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            LegacyEnergyServerFixture.cleanup();
        }
    }

    // Missing payment, wrong selected spell, skipped dispatch, duplicate events or owner synchronization fail here.
    private static void success(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) {
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        assertSame(
            cad,
            cad.getItem()
                .onItemRightClick(cad, player.worldObj, player));
        assertEquals(1, events.pre, "right click must post the real pre-cast event once");
        assertEquals(
            875,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(1, events.post);
        assertEquals(875, events.postEnergy, "post event observes payment and execution");
        assertEquals(40, events.postCooldown);
        deduction(channel, 1000, 875, 40);
        chat(channel, "875.0");
        assertNull(channel.readOutbound());
        assertEquals(before, cad.getTagCompound(), "cast keeps magazine, selection and bullet count");
        assertEquals(
            1,
            ISocketable.socketable(cad)
                .getSelectedBullet().stackSize);
        assertEquals(
            875,
            player.getEntityData()
                .getCompoundTag("PlayerPersisted")
                .getCompoundTag("PsiData")
                .getInteger("availablePsi"));

        // A listener replaces both context and spell; setSpell must compile into the replacement context.
        data.state()
            .availablePsi(1000);
        events.replacement = constantDebug("7");
        events.context = new SpellContext().setPlayer(player)
            .setSpell(constantDebug("9"));
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 1000, 875, 40);
        chat(channel, "7.0");
        assertSame(events.context, events.postContext);
        assertSame(events.replacement, events.postSpell);
        assertEquals(2, events.pre);
        assertEquals(2, events.post);
        assertNull(channel.readOutbound());

        // Source cost subtracts reservoir before clamping; zero never invokes deduction or changes cooldown.
        events.replacement = null;
        events.context = null;
        events.cost = null;
        data.state()
            .availablePsi(1000);
        assertTrue(
            ItemCAD.cast(
                player.worldObj,
                player,
                data,
                selected(cad),
                cad,
                3,
                0,
                0,
                ctx -> ctx.cspell.metadata()
                    .setStat(EnumSpellStat.COST, 140),
                125)
                .isPresent());
        deduction(channel, 1000, 925, 40);
        chat(channel, "925.0");
        data.state()
            .regenCooldown(11);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 3, 0, 0, null, 125)
                .isPresent());
        chat(channel, "925.0");
        assertEquals(
            11,
            data.state()
                .regenCooldown());
        assertNull(channel.readOutbound());

        // Every potion goes through the existing paid CAD and real MP effect packet path.
        String[] tricks = { "speed", "haste", "strength", "jump_boost", "water_breathing", "fire_resistance",
            "invisibility", "regeneration", "resistance", "night_vision", "wither", "slowness", "weakness" };
        Potion[] effects = { Potion.moveSpeed, Potion.digSpeed, Potion.damageBoost, Potion.jump, Potion.waterBreathing,
            Potion.fireResistance, Potion.invisibility, Potion.regeneration, Potion.resistance, Potion.nightVision,
            Potion.wither, Potion.moveSlowdown, Potion.weakness };
        events.cost = null;
        for (int index = 0; index < tricks.length; index++) {
            String trick = tricks[index];
            boolean powered = index != 4 && index != 5 && index != 6 && index != 9;
            SpellDocument spell = new SpellDocument("potion " + trick, new UUID(0, 18));
            spell.put(4, 4, piece("psi:trick_" + trick, "target", 4, "power", 1, "time", 2));
            spell.put(5, 4, piece("psi:selector_caster"));
            NBTTagCompound one = piece("psi:constant_number").data();
            one.setString("constantValue", "1");
            if (powered) spell.put(4, 3, new PieceDocument(one));
            spell.put(4, 5, new PieceDocument(one));
            ItemStack potionBullet = selected(cad);
            ItemSpellDrive.setSpell(potionBullet, spell);
            ISocketable.socketable(cad)
                .setBulletInSocket(1, potionBullet);
            data.state()
                .availablePsi(1000);
            assertTrue(
                ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                    .isPresent(),
                trick);
            int paid = index == 10 ? 200 : 92; // Iron assembly efficiency is 70%.
            assertEquals(
                index == 10 ? 40 : 25,
                events.postContext.cspell.metadata()
                    .potency());
            assertEquals(
                index == 10 ? 140 : 65,
                events.postContext.cspell.metadata()
                    .cost());
            assertEquals(
                1,
                events.postContext.cspell.metadata()
                    .projection());
            assertEquals(1000 - paid, events.postEnergy);
            deduction(channel, 1000, 1000 - paid, 40);
            S1DPacketEntityEffect packet = assertInstanceOf(S1DPacketEntityEffect.class, channel.readOutbound());
            assertEquals(player.getEntityId(), packet.func_149426_d());
            assertEquals(effects[index].id, packet.func_149427_e());
            assertEquals(0, packet.func_149428_f());
            assertEquals(20, packet.func_149425_g());
            PotionEffect effect = player.getActivePotionEffect(effects[index]);
            assertNotNull(effect, trick);
            assertEquals(20, effect.getDuration());
            assertEquals(0, effect.getAmplifier());
            assertNull(channel.readOutbound());
            player.removePotionEffect(effects[index].id);
            assertInstanceOf(S1EPacketRemoveEntityEffect.class, channel.readOutbound());
            assertNull(channel.readOutbound());
        }
        clientMotion(player, data, cad, channel, events);
    }

    private static void clientMotion(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        EmbeddedChannel channel, Events events) {
        vazkii.psi.common.CommonProxy previous = Psi.proxy;
        double[] recorded = { 0 };
        Psi.proxy = new vazkii.psi.common.CommonProxy() {

            public void recordPredictedMotion(double x, double y, double z) {
                recorded[0] += y;
            }
        };
        player.worldObj.isRemote = true;
        player.motionX = player.motionY = player.motionZ = 0;
        events.cost = null;
        try {
            int pre = events.pre, post = events.post;
            for (int cast = 0; cast < 2; cast++) {
                data.state()
                    .availablePsi(1000);
                ItemStack bullet = selected(cad);
                ItemSpellDrive.setSpell(bullet, motionSpell());
                ISocketable.socketable(cad)
                    .setBulletInSocket(1, bullet);
                cad.getItem()
                    .onItemRightClick(cad, player.worldObj, player);
                assertEquals(
                    876,
                    data.state()
                        .availablePsi()); // 87 / 70% = 124, source truncation.
            }
            assertEquals(pre + 2, events.pre);
            assertEquals(post + 2, events.post);
            assertEquals(0.6, player.motionY, 1e-12);
            assertEquals(0.6, recorded[0], 1e-12);
            assertNull(channel.readOutbound(), "prediction neither dispatches server effects nor sends owner packets");
            for (String control : new String[] { "trick_debug", "trick_delay", "trick_evaluate", "trick_die" }) {
                SpellDocument doc = motionSpell();
                doc.put(0, 0, piece("psi:" + control, control.equals("trick_delay") ? "time" : "target", 4));
                doc.put(1, 0, number(control.equals("trick_die") ? "0" : "1"));
                SpellContext context = new SpellContext().setPlayer(player)
                    .setSpell(doc);
                assertTrue(context.isValid());
                context.safePredict();
                assertEquals(0.6, player.motionY, 1e-12, control);
            }
            SpellDocument doc = motionSpell();
            doc.put(0, 0, piece("psi:trick_save_vector", "number", 4, "target", 2));
            doc.put(1, 0, number("1"));
            doc.put(0, 1, piece("psi:operator_vector_construct"));
            ((vazkii.psi.api.cad.ICAD) cad.getItem())
                .setStoredVector(cad, 0, new vazkii.psi.api.internal.Vector3(9, 9, 9));
            SpellContext context = new SpellContext().setPlayer(player)
                .setSpell(doc);
            assertTrue(context.isValid());
            context.safePredict();
            assertEquals(0D, ((vazkii.psi.api.cad.ICAD) cad.getItem()).getStoredVector(cad, 0).x);
            assertEquals(0.9, player.motionY, 1e-12, "Save Vector opts in and permits later motion");
            doc = motionSpell();
            doc.put(4, 3, piece("psi:operator_vector_divide", "vector1", 3, "number2", 4));
            doc.put(3, 3, piece("psi:operator_vector_construct"));
            doc.put(5, 3, number("0"));
            doc.put(4, 2, piece("psi:error_catch", "target", 2, "fallback", 4));
            doc.put(5, 2, piece("psi:operator_vector_construct", "y", 1));
            doc.put(5, 1, number("1"));
            context = new SpellContext().setPlayer(player)
                .setSpell(doc);
            assertTrue(context.isValid());
            context.safePredict();
            context.safePredict();
            assertEquals(1.5, player.motionY, 1e-12, "catcher replacement and fresh prediction state");
            assertNull(channel.readOutbound());
        } finally {
            player.worldObj.isRemote = false;
            Psi.proxy = previous;
        }
    }

    static SpellDocument motionSpell() {
        SpellDocument doc = new SpellDocument("motion", new UUID(0, 104));
        doc.put(4, 4, piece("psi:trick_add_motion", "target", 4, "direction", 1, "speed", 2));
        doc.put(5, 4, piece("psi:selector_caster"));
        doc.put(4, 3, piece("psi:operator_vector_construct", "y", 1));
        doc.put(4, 2, number("1"));
        doc.put(4, 5, number("1"));
        return doc;
    }

    private static PieceDocument number(String value) {
        NBTTagCompound tag = piece("psi:constant_number").data();
        tag.setString("constantValue", value);
        return new PieceDocument(tag);
    }

    // Cancel and each literal guard must leave energy, cooldown, magazine, execution and post event unchanged.
    private static void denied(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) throws Exception {
        events.cancel = true;
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        NBTTagCompound energy = data.state()
            .write();
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertEquals(1, events.pre, "cancellation must be offered to Forge before execution");
        translated(channel, "psimisc.canceled_spell");
        assertNull(channel.readOutbound());
        assertEquals(
            energy,
            data.state()
                .write());
        assertEquals(before, cad.getTagCompound());
        assertEquals(0, events.post);
        events.cancel = false;

        player.inventory.setInventorySlotContents(20, ItemCAD.makeCAD());
        assertSame(
            cad,
            cad.getItem()
                .onItemRightClick(cad, player.worldObj, player));
        translated(channel, "psimisc.multiple_cads");
        player.inventory.setInventorySlotContents(20, null);
        // Client admission still rejects an overflowed player without events/payment.
        data.state()
            .overflowed(true);
        player.worldObj.isRemote = true;
        cad.getItem()
            .onItemRightClick(cad, player.worldObj, player);
        player.worldObj.isRemote = false;
        data.state()
            .overflowed(true);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        data.state()
            .overflowed(false);
        data.state()
            .availablePsi(0);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        data.state()
            .availablePsi(1000);
        ItemStack bullet = selected(cad);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, null);
        cad.getItem()
            .onItemRightClick(cad, player.worldObj, player);
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        events.weak = true;
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        translated(channel, "psimisc.weak_cad");
        events.weak = false;
        // FakePlayer obtains its server from FML, unlike the other native MP constructors.
        cpw.mods.fml.common.FMLCommonHandler common = cpw.mods.fml.common.FMLCommonHandler.instance();
        java.lang.reflect.Field delegateField = common.getClass()
            .getDeclaredField("sidedDelegate");
        delegateField.setAccessible(true);
        Object previousDelegate = delegateField.get(common);
        cpw.mods.fml.server.FMLServerHandler handler = cpw.mods.fml.server.FMLServerHandler.instance();
        java.lang.reflect.Field serverField = handler.getClass()
            .getDeclaredField("server");
        serverField.setAccessible(true);
        Object previousServer = serverField.get(handler);
        FakePlayer fake;
        try {
            delegateField.set(common, handler);
            serverField.set(handler, player.mcServer);
            fake = new FakePlayer(
                (net.minecraft.world.WorldServer) player.worldObj,
                new GameProfile(UUID.randomUUID(), "automation"));
        } finally {
            serverField.set(handler, previousServer);
            delegateField.set(common, previousDelegate);
        }
        assertFalse(
            ItemCAD.cast(player.worldObj, fake, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        EntityPlayerMP named = new EntityPlayerMP(
            player.mcServer,
            (net.minecraft.world.WorldServer) player.worldObj,
            new GameProfile(UUID.randomUUID(), "[robot]"),
            new net.minecraft.server.management.ItemInWorldManager(player.worldObj));
        assertFalse(
            ItemCAD.cast(player.worldObj, named, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertFalse(
            ItemCAD.isTruePlayer(
                new EntityPlayerMP(
                    player.mcServer,
                    (net.minecraft.world.WorldServer) player.worldObj,
                    new GameProfile(UUID.randomUUID(), "ComputerCraft"),
                    new net.minecraft.server.management.ItemInWorldManager(player.worldObj))));
        assertEquals(1, events.pre);
        assertEquals(0, events.post);
        assertEquals(
            energy,
            data.state()
                .write());
        assertEquals(before, cad.getTagCompound());
        assertNull(channel.readOutbound());
    }

    // Runtime failure must retain payment/post event, suppression must remove only its error chat; invalid compile is
    // free.
    private static void errors(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad, EmbeddedChannel channel,
        Events events) throws Exception {
        ItemStack bullet = selected(cad);
        ItemSpellDrive.setSpell(bullet, divisionByZero());
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent(),
            "a handled runtime error retains the cast result");
        deduction(channel, 1000, 875, 40);
        translated(channel, "psi.spellerror.dividebyzero");
        assertEquals(
            875,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(1, events.post);
        assertNull(channel.readOutbound());
        assertTrue(
            ItemCAD
                .cast(
                    player.worldObj,
                    player,
                    data,
                    selected(cad),
                    cad,
                    1,
                    0,
                    0,
                    ctx -> ctx.cspell.metadata().errorsSuppressed = true)
                .isPresent());
        deduction(channel, 875, 750, 40);
        assertEquals(
            750,
            data.state()
                .availablePsi());
        assertEquals(2, events.post);
        assertNull(channel.readOutbound(), "suppression removes runtime error feedback");
        ItemSpellDrive.setSpell(bullet, new SpellDocument("invalid", new UUID(0, 11)));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertFalse(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        assertEquals(
            750,
            data.state()
                .availablePsi());
        assertEquals(2, events.pre);
        assertEquals(2, events.post);
        assertNull(channel.readOutbound());

        // Missing translations or argument-taking templates must fail on the actual zero-argument runtime message.
        ItemSpellDrive.setSpell(bullet, constantDebug("NaN"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 750, 625, 40);
        readableNonFinite(channel);
        assertEquals(
            625,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(3, events.post);
        assertEquals(625, events.postEnergy);
        assertEquals(40, events.postCooldown);
        assertNull(channel.readOutbound());

        ItemSpellDrive.setSpell(bullet, constantDebug("1e309"));
        ISocketable.socketable(cad)
            .setBulletInSocket(1, bullet);
        assertTrue(
            ItemCAD.cast(player.worldObj, player, data, selected(cad), cad, 1, 0, 0, null)
                .isPresent());
        deduction(channel, 625, 500, 40);
        readableNonFinite(channel);
        assertEquals(
            500,
            data.state()
                .availablePsi());
        assertEquals(4, events.post);
        assertEquals(500, events.postEnergy);
        assertTrue(
            ItemCAD
                .cast(
                    player.worldObj,
                    player,
                    data,
                    selected(cad),
                    cad,
                    1,
                    0,
                    0,
                    ctx -> ctx.cspell.metadata().errorsSuppressed = true)
                .isPresent());
        deduction(channel, 500, 375, 40);
        assertEquals(
            375,
            data.state()
                .availablePsi());
        assertEquals(
            40,
            data.state()
                .regenCooldown());
        assertEquals(5, events.pre);
        assertEquals(5, events.post);
        assertEquals(375, events.postEnergy);
        assertEquals(40, events.postCooldown);
        assertNull(channel.readOutbound(), "suppression also removes non-finite number feedback");
    }

    public static final class Events {

        final EntityPlayerMP player;
        final PsiPlayerProperties data;
        final ItemStack cad;
        int pre, post, postEnergy, postCooldown;
        Integer cost = 125;
        boolean cancel, weak;
        SpellDocument replacement, postSpell;
        SpellContext context, postContext;

        Events(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad) {
            this.player = player;
            this.data = data;
            this.cad = cad;
        }

        @SubscribeEvent
        public void before(PreSpellCastEvent event) {
            pre++;
            assertSame(player, event.getPlayer());
            assertSame(data, event.getPlayerData());
            assertSame(cad, event.getCad());
            if (cost != null) event.setCost(cost);
            event.setCooldown(40);
            event.setSound(0);
            if (context != null) event.setContext(context);
            if (replacement != null) event.setSpell(replacement);
            if (cancel) event.setCanceled(true);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            post++;
            postEnergy = data.state()
                .availablePsi();
            postCooldown = data.state()
                .regenCooldown();
            postSpell = event.spell;
            postContext = event.context;
        }

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (weak && event.getCad() == cad && event.getStat() == EnumCADStat.COMPLEXITY) event.setStatValue(0);
        }
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }

    private static ItemStack selected(ItemStack cad) {
        return ISocketable.socketable(cad)
            .getSelectedBullet();
    }

    private static void deduction(EmbeddedChannel channel, int previous, int current, int cooldown) {
        Object wire = channel.readOutbound();
        assertInstanceOf(FMLProxyPacket.class, wire, "payment must reach owner before execution chat");
        FMLProxyPacket packet = (FMLProxyPacket) wire;
        try {
            assertEquals(
                1,
                packet.payload()
                    .readUnsignedByte());
            assertEquals(
                previous,
                packet.payload()
                    .readInt());
            assertEquals(
                current,
                packet.payload()
                    .readInt());
            assertEquals(
                cooldown,
                packet.payload()
                    .readInt());
            assertFalse(
                packet.payload()
                    .readBoolean());
            assertEquals(
                0,
                packet.payload()
                    .readableBytes());
        } finally {
            packet.payload()
                .release();
        }
    }

    private static void chat(EmbeddedChannel channel, String text) {
        Object wire = channel.readOutbound();
        assertInstanceOf(S02PacketChat.class, wire);
        assertEquals(
            text,
            ((S02PacketChat) wire).func_148915_c()
                .getUnformattedText());
    }

    private static ChatComponentTranslation translated(EmbeddedChannel channel, String key) {
        Object wire = channel.readOutbound();
        assertInstanceOf(S02PacketChat.class, wire);
        net.minecraft.util.IChatComponent message = ((S02PacketChat) wire).func_148915_c();
        assertInstanceOf(ChatComponentTranslation.class, message);
        assertEquals(key, ((ChatComponentTranslation) message).getKey());
        assertEquals(
            EnumChatFormatting.RED,
            message.getChatStyle()
                .getColor());
        return (ChatComponentTranslation) message;
    }

    private static void readableNonFinite(EmbeddedChannel channel) throws Exception {
        ChatComponentTranslation message = translated(channel, "psi.spellerror.nan");
        assertEquals(0, message.getFormatArgs().length);
        String[] languages = { "en_US", "zh_CN" };
        String[] feedback = { "ERROR: A number is not finite.", "错误:数值不是有限数." };
        String[] noCAD = { "ERROR: Caster has no CAD.", "错误:施术者无CAD." };
        for (int i = 0; i < languages.length; i++) {
            try (InputStream resource = LegacyCADCastingScenarios.class
                .getResourceAsStream("/assets/psi/lang/" + languages[i] + ".lang")) {
                assertNotNull(resource);
                StringTranslate.replaceWith(StringTranslate.parseLangFile(resource));
            }
            assertEquals(
                feedback[i],
                message.createCopy()
                    .getUnformattedText(),
                languages[i]);
            assertEquals(
                noCAD[i],
                new ChatComponentTranslation("psi.spellerror.nocad").getUnformattedText(),
                languages[i]);
        }
    }

    private static SpellDocument debug(String selector) {
        SpellDocument doc = new SpellDocument("energy", new UUID(0, 8));
        doc.put(4, 4, piece("psi:trick_debug", "target", 4));
        doc.put(5, 4, piece(selector));
        return doc;
    }

    private static SpellDocument constantDebug(String value) {
        SpellDocument doc = debug("psi:constant_number");
        NBTTagCompound constant = doc.get(5, 4)
            .data();
        constant.setString("constantValue", value);
        doc.put(5, 4, new PieceDocument(constant));
        return doc;
    }

    private static SpellDocument divisionByZero() {
        SpellDocument doc = debug("psi:operator_vector_divide");
        doc.put(5, 4, piece("psi:operator_vector_divide", "vector1", 1, "number2", 4));
        doc.put(5, 3, piece("psi:operator_vector_construct"));
        doc.put(6, 4, piece("psi:constant_number"));
        return doc;
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2)
            params.setInteger("psi.spellparam." + parameters[i], (Integer) parameters[i + 1]);
        data.setTag("params", params);
        return new PieceDocument(data);
    }
}
