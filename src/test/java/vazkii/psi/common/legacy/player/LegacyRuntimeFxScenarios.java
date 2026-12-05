package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldManager;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.RegionFileCache;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.common.CommonProxy;
import vazkii.psi.common.core.handler.ContributorSpellCircleHandler;
import vazkii.psi.common.entity.EntitySpellGrenade;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.ItemSpellDrive;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.item.component.ItemCADColorizer;
import vazkii.psi.common.player.PlayerPsiState;
import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.fixture.runtime.EnergyServerFixture;
import vazkii.psi.fixture.runtime.PlayerFixture;

public final class LegacyRuntimeFxScenarios {

    public static void run(String scenario, File directory) {
        Psi.INSTANCE.preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        CommonProxy previous = Psi.proxy;
        try {
            switch (scenario) {
                case "runtime-fx-colors":
                    colors();
                    break;
                case "runtime-fx-grenade":
                    grenade(EnergyServerFixture.player(directory));
                    break;
                case "runtime-fx-loopcast":
                    loopcast(EnergyServerFixture.player(directory));
                    break;
                case "runtime-fx-ring":
                    ring(PlayerFixture.world(directory));
                    break;
                default:
                    throw new IllegalArgumentException(scenario);
            }
        } finally {
            Psi.proxy = previous;
            EnergyServerFixture.cleanup();
            RegionFileCache.clearRegionFileReferences();
        }
    }

    private static void colors() {
        float[] time = { 0F };
        Psi.proxy = new CommonProxy() {

            @Override
            public float colorizerTime() {
                return time[0];
            }
        };
        ItemStack bare = new ItemStack(ModCADItem.CAD);
        assertEquals(ICADColorizer.DEFAULT_SPELL_COLOR, CADComponentLookup.color(bare));
        assertFalse(bare.hasTagCompound());
        assertEquals(0xFFFF0000, CADComponentLookup.color(ItemCAD.makeCAD(component("cad_colorizer_red"))));

        ItemStack rainbow = component("cad_colorizer_rainbow");
        ItemStack rainbowCad = ItemCAD.makeCAD(rainbow);
        assertEquals(0xFFFF0000, CADComponentLookup.color(rainbowCad));
        time[0] = 50F;
        assertEquals(0xFF80FF00, CADComponentLookup.color(rainbowCad));
        assertEquals(CADComponentLookup.color(rainbow), CADComponentLookup.color(rainbowCad));

        ItemStack psi = component("cad_colorizer_psi");
        ItemStack psiCad = ItemCAD.makeCAD(psi);
        time[0] = 10F;
        assertEquals(0xFFB882FF, CADComponentLookup.color(psiCad));
        Properties contributors = new Properties();
        contributors.setProperty("caster", "#FF0000,#0000FF");
        ContributorSpellCircleHandler.load(contributors);
        psiCad.getTagCompound().setString(ItemCADColorizer.CONTRIBUTOR_TAG, "caster");
        ((ICADColorizer) psi.getItem()).setContributorName(psi, "caster");
        time[0] = 40F;
        assertEquals(0xFFC4003A, CADComponentLookup.color(psiCad));
        assertEquals(CADComponentLookup.color(psi), CADComponentLookup.color(psiCad));
    }

    private static void grenade(EntityPlayerMP fixture) {
        World world = fixture.worldObj;
        assertTrue(world.setBlock(4, 64, 4, Blocks.stone));
        List<String> sounds = new ArrayList<>();
        WorldManager listener = listenForSounds(fixture, sounds);
        try {
            EntitySpellGrenade grenade = new EntitySpellGrenade(world);
            grenade.setPosition(4.5D, 65.5D, 4.5D);
            grenade.motionY = -1D;
            for (int i = 0; i < 6; i++) grenade.onUpdate();
            assertEquals(65D, grenade.posY, "the grenade must have landed");
            assertEquals(Collections.singletonList("game.tnt.primed"), sounds);
        } finally {
            world.removeWorldAccess(listener);
        }
    }

    private static void loopcast(EntityPlayerMP fixture) {
        World world = fixture.worldObj;
        EntityPlayer player = PlayerFixture.player(world, "looper");
        ItemStack cad = ItemCAD.makeCAD(component("cad_assembly_creative"));
        loadBullet(cad, ModSpellItems.SPELL_BULLET_LOOP);
        player.inventory.setInventorySlotContents(0, cad);
        PsiPlayerProperties data = PsiPlayerProperties.get(player);
        data.state().availablePsi(1000);
        data.setLoopcastState(true, 0);
        List<String> sounds = new ArrayList<>();
        WorldManager listener = listenForSounds(fixture, sounds);
        try {
            for (int i = 1; i <= 10; i++) {
                tick(player);
                assertEquals(i / 5, data.loopcastAmount());
                assertEquals(i / 5, sounds.size(), "sound cadence at tick " + i);
            }
            List<String> expected = Arrays.asList("psi:loopcast", "psi:loopcast");
            assertEquals(expected, sounds);

            world.isRemote = true;
            for (int i = 0; i < 5; i++) tick(player);
            assertEquals(3, data.loopcastAmount(), "the client continued the loop");
            assertEquals(expected, sounds, "client prediction is silent");

            world.isRemote = false;
            data.setLoopcastState(false, 0);
            loadBullet(cad, ModSpellItems.SPELL_BULLET);
            data.setLoopcastState(true, 0);
            for (int i = 0; i < 5; i++) tick(player);
            assertFalse(data.loopcasting(), "a normal bullet does not continue the loop");
            assertEquals(expected, sounds, "a cast that ends the loop is silent");
        } finally {
            world.isRemote = false;
            world.removeWorldAccess(listener);
        }
    }

    private static void ring(World world) {
        world.isRemote = true;
        EntityPlayer player = PlayerFixture.player(world, "caster");
        ItemStack cad = ItemCAD.makeCAD(
            component("cad_assembly_iron"),
            component("cad_core_basic"),
            component("cad_socket_basic"),
            component("cad_colorizer_red"));
        ItemStack ring = new ItemStack(ModSpellItems.FLASH_RING);
        ItemSpellDrive.setSpell(ring, LegacyCADCastingScenarios.motionSpell());
        player.inventory.setInventorySlotContents(0, ring);
        player.inventory.setInventorySlotContents(1, cad);
        PlayerPsiState energy = PsiPlayerProperties.get(player).state();
        energy.availablePsi(1000);
        List<Integer> bursts = new ArrayList<>();
        Psi.proxy = new CommonProxy() {

            @Override
            public void spawnCastParticles(World castWorld, EntityPlayer caster, ItemStack castCad, int particles) {
                assertSame(world, castWorld);
                assertTrue(castWorld.isRemote);
                assertSame(player, caster);
                assertSame(cad, castCad);
                assertEquals(0xFFFF0000, CADComponentLookup.color(castCad));
                bursts.add(particles);
            }
        };
        CastListener listener = new CastListener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            assertSame(ring, ring.getItem().onItemRightClick(ring, world, player));
            assertEquals(0.3D, player.motionY, 1e-12, "right-click predicts Add Motion locally");
            assertEquals(Collections.singletonList(25), bursts);
            assertTrue(energy.availablePsi() < 1000, "the iron CAD paid for the cast");

            ModCADItem.CAD.setCADComponent(cad, component("cad_assembly_creative"));
            energy.availablePsi(1000);
            listener.particles = 7;
            ring.getItem().onItemRightClick(ring, world, player);
            assertEquals(Arrays.asList(25, 7), bursts, "a free creative cast honors the event count");
            assertEquals(1000, energy.availablePsi());

            listener.particles = 0;
            ring.getItem().onItemRightClick(ring, world, player);
            assertEquals(0.9D, player.motionY, 1e-12, "suppressing particles still allows prediction");
            assertEquals(Arrays.asList(25, 7), bursts);

            listener.particles = 5;
            listener.cancel = true;
            ring.getItem().onItemRightClick(ring, world, player);
            assertEquals(0.9D, player.motionY, 1e-12);
            assertEquals(Arrays.asList(25, 7), bursts, "canceled casts do not spawn a burst");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
    }

    private static void loadBullet(ItemStack cad, Item item) {
        ItemStack bullet = new ItemStack(item);
        ItemSpellDrive.setSpell(bullet, LegacyCADCastingScenarios.motionSpell());
        ISocketable.socketable(cad).setBulletInSocket(0, bullet);
    }

    private static void tick(EntityPlayer player) {
        FMLCommonHandler.instance().bus().post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    private static WorldManager listenForSounds(EntityPlayerMP fixture, List<String> sounds) {
        WorldManager listener = new WorldManager(fixture.mcServer, (WorldServer) fixture.worldObj) {

            @Override
            public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
                sounds.add(sound);
            }
        };
        fixture.worldObj.addWorldAccess(listener);
        return listener;
    }

    public static final class CastListener {

        int particles = -1;
        boolean cancel;

        @SubscribeEvent
        public void beforeCast(PreSpellCastEvent event) {
            if (particles >= 0) event.setParticles(particles);
            if (cancel) event.setCanceled(true);
        }
    }

    private static ItemStack component(String id) {
        return new ItemStack(ModCADComponents.get(id));
    }
}
