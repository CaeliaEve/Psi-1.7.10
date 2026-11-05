package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.Psi;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModSpellItems;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.spell.SpellMetadata;

/** Native CAD items and Forge stat events, including the public acceptor extension contract. */
public final class LegacyCADCostScenarios {

    public static void run(String scenario, File directory) {
        new Psi().preInit(new FMLPreInitializationEvent(new cpw.mods.fml.common.discovery.ASMDataTable(), directory));
        ItemStack cad = ItemCAD.makeCAD(
            new ItemStack(ModCADComponents.get("cad_assembly_iron")),
            new ItemStack(ModCADComponents.get("cad_core_basic")),
            new ItemStack(ModCADComponents.get("cad_socket_basic")));
        StatLimits limits = new StatLimits(cad);
        MinecraftForge.EVENT_BUS.register(limits);
        try {
            if (scenario.equals("cad-cost-limits")) limits(cad, limits);
            else if (scenario.equals("cad-cost-efficiency")) efficiency(cad, limits);
            else throw new IllegalArgumentException(scenario);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(limits);
        }
        System.out.println("CAD_COST_EVIDENCE scenario=" + scenario + " actual CAD/preInit/Forge stat events");
    }

    private static void limits(ItemStack cad, StatLimits limits) {
        SpellMetadata metadata = new SpellMetadata();
        metadata.setStat(EnumSpellStat.COMPLEXITY, 3);
        metadata.setStatMultiplier(EnumSpellStat.COMPLEXITY, 0.5);
        metadata.setStat(EnumSpellStat.POTENCY, 4);
        metadata.setStat(EnumSpellStat.PROJECTION, 5);
        metadata.setStat(EnumSpellStat.BANDWIDTH, 6);
        metadata.setStat(EnumSpellStat.COST, Integer.MAX_VALUE);
        limits.values.put(EnumCADStat.COMPLEXITY, 2);
        limits.values.put(EnumCADStat.POTENCY, 4);
        limits.values.put(EnumCADStat.PROJECTION, 5);
        limits.values.put(EnumCADStat.BANDWIDTH, 6);
        assertTrue(metadata.evaluateAgainst(cad), "all targeted limits allow the spell despite enormous COST");
        assertEquals(1, metadata.getStat(EnumSpellStat.COMPLEXITY));
        limits.values.put(EnumCADStat.COMPLEXITY, 1);
        assertFalse(metadata.evaluateAgainst(cad), "the actual 1.5 requirement rounds up to 2 for admission");
        limits.values.put(EnumCADStat.COMPLEXITY, -1);
        assertTrue(metadata.evaluateAgainst(cad), "Forge listeners can grant unlimited complexity");
        limits.values.put(EnumCADStat.POTENCY, 3);
        assertFalse(metadata.evaluateAgainst(cad));
        limits.values.put(EnumCADStat.POTENCY, -1);
        limits.values.put(EnumCADStat.PROJECTION, 4);
        assertFalse(metadata.evaluateAgainst(cad));
        limits.values.put(EnumCADStat.PROJECTION, -1);
        limits.values.put(EnumCADStat.BANDWIDTH, 5);
        assertFalse(metadata.evaluateAgainst(cad));
        limits.values.put(EnumCADStat.BANDWIDTH, -1);
        assertTrue(metadata.evaluateAgainst(cad));
        assertFalse(metadata.evaluateAgainst(null));
        assertFalse(metadata.evaluateAgainst(new ItemStack(ModSpellItems.SPELL_BULLET)));
    }

    private static void efficiency(ItemStack cad, StatLimits limits) {
        ItemStack bullet = new ItemStack(ModSpellItems.SPELL_BULLET);
        ItemStack discounted = new ItemStack(new DiscountProvider(true));
        ItemStack nonContainer = new ItemStack(new DiscountProvider(false));
        limits.values.put(EnumCADStat.EFFICIENCY, 150);
        assertEquals(66, ItemCAD.getRealCost(cad, bullet, 100));
        assertEquals(50, ItemCAD.getRealCost(cad, discounted, 100));
        assertEquals(66, ItemCAD.getRealCost(cad, nonContainer, 100));
        assertEquals(66, ItemCAD.getRealCost(cad, null, 100));
        limits.values.put(EnumCADStat.EFFICIENCY, 0);
        assertEquals(100, ItemCAD.getRealCost(cad, discounted, 100));
        limits.values.put(EnumCADStat.EFFICIENCY, -1);
        assertEquals(-1, ItemCAD.getRealCost(cad, discounted, 100));
        assertEquals(100, ItemCAD.getRealCost(null, discounted, 100));
        assertEquals(100, ItemCAD.getRealCost(bullet, discounted, 100));
    }

    public static final class StatLimits {

        private final ItemStack cad;
        private final Map<EnumCADStat, Integer> values = new EnumMap<>(EnumCADStat.class);

        StatLimits(ItemStack cad) {
            this.cad = cad;
        }

        @SubscribeEvent
        public void stat(CADStatEvent event) {
            if (event.getCad() == cad && values.containsKey(event.getStat())) {
                event.setStatValue(values.get(event.getStat()));
            }
        }
    }

    private static final class DiscountProvider extends Item implements ISpellAcceptor.Provider {

        private final boolean container;

        DiscountProvider(boolean container) {
            this.container = container;
        }

        @Override
        public ISpellAcceptor getSpellAcceptor(ItemStack stack) {
            return new ISpellAcceptor() {

                @Override
                public void setSpell(EntityPlayer player, SpellDocument spell) {}

                @Override
                public SpellDocument getSpell() {
                    return null;
                }

                @Override
                public boolean castableFromSocket() {
                    return container;
                }

                @Override
                public double getCostModifier() {
                    return 0.75;
                }
            };
        }
    }
}
