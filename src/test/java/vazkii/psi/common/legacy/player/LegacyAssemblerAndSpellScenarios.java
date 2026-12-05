package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;
import static vazkii.psi.common.block.tile.TileCADAssembler.*;

import java.io.File;
import java.lang.reflect.Field;
import java.util.UUID;

import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.RegionFileCache;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import cpw.mods.fml.server.FMLServerHandler;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.common.block.base.ModCADAssemblerBlock;
import vazkii.psi.common.block.tile.ContainerCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.entity.EntitySpellCharge;
import vazkii.psi.common.entity.EntitySpellCircle;
import vazkii.psi.common.entity.EntitySpellGrenade;
import vazkii.psi.common.entity.EntitySpellMine;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.player.PsiPlayerGameplay;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceDocument;
import vazkii.psi.common.spell.SpellDocument;
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageLoopcastSync;
import vazkii.psi.common.spell.SpellContext;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

public final class LegacyAssemblerAndSpellScenarios {

    public static void run(String scenario, File directory) throws Exception {
        ModCADComponents.register();
        ModCADItem.register();
        ModSpellItems.register();
        try {
            switch (scenario) {
                case "mechanics-assembler":
                    assembler(directory);
                    break;
                case "mechanics-loopcast":
                    loopcast(directory);
                    break;
                case "mechanics-projectiles":
                    projectiles(directory);
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
        } finally {
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void assembler(File directory) {
        ModCADAssemblerBlock.register();
        World world = PlayerFixture.world(directory);
        EntityPlayer player = PlayerFixture.player(world, "assembler");
        TileCADAssembler tile = new TileCADAssembler();
        ContainerCADAssembler container = new ContainerCADAssembler(player.inventory, tile);
        int bulletIndex = slot(container, tile, BULLET_START);
        int socketableIndex = slot(container, tile, SOCKETABLE_SLOT);
        int outputIndex = slot(container, tile, OUTPUT_SLOT);
        int hotbar = container.getSlotFromInventory(player.inventory, 0).slotNumber;

        player.inventory.setInventorySlotContents(0, new ItemStack(ModSpellItems.SPELL_BULLET, 3));
        assertNull(container.transferStackInSlot(player, hotbar), "no bullets can enter without a socketable item");
        assertEquals(3, player.inventory.getStackInSlot(0).stackSize);

        ItemStack oldCad = cad();
        ISocketable.socketable(oldCad).setSelectedSlot(2);
        oldCad.getTagCompound().setInteger("fixture", 1);
        player.inventory.setInventorySlotContents(0, oldCad);
        assertNotNull(container.transferStackInSlot(player, hotbar));
        assertNull(tile.getOutput(), "the socketing side alone cannot produce a CAD");
        int comparator = tile.getComparatorValue();
        player.inventory.setInventorySlotContents(0, new ItemStack(ModSpellItems.SPELL_BULLET, 3));
        assertNotNull(container.transferStackInSlot(player, hotbar));
        assertNull(player.inventory.getStackInSlot(0));
        assertEquals(comparator, tile.getComparatorValue(), "a mirrored bullet adds no comparator signal");
        ItemStack socketable = tile.getStackInSlot(SOCKETABLE_SLOT);
        ISocketable magazine = ISocketable.socketable(socketable);
        player.inventory.setItemStack(new ItemStack(ModSpellItems.SPELL_BULLET));
        container.slotClick(bulletIndex, 0, 0, player);
        assertNull(player.inventory.getItemStack());
        assertEquals(4, magazine.getBulletInSocket(0).stackSize, "normal click grows a stack in place");
        for (int i = 0; i < 36; i++) player.inventory.setInventorySlotContents(i, new ItemStack(Blocks.cobblestone, 64));
        player.inventory.setInventorySlotContents(0, new ItemStack(ModSpellItems.SPELL_BULLET, 14));
        assertNotNull(container.transferStackInSlot(player, bulletIndex));
        assertEquals(16, player.inventory.getStackInSlot(0).stackSize);
        assertEquals(2, magazine.getBulletInSocket(0).stackSize, "partial shift-click updates the stored count");

        tile.setInventorySlotContents(COMPONENT_START, component("cad_core_basic", 1));
        assertNull(tile.getOutput(), "the first component must be an assembly");
        tile.setInventorySlotContents(COMPONENT_START, component("cad_assembly_iron", 3));
        tile.setInventorySlotContents(COMPONENT_START + 1, component("cad_core_basic", 1));
        tile.setInventorySlotContents(COMPONENT_START + 2, component("cad_socket_basic", 1));
        ItemStack preview = tile.getOutput();
        assertSame(ModCADItem.CAD, preview.getItem());
        assertSame(ModCADComponents.get("cad_assembly_iron"),
            ModCADItem.CAD.getComponentInSlot(preview, EnumCADComponent.ASSEMBLY).getItem());
        assertNull(ISocketable.socketable(preview).getBulletInSocket(0));
        assertEquals(0, ISocketable.socketable(preview).getSelectedSlot());
        assertFalse(preview.getTagCompound().hasKey("fixture"));

        assertNull(container.transferStackInSlot(player, outputIndex), "a full inventory cannot take the preview");
        assertEquals(3, tile.getStackInSlot(COMPONENT_START).stackSize);
        player.inventory.setInventorySlotContents(1, null);
        assertNotNull(container.transferStackInSlot(player, outputIndex));
        assertTrue(ItemStack.areItemStacksEqual(preview, player.inventory.getStackInSlot(1)));
        assertEquals(2, tile.getStackInSlot(COMPONENT_START).stackSize);
        assertNull(tile.getStackInSlot(COMPONENT_START + 1));
        assertNull(tile.getStackInSlot(COMPONENT_START + 2));
        assertSame(socketable, tile.getStackInSlot(SOCKETABLE_SLOT));
        assertEquals(2, tile.getStackInSlot(BULLET_START).stackSize);

        player.inventory.setInventorySlotContents(2, null);
        assertNotNull(container.transferStackInSlot(player, socketableIndex));
        assertNull(tile.getStackInSlot(SOCKETABLE_SLOT));
        assertNull(tile.getStackInSlot(BULLET_START));
        ItemStack removed = player.inventory.getStackInSlot(2);
        assertEquals(2, ISocketable.socketable(removed).getBulletInSocket(0).stackSize);
        assertNotNull(tile.getOutput(), "removing the socketable item leaves the independent assembly preview");
        player.inventory.setInventorySlotContents(2, null);
        tile.setInventorySlotContents(SOCKETABLE_SLOT, removed);

        NBTTagCompound saved = new NBTTagCompound();
        tile.writeToNBT(saved);
        assertEquals(2, saved.getTagList("Items", 10).tagCount(), "only physical inputs need to be persisted");
        TileCADAssembler reloaded = new TileCADAssembler();
        reloaded.readFromNBT(saved);
        assertEquals(2, reloaded.getStackInSlot(BULLET_START).stackSize);
        world.getChunkFromBlockCoords(0, 0);
        reloaded.dropContents(world, 0, 64, 0);
        assertEquals(2, world.loadedEntityList.size());
        ItemStack droppedCad = ((EntityItem) world.loadedEntityList.get(0)).getEntityItem();
        ItemStack droppedAssembly = ((EntityItem) world.loadedEntityList.get(1)).getEntityItem();
        assertTrue(ItemStack.areItemStacksEqual(removed, droppedCad));
        assertSame(ModCADComponents.get("cad_assembly_iron"), droppedAssembly.getItem());
        assertEquals(2, droppedAssembly.stackSize);
        assertNull(reloaded.getStackInSlot(BULLET_START));
        assertNull(reloaded.getOutput());
    }

    private static void loopcast(File directory) throws Exception {
        withLoopcastPlayer(directory, (player, transport) -> {
            World world = player.worldObj;
            ItemStack cad = cad();
            ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET_LOOP);
            SpellDocument spell = new SpellDocument("loopcast smite", new UUID(0, 1));
            spell.put(4, 4, piece("trick_smite", "position"));
            spell.put(5, 4, piece("operator_entity_position", "target"));
            spell.put(6, 4, piece("selector_caster", null));
            ItemSpellDrive.setSpell(bullet, spell);
            ISocketable.socketable(cad).setBulletInSocket(0, bullet);
            player.inventory.currentItem = 4;
            player.inventory.setInventorySlotContents(4, cad);
            PsiPlayerProperties data = PsiPlayerProperties.attach(player);
            data.state().availablePsi(3000);

            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertTrue(data.loopcasting());
            assertLoopSync(transport, player, true, 4);
            int afterFirstCast = data.state().availablePsi();
            assertTrue(afterFirstCast < 3000, "the fixture spell must have a cost");
            assertEquals(1, world.weatherEffects.size());
            Entity lightning = assertInstanceOf(EntityLightningBolt.class, world.weatherEffects.get(0));
            assertFalse(world.loadedEntityList.contains(lightning), "Smite uses the separate weather list");

            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertFalse(data.loopcasting());
            assertEquals(afterFirstCast, data.state().availablePsi());
            assertEquals(1, world.weatherEffects.size(), "the stop click does not execute Smite");
            assertLoopSync(transport, player, false, 0);

            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertLoopSync(transport, player, true, 4);
            player.inventory.currentItem = 5;
            FMLCommonHandler.instance().bus().post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            assertFalse(data.loopcasting(), "the old CAD is still in slot 4, but is no longer held");
            assertSame(cad, player.inventory.getStackInSlot(4));
            assertEquals(2, world.weatherEffects.size());
            assertLoopSync(transport, player, false, 0);

            player.inventory.currentItem = 4;
            data.setLoopcastState(true, 4);
            int beforeDirectStop = data.state().availablePsi();
            assertFalse(ItemCAD.cast(world, player, data, bullet, cad, 40, 25, 0.5F,
                context -> fail("the shared casting path should stop before configuring a cast")).isPresent());
            assertFalse(data.loopcasting());
            assertEquals(beforeDirectStop, data.state().availablePsi());
            assertLoopSync(transport, player, false, 0);

            world.isRemote = true;
            data.setLoopcastState(true, 4);
            ModCADItem.CAD.onItemRightClick(cad, world, player);
            assertFalse(data.loopcasting(), "the client stops immediately before the server reply");
            assertNull(transport.readOutbound());
        });
    }

    interface LoopcastScenario {

        void run(EntityPlayerMP player, EmbeddedChannel transport);
    }

    static void withLoopcastPlayer(File directory, LoopcastScenario scenario) throws Exception {
        PsiNetwork.initialize();
        PsiPlayerGameplay.register();
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        World world = player.worldObj;
        player.setPosition(20.5D, 64D, 20.5D);
        world.getChunkFromBlockCoords(20, 20);
        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        FMLCommonHandler common = FMLCommonHandler.instance();
        FMLServerHandler server = FMLServerHandler.instance();
        Field delegate = FMLCommonHandler.class.getDeclaredField("sidedDelegate");
        Field instance = FMLServerHandler.class.getDeclaredField("server");
        delegate.setAccessible(true);
        instance.setAccessible(true);
        Object oldDelegate = delegate.get(common);
        Object oldInstance = instance.get(server);
        delegate.set(common, server);
        instance.set(server, player.mcServer);
        player.mcServer.getConfigurationManager().playerEntityList.add(player);
        try {
            scenario.run(player, transport);
        } finally {
            Object packet;
            while ((packet = transport.readOutbound()) != null) {
                if (packet instanceof FMLProxyPacket) ((FMLProxyPacket) packet).payload().release();
            }
            transport.finish();
            world.isRemote = false;
            player.mcServer.getConfigurationManager().playerEntityList.remove(player);
            delegate.set(common, oldDelegate);
            instance.set(server, oldInstance);
        }
    }

    private static void projectiles(File directory) throws Exception {
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        World world = player.worldObj;
        world.setBlock(4, 64, 4, Blocks.stone);
        EntitySpellGrenade grenade = new EntitySpellGrenade(world);
        for (EntitySpellGrenade projectile : new EntitySpellGrenade[] {
            grenade, new EntitySpellMine(world), new EntitySpellCharge(world) }) {
            projectile.setPosition(4.5D, 65.5D, 4.5D);
            projectile.motionY = -1D;
            projectile.onUpdate();
            assertEquals(65D, projectile.posY, "the top face is the point of impact");
            assertEquals(0D, projectile.motionY, "gravity stops during the impact tick");
            assertPinned(projectile);
        }

        NBTTagCompound saved = new NBTTagCompound();
        grenade.writeEntityToNBT(saved);
        EntitySpellGrenade restored = new EntitySpellGrenade(world);
        restored.setPosition(grenade.posX, grenade.posY, grenade.posZ);
        restored.readEntityFromNBT(saved);
        assertPinned(restored);

        EntitySpellGrenade watched = new EntitySpellGrenade(world);
        watched.setPosition(grenade.posX, grenade.posY, grenade.posZ);
        PacketBuffer metadata = new PacketBuffer(Unpooled.buffer());
        try {
            grenade.getDataWatcher().func_151509_a(metadata);
            watched.getDataWatcher().updateWatchedObjectsFromList(DataWatcher.readWatchedListFromPacketBuffer(metadata));
            assertPinned(watched);
        } finally {
            metadata.release();
        }

        world.setBlock(4, 65, 6, Blocks.stone);
        player.setPosition(4.5D, 64D, 4.5D);
        player.rotationYaw = player.prevRotationYaw = 0F;
        player.rotationPitch = player.prevRotationPitch = 0F;
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET_CIRCLE);
        EntitySpellCircle circle = assertInstanceOf(EntitySpellCircle.class,
            ModSpellItems.SPELL_BULLET_CIRCLE.castSpell(bullet, new SpellContext().setPlayer(player)).get(0));
        Vec3 normal = circle.getDirection();
        assertEquals(0D, normal.xCoord);
        assertEquals(0D, normal.yCoord);
        assertEquals(-1D, normal.zCoord, "the ray struck the north face of the wall");
        assertEquals(6D, circle.posZ);

        EmbeddedChannel transport = LegacyEnergyNetworkScenarios.transport(player);
        world.playerEntities.add(player);
        try {
            grenade.doExplosion();
            S2APacketParticles particles = assertInstanceOf(S2APacketParticles.class, transport.readOutbound());
            PacketBuffer payload = new PacketBuffer(Unpooled.buffer());
            try {
                particles.writePacketData(payload);
                assertEquals("largeexplode", payload.readStringFromBuffer(64));
                assertEquals(4.5F, payload.readFloat());
                assertEquals(65F, payload.readFloat());
                assertEquals(4.5F, payload.readFloat());
            } finally {
                payload.release();
            }
        } finally {
            world.playerEntities.remove(player);
            transport.finish();
        }
    }

    private static void assertPinned(EntitySpellGrenade projectile) {
        double x = projectile.posX;
        double y = projectile.posY;
        double z = projectile.posZ;
        for (int i = 0; i < 6; i++) {
            projectile.addVelocity(0.1D, -0.5D, 0.2D);
            projectile.onUpdate();
            assertEquals(x, projectile.posX);
            assertEquals(y, projectile.posY);
            assertEquals(z, projectile.posZ);
            assertEquals(0D, projectile.motionX);
            assertEquals(0D, projectile.motionY);
            assertEquals(0D, projectile.motionZ);
        }
    }

    static void assertLoopSync(EmbeddedChannel channel, EntityPlayer player, boolean active, int hand) {
        assertLoopSyncs(channel, player, active, hand, 1);
    }

    static void assertNoLoopSync(EmbeddedChannel channel) {
        assertLoopSyncs(channel, null, false, 0, 0);
    }

    private static void assertLoopSyncs(EmbeddedChannel channel, EntityPlayer player, boolean active, int hand,
        int expectedCount) {
        Object next;
        int messages = 0;
        while ((next = channel.readOutbound()) != null) {
            if (!(next instanceof FMLProxyPacket)) continue;
            FMLProxyPacket packet = (FMLProxyPacket) next;
            try {
                if (packet.payload().readUnsignedByte() != 9) continue;
                assertNotNull(player, "unexpected loopcast sync");
                MessageLoopcastSync state = new MessageLoopcastSync();
                state.fromBytes(packet.payload());
                assertEquals(player.getEntityId(), state.entityId());
                assertEquals(active, state.loopcasting());
                assertEquals(hand, state.hand());
                messages++;
            } finally {
                packet.payload().release();
            }
        }
        assertEquals(expectedCount, messages, "number of loopcast sync packets");
    }

    static ItemStack cad() {
        return ItemCAD.makeCAD(component("cad_assembly_psimetal", 1),
            component("cad_core_radiative", 1), component("cad_socket_huge", 1));
    }

    private static ItemStack component(String name, int count) {
        return new ItemStack(ModCADComponents.get(name), count);
    }

    private static int slot(ContainerCADAssembler container, TileCADAssembler tile, int index) {
        Slot slot = container.getSlotFromInventory(tile, index);
        assertNotNull(slot);
        return slot.slotNumber;
    }

    private static PieceDocument piece(String id, String parameter) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("key", "psi:" + id);
        NBTTagCompound parameters = new NBTTagCompound();
        if (parameter != null) parameters.setInteger("psi.spellparam." + parameter, 4);
        tag.setTag("params", parameters);
        return new PieceDocument(tag);
    }
}
