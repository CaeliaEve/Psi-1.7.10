package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityList;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import vazkii.psi.Psi;
import vazkii.psi.common.block.base.ModConjuredBlock;
import vazkii.psi.common.item.base.ModPsimetalItems;
import vazkii.psi.common.item.base.PsiCreativeTab;

public final class LegacyStageOneRegistrationScenario {

    public static void run(File directory, ModContainer owner) throws Exception {
        Psi.INSTANCE.preInit(new FMLPreInitializationEvent(new ASMDataTable(), directory));
        assertEquals("psi:psimetal_pickaxe", Item.itemRegistry.getNameForObject(ModPsimetalItems.PSIMETAL_PICKAXE));
        assertEquals("psi:psimetal_exosuit_boots", Item.itemRegistry.getNameForObject(ModPsimetalItems.EXOSUIT_BOOTS));
        if ("1.8".equals(System.getProperty("java.specification.version"))) {
            assertEquals("PSIMETAL", ModPsimetalItems.PSIMETAL_PICKAXE.getToolMaterialName());
            assertEquals("PSIMETAL", ModPsimetalItems.EXOSUIT_BOOTS.getArmorMaterial().name());
        }

        String[] entityIds = { "spell_projectile", "spell_circle", "spell_grenade", "spell_charge", "spell_mine" };
        for (int id = 0; id < entityIds.length; id++) {
            EntityRegistry.EntityRegistration entity = EntityRegistry.instance().lookupModSpawn(owner, id);
            assertNotNull(entity, entityIds[id]);
            assertSame(owner, entity.getContainer());
            assertEquals(entityIds[id], entity.getEntityName());
            assertEquals("psi." + entityIds[id], EntityList.classToStringMapping.get(entity.getEntityClass()));
        }

        PsiCreativeTab tab = PsiCreativeTab.INSTANCE;
        List<ItemStack> stacks = new ArrayList<>();
        tab.displayAllReleventItems(stacks);
        Set<Item> listed = new HashSet<>();
        for (ItemStack stack : stacks) listed.add(stack.getItem());
        Set<String> labels = new HashSet<>();
        int blocks = 0;
        for (Object entry : Block.blockRegistry) {
            Block block = (Block) entry;
            if (!Block.blockRegistry.getNameForObject(block).startsWith("psi:")) continue;
            assertSame(tab, block.getCreativeTabToDisplayOn(), block.getUnlocalizedName());
            labels.add(block.getUnlocalizedName() + ".name");
            blocks++;
        }
        assertEquals(12, blocks);
        assertNull(Item.getItemFromBlock(ModConjuredBlock.BLOCK));
        Set<Item> registered = new HashSet<>();
        for (Object entry : Item.itemRegistry) {
            Item item = (Item) entry;
            if (!Item.itemRegistry.getNameForObject(item).startsWith("psi:")) continue;
            registered.add(item);
            labels.add(item.getUnlocalizedName(new ItemStack(item)) + ".name");
        }
        assertFalse(registered.isEmpty());
        assertEquals(registered, listed);
        assertTrue(listed.contains(tab.getTabIconItem()));

        labels.add(tab.getTranslatedTabLabel());
        labels.add("key.categories.psi");
        labels.add("psimisc.keybind");
        labels.add("psimisc.programmer_waiting");
        labels.add("psi.book.name");
        String[] locales = { "de_DE", "en_US", "fr_FR", "ja_JP", "ko_KR", "pt_BR", "ru_RU", "vi_VN", "zh_CN", "zh_TW" };
        for (String locale : locales) {
            Properties lang = new Properties();
            try (InputStream file = LegacyStageOneRegistrationScenario.class
                .getResourceAsStream("/assets/psi/lang/" + locale + ".lang")) {
                assertNotNull(file, locale);
                lang.load(new InputStreamReader(file, StandardCharsets.UTF_8));
            }
            for (String label : labels) assertFalse(lang.getProperty(label, "").trim().isEmpty(), locale + ": " + label);
        }
    }
}
