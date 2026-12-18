package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code DETECTIVE_BOARD} ({@code #3032}): der Bot löst den Fall durch korrekte
 * Beweis-Verknüpfung bis zum Überführungs-Ending.
 */
class DetectiveBoardStarterTest {

    @Test
    void falldeklariertZehnBeweisstuecke() {
        assertEquals(10, new DetectiveBoardStarter().evidenceIds().size());
        assertEquals(10, DetectiveBoardStarter.EVIDENCE_COUNT);
    }

    @Test
    void botLoestDenFallDurchKorrekteVerknuepfungBisZumUeberfuehrungsEnding() {
        DetectiveBoardStarter.Result result = new DetectiveBoardStarter().solve();

        assertTrue(result.solved(), "Täter muss überführt werden");
        assertEquals(DetectiveBoardStarter.CULPRIT, result.accused());
        assertEquals(DetectiveBoardStarter.ENDING_CONVICTION, result.ending());
        assertTrue(result.labels().contains("refuted_" + DetectiveBoardStarter.CULPRIT),
                "Widerlegungs-Label des Täters fehlt");
    }

    @Test
    void nurEchteWiderspruecheWerdenGeprueftUndGlaubwuerdigkeitBleibtErhalten() {
        DetectiveBoardStarter.Result result = new DetectiveBoardStarter().solve();

        assertEquals(1, result.presented(), "nur das Beweisstück gegen das Alibi darf geprüft werden");
        assertEquals(100, result.credibility(), "ohne Fehlprüfung darf keine Glaubwürdigkeit verloren gehen");
        assertEquals(1, result.labels().size());
    }
}
