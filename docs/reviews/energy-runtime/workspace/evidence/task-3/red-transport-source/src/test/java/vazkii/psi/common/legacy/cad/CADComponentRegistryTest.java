package vazkii.psi.common.legacy.cad;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import vazkii.psi.api.cad.CADComponentDefinition;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;

class CADComponentRegistryTest {

    @Test
    void builtinDefinitionsPreserveAllStaticInputs() {
        CADComponentRegistry registry = CADComponentRegistry.loadBuiltin();
        check(
            registry,
            "psi:cad_assembly_creative",
            EnumCADComponent.ASSEMBLY,
            new int[] { -1, -1, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_creative");
        check(
            registry,
            "psi:cad_assembly_ebony_psimetal",
            EnumCADComponent.ASSEMBLY,
            new int[] { 90, 350, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_ebony_psimetal");
        check(
            registry,
            "psi:cad_assembly_gold",
            EnumCADComponent.ASSEMBLY,
            new int[] { 75, 175, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_gold");
        check(
            registry,
            "psi:cad_assembly_iron",
            EnumCADComponent.ASSEMBLY,
            new int[] { 70, 100, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_iron");
        check(
            registry,
            "psi:cad_assembly_ivory_psimetal",
            EnumCADComponent.ASSEMBLY,
            new int[] { 95, 320, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_ivory_psimetal");
        check(
            registry,
            "psi:cad_assembly_psimetal",
            EnumCADComponent.ASSEMBLY,
            new int[] { 85, 250, 0, 0, 0, 0, 0, 0 },
            null,
            "psi:item/cad_psimetal");
        check(
            registry,
            "psi:cad_battery_basic",
            EnumCADComponent.BATTERY,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 100 },
            null,
            null);
        check(
            registry,
            "psi:cad_battery_extended",
            EnumCADComponent.BATTERY,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 200 },
            null,
            null);
        check(
            registry,
            "psi:cad_battery_ultradense",
            EnumCADComponent.BATTERY,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 400 },
            null,
            null);
        check(
            registry,
            "psi:cad_colorizer_black",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF000000,
            null);
        check(
            registry,
            "psi:cad_colorizer_blue",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF0000FF,
            null);
        check(
            registry,
            "psi:cad_colorizer_brown",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF8B4513,
            null);
        check(
            registry,
            "psi:cad_colorizer_cyan",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF00FFFF,
            null);
        check(
            registry,
            "psi:cad_colorizer_empty",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF080808,
            null);
        check(
            registry,
            "psi:cad_colorizer_gray",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF808080,
            null);
        check(
            registry,
            "psi:cad_colorizer_green",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF00FF00,
            null);
        check(
            registry,
            "psi:cad_colorizer_light_blue",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFF9AC0CD,
            null);
        check(
            registry,
            "psi:cad_colorizer_light_gray",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFD3D3D3,
            null);
        check(
            registry,
            "psi:cad_colorizer_lime",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFBFFF00,
            null);
        check(
            registry,
            "psi:cad_colorizer_magenta",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFF00FF,
            null);
        check(
            registry,
            "psi:cad_colorizer_orange",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFF681F,
            null);
        check(
            registry,
            "psi:cad_colorizer_pink",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFF69B4,
            null);
        check(
            registry,
            "psi:cad_colorizer_purple",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFA020F0,
            null);
        check(
            registry,
            "psi:cad_colorizer_red",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFF0000,
            null);
        check(
            registry,
            "psi:cad_colorizer_white",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFFFFFF,
            null);
        check(
            registry,
            "psi:cad_colorizer_yellow",
            EnumCADComponent.DYE,
            new int[] { 0, 0, 0, 0, 0, 0, 0, 0 },
            (int) 0xFFFFFF00,
            null);
        check(registry, "psi:cad_core_basic", EnumCADComponent.CORE, new int[] { 0, 0, 14, 1, 0, 0, 0, 0 }, null, null);
        check(
            registry,
            "psi:cad_core_conductive",
            EnumCADComponent.CORE,
            new int[] { 0, 0, 20, 4, 0, 0, 0, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_core_hyperclocked",
            EnumCADComponent.CORE,
            new int[] { 0, 0, 36, 6, 0, 0, 0, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_core_overclocked",
            EnumCADComponent.CORE,
            new int[] { 0, 0, 24, 3, 0, 0, 0, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_core_radiative",
            EnumCADComponent.CORE,
            new int[] { 0, 0, 30, 7, 0, 0, 0, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_socket_basic",
            EnumCADComponent.SOCKET,
            new int[] { 0, 0, 0, 0, 5, 4, 7, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_socket_huge",
            EnumCADComponent.SOCKET,
            new int[] { 0, 0, 0, 0, 8, 12, 21, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_socket_large",
            EnumCADComponent.SOCKET,
            new int[] { 0, 0, 0, 0, 6, 8, 14, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_socket_signaling",
            EnumCADComponent.SOCKET,
            new int[] { 0, 0, 0, 0, 7, 6, 14, 0 },
            null,
            null);
        check(
            registry,
            "psi:cad_socket_transmissive",
            EnumCADComponent.SOCKET,
            new int[] { 0, 0, 0, 0, 9, 10, 18, 0 },
            null,
            null);
        assertNull(registry.get("psi:unknown"));
        assertNull(registry.get("psi:cad_colorizer_rainbow"));
        assertNull(registry.get("psi:cad_colorizer_psi"));
    }

    private static void check(CADComponentRegistry r, String id, EnumCADComponent type, int[] values, Integer color,
        String model) {
        CADComponentDefinition d = r.get(id);
        assertNotNull(d, id);
        assertEquals(type, d.type(), id);
        for (EnumCADStat s : EnumCADStat.values()) assertEquals(values[s.ordinal()], d.stat(s), id + ":" + s);
        assertEquals(color, d.color(), id);
        assertEquals(model, d.model(), id);
    }

    @Test
    void rejectsMalformedTypedInputs() {
        String[] invalid = { "{\"type\":\"Assembly\"}", "{\"type\":\"unknown\"}",
            "{\"type\":\"assembly\",\"stats\":{\"overflow\":1}}", "{\"type\":\"assembly\",\"stats\":{\"wat\":1}}",
            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":1.5}}",
            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":2147483648}}",
            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":\"1\"}}", "{\"type\":\"dye\"}",
            "{\"type\":\"dye\",\"color\":\"#F00\"}", "{\"type\":\"dye\",\"color\":1.5}",
            "{\"type\":\"core\",\"model\":\"x\"}" };
        for (String json : invalid)
            assertThrows(IllegalArgumentException.class, () -> CADComponentRegistry.decode(json), json);
    }

    @Test
    void acceptsSignedStatsOptionalModelAndOpaqueColors() {
        CADComponentDefinition d = CADComponentRegistry.decode(
            "{\"type\":\"assembly\",\"stats\":{\"efficiency\":-1,\"potency\":-2147483648},\"model\":\"addon:item/a\"}");
        assertNotNull(d);
        assertEquals(-1, d.stat(EnumCADStat.EFFICIENCY));
        assertEquals(Integer.MIN_VALUE, d.stat(EnumCADStat.POTENCY));
        assertEquals("addon:item/a", d.model());
        assertEquals(
            0,
            CADComponentRegistry.decode("{\"type\":\"socket\"}")
                .stat(EnumCADStat.SOCKETS));
        assertNull(
            CADComponentRegistry.decode("{\"type\":\"assembly\"}")
                .model());
        assertEquals(
            (int) 0xFF123456,
            CADComponentRegistry.decode("{\"type\":\"dye\",\"color\":1193046}")
                .color());
        assertEquals(
            (int) 0xFFFFFFFF,
            CADComponentRegistry.decode("{\"type\":\"dye\",\"color\":-1}")
                .color());
    }

    @Test
    void definitionsAndReplacementOwnTheirMaps() {
        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
        stats.put(EnumCADStat.EFFICIENCY, 70);
        CADComponentDefinition d = new CADComponentDefinition(EnumCADComponent.ASSEMBLY, stats, null, null);
        stats.put(EnumCADStat.EFFICIENCY, 4);
        assertEquals(70, d.stat(EnumCADStat.EFFICIENCY));
        assertThrows(
            UnsupportedOperationException.class,
            () -> d.stats()
                .put(EnumCADStat.EFFICIENCY, 6));
        CADComponentRegistry r = new CADComponentRegistry();
        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
        entries.put("psi:cad_assembly_iron", d);
        r.replaceAll(entries);
        entries.clear();
        assertEquals(
            70,
            r.get("psi:cad_assembly_iron")
                .stat(EnumCADStat.EFFICIENCY));
        Map<String, CADComponentDefinition> broken = new LinkedHashMap<>();
        broken.put("addon:valid", d);
        broken.put("addon:invalid", null);
        assertThrows(IllegalArgumentException.class, () -> r.replaceAll(broken));
        assertEquals(
            70,
            r.get("psi:cad_assembly_iron")
                .stat(EnumCADStat.EFFICIENCY));
        assertNull(r.get("addon:valid"));
        entries.put("INVALID ID", d);
        assertThrows(IllegalArgumentException.class, () -> r.replaceAll(entries));
    }

    @Test
    void constructorRejectsCrossTypeAndMissingDyeColor() {
        Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
        stats.put(EnumCADStat.OVERFLOW, 1);
        assertThrows(
            IllegalArgumentException.class,
            () -> new CADComponentDefinition(EnumCADComponent.ASSEMBLY, stats, null, null));
        assertThrows(
            IllegalArgumentException.class,
            () -> new CADComponentDefinition(EnumCADComponent.DYE, Collections.emptyMap(), null, null));
    }
}
