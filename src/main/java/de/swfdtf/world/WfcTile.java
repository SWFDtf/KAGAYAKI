package de.swfdtf.world;

/**
 * Basis-Kachel mit Sockel-Tags an den vier Kanten ({@code #4444}).
 *
 * <p>Ein Sockel-Tag ist ein Name. Ein Name ohne Vorzeichen ist symmetrisch und passt zu sich selbst
 * ({@code "road"} ↔ {@code "road"}). Ein Name mit Suffix {@code +} oder {@code -} ist chiral und passt nur zum
 * Gegenstück mit umgekehrtem Vorzeichen ({@code "arc+"} ↔ {@code "arc-"}); das Vorzeichen wird im Uhrzeigersinn
 * entlang der Kante gelesen. Rotation erhält Vorzeichen, Spiegelung kehrt sie um.</p>
 *
 * @param name     eindeutiger Name
 * @param north    Sockel Nord (−y)
 * @param east     Sockel Ost (+x)
 * @param south    Sockel Süd (+y)
 * @param west     Sockel West (−x)
 * @param weight   Auswahlgewicht (größer als 0)
 * @param symmetry Symmetrieklasse, aus der Varianten abgeleitet werden
 */
public record WfcTile(String name, String north, String east, String south, String west, double weight,
                      Symmetry symmetry) {

    /** Symmetrieklasse der Variantenableitung. */
    public enum Symmetry {
        /** Nur die Kachel selbst. */
        NONE,
        /** Die vier Drehungen (C4). */
        ROTATE,
        /** Alle acht Elemente der Diedergruppe D4 (Drehungen und Spiegelungen). */
        D4
    }
}
