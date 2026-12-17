package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Zeit-, Wetter- und Pflanzenwachstums-Scheduler ({@code #3041}).
 *
 * <p>Ein Spieltag endet mit {@link #sleepNextDay()}: Die Ausdauer wird aufgefüllt, das Tageszeit-Segment springt auf
 * den Morgen zurück, gegossene Felder wachsen um eine Stufe, ungegossene Felder pausieren genau diesen einen Tag, und
 * danach verdunstet die Bodenfeuchte. Das Wetter des neuen Tages kommt aus einer injizierten {@link Forecast}. An
 * Regentagen werden alle bepflanzten Felder zu Tagesbeginn automatisch bewässert. Nicht thread-sicher.</p>
 */
public final class FarmSimClock {

    /** Ausdauer nach dem Schlafen. */
    public static final int MAX_STAMINA = 100;
    /** Ausdauerkosten einer Bewässerung. */
    public static final int WATER_COST = 5;

    /** Tageszeit-Segmente eines Spieltags in Reihenfolge. */
    public enum DayPart {
        /** Morgen (Tagesbeginn). */
        MORNING,
        /** Tag. */
        DAY,
        /** Abend. */
        EVENING,
        /** Nacht (letztes Segment vor dem Schlafen). */
        NIGHT
    }

    /** Wetterprognose je Spieltag. */
    @FunctionalInterface
    public interface Forecast {
        /**
         * Liefert, ob es am angegebenen Tag regnet.
         *
         * @param day Spieltag (ab 1)
         * @return {@code true} bei Regen
         */
        boolean isRain(int day);
    }

    /**
     * Ergebnis eines Tageswechsels.
     *
     * @param day     neuer Spieltag
     * @param rain    Wetter des neuen Tages
     * @param grown   Plätze, die am beendeten Tag gegossen waren und gewachsen sind
     * @param paused  Plätze, die am beendeten Tag ungegossen waren und pausierten
     */
    public record DayReport(int day, boolean rain, List<Integer> grown, List<Integer> paused) {

        /** Friert die Listen unveränderlich ein. */
        public DayReport {
            grown = List.copyOf(grown);
            paused = List.copyOf(paused);
        }
    }

    private final int[] ripeDays;
    private final int[] growth;
    private final boolean[] moist;
    private final Forecast forecast;
    private int day = 1;
    private int stamina = MAX_STAMINA;
    private DayPart dayPart = DayPart.MORNING;
    private boolean rainToday;

    /**
     * Erzeugt den Scheduler und wendet das Wetter des ersten Tages an.
     *
     * @param plots    Anzahl Felder ({@code >= 1})
     * @param forecast Wetterprognose
     */
    public FarmSimClock(int plots, Forecast forecast) {
        if (plots < 1) {
            throw new IllegalArgumentException("plots muss >= 1 sein: " + plots);
        }
        this.ripeDays = new int[plots];
        this.growth = new int[plots];
        this.moist = new boolean[plots];
        this.forecast = Objects.requireNonNull(forecast, "forecast");
        startDay();
    }

    /**
     * Pflanzt auf einem leeren Feld.
     *
     * @param plot         Feld
     * @param ripeAfterDays benötigte Wachstumsstufen bis zur Reife ({@code >= 1})
     * @return {@code true}, wenn gepflanzt
     */
    public boolean plant(int plot, int ripeAfterDays) {
        checkPlot(plot);
        if (ripeDays[plot] != 0 || ripeAfterDays < 1) {
            return false;
        }
        ripeDays[plot] = ripeAfterDays;
        growth[plot] = 0;
        moist[plot] = rainToday;
        return true;
    }

    /**
     * Bewässert ein bepflanztes Feld für den laufenden Tag.
     *
     * @param plot Feld
     * @return {@code true}, wenn bewässert (unzureichende Ausdauer oder leeres Feld: {@code false})
     */
    public boolean water(int plot) {
        checkPlot(plot);
        if (ripeDays[plot] == 0 || stamina < WATER_COST) {
            return false;
        }
        stamina -= WATER_COST;
        moist[plot] = true;
        return true;
    }

    /**
     * Schaltet das Tageszeit-Segment eine Stufe weiter, höchstens bis {@link DayPart#NIGHT}.
     *
     * @return neues Segment
     */
    public DayPart advanceSegment() {
        dayPart = DayPart.values()[Math.min(dayPart.ordinal() + 1, DayPart.NIGHT.ordinal())];
        return dayPart;
    }

    /**
     * Beendet den Tag: Wachstum und Verdunstung, dann neuer Tag mit Ausdauer-Reset, Morgen und Wetter.
     *
     * @return Bericht über den beendeten Tag und das Wetter des neuen Tages
     */
    public DayReport sleepNextDay() {
        List<Integer> grown = new ArrayList<>();
        List<Integer> paused = new ArrayList<>();
        for (int i = 0; i < ripeDays.length; i++) {
            if (ripeDays[i] == 0) {
                continue;
            }
            if (moist[i]) {
                growth[i] = Math.min(ripeDays[i], growth[i] + 1);
                grown.add(i);
            } else {
                paused.add(i);
            }
            moist[i] = false;
        }
        day++;
        stamina = MAX_STAMINA;
        dayPart = DayPart.MORNING;
        startDay();
        return new DayReport(day, rainToday, grown, paused);
    }

    /**
     * Liefert den aktuellen Spieltag.
     *
     * @return Tag (ab 1)
     */
    public int day() {
        return day;
    }

    /**
     * Liefert das aktuelle Tageszeit-Segment.
     *
     * @return Segment
     */
    public DayPart dayPart() {
        return dayPart;
    }

    /**
     * Liefert die verbleibende Ausdauer.
     *
     * @return Ausdauer
     */
    public int stamina() {
        return stamina;
    }

    /**
     * Liefert, ob heute geregnet hat.
     *
     * @return {@code true} bei Regen
     */
    public boolean rainToday() {
        return rainToday;
    }

    /**
     * Liefert die Wachstumsstufe eines Felds.
     *
     * @param plot Feld
     * @return Stufe
     */
    public int growth(int plot) {
        checkPlot(plot);
        return growth[plot];
    }

    /**
     * Liefert, ob ein Feld heute bewässert ist.
     *
     * @param plot Feld
     * @return {@code true}, wenn feucht
     */
    public boolean isMoist(int plot) {
        checkPlot(plot);
        return moist[plot];
    }

    /**
     * Liefert, ob ein Feld reif ist.
     *
     * @param plot Feld
     * @return {@code true}, wenn bepflanzt und reif
     */
    public boolean isRipe(int plot) {
        checkPlot(plot);
        return ripeDays[plot] != 0 && growth[plot] >= ripeDays[plot];
    }

    private void startDay() {
        rainToday = forecast.isRain(day);
        if (rainToday) {
            for (int i = 0; i < ripeDays.length; i++) {
                if (ripeDays[i] != 0) {
                    moist[i] = true;
                }
            }
        }
    }

    private void checkPlot(int plot) {
        if (plot < 0 || plot >= ripeDays.length) {
            throw new IllegalArgumentException("Feld außerhalb 0.." + (ripeDays.length - 1) + ": " + plot);
        }
    }
}
