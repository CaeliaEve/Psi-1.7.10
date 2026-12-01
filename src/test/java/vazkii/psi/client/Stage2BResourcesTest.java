package vazkii.psi.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class Stage2BResourcesTest {

    @Test
    void blockArmorAndCadSpritesDecodeAtTheirExpectedSizes() throws Exception {
        for (String block : new String[] { "psidust_block", "psimetal_block", "psigem_block", "black_psimetal_plate",
            "lit_black_psimetal_plate", "white_psimetal_plate", "lit_white_psimetal_plate", "ebony_psimetal_block",
            "ivory_psimetal_block" }) {
            assertTexture("blocks/" + block, 16, 16);
        }
        assertTexture("models/armor/psimetal_exosuit_layer_1", 64, 32);
        assertTexture("models/armor/psimetal_exosuit_layer_2", 64, 32);
        assertTexture("items/cad_color", 16, 16);
        for (String assembly : new String[] { "iron", "gold", "psimetal", "ebony_psimetal", "ivory_psimetal",
            "creative" }) {
            assertTexture("items/cad_assembly_" + assembly, 16, 16);
        }
    }

    private static void assertTexture(String name, int width, int height) throws Exception {
        try (InputStream input = resource("/assets/psi/textures/" + name + ".png")) {
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image, name);
            assertEquals(width, image.getWidth(), name);
            assertEquals(height, image.getHeight(), name);
        }
    }

    @Test
    void everySoundEventPointsToAnOggVorbisResource() throws Exception {
        JsonObject manifest;
        try (InputStreamReader reader = new InputStreamReader(resource("/assets/psi/sounds.json"),
            StandardCharsets.UTF_8)) {
            manifest = new JsonParser().parse(reader).getAsJsonObject();
        }
        for (String event : new String[] { "cad_create", "loopcast", "ebony_craft", "book", "book_open", "book_flip" }) {
            assertTrue(manifest.has(event), event);
        }

        Set<String> sounds = new HashSet<>();
        for (Map.Entry<String, JsonElement> event : manifest.entrySet()) {
            for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                sounds.add(sound.isJsonPrimitive() ? sound.getAsString()
                    : sound.getAsJsonObject().get("name").getAsString());
            }
        }
        for (String sound : sounds) {
            String[] id = sound.split(":", 2);
            String domain = id.length == 2 ? id[0] : "minecraft";
            String path = id.length == 2 ? id[1] : id[0];
            assertOggVorbis("/assets/" + domain + "/sounds/" + path + ".ogg");
        }
    }

    private static void assertOggVorbis(String name) throws Exception {
        try (DataInputStream input = new DataInputStream(resource(name))) {
            byte[] signature = new byte[4];
            input.readFully(signature);
            assertArrayEquals(new byte[] { 'O', 'g', 'g', 'S' }, signature, name);
            assertEquals(0, input.readUnsignedByte(), name);
            assertEquals(2, input.readUnsignedByte(), name); // Beginning of the Vorbis stream.
            input.readFully(new byte[20]);
            int segments = input.readUnsignedByte();
            assertTrue(segments > 0, name);
            input.readFully(new byte[segments]);
            byte[] codec = new byte[7];
            input.readFully(codec);
            assertArrayEquals(new byte[] { 1, 'v', 'o', 'r', 'b', 'i', 's' }, codec, name);
        }
    }

    private static InputStream resource(String name) {
        InputStream input = Stage2BResourcesTest.class.getResourceAsStream(name);
        assertNotNull(input, name);
        return input;
    }
}
