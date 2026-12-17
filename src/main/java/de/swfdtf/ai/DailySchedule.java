package de.swfdtf.ai;

import java.util.List;

/**
 * Uhrzeitbasierter 24-Stunden-Plan ({@code #4441}). Jeder Eintrag gilt ab seiner Startminute bis zum nächsten
 * Eintrag; der letzte gilt bis Mitternacht. Die Lücke-Freiheit folgt daraus ohne Sonderfälle.
 */
public final class DailySchedule {

    /** Minuten je Tag. */
    public static final int MINUTES_PER_DAY = 24 * 60;

    /**
     * Ein Plan-Eintrag.
     *
     * @param startMinute Startminute des Tages in {@code [0, 1440)}
     * @param anchor Zielanker ab dieser Minute
     */
    public record Entry(int startMinute, Anchor anchor) {
    }

    private final Entry[] entries;

    /**
     * Legt den Plan fest. Der erste Eintrag muss um Mitternacht beginnen, die Startminuten müssen streng
     * aufsteigen.
     *
     * @param entries Einträge in zeitlicher Reihenfolge
     * @throws IllegalArgumentException bei ungültiger Reihenfolge oder Startminute
     */
    public DailySchedule(List<Entry> entries) {
        if (entries.isEmpty() || entries.get(0).startMinute() != 0) {
            throw new IllegalArgumentException("Plan muss um Mitternacht beginnen");
        }
        int previous = -1;
        for (Entry entry : entries) {
            if (entry.startMinute() <= previous || entry.startMinute() >= MINUTES_PER_DAY) {
                throw new IllegalArgumentException("Startminuten müssen streng aufsteigen: " + entry);
            }
            previous = entry.startMinute();
        }
        this.entries = entries.toArray(new Entry[0]);
    }

    /**
     * Gibt den Anker zu einer Uhrzeit zurück.
     *
     * @param minuteOfDay Minute des Tages in {@code [0, 1440)}
     * @return aktiver Zielanker
     */
    public Anchor anchorAt(int minuteOfDay) {
        Anchor active = entries[0].anchor();
        for (Entry entry : entries) {
            if (entry.startMinute() > minuteOfDay) {
                break;
            }
            active = entry.anchor();
        }
        return active;
    }
}
