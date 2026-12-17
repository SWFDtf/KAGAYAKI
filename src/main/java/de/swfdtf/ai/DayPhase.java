package de.swfdtf.ai;

/**
 * Tag- oder Nachtphase einer In-Game-Uhrzeit ({@code #4441}). Tag liegt im Intervall 06:00 bis unter 18:00.
 */
public enum DayPhase {

    /** Tag: 06:00 bis unter 18:00. */
    DAY,
    /** Nacht: 18:00 bis unter 06:00. */
    NIGHT;

    private static final int DAY_START_MINUTE = 6 * 60;
    private static final int DAY_END_MINUTE = 18 * 60;

    /**
     * Ermittelt die Phase zu einer Uhrzeit.
     *
     * @param minuteOfDay Minute des Tages in {@code [0, 1440)}
     * @return Tag oder Nacht
     */
    public static DayPhase at(int minuteOfDay) {
        return minuteOfDay >= DAY_START_MINUTE && minuteOfDay < DAY_END_MINUTE ? DAY : NIGHT;
    }
}
