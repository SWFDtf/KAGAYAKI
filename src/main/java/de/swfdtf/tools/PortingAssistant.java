package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Schrittmodell des Portierungsassistenten für eine neue Plattform ({@code #5569}).
 *
 * <p>Die Schritte laufen in fester Reihenfolge: Zielwahl, Profil, Linterbefunde, Testbuild. Ein Schritt lässt sich
 * nur abschließen, wenn er der nächste offene ist. Der Lint-Schritt gelingt nur ohne Fehler, der Testbuild nur bei
 * erfolgreichem Lauf. Dieses Modell enthält keine Oberfläche und startet keinen Build; Studio-Dialog und
 * Web-Build-Anbindung sind nicht umgesetzt.</p>
 */
public final class PortingAssistant {

    /** Schritte des Assistenten in ihrer festen Reihenfolge. */
    public enum Step {
        /** Auswahl der Zielplattform. */
        TARGET,
        /** Auswahl des Build-Profils. */
        PROFILE,
        /** Durchsicht der Linterbefunde. */
        LINT_REVIEW,
        /** Testbuild der Zielplattform. */
        TEST_BUILD
    }

    /**
     * Ein abgeschlossener Schritt mit Notiz.
     *
     * @param step   abgeschlossener Schritt
     * @param detail kurze Notiz, z. B. gewähltes Ziel
     */
    public record Completed(Step step, String detail) {

        /**
         * Validiert den Eintrag.
         *
         * @param step   Schritt
         * @param detail Notiz
         * @throws NullPointerException bei {@code null}-Werten
         */
        public Completed {
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(detail, "detail");
        }
    }

    private final List<Completed> completed = new ArrayList<>();

    /** Erzeugt einen Assistenten ohne abgeschlossene Schritte. */
    public PortingAssistant() {
    }

    /**
     * Liefert den nächsten offenen Schritt.
     *
     * @return nächster Schritt; leer, wenn alle Schritte abgeschlossen sind
     */
    public Optional<Step> nextStep() {
        Step[] steps = Step.values();
        return completed.size() < steps.length ? Optional.of(steps[completed.size()]) : Optional.empty();
    }

    /**
     * Schließt den nächsten offenen Schritt ab.
     *
     * @param step   Schritt, der erwartet wird
     * @param detail Notiz
     * @throws IllegalStateException wenn {@code step} nicht der nächste offene Schritt ist
     */
    public void complete(Step step, String detail) {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(detail, "detail");
        if (nextStep().orElse(null) != step) {
            throw new IllegalStateException("Erwartet wird " + nextStep().map(Enum::name).orElse("nichts")
                    + ", nicht " + step.name());
        }
        completed.add(new Completed(step, detail));
    }

    /**
     * Prüft die Linterbefunde und schließt den Lint-Schritt nur bei null Fehlern ab.
     *
     * @param errorCount Anzahl der Linterfehler
     * @throws IllegalStateException bei offenen Fehlern oder falschem Schritt
     */
    public void reviewLint(int errorCount) {
        if (errorCount < 0) {
            throw new IllegalArgumentException("errorCount darf nicht negativ sein: " + errorCount);
        }
        if (errorCount > 0) {
            throw new IllegalStateException("Linterfehler offen: " + errorCount);
        }
        complete(Step.LINT_REVIEW, "0 Linterfehler");
    }

    /**
     * Meldet das Ergebnis des Testbuilds und schließt den Schritt nur bei Erfolg ab.
     *
     * @param success {@code true}, wenn der Testbuild gelungen ist
     * @throws IllegalStateException bei fehlgeschlagenem Build oder falschem Schritt
     */
    public void reportTestBuild(boolean success) {
        if (!success) {
            throw new IllegalStateException("Testbuild fehlgeschlagen");
        }
        complete(Step.TEST_BUILD, "Testbuild gelungen");
    }

    /**
     * Liefert die abgeschlossenen Schritte in Reihenfolge.
     *
     * @return unveränderliche Kopie der Liste
     */
    public List<Completed> completedSteps() {
        return List.copyOf(completed);
    }
}
