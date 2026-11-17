package vazkii.psi.common.core.handler;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public final class PsiConfig {

    private static boolean magiPsiClientSide;
    private static int spellCacheSize = 200;
    private static int cadHarvestLevel = 3;
    private static boolean psiBarOnRight = true;
    private static boolean contextSensitiveBar = true;
    private static boolean pauseGameInProgrammer = true;
    private static boolean letterNumberGridCoordinates;

    private PsiConfig() {}

    public static void load(File file) {
        Configuration config = new Configuration(file);
        config.load();
        magiPsiClientSide = config.getBoolean(
            "magiPsiClientSide",
            "common",
            false,
            "Disable server-side spell effects for client-only Magical Psi style setups.");
        spellCacheSize = config.getInt(
            "spellCacheSize",
            "common",
            200,
            0,
            Integer.MAX_VALUE,
            "Maximum number of compiled spell documents retained by the legacy cache.");
        cadHarvestLevel = config.getInt(
            "cadHarvestLevel",
            "common",
            3,
            0,
            255,
            "CAD harvest tier for block-breaking spells. Default 3 (diamond); higher tiers use native diamond tools.");
        psiBarOnRight = config.getBoolean(
            "psiBarOnRight",
            "client",
            true,
            "Render the Psi bar on the right side of the HUD.");
        contextSensitiveBar = config.getBoolean(
            "contextSensitiveBar",
            "client",
            true,
            "Hide a full Psi bar while holding an item that does not use Psi.");
        pauseGameInProgrammer = config.getBoolean(
            "pauseGameInProgrammer",
            "client",
            true,
            "Pause singleplayer while the Spell Programmer screen is open.");
        letterNumberGridCoordinates = config.getBoolean(
            "letterNumberGridCoordinates",
            "client",
            false,
            "Display Programmer grid coordinates as letters and numbers.");
        if (config.hasChanged()) config.save();
    }

    public static boolean magiPsiClientSide() {
        return magiPsiClientSide;
    }

    public static int spellCacheSize() {
        return spellCacheSize;
    }

    public static int cadHarvestLevel() {
        return cadHarvestLevel;
    }

    public static boolean psiBarOnRight() {
        return psiBarOnRight;
    }

    public static boolean contextSensitiveBar() {
        return contextSensitiveBar;
    }

    public static boolean pauseGameInProgrammer() {
        return pauseGameInProgrammer;
    }

    public static boolean letterNumberGridCoordinates() {
        return letterNumberGridCoordinates;
    }
}
