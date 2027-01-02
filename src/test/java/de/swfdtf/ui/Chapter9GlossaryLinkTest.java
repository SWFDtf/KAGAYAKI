package de.swfdtf.ui;

import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2754}: Glossar-Links folgen der Sprache. */
class Chapter9GlossaryLinkTest {

    private static String link(LocalizationManager localization, String line) {
        return InlineGlossaryLink.apply(line, List.of(new InlineGlossaryLink.Term(
                localization.translateUi("codex.veil.title", "Veil"),
                localization.translateUi("codex.veil.target", "veil"))));
    }

    @Test
    void aLanguageSwitchChangesLinkTextAndTarget() {
        LocalizationManager localization = new LocalizationManager("en");
        localization.registerTranslation("de", "codex.veil.title", "Schleier");
        localization.registerTranslation("de", "codex.veil.target", "veil_de");

        assertEquals("The {a=codex:veil}{u}Veil{/u}{/a} fell. Veils stay.",
                link(localization, "The Veil fell. Veils stay."));
        localization.setLanguage("de");
        assertEquals("Der {a=codex:veil_de}{u}Schleier{/u}{/a} fiel.", link(localization, "Der Schleier fiel."));
    }

    @Test
    void existingLinksAndTagsStayUntouched() {
        List<InlineGlossaryLink.Term> terms = List.of(new InlineGlossaryLink.Term("color", "c"));
        assertEquals("{color=#fff}{a=codex:x}color{/a} {a=codex:c}{u}color{/u}{/a}{/color}",
                InlineGlossaryLink.apply("{color=#fff}{a=codex:x}color{/a} color{/color}", terms));
    }
}
