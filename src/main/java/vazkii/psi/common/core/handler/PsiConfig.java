package vazkii.psi.common.core.handler;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public final class PsiConfig {

    private static int cadHarvestLevel = 3;

    private PsiConfig() {}

    public static void load(File file) {
        Configuration config = new Configuration(file);
        config.load();
        cadHarvestLevel = config.getInt(
            "cadHarvestLevel",
            "common",
            3,
            0,
            255,
            "CAD harvest tier for block-breaking spells. Default 3 (diamond); higher tiers use native diamond tools.");
        if (config.hasChanged()) config.save();
    }

    public static int cadHarvestLevel() {
        return cadHarvestLevel;
    }
}
