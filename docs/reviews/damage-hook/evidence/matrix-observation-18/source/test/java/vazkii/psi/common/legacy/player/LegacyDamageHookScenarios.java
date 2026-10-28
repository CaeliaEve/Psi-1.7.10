package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

/** Assertions run in the LaunchClassLoader after native Forge bootstrap. */
public final class LegacyDamageHookScenarios {

    public static void run(String scenario, File directory) throws Exception {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(), directory));
        try {
            EntityPlayerMP player = LegacyEnergyServerFixture.player(directory);
            PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
            properties.state().availablePsi(1000);
            player.setHealth(20F);
            assertTrue(player.attackEntityFrom(new DamageSource("psi_test"), 4F));
            assertEquals(600, properties.state().availablePsi());
            assertEquals(16F, player.getHealth());
            assertEquals(20, properties.state().regenCooldown());
            assertEquals(600,
                player.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
                    .getCompoundTag("PsiData").getInteger("availablePsi"));
            LegacyEnergyServerFixture.cleanup();
            LegacyDamageHookMatrix.run(directory);
        } finally {
            net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
            LegacyEnergyServerFixture.cleanup();
        }
    }
}
