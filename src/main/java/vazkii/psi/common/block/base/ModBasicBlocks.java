package vazkii.psi.common.block.base;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBlock;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.registry.GameRegistry;
import vazkii.psi.common.item.base.PsiCreativeTab;

/** Native 1.7.10 registrations for Psi's nine material and plate blocks. */
public final class ModBasicBlocks {

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;

    public static final Block PSIDUST_BLOCK = material("psidust_block", false);
    public static final Block PSIMETAL_BLOCK = material("psimetal_block", false);
    public static final Block PSIGEM_BLOCK = material("psigem_block", false);
    public static final Block BLACK_PSIMETAL_PLATE = material("black_psimetal_plate", false);
    public static final Block LIT_BLACK_PSIMETAL_PLATE = material("lit_black_psimetal_plate", true);
    public static final Block WHITE_PSIMETAL_PLATE = material("white_psimetal_plate", false);
    public static final Block LIT_WHITE_PSIMETAL_PLATE = material("lit_white_psimetal_plate", true);
    public static final Block EBONY_PSIMETAL_BLOCK = material("ebony_psimetal_block", false);
    public static final Block IVORY_PSIMETAL_BLOCK = material("ivory_psimetal_block", false);

    private ModBasicBlocks() {}

    private static Block material(String path, boolean lit) {
        Block block = new BasicMaterialBlock();
        block.setBlockName("psi." + path);
        block.setBlockTextureName("psi:" + path);
        block.setHardness(5F);
        block.setResistance(10F);
        block.setStepSound(Block.soundTypeMetal);
        block.setHarvestLevel("pickaxe", 0);
        if (lit) block.setLightLevel(1F);
        BLOCKS.put(path, block);
        return block;
    }

    public static synchronized void register() {
        if (registered) return;
        ModContainer owner = Loader.instance().activeModContainer();
        if (owner == null || !"psi".equals(owner.getModId())) {
            throw new IllegalStateException("Basic block registration requires the active psi mod container");
        }
        for (Map.Entry<String, Block> entry : BLOCKS.entrySet()) {
            Block block = entry.getValue();
            block.setCreativeTab(PsiCreativeTab.INSTANCE);
            GameRegistry.registerBlock(block, ItemBlock.class, entry.getKey());
        }
        registered = true;
    }

    public static Map<String, Block> all() {
        return Collections.unmodifiableMap(BLOCKS);
    }

    private static final class BasicMaterialBlock extends Block {

        private BasicMaterialBlock() {
            super(Material.iron);
        }
    }
}
