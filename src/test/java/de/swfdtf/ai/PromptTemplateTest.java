package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Belegt das Akzeptanzkriterium von {@code #6040}: Änderung erzeugt neue Version, alte Ergebnisse bleiben zugeordnet.
 */
class PromptTemplateTest {

    @Test
    void revisionCreatesNewVersionAndOldResultsStayAssignedToTheirVersion() {
        PromptTemplate template = new PromptTemplate("szene.entwurf", "Schreibe {{ort}} als {{stil}}.", "local-mock");
        PromptTemplate.Run first = template.renderCurrent(Map.of("ort", "Wald", "stil", "Krimi"));
        assertEquals(1, first.version());
        assertEquals("Schreibe Wald als Krimi.", first.text());

        int revised = template.revise("Beschreibe {{ort}} nüchtern.", "kagayaki-cloud-2");

        assertEquals(2, revised);
        assertEquals(2, template.currentVersion());
        assertEquals(2, template.history().size());
        assertEquals(1, template.history().get(0).number());
        assertEquals("Schreibe {{ort}} als {{stil}}.", template.history().get(0).body());
        assertEquals("local-mock", template.history().get(0).modelBinding());

        assertEquals(1, first.version());
        assertEquals("local-mock", first.modelBinding());
        assertEquals("Schreibe Wald als Krimi.", first.text());

        PromptTemplate.Run second = template.renderCurrent(Map.of("ort", "Wald"));
        assertEquals(2, second.version());
        assertEquals("kagayaki-cloud-2", second.modelBinding());
        assertEquals("Beschreibe Wald nüchtern.", second.text());

        PromptTemplate.Run stillFirst = template.render(1, Map.of("ort", "See", "stil", "Lyrik"));
        assertEquals(1, stillFirst.version());
        assertEquals("Schreibe See als Lyrik.", stillFirst.text());
    }

    @Test
    void missingPlaceholderValueIsRejected() {
        PromptTemplate template = new PromptTemplate("x", "Hallo {{name}}", "local-mock");
        assertThrows(IllegalArgumentException.class, () -> template.renderCurrent(Map.of()));
    }
}
