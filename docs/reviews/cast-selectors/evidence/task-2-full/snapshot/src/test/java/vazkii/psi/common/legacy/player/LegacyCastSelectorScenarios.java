package vazkii.psi.common.legacy.player;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.item.base.ModCADItem;
import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.legacy.spell.SpellDocument;
import vazkii.psi.common.legacy.spell.SpellDocumentCodec;
import vazkii.psi.common.spell.CompiledSpell;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellCastContext;
import vazkii.psi.common.spell.SpellCompilationException;
import vazkii.psi.common.spell.SpellCompiler;
import vazkii.psi.common.spell.SpellMetadata;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.SpellRuntimeException;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Real player, inventory, CAD and Forge-event scenarios for source context selectors. */
public final class LegacyCastSelectorScenarios {

    private static final String TARGET = "psi.spellparam.target";
    private static final String[] IDS = { "psi:selector_caster", "psi:selector_focal_point",
        "psi:selector_loopcast_index", "psi:selector_sneak_status", "psi:selector_time", "psi:selector_caster_energy",
        "psi:selector_caster_battery" };
    private static final Class<?>[] TYPES = { EntityPlayer.class, Entity.class, Double.class, Double.class,
        Double.class, Double.class, Double.class };

    private LegacyCastSelectorScenarios() {}

    public static void run(String scenario, File directory) throws Exception {
        preInit(directory);
        if (scenario.equals("cast-selectors-context")) context(directory);
        else if (scenario.equals("cast-selectors-player-state")) playerState(directory);
        else if (scenario.equals("cast-selectors-cad-values")) cadValues(directory);
        else if (scenario.equals("cast-selectors-cad-errors")) cadErrors(directory);
        else if (scenario.equals("cast-selectors-contracts")) contracts(directory);
        else throw new IllegalArgumentException(scenario);
    }

    // Detects cached/global players or focal points, ignored signed loop indices, and changed legacy-entry defaults.
    private static void context(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer first = LegacyPlayerFixture.player(world, "first");
        EntityPlayer second = LegacyPlayerFixture.player(world, "second");
        EntityItem focal = new EntityItem(world, 1, 2, 3, new ItemStack(ModCADItem.CAD));
        CompiledSpell caster = compileSelector("psi:selector_caster");
        CompiledSpell focalPoint = compileSelector("psi:selector_focal_point");
        CompiledSpell loopcast = compileSelector("psi:selector_loopcast_index");

        assertSame(first, result(caster, new SpellCastContext(first)));
        assertSame(first, result(focalPoint, new SpellCastContext(first)));
        assertSame(focal, result(focalPoint, new SpellCastContext(first, focal, 0)));
        assertSame(second, result(caster, new SpellCastContext(second)));
        assertSame(first, result(caster, new SpellCastContext(first)));

        for (int value : new int[] { 0, 7, -3, Integer.MIN_VALUE, Integer.MAX_VALUE }) {
            assertEquals(
                (double) value,
                result(loopcast, new SpellCastContext(first, focal, value)),
                String.valueOf(value));
        }
        assertEquals(0D, result(loopcast));
    }

    // Detects inverted sneaking values, stale energy snapshots, signed-value coercion, and selector-side state writes.
    private static void playerState(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer player = LegacyPlayerFixture.player(world, "state");
        PsiPlayerProperties properties = PsiPlayerProperties.attach(player);
        CompiledSpell sneak = compileSelector("psi:selector_sneak_status");
        CompiledSpell energy = compileSelector("psi:selector_caster_energy");

        player.setSneaking(false);
        assertEquals(1D, result(sneak, new SpellCastContext(player)));
        player.setSneaking(true);
        assertEquals(0D, result(sneak, new SpellCastContext(player)));
        player.setSneaking(false);
        assertEquals(1D, result(sneak, new SpellCastContext(player)));

        ItemStack[] inventory = player.inventory.mainInventory.clone();
        for (int value : new int[] { 0, -17, Integer.MIN_VALUE, Integer.MAX_VALUE }) {
            properties.state()
                .availablePsi(value);
            NBTTagCompound before = properties.state()
                .write();
            assertEquals((double) value, result(energy, new SpellCastContext(player)), String.valueOf(value));
            assertEquals(
                before,
                properties.state()
                    .write(),
                String.valueOf(value));
            assertArrayEquals(inventory, player.inventory.mainInventory, String.valueOf(value));
        }
    }

    // Detects NBT-allocation reads, stored-balance substitution, missing live event reads, or hotbar-only lookup.
    private static void cadValues(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer player = LegacyPlayerFixture.player(world, "cad-values");
        PsiPlayerProperties.attach(player);
        CompiledSpell time = compileSelector("psi:selector_time");
        CompiledSpell battery = compileSelector("psi:selector_caster_battery");
        ItemStack cad = ItemCAD.makeCAD();
        player.inventory.setInventorySlotContents(20, cad);

        assertFalse(cad.hasTagCompound());
        assertFalse(PsiAPI.canCADBeUpdated(player), "read must not use the hotbar update gate");
        assertEquals(0D, result(time, new SpellCastContext(player)));
        assertFalse(cad.hasTagCompound(), "zero time read must not allocate NBT");

        cad.setTagCompound(new NBTTagCompound());
        cad.getTagCompound()
            .setInteger("time", 37);
        NBTTagCompound source = SpellDocumentCodec.write(selectorDocument("psi:selector_time"));
        NBTTagCompound sourceBefore = (NBTTagCompound) source.copy();
        CompiledSpell roundTripped = assertDoesNotThrow(
            () -> new SpellCompiler(BasicSpellPieces.registry()).compile(SpellDocumentCodec.read(source)));
        assertEquals(sourceBefore, source, "codec read must not mutate the source snapshot");
        List<String> output = new ArrayList<>();
        assertEquals(
            37D,
            roundTripped.execute(new SpellCastContext(player), output::add)
                .result(5, 4));
        assertEquals(Collections.singletonList("37.0"), output);

        cad.getTagCompound()
            .setInteger("time", -41);
        assertEquals(-41D, result(time, new SpellCastContext(player)));
        cad.getTagCompound()
            .setInteger("time", Integer.MAX_VALUE);
        ((ICAD) cad.getItem()).incrementTime(cad);
        assertEquals((double) Integer.MIN_VALUE, result(time, new SpellCastContext(player)));

        ((ICAD) cad.getItem()).setCADComponent(cad, component("cad_battery_basic"));
        cad.getTagCompound()
            .setInteger("storedPsi", 13);
        NBTTagCompound before = (NBTTagCompound) cad.getTagCompound()
            .copy();
        ItemStack[] inventory = player.inventory.mainInventory.clone();
        assertEquals(100D, result(battery, new SpellCastContext(player)), "capacity differs from stored balance 13");
        assertEquals(before, cad.getTagCompound());
        assertArrayEquals(inventory, player.inventory.mainInventory);

        OverflowOverride listener = new OverflowOverride(137);
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            assertEquals(137D, result(battery, new SpellCastContext(player)));
            assertEquals(1, listener.calls);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }

        ItemStack replacement = ItemCAD.makeCAD(component("cad_battery_extended"));
        player.inventory.setInventorySlotContents(20, replacement);
        assertEquals(200D, result(battery, new SpellCastContext(player)));
        assertSame(replacement, player.inventory.getStackInSlot(20));
    }

    // Detects accepting absent/zero/ambiguous CADs, a battery error instead of zero, or poisoned reusable executions.
    private static void cadErrors(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer player = LegacyPlayerFixture.player(world, "cad-errors");
        CompiledSpell time = compileSelector("psi:selector_time");
        CompiledSpell battery = compileSelector("psi:selector_caster_battery");

        assertNoCad(time, player);
        assertEquals(0D, result(battery, new SpellCastContext(player)));

        ItemStack zero = ItemCAD.makeCAD();
        zero.stackSize = 0;
        player.inventory.setInventorySlotContents(4, zero);
        assertNoCad(time, player);
        assertEquals(0D, result(battery, new SpellCastContext(player)));
        assertFalse(zero.hasTagCompound());

        player.inventory.setInventorySlotContents(4, timedCad(11));
        player.inventory.setInventorySlotContents(31, timedCad(22));
        assertNoCad(time, player);
        assertEquals(0D, result(battery, new SpellCastContext(player)));

        player.inventory.setInventorySlotContents(31, null);
        assertEquals(11D, result(time, new SpellCastContext(player)), "same compiled spell must recover");
    }

    // Detects wrong registration/type/kind/metadata, parameters added to selectors, or broken legacy aliases.
    private static void contracts(File directory) {
        World world = LegacyPlayerFixture.world(directory);
        EntityPlayer player = LegacyPlayerFixture.player(world, "contracts");
        PsiPlayerProperties.attach(player)
            .state()
            .availablePsi(29);
        player.inventory.setInventorySlotContents(8, timedCad(37));
        PieceRegistry registry = BasicSpellPieces.registry();

        for (int i = 0; i < IDS.length; i++) {
            PieceBehavior behavior = registry.resolve(IDS[i]);
            assertNotNull(behavior, IDS[i]);
            assertEquals(PieceBehavior.Kind.SELECTOR, behavior.kind(), IDS[i]);
            assertEquals(TYPES[i], behavior.evaluationType(), IDS[i]);
            assertEquals(Collections.emptyList(), behavior.parameters(), IDS[i]);
            CompiledSpell compiled = compileSelector(IDS[i]);
            assertNotNull(result(compiled, new SpellCastContext(player)));
            assertEquals(
                1,
                compiled.metadata()
                    .complexity(),
                IDS[i]);
            assertEquals(
                2,
                compiled.metadata()
                    .bandwidth(),
                IDS[i]);
            assertEquals(
                0,
                compiled.metadata()
                    .potency(),
                IDS[i]);
            assertEquals(
                0,
                compiled.metadata()
                    .cost(),
                IDS[i]);
            assertEquals(
                0,
                compiled.metadata()
                    .projection(),
                IDS[i]);
        }

        CompiledSpell alias = compileSelector("_selector_loopcast_index");
        assertEquals(7D, result(alias, new SpellCastContext(player, player, 7)));

        registry.register("fixture:entity", consumer(Entity.class));
        registry.register("fixture:player", consumer(EntityPlayer.class));
        registry.register("fixture:number", consumer(Number.class));
        CompiledSpell entityConsumer = compile(registry, consumerDocument("fixture:entity", "psi:selector_caster"));
        assertSame(
            player,
            entityConsumer.execute(new SpellCastContext(player), ignored -> {})
                .result(5, 4));
        assertEquals(
            "psi.spellerror.invalidparam",
            assertThrows(
                SpellCompilationException.class,
                () -> compile(registry, consumerDocument("fixture:player", "psi:selector_focal_point"))).getMessage());
        assertEquals(
            "psi.spellerror.invalidparam",
            assertThrows(
                SpellCompilationException.class,
                () -> compile(registry, consumerDocument("fixture:number", "psi:selector_focal_point"))).getMessage());
    }

    private static void preInit(File directory) {
        new vazkii.psi.Psi().preInit(
            new cpw.mods.fml.common.event.FMLPreInitializationEvent(
                new cpw.mods.fml.common.discovery.ASMDataTable(),
                directory));
    }

    private static ItemStack component(String id) {
        ItemStack component = new ItemStack(ModCADComponents.get(id));
        assertNotNull(component.getItem(), id);
        return component;
    }

    private static ItemStack timedCad(int time) {
        ItemStack cad = ItemCAD.makeCAD();
        cad.setTagCompound(new NBTTagCompound());
        cad.getTagCompound()
            .setInteger("time", time);
        return cad;
    }

    private static void assertNoCad(CompiledSpell compiled, EntityPlayer player) {
        SpellRuntimeException failure = assertThrows(
            SpellRuntimeException.class,
            () -> compiled.execute(new SpellCastContext(player), ignored -> {}));
        assertEquals("psi.spellerror.nocad", failure.getMessage());
    }

    private static Object result(CompiledSpell compiled) {
        return compiled.execute(ignored -> {})
            .result(5, 4);
    }

    private static Object result(CompiledSpell compiled, SpellCastContext cast) {
        return compiled.execute(cast, ignored -> {})
            .result(5, 4);
    }

    private static CompiledSpell compileSelector(String id) {
        return assertDoesNotThrow(
            () -> compile(BasicSpellPieces.registry(), selectorDocument(id)),
            id + " must compile through the default registry");
    }

    private static CompiledSpell compile(PieceRegistry registry, SpellDocument document) {
        return new SpellCompiler(registry).compile(SpellDocumentCodec.read(SpellDocumentCodec.write(document)));
    }

    private static SpellDocument selectorDocument(String id) {
        SpellDocument document = new SpellDocument("selector", new UUID(0, 2));
        document.put(4, 4, piece("psi:trick_debug", TARGET, 4));
        document.put(5, 4, piece(id));
        return document;
    }

    private static SpellDocument consumerDocument(String consumer, String selector) {
        SpellDocument document = new SpellDocument("types", new UUID(0, 3));
        document.put(4, 4, piece(consumer, TARGET, 4));
        document.put(5, 4, piece(selector));
        return document;
    }

    private static PieceDocument piece(String id, Object... parameters) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("key", id);
        NBTTagCompound params = new NBTTagCompound();
        for (int i = 0; i < parameters.length; i += 2) {
            params.setInteger((String) parameters[i], (Integer) parameters[i + 1]);
        }
        data.setTag("params", params);
        return new PieceDocument(data);
    }

    private static PieceBehavior consumer(Class<?> type) {
        return new PieceBehavior() {

            private final List<SpellParameter> parameters = Collections
                .singletonList(new SpellParameter(TARGET, type, false, false));

            public Kind kind() {
                return Kind.TRICK;
            }

            public Class<?> evaluationType() {
                return Void.class;
            }

            public List<SpellParameter> parameters() {
                return parameters;
            }

            public void addToMetadata(PieceDocument piece, SpellMetadata metadata) {}

            public Object execute(PieceDocument piece, Execution execution) {
                execution.parameter(TARGET);
                return null;
            }
        };
    }

    public static final class OverflowOverride {

        final int value;
        int calls;

        OverflowOverride(int value) {
            this.value = value;
        }

        @SubscribeEvent
        public void onStat(CADStatEvent event) {
            if (event.getStat() == EnumCADStat.OVERFLOW) {
                event.setStatValue(value);
                calls++;
            }
        }
    }
}
