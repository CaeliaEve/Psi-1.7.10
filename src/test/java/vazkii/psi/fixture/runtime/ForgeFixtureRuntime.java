package vazkii.psi.fixture.runtime;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Bootstrap;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;

import com.google.common.collect.ImmutableBiMap;

import cpw.mods.fml.common.DummyModContainer;
import cpw.mods.fml.common.LoadController;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModMetadata;
import cpw.mods.fml.relauncher.FMLInjectionData;
import cpw.mods.fml.relauncher.FMLRelaunchLog;
import cpw.mods.fml.relauncher.Side;

import vazkii.psi.common.player.PsiPlayerProperties;
import vazkii.psi.common.legacy.player.LegacyAssemblerAndSpellScenarios;
import vazkii.psi.common.legacy.player.LegacyCADCastingScenarios;
import vazkii.psi.common.legacy.player.LegacyCADCostScenarios;
import vazkii.psi.common.legacy.player.LegacyCADItemScenarios;
import vazkii.psi.common.legacy.player.LegacyCADMagazineScenarios;
import vazkii.psi.common.legacy.player.LegacyCADMemoryScenarios;
import vazkii.psi.common.legacy.player.LegacyCADProgrammingScenarios;
import vazkii.psi.common.legacy.player.LegacyCADScenarios;
import vazkii.psi.common.legacy.player.LegacyCastSelectorScenarios;
import vazkii.psi.common.legacy.player.LegacyDamageHookScenarios;
import vazkii.psi.common.legacy.player.LegacyEnergyNetworkScenarios;
import vazkii.psi.common.legacy.player.LegacyEnergyRuntimeScenarios;
import vazkii.psi.common.legacy.player.LegacyEnergySelectionScenarios;
import vazkii.psi.common.legacy.player.LegacyLifecycleScenarios;
import vazkii.psi.common.legacy.player.LegacyProgrammerInteractionScenarios;
import vazkii.psi.common.legacy.player.LegacyProgrammerNetworkScenarios;
import vazkii.psi.common.legacy.player.LegacyProgrammerTileScenarios;
import vazkii.psi.common.legacy.player.LegacyPsimetalEquipmentScenarios;
import vazkii.psi.common.legacy.player.LegacyRuntimeFxScenarios;
import vazkii.psi.common.legacy.player.LegacySocketableNetworkScenarios;
import vazkii.psi.common.legacy.player.LegacySpellItemScenarios;
import vazkii.psi.common.legacy.player.LegacySpellPieceRegressionScenarios;
import vazkii.psi.common.legacy.player.LegacyStage3BScenarios;
import vazkii.psi.common.legacy.player.LegacyStageOneRegistrationScenario;
import vazkii.psi.common.legacy.player.LegacySurvivalProgressionScenarios;
import vazkii.psi.common.legacy.player.LegacyVectorAdapterScenarios;
import vazkii.psi.common.legacy.player.LegacyVisualScenarios;

public final class ForgeFixtureRuntime {

    public static void run(String scenario, File directory) throws Exception {
        set(FMLRelaunchLog.class, null, "side", Side.SERVER);
        set(FMLRelaunchLog.class, null, "minecraftHome", directory);
        assertSame(
            ForgeFixtureRuntime.class.getClassLoader(),
            cpw.mods.fml.common.asm.transformers.EventSubscriptionTransformer.class.getClassLoader());
        EntityConstructing constructing = EntityConstructing.class.getConstructor()
            .newInstance();
        Clone clone = Clone.class.getConstructor()
            .newInstance();
        assertNotSame(
            constructing.getListenerList(),
            clone.getListenerList(),
            "Official event transformation required");
        Method build = FMLInjectionData.class.getDeclaredMethod("build", File.class, LaunchClassLoader.class);
        build.setAccessible(true);
        build.invoke(null, directory, ForgeFixtureRuntime.class.getClassLoader());
        Loader.injectData(FMLInjectionData.data());
        Loader loader = Loader.instance();
        LoadController controller = new LoadController(loader);
        // Vanilla bootstraps before FML installs its controller; null chooses minecraft: keys.
        set(loader, "modController", null);
        Bootstrap.func_151354_b();
        assertNotNull(net.minecraft.init.Blocks.fire);
        assertSame(net.minecraft.init.Blocks.fire, net.minecraft.block.Block.blockRegistry.getObject("minecraft:fire"));
        assertFalse(net.minecraft.block.Block.blockRegistry.containsKey("Minecraft:fire"));
        set(loader, "modController", controller);
        ModMetadata metadata = new ModMetadata();
        metadata.modId = "psi";
        metadata.name = "Psi fixture";
        metadata.version = "1";
        DummyModContainer owner = new DummyModContainer(metadata);
        set(controller, "activeContainer", owner);
        // Mirror FML's instance lookup and proxy injection before invoking preInit.
        vazkii.psi.Psi.INSTANCE = new vazkii.psi.Psi();
        set(controller, "modObjectList", ImmutableBiMap.of(owner, vazkii.psi.Psi.INSTANCE));
        vazkii.psi.Psi.proxy = new vazkii.psi.common.CommonProxy();
        if (scenario.equals("environment")) return;
        if (scenario.equals("stage1a-registration")) {
            LegacyStageOneRegistrationScenario.run(directory, owner);
            return;
        }
        if (scenario.startsWith("stage1b-")) {
            LegacySurvivalProgressionScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("stage3b-")) {
            LegacyStage3BScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("mechanics-")) {
            LegacyAssemblerAndSpellScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("spell-piece-regression-")) {
            LegacySpellPieceRegressionScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("runtime-fx-")) {
            LegacyRuntimeFxScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("psimetal-")) {
            LegacyPsimetalEquipmentScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("programmer-network-")) {
            LegacyProgrammerNetworkScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("programmer-interaction-")) {
            LegacyProgrammerInteractionScenarios.run(scenario, directory);
            return;
        }
        if (scenario.equals("vector-adapters")) {
            LegacyVectorAdapterScenarios.run(directory);
            return;
        }
        if (scenario.startsWith("cast-selectors-")) {
            LegacyCastSelectorScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("damage-hook-")) {
            LegacyDamageHookScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("energy-network-")) {
            LegacyEnergyNetworkScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("socketable-network-")) {
            LegacySocketableNetworkScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("energy-runtime-")) {
            LegacyEnergyRuntimeScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("energy-selection-")) {
            LegacyEnergySelectionScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-memory-")) {
            LegacyCADMemoryScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("spell-items-")) {
            LegacySpellItemScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("visual-")) {
            LegacyVisualScenarios.run(scenario);
            return;
        }
        if (scenario.startsWith("programmer-tile-")) {
            LegacyProgrammerTileScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-magazine-")) {
            LegacyCADMagazineScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-casting-")) {
            LegacyCADCastingScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-programming-")) {
            LegacyCADProgrammingScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-cost-")) {
            LegacyCADCostScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-") && !scenario.startsWith("cad-components-")) {
            LegacyCADItemScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("cad-components-")) {
            LegacyCADScenarios.run(scenario, directory);
            return;
        }
        if (scenario.startsWith("lifecycle-")) {
            LegacyLifecycleScenarios.run(scenario, directory);
            return;
        }
        World world = PlayerFixture.world(directory);
        EntityPlayer oldPlayer = PlayerFixture.player(world, "old");
        EntityPlayer newPlayer = PlayerFixture.player(world, "new");
        if (scenario.equals("owners")) {
            PsiPlayerProperties oldData = PsiPlayerProperties.attach(oldPlayer);
            assertSame(oldData, PsiPlayerProperties.attach(oldPlayer));
            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
            assertSame(oldPlayer, oldData.boundPlayer());
            oldData.state()
                .availablePsi(100);
            NBTTagCompound nested = new NBTTagCompound();
            nested.setInteger("addon", 8);
            oldData.getCustomData()
                .setTag("nested", nested);
            oldData.init(oldPlayer, world);
            assertEquals(
                100,
                oldData.state()
                    .availablePsi());
            assertEquals(
                8,
                oldData.getCustomData()
                    .getCompoundTag("nested")
                    .getInteger("addon"));
            PsiPlayerProperties newData = PsiPlayerProperties.attach(newPlayer);
            newData.copyFrom(oldData);
            assertEquals(
                oldData.state()
                    .write(),
                newData.state()
                    .write());
            assertSame(newPlayer, newData.boundPlayer());
            assertEquals(
                100,
                newData.state()
                    .availablePsi());
            newData.state()
                .availablePsi(50);
            newData.getCustomData()
                .getCompoundTag("nested")
                .setInteger("addon", 9);
            assertEquals(
                100,
                oldData.state()
                    .availablePsi());
            assertEquals(
                8,
                oldData.getCustomData()
                    .getCompoundTag("nested")
                    .getInteger("addon"));
            oldData.state()
                .availablePsi(200);
            oldData.getCustomData()
                .getCompoundTag("nested")
                .setInteger("addon", 7);
            assertEquals(
                50,
                newData.state()
                    .availablePsi());
            assertEquals(
                9,
                newData.getCustomData()
                    .getCompoundTag("nested")
                    .getInteger("addon"));
            oldData.init(newPlayer, world);
            assertSame(oldData, PsiPlayerProperties.get(oldPlayer));
            assertSame(newPlayer, oldData.boundPlayer(), "get must never rebind shared properties");
            assertThrows(IllegalArgumentException.class, () -> oldData.init(null, world));
            assertThrows(
                IllegalArgumentException.class,
                () -> oldData.init(new net.minecraft.entity.item.EntityItem(world), world));
        } else if (scenario.equals("collision")) {
            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
            oldPlayer.registerExtendedProperties(PsiPlayerProperties.KEY, new IExtendedEntityProperties() {

                public void init(net.minecraft.entity.Entity entity, World ownerWorld) {}

                public void saveNBTData(NBTTagCompound tag) {}

                public void loadNBTData(NBTTagCompound tag) {}
            });
            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.get(oldPlayer));
            assertThrows(IllegalStateException.class, () -> PsiPlayerProperties.attach(oldPlayer));
            assertNull(oldPlayer.getExtendedProperties(PsiPlayerProperties.KEY + "1"));
        } else throw new IllegalArgumentException(scenario);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        set(target.getClass(), target, name, value);
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
