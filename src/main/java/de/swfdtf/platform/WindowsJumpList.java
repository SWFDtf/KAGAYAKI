package de.swfdtf.platform;

import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Modell der Windows-Sprungliste „Weiterlesen“ ({@code #5574}): die drei letzten Spielstände als Einträge.
 *
 * <p>Diese Klasse erzeugt nur die Einträge. Das Eintragen in die Taskleiste ({@code ICustomDestinationList})
 * braucht eine native Windows-Anbindung, die in dieser Umgebung nicht vorhanden ist.
 */
public final class WindowsJumpList {

    /** Kategorie-Name der Sprungliste. */
    public static final String CATEGORY = "Weiterlesen";

    /** Maximale Anzahl Einträge. */
    public static final int MAX_ENTRIES = 3;

    private WindowsJumpList() {
    }

    /**
     * Ein Eintrag der Sprungliste.
     *
     * @param title Anzeigetitel
     * @param link Deep-Link, der beim Anklicken geöffnet wird
     */
    public record Entry(String title, URI link) {
    }

    /**
     * Liefert die drei neuesten Spielstände, neueste zuerst.
     *
     * @param points Spielstände
     * @return höchstens {@link #MAX_ENTRIES} Einträge
     */
    public static List<Entry> recentEntries(Collection<ResumePoint> points) {
        Objects.requireNonNull(points, "points");
        return points.stream()
                .sorted(ResumePoint.NEWEST_FIRST)
                .limit(MAX_ENTRIES)
                .map(p -> new Entry(p.title(), ResumeDeepLink.encode(p)))
                .toList();
    }
}
