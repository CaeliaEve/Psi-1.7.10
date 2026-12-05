package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

/** Real CAD magazine, registered bullet acceptor, MP transport, Forge clone and FML tick bus. */
public final class LegacyCADProgrammingScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new Psi().preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        PsiPlayerProperties data = PsiPlayerProperties.attach(player);
        data.state()
            .availablePsi(1000);
        ItemStack cad = ItemCAD.makeCAD(
            new ItemStack(ModCADComponents.get("cad_assembly_iron")),
            new ItemStack(ModCADComponents.get("cad_core_basic")),
            new ItemStack(ModCADComponents.get("cad_socket_basic")));
        ISocketable magazine = ISocketable.socketable(cad);
        magazine.setBulletInSocket(0, bullet(document("zero", "3")));
        magazine.setBulletInSocket(2, bullet(document("selected", "5")));
        magazine.setSelectedSlot(2);
        player.inventory.setInventorySlotContents(0, cad);
        EmbeddedChannel channel = LegacyEnergyNetworkScenarios.transport(player);
        Events events = new Events();
        MinecraftForge.EVENT_BUS.register(events);
        try {
            assertTrue(ISpellAcceptor.isAcceptor(cad), "CAD must expose a stack-bound programming acceptor");
            ISpellAcceptor acceptor = ISpellAcceptor.acceptor(cad);
            if (scenario.endsWith("selected")) selected(player, data, cad, acceptor);
            else if (scenario.endsWith("cooldown")) cooldown(player, data, cad, acceptor, events, channel);
            else throw new IllegalArgumentException(scenario);
            System.out.println(
                "CAD_PROGRAMMING_EVIDENCE " + scenario + " native CAD/NBT/MP/Forge/FML; controlled client side");
        } finally {
            player.worldObj.isRemote = false;
            MinecraftForge.EVENT_BUS.unregister(events);
            channel.finish();
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    // Catches programming the CAD root/wrong slot, aliases, client mutation, and writes/cooldown on rejected input.
    private static void selected(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        ISpellAcceptor acceptor) {
        assertFalse(ISpellAcceptor.isContainer(cad));
        assertTrue(acceptor.requiresSneakForSpellSet());
        assertNull(acceptor.getSpell());
        assertFalse(ISpellAcceptor.hasSpell(cad));
        data.getCustomData()
            .setString("addon", "keep");
        cad.getTagCompound()
            .setInteger("time", 37);
        cad.getTagCompound()
            .setInteger("storedPsi", 89);
        NBTTagCompound extension = new NBTTagCompound();
        extension.setString("owner", "keep");
        cad.getTagCompound()
            .setTag("addon", extension);
        NBTTagCompound untouched = (NBTTagCompound) cad.getTagCompound()
            .copy();
        untouched.removeTag("bullet2");
        ItemStack cadCopy = cad.copy();
        SpellDocument input = document("new", "7");
        NBTTagCompound persistedBefore = new NBTTagCompound();
        data.saveNBTData(persistedBefore);
        acceptor.setSpell(player, input);
        assertEquals(10, data.getCADProgrammingCooldown());
        assertEquals("new", spell(cad, 2).name());
        assertEquals("zero", spell(cad, 0).name());
        assertFalse(
            cad.getTagCompound()
                .hasKey("spell"),
            "CAD never owns the programmed spell");
        NBTTagCompound after = (NBTTagCompound) cad.getTagCompound()
            .copy();
        after.removeTag("bullet2");
        assertEquals(untouched, after, "time, battery, extension, selection, components and other slots survive");
        input.put(5, 4, piece("psi:constant_number", "99"));
        assertEquals("7", value(spell(cad, 2)));
        ItemStack extracted = ISocketable.socketable(cad)
            .getSelectedBullet();
        ISpellAcceptor.acceptor(extracted)
            .setSpell(player, document("extracted", "11"));
        assertEquals("new", spell(cad, 2).name());
        ISpellAcceptor.acceptor(cadCopy)
            .setSpell(player, document("copy", "13"));
        assertEquals("copy", spell(cadCopy, 2).name());
        assertEquals("new", spell(cad, 2).name());

        // A cooldown is live owner state, absent from both persistence and the real Forge Clone transfer.
        NBTTagCompound saved = new NBTTagCompound();
        data.saveNBTData(saved);
        assertEquals(persistedBefore, saved, "programming cooldown must never enter player NBT");
        PsiPlayerProperties loaded = new PsiPlayerProperties();
        loaded.loadNBTData(saved);
        assertEquals(0, loaded.getCADProgrammingCooldown());
        assertEquals(
            data.state()
                .write(),
            loaded.state()
                .write());
        EntityPlayer clone = PlayerFixture.player(player.worldObj, "programming-clone");
        MinecraftForge.EVENT_BUS.post(new Clone(clone, player, true));
        assertEquals(
            0,
            PsiPlayerProperties.get(clone)
                .getCADProgrammingCooldown());
        assertEquals(
            data.state()
                .write(),
            PsiPlayerProperties.get(clone)
                .state()
                .write());
        assertEquals(10, data.getCADProgrammingCooldown(), "Clone does not clear the original owner's timer");

        ISocketable magazine = ISocketable.socketable(cad);
        data.setCADProgrammingCooldown(0);
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        player.worldObj.isRemote = true;
        acceptor.setSpell(player, document("client", "17"));
        player.worldObj.isRemote = false;
        assertEquals(before, cad.getTagCompound());
        assertEquals(0, data.getCADProgrammingCooldown());
        SpellDocument invalid = new SpellDocument("invalid", new UUID(0, 14));
        invalid.put(0, 0, new PieceDocument(new NBTTagCompound()));
        assertThrows(IllegalArgumentException.class, () -> acceptor.setSpell(player, invalid));
        assertEquals(before, cad.getTagCompound(), "encoding failure must not replace the selected bullet");
        assertEquals(0, data.getCADProgrammingCooldown());

        magazine.setSelectedSlot(1); // Empty but valid socket.
        rejected(player, data, cad, acceptor);
        magazine.setSelectedSlot(12); // Outside this socket and the assembler.
        rejected(player, data, cad, acceptor);
        magazine.setSelectedSlot(1);
        magazine.setBulletInSocket(1, new ItemStack(ModSpellItems.SPELL_DRIVE)); // Not an acceptor.
        rejected(player, data, cad, acceptor);
    }

    private static void rejected(EntityPlayer player, PsiPlayerProperties data, ItemStack cad,
        ISpellAcceptor acceptor) {
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        acceptor.setSpell(player, document("rejected", "19"));
        assertEquals(before, cad.getTagCompound());
        assertEquals(0, data.getCADProgrammingCooldown());
    }

    // Catches missing right-click gate, START/client decrement, off-by-one release, and a timer that goes negative.
    private static void cooldown(EntityPlayerMP player, PsiPlayerProperties data, ItemStack cad,
        ISpellAcceptor acceptor, Events events, EmbeddedChannel channel) {
        acceptor.setSpell(player, document("programmed", "7"));
        click(player, cad);
        assertEquals(0, events.pre, "programming immediately blocks casting before its pre event");
        assertEquals(
            1000,
            data.state()
                .availablePsi());
        for (int i = 0; i < 10; i++) tick(player, TickEvent.Phase.START);
        assertEquals(10, data.getCADProgrammingCooldown());
        player.worldObj.isRemote = true;
        tick(player, TickEvent.Phase.END);
        player.worldObj.isRemote = false;
        assertEquals(10, data.getCADProgrammingCooldown(), "client logical ticks cannot advance the server timer");
        for (int i = 0; i < 9; i++) tick(player, TickEvent.Phase.END);
        click(player, cad);
        assertEquals(0, events.pre);
        assertEquals(
            1000,
            data.state()
                .availablePsi());
        assertEquals(1, data.getCADProgrammingCooldown());
        assertNull(channel.readOutbound(), "blocked casts and canceled regeneration produce no owner packets");
        tick(player, TickEvent.Phase.END);
        click(player, cad);
        assertEquals(1, events.pre);
        assertEquals(1, events.post);
        assertEquals(
            875,
            data.state()
                .availablePsi());
        Object payment = channel.readOutbound();
        assertInstanceOf(FMLProxyPacket.class, payment);
        ((FMLProxyPacket) payment).payload()
            .release();
        Object chat = channel.readOutbound();
        assertInstanceOf(S02PacketChat.class, chat);
        assertEquals(
            "7.0",
            ((S02PacketChat) chat).func_148915_c()
                .getUnformattedText());
        assertNull(channel.readOutbound());
        tick(player, TickEvent.Phase.END);
        assertEquals(0, data.getCADProgrammingCooldown());
    }

    private static void click(EntityPlayer player, ItemStack cad) {
        assertSame(
            cad,
            cad.getItem()
                .onItemRightClick(cad, player.worldObj, player));
    }

    private static void tick(EntityPlayer player, TickEvent.Phase phase) {
        FMLCommonHandler.instance()
            .bus()
            .post(new TickEvent.PlayerTickEvent(phase, player));
    }

    public static final class Events {

        int pre, post;

        @SubscribeEvent
        public void regen(RegenPsiEvent event) {
            event.setCanceled(true);
        }

        @SubscribeEvent
        public void before(PreSpellCastEvent event) {
            pre++;
            event.setCost(125);
            event.setSound(0);
        }

        @SubscribeEvent
        public void after(SpellCastEvent event) {
            post++;
        }
    }

    private static ItemStack bullet(SpellDocument spell) {
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemSpellDrive.setSpell(bullet, spell);
        return bullet;
    }

    private static SpellDocument spell(ItemStack cad, int slot) {
        return ISpellAcceptor.acceptor(
            ISocketable.socketable(cad)
                .getBulletInSocket(slot))
            .getSpell();
    }

    private static String value(SpellDocument spell) {
        return spell.get(5, 4)
            .data()
            .getString("constantValue");
    }

    private static SpellDocument document(String name, String value) {
        SpellDocument spell = new SpellDocument(name, new UUID(0, 13));
        NBTTagCompound debug = new NBTTagCompound();
        debug.setString("key", "psi:trick_debug");
        NBTTagCompound params = new NBTTagCompound();
        params.setInteger("psi.spellparam.target", 4);
        debug.setTag("params", params);
        spell.put(4, 4, new PieceDocument(debug));
        spell.put(5, 4, piece("psi:constant_number", value));
        return spell;
    }

    private static PieceDocument piece(String key, String value) {
        NBTTagCompound piece = new NBTTagCompound();
        piece.setString("key", key);
        piece.setString("constantValue", value);
        return new PieceDocument(piece);
    }
}
