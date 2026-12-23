package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Selbsttest gegen die Steam-Deck-Kriterien ({@code #5568}).
 *
 * <p>Der Test bewertet vom Aufrufer gelieferte Messwerte je Kriterium (Auflösung, Textgröße, Vollbild,
 * Standardsteuerung) gegen das Profil {@link DeviceProfile#STEAM_DECK} und erzeugt einen Bericht mit
 * Bestanden/Nicht-bestanden je Kriterium. Die Messung selbst (Fenstergröße am echten Gerät, Steam-Eingabe)
 * liegt außerhalb dieser Klasse; auf dieser Maschine gibt es kein Steam Deck.</p>
 */
public final class SteamDeckSelfTest {

    private SteamDeckSelfTest() {
    }

    /**
     * Gemessene Werte des laufenden Geräts.
     *
     * @param windowWidth             Fensterbreite in Pixeln
     * @param windowHeight            Fensterhöhe in Pixeln
     * @param fontScale               wirksame Schriftskalierung
     * @param fullscreen              {@code true}, wenn das Fenster im Vollbild läuft
     * @param standardControlsMapped  {@code true}, wenn die Standard-Gamepad-Belegung aktiv ist
     */
    public record Measurements(int windowWidth, int windowHeight, float fontScale, boolean fullscreen,
                               boolean standardControlsMapped) {
    }

    /**
     * Ergebnis eines einzelnen Kriteriums.
     *
     * @param criterion Kriterium, z. B. {@code Auflösung}
     * @param passed    {@code true}, wenn das Kriterium erfüllt ist
     * @param detail    Erläuterung mit Soll- und Istwert
     */
    public record CriterionResult(String criterion, boolean passed, String detail) {
    }

    /**
     * Bericht über alle Kriterien.
     *
     * @param results Ergebnisse in fester Reihenfolge
     */
    public record Report(List<CriterionResult> results) {

        /** Prüft die Liste und kopiert sie. */
        public Report {
            results = List.copyOf(results);
        }

        /**
         * Gibt an, ob alle Kriterien bestanden wurden.
         *
         * @return {@code true}, wenn kein Kriterium fehlschlägt
         */
        public boolean passed() {
            return results.stream().allMatch(CriterionResult::passed);
        }

        /**
         * Erzeugt eine lesbare Textfassung des Berichts.
         *
         * @return eine Zeile je Kriterium plus Zusammenfassung
         */
        public String toText() {
            StringBuilder text = new StringBuilder("Steam-Deck-Selbsttest\n");
            for (CriterionResult result : results) {
                text.append(result.passed() ? "[BESTANDEN] " : "[NICHT BESTANDEN] ")
                        .append(result.criterion()).append(": ").append(result.detail()).append('\n');
            }
            long passedCount = results.stream().filter(CriterionResult::passed).count();
            text.append("Ergebnis: ").append(passedCount).append('/').append(results.size()).append(" bestanden");
            return text.toString();
        }
    }

    /**
     * Bewertet die Messwerte gegen das Steam-Deck-Profil.
     *
     * @param measured gemessene Werte
     * @return Bericht mit vier Kriterien
     */
    public static Report evaluate(Measurements measured) {
        Objects.requireNonNull(measured, "measured");
        DeviceProfile deck = DeviceProfile.STEAM_DECK;
        List<CriterionResult> results = new ArrayList<>();

        boolean resolutionOk = measured.windowWidth() == deck.windowWidth()
                && measured.windowHeight() == deck.windowHeight();
        results.add(new CriterionResult("Auflösung", resolutionOk,
                "Soll " + deck.windowWidth() + "x" + deck.windowHeight()
                        + ", Ist " + measured.windowWidth() + "x" + measured.windowHeight()));

        boolean textOk = measured.fontScale() >= deck.fontScale();
        results.add(new CriterionResult("Textgröße", textOk,
                "Soll mindestens " + deck.fontScale() + ", Ist " + measured.fontScale()));

        results.add(new CriterionResult("Vollbild", measured.fullscreen(),
                measured.fullscreen() ? "aktiv" : "Fenstermodus"));

        results.add(new CriterionResult("Standardsteuerung", measured.standardControlsMapped(),
                measured.standardControlsMapped() ? "Standard-Gamepad-Belegung aktiv" : "Belegung abweichend"));

        return new Report(results);
    }
}
