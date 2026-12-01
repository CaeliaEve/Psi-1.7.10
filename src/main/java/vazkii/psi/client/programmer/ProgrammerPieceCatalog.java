package vazkii.psi.client.programmer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import net.minecraft.nbt.NBTTagCompound;

import vazkii.psi.common.legacy.spell.PieceDocument;
import vazkii.psi.common.spell.PieceBehavior;
import vazkii.psi.common.spell.PieceRegistry;
import vazkii.psi.common.spell.SpellParameter;
import vazkii.psi.common.spell.base.BasicSpellPieces;

/** Source-backed display data for the Programmer's implemented component behaviors. */
public final class ProgrammerPieceCatalog {

    private static final String PARAM_PREFIX = "psi.spellparam.";
    private static final int RED = 0xD22A2A;
    private static final int GREEN = 0x3ED22A;
    private static final int BLUE = 0x2A55D2;
    private static final int YELLOW = 0xD2CC2A;
    private static final int CYAN = 0x2AD0D2;
    private static final int PURPLE = 0x752AD2;
    private static final int GRAY = 0x767676;
    private static final int BROWN = 0x664000;
    private static final int LINE_ONE = 0xA0A0A0;
    private static final int LINE_TWO = 0xA040FF;

    private final List<Entry> entries;
    private final List<ConnectorPreset> connectorPresets;

    private ProgrammerPieceCatalog(List<Entry> entries) {
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        Entry connector = byId("psi:connector");
        List<ConnectorPreset> presets = new ArrayList<>();
        for (SpellParameter.Side side : new SpellParameter.Side[] { SpellParameter.Side.TOP, SpellParameter.Side.BOTTOM,
            SpellParameter.Side.LEFT, SpellParameter.Side.RIGHT }) {
            presets.add(new ConnectorPreset(connector, side));
        }
        connectorPresets = Collections.unmodifiableList(presets);
    }

    /** Explicit source display data; execution and parameter rules remain in the real registry. */
    public static ProgrammerPieceCatalog create() {
        PieceRegistry registry = BasicSpellPieces.registry();
        List<Entry> entries = new ArrayList<>();
        add(entries, registry, "constant_number", "double");
        add(entries, registry, "operator_sum", "double", GREEN, GREEN, GREEN);
        add(entries, registry, "trick_debug", "void", BLUE, RED);
        add(entries, registry, "trick_play_sound", "void", BLUE, RED, GREEN, YELLOW);
        add(entries, registry, "connector", "any", GRAY);
        add(entries, registry, "cross_connector", "any", LINE_ONE, LINE_ONE, LINE_TWO, LINE_TWO);
        add(entries, registry, "operator_vector_construct", "vector3", RED, GREEN, BLUE);
        add(entries, registry, "operator_vector_sum", "vector3", GREEN, GREEN, GREEN);
        add(entries, registry, "operator_vector_subtract", "vector3", RED, GREEN, GREEN);
        add(entries, registry, "operator_vector_multiply", "vector3", RED, GREEN);
        add(entries, registry, "operator_vector_divide", "vector3", RED, GREEN);
        add(entries, registry, "operator_vector_cross_product", "vector3", RED, GREEN);
        add(entries, registry, "operator_vector_normalize", "vector3", BLUE);
        add(entries, registry, "operator_vector_negate", "vector3", BLUE);
        add(entries, registry, "operator_vector_magnitude", "double", BLUE);
        add(entries, registry, "operator_vector_extract_x", "double", BLUE);
        add(entries, registry, "operator_vector_extract_y", "double", BLUE);
        add(entries, registry, "operator_vector_extract_z", "double", BLUE);
        add(entries, registry, "operator_vector_raycast", "vector3", BLUE, GREEN, PURPLE);
        add(entries, registry, "operator_vector_raycast_axis", "vector3", BLUE, GREEN, PURPLE);
        add(entries, registry, "operator_vector_project", "vector3", RED, GREEN);
        add(entries, registry, "operator_vector_dot_product", "double", RED, GREEN);
        add(entries, registry, "operator_vector_rotate", "vector3", RED, CYAN, GREEN);
        add(entries, registry, "operator_vector_absolute", "vector3", RED);
        add(entries, registry, "operator_vector_extract_sign", "vector3", BLUE);
        add(entries, registry, "operator_planar_normal_vector", "vector3", BLUE);
        add(entries, registry, "selector_caster", "player");
        add(entries, registry, "selector_focal_point", "entity");
        add(entries, registry, "selector_attack_target", "entity");
        add(entries, registry, "selector_loopcast_index", "double");
        add(entries, registry, "selector_sneak_status", "double");
        add(entries, registry, "selector_is_elytra_flying", "double");
        add(entries, registry, "selector_time", "double");
        add(entries, registry, "selector_tick_time", "double");
        add(entries, registry, "selector_tps", "double");
        add(entries, registry, "selector_caster_energy", "double");
        add(entries, registry, "selector_caster_battery", "double");
        add(entries, registry, "selector_attacker", "entity");
        add(entries, registry, "selector_block_broken", "vector3");
        add(entries, registry, "selector_block_side_broken", "vector3");
        add(entries, registry, "selector_block_presence", "double", BLUE);
        add(entries, registry, "selector_damage_taken", "double");
        add(entries, registry, "operator_subtract", "double", RED, GREEN, GREEN);
        add(entries, registry, "operator_multiply", "double", GREEN, GREEN, GREEN);
        add(entries, registry, "operator_divide", "double", RED, GREEN, YELLOW);
        add(entries, registry, "operator_integer_divide", "double", RED, GREEN, YELLOW);
        add(entries, registry, "operator_modulus", "double", RED, GREEN);
        add(entries, registry, "operator_min", "double", GREEN, GREEN, GREEN);
        add(entries, registry, "operator_max", "double", GREEN, GREEN, GREEN);
        add(entries, registry, "operator_absolute", "double", BLUE);
        add(entries, registry, "operator_inverse", "double", BLUE);
        add(entries, registry, "operator_extract_sign", "double", BLUE);
        add(entries, registry, "operator_square", "double", GREEN);
        add(entries, registry, "operator_cube", "double", GREEN);
        add(entries, registry, "operator_power", "double", GREEN, RED);
        add(entries, registry, "operator_root", "double", GREEN, RED);
        add(entries, registry, "operator_square_root", "double", GREEN);
        add(entries, registry, "operator_log", "double", BLUE, RED);
        add(entries, registry, "operator_ceiling", "double", GREEN);
        add(entries, registry, "operator_floor", "double", GREEN);
        add(entries, registry, "operator_round", "double", GREEN);
        add(entries, registry, "operator_gamma_function", "double", GREEN);
        add(entries, registry, "operator_sin", "double", BLUE);
        add(entries, registry, "operator_cos", "double", BLUE);
        add(entries, registry, "operator_asin", "double", BLUE);
        add(entries, registry, "operator_acos", "double", BLUE);
        add(entries, registry, "constant_pi", "double");
        add(entries, registry, "constant_e", "double");
        add(entries, registry, "constant_tau", "double");
        add(entries, registry, "constant_wrapper", "double", RED, GREEN);
        add(entries, registry, "trick_delay", "void", BLUE);
        add(entries, registry, "trick_break_loop", "void", BLUE);
        add(entries, registry, "trick_debug_spamless", "void", BLUE, RED);
        add(entries, registry, "error_suppressor", "void");
        add(entries, registry, "trick_die", "void", BLUE);
        add(entries, registry, "trick_evaluate", "void", BLUE);
        add(entries, registry, "operator_random", "double", BLUE, RED);
        add(entries, registry, "error_catch", "void", BROWN, GRAY);
        add(entries, registry, "selector_saved_vector", "vector3", BLUE);
        add(entries, registry, "trick_save_vector", "void", BLUE, RED);
        add(entries, registry, "operator_block_light", "double", YELLOW);
        add(entries, registry, "operator_block_hardness", "double", YELLOW);
        add(entries, registry, "operator_block_mining_level", "double", YELLOW);
        add(entries, registry, "operator_block_comparator_strength", "double", YELLOW, BLUE);
        add(entries, registry, "operator_block_side_solidity", "double", YELLOW, BLUE);
        add(entries, registry, "operator_entity_position", "vector3", YELLOW);
        add(entries, registry, "operator_entity_height", "double", YELLOW);
        add(entries, registry, "operator_entity_health", "double", YELLOW);
        add(entries, registry, "operator_entity_motion", "vector3", YELLOW);
        add(entries, registry, "operator_entity_raycast", "entity", BLUE, GREEN, PURPLE);
        add(entries, registry, "operator_focused_entity", "entity", YELLOW);
        add(entries, registry, "operator_closest_to_point", "entity", BLUE, YELLOW);
        add(entries, registry, "operator_list_add", "entity_list_wrapper", BLUE, YELLOW);
        add(entries, registry, "operator_list_union", "entity_list_wrapper", BLUE, RED);
        add(entries, registry, "operator_list_intersection", "entity_list_wrapper", BLUE, RED);
        add(entries, registry, "operator_list_exclusion", "entity_list_wrapper", BLUE, RED);
        add(entries, registry, "operator_list_size", "double", RED);
        add(entries, registry, "operator_list_index", "entity", CYAN, PURPLE);
        add(entries, registry, "operator_random_entity", "entity", YELLOW);
        add(entries, registry, "operator_list_remove", "entity_list_wrapper", BLUE, YELLOW);
        add(entries, registry, "operator_vector_piecewise_minimum", "vector3", GREEN, GREEN);
        add(entries, registry, "operator_vector_piecewise_maximum", "vector3", GREEN, GREEN);
        add(entries, registry, "selector_nearby_items", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_smeltables", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_living", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_players", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_falling_blocks", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_animals", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_enemies", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_vehicles", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_projectiles", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_glowing", "entity_list_wrapper", BLUE, GREEN);
        add(entries, registry, "selector_nearby_charges", "double", BLUE, GREEN);
        add(entries, registry, "operator_closest_to_line", "entity", RED, BLUE, GREEN);
        add(entries, registry, "operator_entity_look", "vector3", YELLOW);
        add(entries, registry, "operator_entity_axial_look", "vector3", YELLOW);
        add(entries, registry, "trick_speed", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_haste", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_strength", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_jump_boost", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_water_breathing", "void", YELLOW, BLUE);
        add(entries, registry, "trick_fire_resistance", "void", YELLOW, BLUE);
        add(entries, registry, "trick_invisibility", "void", YELLOW, BLUE);
        add(entries, registry, "trick_regeneration", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_resistance", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_night_vision", "void", YELLOW, BLUE);
        add(entries, registry, "trick_wither", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_slowness", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_weakness", "void", YELLOW, RED, BLUE);
        add(entries, registry, "trick_add_motion", "void", YELLOW, GREEN, RED);
        add(entries, registry, "trick_mass_add_motion", "void", YELLOW, GREEN, RED);
        add(entries, registry, "trick_blink", "void", YELLOW, RED);
        add(entries, registry, "trick_mass_blink", "void", YELLOW, RED);
        add(entries, registry, "trick_mass_exodus", "void", YELLOW, GREEN, RED);
        add(entries, registry, "trick_ignite", "void", YELLOW, RED);
        add(entries, registry, "trick_smite", "void", BLUE);
        add(entries, registry, "trick_blaze", "void", BLUE);
        add(entries, registry, "trick_torrent", "void", BLUE);
        add(entries, registry, "trick_smelt_item", "void", YELLOW);
        add(entries, registry, "trick_overgrow", "void", BLUE);
        add(entries, registry, "trick_till", "void", BLUE);
        add(entries, registry, "trick_explode", "void", BLUE, RED);
        add(entries, registry, "trick_smelt_block", "void", BLUE);
        add(entries, registry, "trick_break_block", "void", BLUE);
        add(entries, registry, "trick_break_in_sequence", "void", BLUE, GREEN, RED);
        add(entries, registry, "trick_smelt_block_sequence", "void", BLUE, GREEN, RED);
        add(entries, registry, "trick_till_sequence", "void", BLUE, GREEN, RED);
        add(entries, registry, "trick_place_block", "void", BLUE, GREEN);
        add(entries, registry, "trick_place_in_sequence", "void", BLUE, GREEN, RED, CYAN);
        add(entries, registry, "trick_switch_target_slot", "void", BLUE, GREEN);
        add(entries, registry, "trick_change_slot", "void", RED);
        add(entries, registry, "trick_conjure_block", "void", BLUE, RED);
        add(entries, registry, "trick_conjure_light", "void", BLUE, RED);
        add(entries, registry, "trick_conjure_block_sequence", "void", BLUE, GREEN, RED, PURPLE);
        add(entries, registry, "trick_spin_chamber", "void", RED);
        add(entries, registry, "trick_russian_roulette", "void");
        add(entries, registry, "trick_conjure_circle", "void", RED, CYAN, BLUE, GREEN);
        add(entries, registry, "selector_item_presence", "double", BLUE);
        add(entries, registry, "selector_item_count", "double");
        add(entries, registry, "trick_move_block", "void", BLUE, GREEN);
        add(entries, registry, "trick_collapse_block", "void", BLUE);
        add(entries, registry, "trick_move_block_sequence", "void", BLUE, YELLOW, RED, GREEN);
        add(entries, registry, "trick_collapse_block_sequence", "void", BLUE, GREEN, RED);
        add(entries, registry, "trick_detonate", "void", GREEN);
        add(entries, registry, "selector_ruler_vector", "vector3");
        add(entries, registry, "trick_particle_trail", "void", BLUE, GREEN, CYAN, PURPLE);
        add(entries, registry, "selector_eidos_changelog", "vector3", BLUE);
        add(entries, registry, "trick_eidos_anchor", "void", RED);
        add(entries, registry, "trick_eidos_reversal", "void", RED);
        add(entries, registry, "selector_sucession_counter", "double");
        add(entries, registry, "trick_infusion", "void");
        add(entries, registry, "trick_greater_infusion", "void");
        add(entries, registry, "trick_ebony_ivory", "void");
        return new ProgrammerPieceCatalog(entries);
    }

    private static void add(List<Entry> entries, PieceRegistry registry, String path, String displayType,
        int... colors) {
        String id = "psi:" + path;
        PieceBehavior behavior = registry.resolve(id);
        if (behavior == null) {
            throw new IllegalStateException("Missing implemented spell component: " + id);
        }
        entries.add(new Entry(id, behavior, "psi.datatype." + displayType, colors));
    }

    public List<Entry> all() {
        return entries;
    }

    /** Accepts the registry's historical leading-underscore alias without changing any document. */
    public Entry byId(String id) {
        String canonical = PieceRegistry.canonicalId(id);
        for (Entry entry : entries) {
            if (entry.id.equals(canonical)) return entry;
        }
        return null;
    }

    public List<ConnectorPreset> connectorPresets() {
        return connectorPresets;
    }

    public enum Arrow {
        IN,
        NONE
    }

    public static final class Entry {

        private final String id;
        private final PieceBehavior behavior;
        private final String evaluationTypeKey;
        private final List<Parameter> parameters;

        private Entry(String id, PieceBehavior behavior, String evaluationTypeKey, int[] colors) {
            this.id = id;
            this.behavior = behavior;
            this.evaluationTypeKey = evaluationTypeKey;
            List<SpellParameter> semantics = behavior.parameters();
            if (semantics.size() != colors.length) {
                throw new IllegalStateException("Parameter display data does not match behavior: " + id);
            }
            List<Parameter> parameters = new ArrayList<>();
            for (int index = 0; index < semantics.size(); index++) {
                // Cross-connector output channels are lines, not input arrows.
                Arrow arrow = id.equals("psi:cross_connector") && (index == 1 || index == 3) ? Arrow.NONE : Arrow.IN;
                parameters.add(new Parameter(semantics.get(index), colors[index], arrow));
            }
            this.parameters = Collections.unmodifiableList(parameters);
        }

        public String id() {
            return id;
        }

        public String nameKey() {
            return "psi.spellpiece." + id.substring("psi:".length());
        }

        public String sortingName(Function<String, String> translate) {
            if (id.equals("psi:connector") || id.equals("psi:cross_connector")) return "00000000000";
            if (id.equals("psi:error_suppressor")) return "00000000001";
            return translate.apply(nameKey());
        }

        public String descriptionKey() {
            return nameKey() + ".desc";
        }

        public String iconPath() {
            return "psi:textures/spell/" + id.substring("psi:".length()) + ".png";
        }

        public PieceBehavior.Kind kind() {
            return behavior.kind();
        }

        public Class<?> evaluationType() {
            return behavior.evaluationType();
        }

        public String evaluationTypeKey() {
            return evaluationTypeKey;
        }

        public List<Parameter> parameters() {
            return parameters;
        }

        public boolean numberInput() {
            return id.equals("psi:constant_number");
        }

        /** A fresh source default, including OFF for required parameters. */
        public PieceDocument newPiece() {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("key", id);
            if (!parameters.isEmpty()) {
                NBTTagCompound params = new NBTTagCompound();
                for (Parameter parameter : parameters) {
                    params.setInteger(shortKey(parameter.semantics.name()), SpellParameter.Side.OFF.ordinal());
                }
                data.setTag("params", params);
            }
            if (numberInput()) {
                data.setString("constantValue", "0");
            }
            return new PieceDocument(data);
        }

        /** Edits the key the runtime reads, retaining other parameters and outer entry extensions. */
        public PieceDocument withParameter(PieceDocument original, int index, SpellParameter.Side side) {
            Objects.requireNonNull(original, "original");
            Objects.requireNonNull(side, "side");
            if (!id.equals(PieceRegistry.id(original))) {
                throw new IllegalArgumentException("piece does not belong to this catalog entry");
            }
            String full = parameters.get(index).semantics.name();
            NBTTagCompound data = original.data();
            NBTTagCompound params = data.getCompoundTag("params");
            String key = params.hasKey(full) ? full : shortKey(full);
            params.setInteger(key, side.ordinal());
            data.setTag("params", params);
            return original.withData(data);
        }

        private static String shortKey(String full) {
            if (!full.startsWith(PARAM_PREFIX)) {
                throw new IllegalStateException("Unexpected parameter key in the source catalog: " + full);
            }
            return "_" + full.substring(PARAM_PREFIX.length());
        }
    }

    public static final class Parameter {

        private final SpellParameter semantics;
        private final int color;
        private final Arrow arrow;

        private Parameter(SpellParameter semantics, int color, Arrow arrow) {
            this.semantics = semantics;
            this.color = color;
            this.arrow = arrow;
        }

        public SpellParameter semantics() {
            return semantics;
        }

        public int color() {
            return color;
        }

        public Arrow arrow() {
            return arrow;
        }
    }

    public static final class ConnectorPreset {

        private final Entry entry;
        private final SpellParameter.Side side;

        private ConnectorPreset(Entry entry, SpellParameter.Side side) {
            this.entry = entry;
            this.side = side;
        }

        public SpellParameter.Side side() {
            return side;
        }

        public Entry entry() {
            return entry;
        }

        public PieceDocument newPiece() {
            return entry.withParameter(entry.newPiece(), 0, side);
        }
    }
}
