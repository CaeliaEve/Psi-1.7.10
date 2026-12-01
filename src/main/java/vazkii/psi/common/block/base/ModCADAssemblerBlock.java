package vazkii.psi.common.block.base;

import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraftforge.oredict.ShapedOreRecipe;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.Psi;
import vazkii.psi.common.block.BlockCADAssembler;
import vazkii.psi.common.block.tile.TileCADAssembler;
import vazkii.psi.common.block.CADAssemblerGuiHandler;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.PsiCreativeTab;

/** Registration and legacy crafting recipes for the CAD assembler. */
public final class ModCADAssemblerBlock {

    public static final int GUI_ID = 7;
    public static final BlockCADAssembler BLOCK = new BlockCADAssembler();
    private static boolean registered;

    private ModCADAssemblerBlock() {}

    public static synchronized void register() {
        if (registered) return;
        ModContainer owner = Loader.instance().activeModContainer();
        if (owner == null || !"psi".equals(owner.getModId())) {
            throw new IllegalStateException("CAD assembler registration requires the active psi mod container");
        }
        BLOCK.setCreativeTab(PsiCreativeTab.INSTANCE);
        GameRegistry.registerBlock(BLOCK, ItemBlock.class, "cad_assembler");
        GameRegistry.registerTileEntity(TileCADAssembler.class, "psi:cad_assembler");
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(BLOCK), "IPI", "I I", " I ", 'I', "ingotIron",
            'P', Blocks.piston));
        addAssemblyRecipe("cad_assembly_iron", "III", "I  ", "ingotIron");
        addAssemblyRecipe("cad_assembly_gold", "III", "I  ", "ingotGold");
        addAssemblyRecipe("cad_assembly_psimetal", "III", "I  ", "ingotPsimetal");
        addAssemblyRecipe("cad_assembly_ebony_psimetal", "III", "I  ", "ingotEbonyPsimetal");
        addAssemblyRecipe("cad_assembly_ivory_psimetal", "III", "I  ", "ingotIvoryPsimetal");
        if (Psi.INSTANCE != null) {
            cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(Psi.INSTANCE,
                new CADAssemblerGuiHandler());
        }
        registered = true;
    }

    private static void addAssemblyRecipe(String itemName, String top, String bottom, Object ingredient) {
        Item item = ModCADComponents.get(itemName);
        if (item != null) GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(item), top, bottom, 'I', ingredient));
    }
}
