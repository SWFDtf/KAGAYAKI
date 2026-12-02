package de.swfdtf.platform;

import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft {@link SystemLocaleProbe} ({@code #5449}): {@code de-AT} als Systemsprache startet mit deutscher
 * Übersetzung.
 */
class SystemLocaleProbeTest {

    @Test
    void germanAustrianSystemLocaleStartsGameWithGermanTranslation() {
        LocalizationManager localization = new LocalizationManager("en");
        localization.registerTranslation("de", "menu.start", "Spiel starten");
        localization.registerTranslation("fr", "menu.start", "Démarrer");
        SystemLocaleProbe probe = new SystemLocaleProbe(
                SystemLocaleProbe.desktop(Map.of(), Locale.forLanguageTag("de-AT")));

        Optional<String> selected = probe.select(localization.getAvailableLanguages());
        assertEquals(Optional.of("de"), selected);
        localization.setLanguage(selected.orElse(localization.getDefaultLanguage()));

        assertEquals("Spiel starten", localization.translateUi("menu.start", "Start game"));
    }

    @Test
    void browserNavigatorLanguagesAreRankedAndMapped() {
        SystemLocaleProbe probe = new SystemLocaleProbe(
                SystemLocaleProbe.browser(List.of("de-AT", "de", "en-US", "en")));
        assertEquals(List.of("de-AT", "de", "en-US", "en"), probe.preferredLanguages());
        assertEquals(Optional.of("de"), probe.select(Set.of("en", "de", "fr")));
    }

    @Test
    void androidLocaleListFallsThroughToSecondChoiceWhenFirstIsMissing() {
        SystemLocaleProbe probe = new SystemLocaleProbe(SystemLocaleProbe.android(List.of("ja-JP", "fr-CA")));
        assertEquals(Optional.of("fr"), probe.select(Set.of("en", "de", "fr")));
    }

    @Test
    void posixVariablesAreParsedInPriorityOrder() {
        Map<String, String> env = Map.of("LANGUAGE", "de_AT:en", "LANG", "C.UTF-8");
        SystemLocaleProbe probe = new SystemLocaleProbe(SystemLocaleProbe.desktop(env, Locale.ROOT));
        assertEquals(List.of("de-AT", "en"), probe.preferredLanguages());
    }

    @Test
    void posixCodesetAndModifierAreStrippedAndCLocaleIsIgnored() {
        Map<String, String> env = Map.of("LC_ALL", "de_AT.UTF-8@euro", "LANG", "C");
        SystemLocaleProbe probe = new SystemLocaleProbe(SystemLocaleProbe.desktop(env, Locale.ROOT));
        assertEquals(List.of("de-AT"), probe.preferredLanguages());
    }

    @Test
    void exactRegionalTagWinsOverPlainLanguage() {
        assertEquals(Optional.of("de-AT"),
                SystemLocaleProbe.match(List.of("de-AT"), Set.of("de", "de-AT", "de-CH")));
        assertEquals(Optional.of("de"),
                SystemLocaleProbe.match(List.of("de-DE"), Set.of("de-CH", "de", "en")));
    }

    @Test
    void plainLanguageWishMatchesRegionalTranslation() {
        assertEquals(Optional.of("pt-BR"), SystemLocaleProbe.match(List.of("pt"), Set.of("en", "pt-BR")));
    }

    @Test
    void noMatchYieldsEmpty() {
        assertEquals(Optional.empty(), SystemLocaleProbe.match(List.of("ja"), Set.of("en", "de")));
        assertEquals(Optional.empty(), SystemLocaleProbe.match(List.of(), Set.of("en")));
    }
}
