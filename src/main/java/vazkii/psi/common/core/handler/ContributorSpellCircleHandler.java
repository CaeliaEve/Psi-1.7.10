package vazkii.psi.common.core.handler;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import vazkii.psi.api.cad.ICADColorizer;

/** Optional Source contributor palette, atomically replaced after a complete parse. */
public final class ContributorSpellCircleHandler {

    private static final Logger LOGGER = LogManager.getLogger("Psi");
    private static volatile Map<String, int[]> colormap = Collections.emptyMap();
    private static boolean startedLoading;

    private ContributorSpellCircleHandler() {}

    public static void load(Properties props) {
        Map<String, int[]> loaded = new HashMap<>();
        for (String key : props.stringPropertyNames()) {
            String value = props.getProperty(key)
                .replace("#", "0x");
            try {
                int[] colors = Stream.of(value.split(","))
                    .mapToInt(el -> Integer.parseInt(el.substring(2), 16))
                    .toArray();
                loaded.put(key, colors);
            } catch (NumberFormatException | StringIndexOutOfBoundsException error) {
                LOGGER.error("Contributor {} has an invalid hexcode!", key);
            }
        }
        colormap = loaded;
    }

    public static int[] getColors(String name) {
        int[] colors = colormap.get(name);
        return colors == null ? new int[] { ICADColorizer.DEFAULT_SPELL_COLOR } : colors;
    }

    public static boolean isContributor(String name) {
        return colormap.containsKey(name);
    }

    public static synchronized void firstStart() {
        if (startedLoading) return;
        Thread loader = new Thread(() -> {
            try {
                URLConnection connection = URI.create("https://raw.githubusercontent.com/VazkiiMods/Psi/master/contributors.properties")
                    .toURL()
                    .openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                    Properties props = new Properties();
                    props.load(reader);
                    load(props);
                }
            } catch (IOException error) {
                LOGGER.info("Could not load contributors list. Offline contributor colors use the normal fallback.");
            }
        }, "Psi Contributor Spell Circle Loader Thread");
        loader.setDaemon(true);
        loader.setUncaughtExceptionHandler(
            (thread, error) -> LOGGER.error("Caught off-thread exception from " + thread.getName(), error));
        loader.start();
        startedLoading = true;
    }
}
