package de.swfdtf.platform;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Lesestand eines Spielstands: Kapitel-ID, Zeilenindex, Anzeigetitel und Speicherzeitpunkt.
 *
 * <p>Gemeinsame Eingabe für Sprungliste, Handoff, Startbildschirm-Widget und Kurzbefehl-Aktion
 * ({@code #5574}–{@code #5577}). Die Klasse hängt nicht von {@code de.swfdtf.state} ab; der Aufrufer
 * übersetzt seine Spielstände in diesen Datentyp.
 *
 * @param chapterId Kapitel-ID, nur {@code A-Z a-z 0-9 _ . -}, 1 bis 64 Zeichen
 * @param lineIndex Zeilenindex im Kapitel, nicht negativ
 * @param title Anzeigetitel des Spielstands
 * @param savedAt Speicherzeitpunkt
 */
public record ResumePoint(String chapterId, int lineIndex, String title, Instant savedAt) {

    /** Zulässige Kapitel-IDs; Schrägstriche und Leerzeichen sind ausgeschlossen, damit Links eindeutig bleiben. */
    static final Pattern CHAPTER_ID = Pattern.compile("[A-Za-z0-9_.\\-]{1,64}");

    /** Sortiert vom neuesten zum ältesten Spielstand. */
    public static final Comparator<ResumePoint> NEWEST_FIRST = Comparator.comparing(ResumePoint::savedAt).reversed();

    /**
     * Prüft die Werte.
     *
     * @throws IllegalArgumentException bei ungültiger Kapitel-ID oder negativem Zeilenindex
     * @throws NullPointerException bei fehlendem Titel oder Zeitpunkt
     */
    public ResumePoint {
        Objects.requireNonNull(chapterId, "chapterId");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(savedAt, "savedAt");
        if (!CHAPTER_ID.matcher(chapterId).matches()) {
            throw new IllegalArgumentException("Ungültige Kapitel-ID: " + chapterId);
        }
        if (lineIndex < 0) {
            throw new IllegalArgumentException("Zeilenindex ist negativ: " + lineIndex);
        }
    }

    /**
     * Liefert den neuesten Lesestand.
     *
     * @param points Spielstände, auch leer
     * @return neuester Lesestand oder leer
     */
    public static Optional<ResumePoint> latest(Collection<ResumePoint> points) {
        return points.stream().min(NEWEST_FIRST);
    }
}
