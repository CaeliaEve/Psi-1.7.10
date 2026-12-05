package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.world.WorldServer;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.channel.embedded.EmbeddedChannel;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.IClientPredictable;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.core.handler.AdditiveMotionHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.network.message.MessageAdditiveMotion;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;
import vazkii.psi.mixins.NetHandlerPlayServerAccessor;
import vazkii.psi.fixture.runtime.DamageHookMatrix;
import vazkii.psi.fixture.runtime.EnergyServerFixture;

/** Assertions run in the LaunchClassLoader after native Forge bootstrap. */
public final class LegacyDamageHookScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
        try {
            DamageHookMatrix.run(directory);
            additiveMotionCad(directory);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            EnergyServerFixture.cleanup();
        }
    }

    private static void additiveMotionCad(File directory) throws Exception {
        EntityPlayerMP player = EnergyServerFixture.player(directory);
        WorldServer world = (WorldServer) player.worldObj;
        EntityPlayerMP observer = new EntityPlayerMP(
            player.mcServer,
            world,
            new GameProfile(UUID.randomUUID(), "motion_observer"),
            new ItemInWorldManager(world));
        EmbeddedChannel owner = LegacyEnergyNetworkScenarios.transport(player);
        EmbeddedChannel watching = LegacyEnergyNetworkScenarios.transport(observer);
        try {
            player.setPosition(0, 64, 0);
            observer.setPosition(0, 64, 0);
            player.forceSpawn = true;
            // The no-login fixture leaves the server view distance unset; native trackers cache it at construction.
            java.lang.reflect.Field viewDistance = net.minecraft.entity.EntityTracker.class
                .getDeclaredField("entityViewDistance");
            viewDistance.setAccessible(true);
            viewDistance.setInt(world.getEntityTracker(), 64);
            world.playerEntities.add(observer);
            world.getEntityTracker()
                .addEntityToTracker(player);
            assertTrue(
                world.getEntityTracker()
                    .getTrackingPlayers(player)
                    .contains(observer));
            assertFalse(
                world.getEntityTracker()
                    .getTrackingPlayers(player)
                    .contains(player));
            while (watching.readOutbound() != null) {} // Native spawn/attributes precede the measured motion packets.
            ItemStack cad = ItemCAD.makeCAD(
                new ItemStack(ModCADComponents.get("cad_assembly_iron")),
                new ItemStack(ModCADComponents.get("cad_core_basic")),
                new ItemStack(ModCADComponents.get("cad_socket_basic")));
            player.inventory.setInventorySlotContents(0, cad);
            ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
            ItemSpellDrive.setSpell(bullet, LegacyCADCastingScenarios.motionSpell());
            PsiPlayerProperties data = PsiPlayerProperties.attach(player);
            data.state()
                .availablePsi(1000);
            NetHandlerPlayServerAccessor access = (NetHandlerPlayServerAccessor) player.playerNetServerHandler;
            access.psi$setFloatingTickCount(10);
            player.motionY = -0.1;
            player.fallDistance = 9;
            assertTrue(
                ItemCAD.cast(world, player, data, bullet, cad, 40, 0, 0, null)
                    .isPresent());
            assertEquals(
                876,
                data.state()
                    .availablePsi());
            FMLProxyPacket payment = assertInstanceOf(FMLProxyPacket.class, owner.readOutbound());
            try {
                assertEquals(
                    1,
                    payment.payload()
                        .readUnsignedByte());
            } finally {
                payment.payload()
                    .release();
            }
            assertEquals(0F, player.fallDistance);
            assertEquals(-0.1, player.motionY);
            FMLCommonHandler.instance()
                .onPreWorldTick(world);
            assertNull(owner.readOutbound());
            assertEquals(10, access.psi$getFloatingTickCount());
            FMLCommonHandler.instance()
                .onPostWorldTick(world);
            assertMotion(owner, player, 0, 0.3, 0, true);
            assertMotion(watching, player, 0, 0.3, 0, false);
            assertEquals(-310, access.psi$getFloatingTickCount());
            assertEquals(-0.1, player.motionY, "MP motion remains client-owned");
            assertNull(owner.readOutbound());
            FMLCommonHandler.instance()
                .onPostWorldTick(world);
            assertNull(owner.readOutbound());
            AdditiveMotionHandler.addMotion(player, 1, 0, 0, true);
            AdditiveMotionHandler.addMotion(player, -1, 0, 0, false);
            FMLCommonHandler.instance()
                .onPostWorldTick(world);
            assertMotion(owner, player, 1, 0, 0, true);
            assertMotion(owner, player, -1, 0, 0, false);
            assertMotion(watching, player, 0, 0, 0, false);
            assertEquals(-630, access.psi$getFloatingTickCount());
            player.velocityChanged = true;
            AdditiveMotionHandler.addMotion(player, 8, 0, 0);
            FMLCommonHandler.instance()
                .onPostWorldTick(world);
            player.velocityChanged = false;
            FMLCommonHandler.instance()
                .onPostWorldTick(world);
            assertNull(owner.readOutbound());
            assertNull(watching.readOutbound());
            motionContracts(player);
        } finally {
            owner.finish();
            watching.finish();
        }
    }

    private static void assertMotion(EmbeddedChannel channel, Entity entity, double x, double y, double z,
        boolean predicted) {
        FMLProxyPacket packet = assertInstanceOf(FMLProxyPacket.class, channel.readOutbound());
        try {
            assertEquals(
                4,
                packet.payload()
                    .readUnsignedByte());
            MessageAdditiveMotion message = new MessageAdditiveMotion();
            message.fromBytes(packet.payload());
            assertEquals(entity.getEntityId(), message.entityId());
            assertEquals(x, message.x());
            assertEquals(y, message.y());
            assertEquals(z, message.z());
            assertEquals(predicted, message.predictionEligible());
            assertEquals(
                0,
                packet.payload()
                    .readableBytes());
        } finally {
            packet.payload()
                .release();
        }
    }

    private static void motionContracts(EntityPlayerMP player) {
        EntityItem item = new EntityItem(player.worldObj, 0, 64, 0, new ItemStack(Items.stick));
        EntityItem outside = new EntityItem(player.worldObj, 40, 64, 0, new ItemStack(Items.stick));
        Object[] values = { item, new Vector3(0, 1e-9, 0), 1D };
        List<String> reads = new ArrayList<>();
        PieceBehavior.Execution execution = new PieceBehavior.Execution() {

            public SpellCastContext castContext() {
                return new SpellCastContext(player);
            }

            public Object parameter(String name) {
                reads.add(name);
                return values[name.endsWith("target") ? 0 : name.endsWith("direction") ? 1 : 2];
            }

            public void debug(String text) {
                fail(text);
            }

            public void stop() {
                fail();
            }
        };
        PieceBehavior single = BasicSpellPieces.registry()
            .resolve("psi:trick_add_motion");
        PieceBehavior mass = BasicSpellPieces.registry()
            .resolve("psi:trick_mass_add_motion");
        AdditiveMotionHandler.addMotion(null, 0, 0, 0);
        item.motionX = item.motionY = item.motionZ = 0;
        item.fallDistance = 12;
        single.execute(null, execution);
        assertEquals(Arrays.asList("psi.spellparam.target", "psi.spellparam.direction", "psi.spellparam.speed"), reads);
        assertEquals(1e-9, ((Vector3) values[1]).y);
        assertEquals(0D, item.motionY);
        FMLCommonHandler.instance()
            .onPostWorldTick(player.worldObj);
        assertEquals(0.3, item.motionY, 1e-12, "Psi normalize retains small nonzero vectors");
        assertTrue(item.isAirBorne);
        assertEquals(0F, item.fallDistance);
        values[0] = EntityListWrapper.make(Arrays.asList(item, item, outside));
        values[1] = new Vector3(1, 0, 0);
        item.motionX = 0;
        assertEquals(
            SpellRuntimeException.OUTSIDE_RADIUS,
            assertThrows(SpellRuntimeException.class, () -> mass.execute(null, execution)).getMessage());
        FMLCommonHandler.instance()
            .onPostWorldTick(player.worldObj);
        assertEquals(0.6, item.motionX, 1e-12, "duplicate targets and effects before later failure survive");
        values[0] = null;
        reads.clear();
        assertEquals(
            SpellRuntimeException.NULL_TARGET,
            assertThrows(SpellRuntimeException.class, () -> single.execute(null, execution)).getMessage());
        assertEquals(3, reads.size());
        values[0] = item;
        reads.clear();
        ((IClientPredictable) single).executePrediction(null, execution);
        assertEquals(Arrays.asList("psi.spellparam.target"), reads);
        values[0] = EntityListWrapper.make(Arrays.asList(item));
        reads.clear();
        ((IClientPredictable) mass).executePrediction(null, execution);
        assertEquals(Arrays.asList("psi.spellparam.target"), reads);
        // Test client mass identity once without leaving server MP work queued.
        player.worldObj.isRemote = true;
        try {
            values[0] = EntityListWrapper.make(Arrays.asList(player, player, item));
            double x = player.motionX;
            ((IClientPredictable) mass).executePrediction(null, execution);
            assertEquals(x + 0.3, player.motionX, 1e-12);
        } finally {
            player.worldObj.isRemote = false;
        }
    }
}
