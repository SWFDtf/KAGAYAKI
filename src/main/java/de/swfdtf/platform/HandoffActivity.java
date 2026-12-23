package de.swfdtf.platform;

import java.util.Map;
import java.util.Objects;

/**
 * Handoff-Aktivität „Lesefortschritt“ für macOS und iOS ({@code #5575}).
 *
 * <p>Enthält Aktivitätstyp, Titel und das {@code userInfo}-Wörterbuch mit Kapitel-ID und Zeilenindex.
 * Die Übergabe an {@code NSUserActivity} erfolgt über eine native Brücke, die hier nicht enthalten ist.
 *
 * @param chapterId Kapitel-ID
 * @param lineIndex Zeilenindex
 * @param title Anzeigetitel
 */
public record HandoffActivity(String chapterId, int lineIndex, String title) {

    /** Aktivitätstyp, unter dem das Gerät den Lesestand anbietet. */
    public static final String ACTIVITY_TYPE = "de.swfdtf.kagayaki.reading";

    /** Schlüssel für die Kapitel-ID im {@code userInfo}-Wörterbuch. */
    public static final String KEY_CHAPTER_ID = "chapterId";

    /** Schlüssel für den Zeilenindex im {@code userInfo}-Wörterbuch. */
    public static final String KEY_LINE_INDEX = "lineIndex";

    /**
     * Erzeugt die Aktivität aus einem Lesestand.
     *
     * @param point Lesestand
     * @return Handoff-Aktivität
     */
    public static HandoffActivity of(ResumePoint point) {
        Objects.requireNonNull(point, "point");
        return new HandoffActivity(point.chapterId(), point.lineIndex(), point.title());
    }

    /**
     * Liefert das {@code userInfo}-Wörterbuch mit Kapitel-ID und Zeilenindex.
     *
     * @return unveränderliche Abbildung
     */
    public Map<String, Object> userInfo() {
        return Map.of(KEY_CHAPTER_ID, chapterId, KEY_LINE_INDEX, lineIndex);
    }
}
