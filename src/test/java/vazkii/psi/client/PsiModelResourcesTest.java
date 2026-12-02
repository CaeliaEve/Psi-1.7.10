package vazkii.psi.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class PsiModelResourcesTest {

    private static final String ASSETS = "/assets/psi/";
    private static final String ASSEMBLER = "psi:block/cad_assembler";
    private static final String PROGRAMMER = "psi:block/programmer";
    private static final String ACTIVE = "psi:block/programmer_active";
    private static final String SHAPE = "psi:block/programmer_shape";
    private static final Set<String> SIDES = Set.of("north", "east", "south", "west");

    @Test
    void everyModelAndBlockStateReferenceResolves() throws Exception {
        for (String directory : new String[] { "blockstates", "models" }) {
            Path root = Paths.get(resource(ASSETS + directory).toURI());
            try (Stream<Path> files = Files.walk(root)) {
                for (Path path : files.filter(file -> file.toString().endsWith(".json")).toList()) {
                    try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                        validateReferences(new JsonParser().parse(reader), path.toString());
                    }
                }
            }
        }
        assertNull(getClass().getResource(ASSETS + "models/item/cad_asssembler.json"));
        for (String name : new String[] { "cad_assembler", "programmer" }) {
            assertEquals("psi:block/" + name, model("psi:item/" + name).get("parent").getAsString());
            JsonObject variants = json(ASSETS + "blockstates/" + name + ".json").getAsJsonObject("variants");
            Map<String, Integer> rotations = Map.of("north", 180, "east", 270, "south", 0, "west", 90);
            assertEquals(rotations.size() * ("programmer".equals(name) ? 2 : 1), variants.entrySet().size());
            for (Map.Entry<String, Integer> entry : rotations.entrySet()) {
                String facing = "facing=" + entry.getKey();
                if ("programmer".equals(name)) {
                    assertVariant(variants, "enabled=false," + facing, PROGRAMMER, entry.getValue());
                    assertVariant(variants, "enabled=true," + facing, ACTIVE, entry.getValue());
                } else {
                    assertVariant(variants, facing, ASSEMBLER, entry.getValue());
                }
            }
            assertOpaqueFaces("psi:item/" + name);
        }
    }

    @Test
    void programmerVariantsInheritThePedestalAndCullTheirOwnFaces() throws Exception {
        for (String id : new String[] { PROGRAMMER, ACTIVE }) {
            JsonObject variant = model(id);
            assertEquals(SHAPE, variant.get("parent").getAsString());
            String suffix = id.equals(ACTIVE) ? "" : "_inactive";
            JsonObject textures = variant.getAsJsonObject("textures");
            assertEquals("psi:blocks/programmer_side" + suffix, textures.get("3").getAsString());
            assertEquals("psi:blocks/programmer_top" + suffix, textures.get("4").getAsString());
            assertOpaqueFaces(id);
        }
        assertPedestal(model(SHAPE).getAsJsonArray("elements"));
    }

    @Test
    void assemblerUsesOpaqueRegionsOfThePedestalUnwrap() throws Exception {
        JsonObject assembler = model(ASSEMBLER);
        assertEquals("block/block", assembler.get("parent").getAsString());
        JsonArray elements = assembler.getAsJsonArray("elements");
        assertPedestal(elements);
        JsonObject rim = elements.get(0).getAsJsonObject().getAsJsonObject("faces");
        for (String side : SIDES) {
            assertArrayEquals(new int[] { 0, 0, 16, 7 }, ints(rim.getAsJsonObject(side).getAsJsonArray("uv")));
        }
        assertOpaqueFaces(ASSEMBLER);
    }

    private static void validateReferences(JsonElement node, String source) throws IOException {
        if (node.isJsonArray()) {
            for (JsonElement entry : node.getAsJsonArray()) validateReferences(entry, source);
        } else if (node.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : node.getAsJsonObject().entrySet()) {
                JsonElement value = entry.getValue();
                switch (entry.getKey()) {
                    case "parent", "model" -> {
                        String id = value.getAsString();
                        assertNotNull(PsiModelResourcesTest.class.getResource(asset(id, "models", ".json")),
                            source + " -> " + id);
                    }
                    case "textures" -> {
                        for (Map.Entry<String, JsonElement> texture : value.getAsJsonObject().entrySet()) {
                            validateTexture(texture.getValue().getAsString());
                        }
                    }
                    case "texture" -> validateTexture(value.getAsString());
                    default -> validateReferences(value, source);
                }
            }
        }
    }

    private static void validateTexture(String id) throws IOException {
        if (id.startsWith("#")) return;
        assertFalse(id.startsWith("psi:block/"), id);
        resource(asset(id, "textures", ".png"));
    }

    private static void assertVariant(JsonObject variants, String key, String model, int rotation) {
        JsonObject variant = variants.getAsJsonObject(key);
        assertNotNull(variant, key);
        assertEquals(model, variant.get("model").getAsString(), key);
        assertEquals(rotation, variant.has("y") ? variant.get("y").getAsInt() : 0, key);
    }

    private static void assertPedestal(JsonArray elements) {
        assertEquals(6, elements.size());
        assertBounds(elements.get(0), new int[] { 0, 9, 0 }, new int[] { 16, 16, 16 },
            Set.of("north", "east", "south", "west", "up"));
        assertBounds(elements.get(1), new int[] { 1, 0, 1 }, new int[] { 15, 5, 15 }, Set.of("down"));
        Set<String> supports = new HashSet<>();
        for (int index = 2; index < 6; index++) {
            JsonObject support = elements.get(index).getAsJsonObject();
            int[] from = ints(support.getAsJsonArray("from"));
            assertTrue((from[0] == 2 || from[0] == 10) && (from[2] == 2 || from[2] == 10));
            assertTrue(supports.add(from[0] + "," + from[2]), "Four separate supports are needed");
            assertBounds(support, new int[] { from[0], 5, from[2] }, new int[] { from[0] + 4, 9, from[2] + 4 },
                Set.of());
            assertEquals(SIDES, keys(support.getAsJsonObject("faces")), "No caps at the joints");
        }
    }

    private static void assertBounds(JsonElement element, int[] from, int[] to, Set<String> culled) {
        JsonObject box = element.getAsJsonObject();
        assertArrayEquals(from, ints(box.getAsJsonArray("from")));
        assertArrayEquals(to, ints(box.getAsJsonArray("to")));
        JsonObject faces = box.getAsJsonObject("faces");
        if (culled.size() > 0) assertEquals(6, faces.entrySet().size(), "Closed worktop and base");
        for (Map.Entry<String, JsonElement> face : faces.entrySet()) {
            String direction = face.getKey();
            JsonElement cull = face.getValue().getAsJsonObject().get("cullface");
            if (culled.contains(direction)) {
                assertNotNull(cull, direction);
                assertEquals(direction, cull.getAsString());
            } else {
                assertNull(cull, direction + " is not at a block boundary");
            }
        }
        assertTrue(keys(faces).containsAll(culled));
    }

    private static Set<String> keys(JsonObject object) {
        Set<String> names = new HashSet<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) names.add(entry.getKey());
        return names;
    }

    private static int[] ints(JsonArray values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) result[i] = values.get(i).getAsInt();
        return result;
    }

    /** Check inherited face slots and every pixel sampled in every animation frame. */
    private static void assertOpaqueFaces(String id) throws IOException {
        Map<String, String> textures = new HashMap<>();
        JsonArray elements = null;
        Set<String> parents = new HashSet<>();
        for (String next = id; next != null;) {
            assertTrue(parents.add(next), "Model parent cycle: " + parents);
            JsonObject model = model(next);
            JsonObject slots = model.getAsJsonObject("textures");
            if (slots != null) {
                for (Map.Entry<String, JsonElement> slot : slots.entrySet()) {
                    textures.putIfAbsent(slot.getKey(), slot.getValue().getAsString());
                }
            }
            if (elements == null) elements = model.getAsJsonArray("elements");
            next = model.has("parent") ? model.get("parent").getAsString() : null;
        }
        for (String slot : textures.values()) resolveTexture(slot, textures);
        assertNotNull(elements, id);
        for (JsonElement element : elements) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                JsonObject face = entry.getValue().getAsJsonObject();
                String texture = resolveTexture(face.get("texture").getAsString(), textures);
                BufferedImage image = ImageIO.read(resource(asset(texture, "textures", ".png")));
                int frameSize = image.getWidth();
                assertEquals(0, image.getHeight() % frameSize, texture);
                JsonArray uv = face.getAsJsonArray("uv");
                for (int frame = 0; frame < image.getHeight(); frame += frameSize) {
                    for (int y = 0; y < frameSize; y++) {
                        for (int x = 0; x < frameSize; x++) {
                            if (inside(x + 0.5F, uv, 0) && inside(y + 0.5F, uv, 1)) {
                                assertEquals(255, image.getRGB(x, frame + y) >>> 24,
                                    id + " " + entry.getKey() + " samples transparent " + texture + " at " + x + "," + y);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean inside(float coordinate, JsonArray uv, int axis) {
        float a = uv.get(axis).getAsFloat();
        float b = uv.get(axis + 2).getAsFloat();
        return coordinate >= Math.min(a, b) && coordinate < Math.max(a, b);
    }

    private static String resolveTexture(String id, Map<String, String> textures) throws IOException {
        Set<String> aliases = new HashSet<>();
        while (id.startsWith("#")) {
            assertTrue(aliases.add(id), "Texture alias cycle: " + aliases);
            String slot = id.substring(1);
            id = textures.get(slot);
            assertNotNull(id, "Unresolved texture #" + slot);
        }
        validateTexture(id);
        return id;
    }

    private static String asset(String id, String directory, String extension) {
        String[] parts = id.split(":", 2);
        return "/assets/" + (parts.length == 2 ? parts[0] : "minecraft") + "/" + directory + "/"
            + parts[parts.length - 1] + extension;
    }

    private static JsonObject model(String id) throws IOException {
        return json(asset(id, "models", ".json"));
    }

    private static JsonObject json(String path) throws IOException {
        try (Reader reader = new InputStreamReader(resource(path).openStream(), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    private static URL resource(String path) {
        URL url = PsiModelResourcesTest.class.getResource(path);
        assertNotNull(url, path);
        return url;
    }
}
