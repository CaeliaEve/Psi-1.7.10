package vazkii.psi.common.block.base;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.block.BlockConjured;
import vazkii.psi.common.block.tile.TileConjured;
import vazkii.psi.common.item.base.PsiCreativeTab;

public final class ModConjuredBlock {

    public static final BlockConjured BLOCK = new BlockConjured();
    private static boolean registered;

    private ModConjuredBlock() {}

    public static synchronized void register() {
        if (registered) return;
        ModContainer owner = Loader.instance()
            .activeModContainer();
        if (owner == null || !"psi".equals(owner.getModId()))
            throw new IllegalStateException("Conjured registration requires the active psi mod container");
        BLOCK.setCreativeTab(PsiCreativeTab.INSTANCE);
        GameRegistry.registerBlock(BLOCK, null, "conjured");
        GameRegistry.registerTileEntity(TileConjured.class, "psi:conjured");
        if (GameRegistry.findBlock("psi", "conjured") != BLOCK || GameRegistry.findItem("psi", "conjured") != null)
            throw new IllegalStateException("Conjured must be registered without an item in the psi namespace");
        registered = true;
    }
}
