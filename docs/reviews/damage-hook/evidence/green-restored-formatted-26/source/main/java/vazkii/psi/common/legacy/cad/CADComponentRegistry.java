package vazkii.psi.common.legacy.cad;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import vazkii.psi.api.cad.CADComponentDefinition;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;

/** Explicit legacy JSON adapter. External reload and synchronization are not implemented. */
public final class CADComponentRegistry {

    private static final String ROOT = "/data/psi/psi/cad_component/";
    private volatile Map<String, CADComponentDefinition> definitions = Collections.emptyMap();

    public CADComponentDefinition get(String id) {
        return definitions.get(id);
    }

    /** Validate and snapshot the whole replacement before atomically publishing it. */
    public void replaceAll(Map<String, CADComponentDefinition> entries) {
        if (entries == null) throw new IllegalArgumentException("Definitions are required");
        Map<String, CADComponentDefinition> copy = new LinkedHashMap<>();
        for (Map.Entry<String, CADComponentDefinition> entry : entries.entrySet()) {
            String id = entry.getKey();
            if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || entry.getValue() == null)
                throw new IllegalArgumentException("Invalid component definition: " + id);
            copy.put(id, entry.getValue());
        }
        definitions = Collections.unmodifiableMap(copy);
    }

    public static CADComponentRegistry loadBuiltin() {
        Map<String, CADComponentDefinition> entries = new LinkedHashMap<>();
        for (String path : builtinPaths()) {
            try (InputStream stream = resource(ROOT + path + ".json");
                Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                StringBuilder json = new StringBuilder();
                char[] buffer = new char[1024];
                int count;
                while ((count = reader.read(buffer)) != -1) json.append(buffer, 0, count);
                entries.put("psi:" + path, decode(json.toString()));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot load CAD definition: " + path, e);
            }
        }
        CADComponentRegistry result = new CADComponentRegistry();
        result.replaceAll(entries);
        return result;
    }

    /** Stable explicit manifest, shared by loading and physical item registration. */
    public static List<String> builtinPaths() {
        List<String> paths = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(resource(ROOT + "builtin.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty()) paths.add(line);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load CAD manifest", e);
        }
        return Collections.unmodifiableList(paths);
    }

    private static InputStream resource(String path) {
        InputStream stream = CADComponentRegistry.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing CAD resource: " + path);
        return stream;
    }

    public static CADComponentDefinition decode(String json) {
        try {
            JsonObject object = new JsonParser().parse(json)
                .getAsJsonObject();
            String name = string(object.get("type"));
            EnumCADComponent type = null;
            for (EnumCADComponent candidate : EnumCADComponent.values()) if (candidate.getSerializedName()
                .equals(name)) type = candidate;
            if (type == null) throw new IllegalArgumentException("Unknown component type: " + name);
            Map<EnumCADStat, Integer> stats = new EnumMap<>(EnumCADStat.class);
            if (object.has("stats")) {
                for (Map.Entry<String, JsonElement> entry : object.getAsJsonObject("stats")
                    .entrySet()) {
                    EnumCADStat stat = null;
                    for (EnumCADStat candidate : EnumCADStat.values()) if (candidate.getSerializedName()
                        .equals(entry.getKey())) stat = candidate;
                    if (stat == null || stat.getSourceType() != type)
                        throw new IllegalArgumentException("Unknown or cross-type stat: " + entry.getKey());
                    stats.put(stat, integer(entry.getValue()));
                }
            }
            Integer color = null;
            if (object.has("color")) {
                JsonElement value = object.get("color");
                if (value.isJsonPrimitive() && value.getAsJsonPrimitive()
                    .isString()) {
                    String hex = string(value);
                    if (!hex.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("Color must be #RRGGBB");
                    color = Integer.parseInt(hex.substring(1), 16);
                } else color = integer(value);
            }
            String model = object.has("model") ? string(object.get("model")) : null;
            return new CADComponentDefinition(type, stats, color, model);
        } catch (RuntimeException e) {
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            throw new IllegalArgumentException("Invalid CAD JSON", e);
        }
    }

    private static String string(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()
            || !value.getAsJsonPrimitive()
                .isString())
            throw new IllegalArgumentException("Expected string");
        return value.getAsString();
    }

    private static int integer(JsonElement value) {
        if (value == null || !value.isJsonPrimitive()
            || !value.getAsJsonPrimitive()
                .isNumber()
            || !value.getAsString()
                .matches("-?(0|[1-9][0-9]*)"))
            throw new IllegalArgumentException("Expected signed integer");
        return Integer.parseInt(value.getAsString());
    }
}
