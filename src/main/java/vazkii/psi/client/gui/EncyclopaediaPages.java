package vazkii.psi.client.gui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Language keys for the native guide, shared with headless resource tests. */
final class EncyclopaediaPages {

    static final List<Page> ALL = Collections.unmodifiableList(Arrays.asList(
        new Page("psi.book.name", "psi.book.landing_text"),
        new Page("psi.book.entry.introduction", "psi.book.page.introduction.0", "psi.book.page.introduction.1"),
        new Page("psi.book.entry.cadAssembler", "psi.book.page.cadAssembler.0", "psi.book.page.cadAssembler.3",
            "psi.book.page.cadAssembler.4"),
        new Page("psi.book.entry.spellProgrammer", "psi.book.page.spellProgrammer.0"),
        new Page("psi.book.entry.vectorPrimer", "psi.book.page.vectorPrimer.0", "psi.book.page.vectorPrimer.1",
            "psi.book.page.vectorPrimer.2", "psi.book.page.vectorPrimer.3"),
        new Page("psi.book.entry.tutorial1", "psi.book.page.tutorial1.0", "psi.book.page.tutorial1.1",
            "psi.book.page.tutorial1.2", "psi.book.page.tutorial1.3"),
        new Page("psi.book.entry.tutorial2", "psi.book.page.tutorial2.0", "psi.book.page.tutorial2.1",
            "psi.book.page.tutorial2.2"),
        new Page("psi.book.entry.tutorial3", "psi.book.page.tutorial3.0", "psi.book.page.tutorial3.1",
            "psi.book.page.tutorial3.2", "psi.book.page.tutorial3.3"),
        new Page("psi.book.category.components", "psi.book.category.components.desc"),
        new Page("psi.book.entry.assembly", "psi.book.page.assembly.0", "psi.book.page.assembly.1"),
        new Page("psi.book.entry.core", "psi.book.page.core.0", "psi.book.page.core.1"),
        new Page("psi.book.entry.socket", "psi.book.page.socket.0", "psi.book.page.socket.1"),
        new Page("psi.book.entry.basicBullet", "psi.book.page.basicBullet.0", "psi.book.page.basicBullet.1"),
        new Page("psi.book.entry.vectorRuler", "psi.book.page.vectorRuler.0", "psi.book.page.vectorRuler.1"),
        new Page("psi.book.entry.tools", "psi.book.page.tools.0", "psi.book.page.tools.1"),
        new Page("psi.book.entry.blockworks", "psi.book.page.blockworks.0", "psi.book.page.blockworks.1")));

    private EncyclopaediaPages() {}

    static final class Page {

        final String title;
        final List<String> body;

        private Page(String title, String... body) {
            this.title = title;
            this.body = Collections.unmodifiableList(Arrays.asList(body));
        }
    }
}
