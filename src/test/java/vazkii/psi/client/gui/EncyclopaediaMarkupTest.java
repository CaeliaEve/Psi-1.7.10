package vazkii.psi.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class EncyclopaediaMarkupTest {

    @Test
    void convertsVanillaStylesLinksParagraphsAndKeyLabels() {
        assertEquals("\u00a73CAD\u00a7r\n\n\u00a71Part\u00a7r\n\n\u00a7oUse\u00a7r\n\u00a7lthis\u00a7r",
            EncyclopaediaMarkup.format("$(thing)CAD$(0)$(p)$(item)Part$()$(br2)$(o)Use$(0)$(br)$(l)this$()"));
        assertEquals("\u00a71\u00a7nGuide\u00a7r [Right Click] [Pick Block]",
            EncyclopaediaMarkup.format("$(l:basics/intro)Guide$(/l) $(k:use) $(k:key.pick_block)"));
        assertEquals("Keep the text.",
            EncyclopaediaMarkup.format("Keep $(unknown:example)the $(s$(0)text."));
        assertEquals("\u00a73\u00a7o", EncyclopaediaMarkup.activeFormatting("\u00a71\u00a7lX\u00a73\u00a7oY"));
        assertEquals("", EncyclopaediaMarkup.activeFormatting("\u00a71X\u00a7r"));
    }

    @Test
    void removesPatchouliTagsFromEveryNativeBookPageInBothLanguages() throws Exception {
        for (String locale : new String[] { "en_US", "zh_CN" }) {
            Map<String, String> language = new HashMap<>();
            try (InputStream file = getClass().getResourceAsStream("/assets/psi/lang/" + locale + ".lang")) {
                assertNotNull(file, locale);
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8))) {
                    for (String line; (line = reader.readLine()) != null;) {
                        int separator = line.indexOf('=');
                        if (separator >= 0) language.put(line.substring(0, separator), line.substring(separator + 1));
                    }
                }
            }
            for (EncyclopaediaPages.Page page : EncyclopaediaPages.ALL) {
                assertCleanLanguageEntry(locale, page.title, language);
                for (String key : page.body) assertCleanLanguageEntry(locale, key, language);
            }
        }
    }

    private static void assertCleanLanguageEntry(String locale, String key, Map<String, String> language) {
        String description = locale + ": " + key;
        String text = language.get(key);
        assertNotNull(text, description);
        assertFalse(EncyclopaediaMarkup.format(text).contains("$("), description);
    }
}
