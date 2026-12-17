package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CharacterVoiceChecker} ({@code #6037}). */
class CharacterVoiceCheckerTest {

    private static final String BASE = String.join("\n",
            "koenigin \"Ich bitte Euch, mir aufmerksam zuzuhören.\"",
            "koenigin \"Der Winter ist in diesem Jahr ungewöhnlich streng.\"",
            "koenigin \"Bringt mir den Spiegel, ich wünsche ihn zu befragen.\"",
            "koenigin \"Ihr werdet meinen Befehl noch vor Sonnenuntergang ausführen.\"",
            "koenigin \"Niemand in diesem Reich darf schöner sein als ich.\"",
            "koenigin \"Geht nun und berichtet mir, sobald Ihr zurückkehrt.\"",
            "jaeger \"Ey, das ist doch krass.\"");

    @Test
    void stronglyDeviatingLineIsMarkedWithReason() {
        String updated = BASE + "\nkoenigin \"Ey Alter, hast du 'nen Vogel? Voll krass!\""
                + "\nkoenigin \"Bringt mir noch heute den Apfel, ich bitte Euch.\"";

        List<CharacterVoiceChecker.Deviation> found = CharacterVoiceChecker.checkNewLines(BASE, updated, "koenigin");

        assertEquals(1, found.size());
        assertTrue(found.get(0).line().startsWith("Ey Alter"));
        assertFalse(found.get(0).reasons().isEmpty());
        assertTrue(found.get(0).reasons().stream().anyMatch(r -> r.contains("Umgangssprache") && r.contains("krass")));
        assertTrue(found.get(0).reasons().stream().anyMatch(r -> r.contains("Duzt")));
    }

    @Test
    void elevatedLineDeviatesFromCasualVoiceAndSmallProfilesAreNotJudged() {
        CharacterVoiceChecker casual = new CharacterVoiceChecker(List.of("Ey, was geht?", "Voll geil hier.",
                "Nee, hab ich nich gesehen.", "Du checkst das eh nicht.", "Okay, chill mal."));

        CharacterVoiceChecker.Deviation deviation =
                casual.check("Wahrlich, gestatten Majestät, dass ich untertänigst widerspreche.");

        assertNotNull(deviation);
        assertTrue(deviation.reasons().get(0).contains("Gehobene Wendung"));
        assertNull(casual.check("Ey, du checkst das voll nicht."));
        assertNull(new CharacterVoiceChecker(List.of("Hallo.")).check("Ey krass Alter!"));
    }
}
