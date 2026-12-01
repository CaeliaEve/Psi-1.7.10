package vazkii.psi.common.block.base;

import net.minecraft.item.Item;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.block.BlockProgrammer;
import vazkii.psi.common.block.tile.TileProgrammer;
import vazkii.psi.common.item.ItemBlockProgrammer;
import vazkii.psi.common.item.base.PsiCreativeTab;

public final class ModProgrammerBlock {

    public static final BlockProgrammer BLOCK = new BlockProgrammer();
    private static boolean registered;

    private ModProgrammerBlock() {}

    public static synchronized void register() {
        if (registered) return;
        ModContainer owner = Loader.instance()
            .activeModContainer();
        if (owner == null || !"psi".equals(owner.getModId())) {
            throw new IllegalStateException("Programmer registration requires the active psi mod container");
        }
        BLOCK.setCreativeTab(PsiCreativeTab.INSTANCE);
        GameRegistry.registerBlock(BLOCK, ItemBlockProgrammer.class, "programmer");
        GameRegistry.registerTileEntity(TileProgrammer.class, "psi:programmer");
        if (GameRegistry.findBlock("psi", "programmer") != BLOCK
            || GameRegistry.findItem("psi", "programmer") != Item.getItemFromBlock(BLOCK)) {
            throw new IllegalStateException("Programmer block and item must be registered in the psi namespace");
        }
        registered = true;
    }
}
