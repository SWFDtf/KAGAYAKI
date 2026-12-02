package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Ingame-Kalender und Tageszeit-Scheduler ({@code #4050}): konfigurierbare Zeit-Skala, Tagesabschnitte
 * ({@link DayPart#DAWN}, {@link DayPart#DAY}, {@link DayPart#DUSK}, {@link DayPart#NIGHT}), Wochentage und
 * Monate sowie registrierbare Zeitfenster-Callbacks.
 *
 * <p>Die Zeit läuft in ganzen Ingame-Minuten. Beim Vorspulen ({@link #advanceMinutes(long)}) werden alle im
 * Intervall liegenden Ereignisse (Tageswechsel, Wochen-/Monatswechsel, Tagesabschnittswechsel, Fenster-Beginn
 * und -Ende) zuerst bestimmt und dann strikt chronologisch ausgeliefert; bei gleicher Minute gilt die
 * Reihenfolge der Ereignisarten ({@link EventKind}), danach die Registrierungsreihenfolge. Während eines
 * Callbacks zeigt {@link #totalMinutes()} die Minute des gerade gelieferten Ereignisses. Die Klasse ist nicht
 * thread-sicher und gehört dem Simulations-Thread.</p>
 */
public final class WorldClock {

    /** Minuten pro Ingame-Tag. */
    public static final int MINUTES_PER_DAY = 24 * 60;

    /** Tagesabschnitte; {@link #NIGHT} reicht über Mitternacht hinweg bis zum Morgengrauen. */
    public enum DayPart {
        /** Morgengrauen. */
        DAWN,
        /** Tag. */
        DAY,
        /** Abenddämmerung. */
        DUSK,
        /** Nacht. */
        NIGHT
    }

    /** Art eines Uhr-Ereignisses; die Ordinalzahl bestimmt die Reihenfolge innerhalb derselben Minute. */
    public enum EventKind {
        /** Ein neuer Kalendertag beginnt (Mitternacht). */
        DAY_CHANGED,
        /** Ein neuer Wochenzyklus beginnt (erster Wochentag). */
        WEEK_CHANGED,
        /** Ein neuer Monat beginnt. */
        MONTH_CHANGED,
        /** Der Tagesabschnitt wechselt. */
        DAY_PART_CHANGED,
        /** Ein Zeitfenster beginnt. */
        WINDOW_ENTERED,
        /** Ein Zeitfenster endet. */
        WINDOW_EXITED
    }

    /**
     * Kalenderdefinition aus Monaten (Name, Länge in Tagen) und Wochentagen.
     *
     * @param monthNames   Monatsnamen in Jahresreihenfolge (mindestens einer)
     * @param monthLengths Länge jedes Monats in Tagen (gleiche Anzahl wie {@code monthNames}, jeweils &gt; 0)
     * @param weekdayNames Wochentagsnamen in Wochenreihenfolge (mindestens einer)
     */
    public record Calendar(List<String> monthNames, List<Integer> monthLengths, List<String> weekdayNames) {

        /** Validiert und kopiert die Listen. */
        public Calendar {
            monthNames = List.copyOf(monthNames);
            monthLengths = List.copyOf(monthLengths);
            weekdayNames = List.copyOf(weekdayNames);
            if (monthNames.isEmpty() || monthNames.size() != monthLengths.size() || weekdayNames.isEmpty()) {
                throw new IllegalArgumentException("calendar needs equal, non-empty month lists and weekdays");
            }
            for (int length : monthLengths) {
                if (length <= 0) {
                    throw new IllegalArgumentException("month length must be positive");
                }
            }
        }

        /**
         * Gregorianisch anmutender Standardkalender (12 Monate, 365 Tage, 7 Wochentage).
         *
         * @return Standardkalender
         */
        public static Calendar standard() {
            return new Calendar(
                    List.of("January", "February", "March", "April", "May", "June", "July", "August",
                            "September", "October", "November", "December"),
                    List.of(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31),
                    List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"));
        }

        /**
         * Anzahl der Tage eines Jahres.
         *
         * @return Summe aller Monatslängen
         */
        public int daysPerYear() {
            int sum = 0;
            for (int length : monthLengths) {
                sum += length;
            }
            return sum;
        }
    }

    /**
     * Konfiguration der Uhr.
     *
     * @param timeScale      Ingame-Sekunden pro realer Sekunde (&gt; 0)
     * @param dawnStartHour  Beginn des Morgengrauens (volle Stunde, 0–23)
     * @param dayStartHour   Beginn des Tages (&gt; {@code dawnStartHour})
     * @param duskStartHour  Beginn der Dämmerung (&gt; {@code dayStartHour})
     * @param nightStartHour Beginn der Nacht (&gt; {@code duskStartHour}, &lt; 24)
     * @param calendar       Kalenderdefinition
     */
    public record Config(double timeScale, int dawnStartHour, int dayStartHour, int duskStartHour,
                         int nightStartHour, Calendar calendar) {

        /** Validiert die Konfiguration. */
        public Config {
            Objects.requireNonNull(calendar, "calendar");
            if (!(timeScale > 0) || Double.isInfinite(timeScale)) {
                throw new IllegalArgumentException("timeScale must be positive and finite");
            }
            if (dawnStartHour < 0 || dawnStartHour >= dayStartHour || dayStartHour >= duskStartHour
                    || duskStartHour >= nightStartHour || nightStartHour >= 24) {
                throw new IllegalArgumentException("day part hours must be strictly ascending within 0..23");
            }
        }

        /**
         * Standardkonfiguration: 60 Ingame-Sekunden pro realer Sekunde, Dawn 05:00, Day 07:00, Dusk 18:00,
         * Night 20:00, Standardkalender.
         *
         * @return Standardkonfiguration
         */
        public static Config standard() {
            return new Config(60.0, 5, 7, 18, 20, Calendar.standard());
        }
    }

    /**
     * Kalenderdatum und Uhrzeit.
     *
     * @param year         Jahr (ab 1)
     * @param month        Monat (ab 1)
     * @param dayOfMonth   Tag im Monat (ab 1)
     * @param weekday      Wochentag-Index (ab 0)
     * @param weekdayName  Wochentagsname
     * @param monthName    Monatsname
     * @param hour         Stunde (0–23)
     * @param minute       Minute (0–59)
     * @param dayIndex     laufende Tagesnummer seit Beginn (ab 0)
     */
    public record CalendarDate(int year, int month, int dayOfMonth, int weekday, String weekdayName,
                               String monthName, int hour, int minute, long dayIndex) {
    }

    /**
     * Ein ausgeliefertes Uhr-Ereignis.
     *
     * @param minute Ingame-Minute (seit Beginn) des Ereignisses
     * @param kind   Art des Ereignisses
     * @param name   Name des Tagesabschnitts ({@link EventKind#DAY_PART_CHANGED}) bzw. Fenster-ID, sonst leer
     * @param date   Kalenderdatum zum Zeitpunkt des Ereignisses
     */
    public record ClockEvent(long minute, EventKind kind, String name, CalendarDate date) {
    }

    private record Window(String id, int start, int end, Consumer<ClockEvent> onEnter,
                          Consumer<ClockEvent> onExit) {
        boolean contains(int minuteOfDay) {
            return start < end ? minuteOfDay >= start && minuteOfDay < end
                    : minuteOfDay >= start || minuteOfDay < end;
        }
    }

    private record Pending(long minute, EventKind kind, String name, int order, Consumer<ClockEvent> target) {
    }

    private final Config config;
    private final int yearLength;
    private final List<Window> windows = new ArrayList<>();
    private final List<Consumer<ClockEvent>> listeners = new ArrayList<>();
    private long totalMinutes;
    private double secondRemainder;
    private boolean advancing;

    /**
     * Erzeugt eine Uhr bei Ingame-Minute 0 (Tag 1, Jahr 1, 00:00, erster Wochentag).
     *
     * @param config Konfiguration
     */
    public WorldClock(Config config) {
        this(config, 0L);
    }

    /**
     * Erzeugt eine Uhr mit Startzeit.
     *
     * @param config       Konfiguration
     * @param startMinutes Ingame-Minuten seit Beginn (&ge; 0)
     */
    public WorldClock(Config config, long startMinutes) {
        this.config = Objects.requireNonNull(config, "config");
        if (startMinutes < 0) {
            throw new IllegalArgumentException("startMinutes must not be negative");
        }
        this.yearLength = config.calendar().daysPerYear();
        this.totalMinutes = startMinutes;
    }

    /**
     * Registriert einen globalen Listener für alle Ereignisse (in chronologischer Reihenfolge).
     *
     * @param listener Listener
     */
    public void addListener(Consumer<ClockEvent> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Registriert ein Zeitfenster {@code [startMinuteOfDay, endMinuteOfDay)}; ist das Ende kleiner als der
     * Beginn, läuft das Fenster über Mitternacht. Beim Registrieren wird kein Callback ausgelöst.
     *
     * @param id               Fenster-ID
     * @param startMinuteOfDay Beginn in Minuten seit Mitternacht (0–1439)
     * @param endMinuteOfDay   Ende in Minuten seit Mitternacht (0–1439, ungleich Beginn)
     * @param onEnter          Callback beim Betreten (nullable)
     * @param onExit           Callback beim Verlassen (nullable)
     */
    public void registerWindow(String id, int startMinuteOfDay, int endMinuteOfDay,
                               Consumer<ClockEvent> onEnter, Consumer<ClockEvent> onExit) {
        Objects.requireNonNull(id, "id");
        if (startMinuteOfDay < 0 || startMinuteOfDay >= MINUTES_PER_DAY || endMinuteOfDay < 0
                || endMinuteOfDay >= MINUTES_PER_DAY || startMinuteOfDay == endMinuteOfDay) {
            throw new IllegalArgumentException("window bounds must differ and lie within one day");
        }
        windows.add(new Window(id, startMinuteOfDay, endMinuteOfDay, onEnter, onExit));
    }

    /**
     * Spult die Uhr um reale Sekunden vor (Ingame-Zeit = reale Sekunden × {@link Config#timeScale()}); Reste
     * unterhalb einer Ingame-Minute bleiben erhalten.
     *
     * @param realSeconds reale Sekunden (&ge; 0)
     */
    public void advanceReal(double realSeconds) {
        if (realSeconds < 0 || Double.isNaN(realSeconds)) {
            throw new IllegalArgumentException("realSeconds must not be negative");
        }
        secondRemainder += realSeconds * config.timeScale();
        long minutes = (long) Math.floor(secondRemainder / 60.0);
        secondRemainder -= minutes * 60.0;
        if (minutes > 0) {
            advanceMinutes(minutes);
        }
    }

    /**
     * Spult die Uhr um Ingame-Stunden vor.
     *
     * @param hours Ingame-Stunden (&ge; 0)
     */
    public void advanceHours(long hours) {
        advanceMinutes(Math.multiplyExact(hours, 60L));
    }

    /**
     * Spult die Uhr um Ingame-Minuten vor und liefert alle Ereignisse im Intervall chronologisch aus.
     *
     * @param minutes Ingame-Minuten (&ge; 0)
     * @throws IllegalStateException bei Aufruf aus einem Callback heraus
     */
    public void advanceMinutes(long minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("minutes must not be negative");
        }
        if (advancing) {
            throw new IllegalStateException("advance must not be called from a clock callback");
        }
        long from = totalMinutes;
        long to = Math.addExact(from, minutes);
        List<Pending> pending = collect(from, to);
        advancing = true;
        try {
            for (Pending p : pending) {
                totalMinutes = p.minute();
                ClockEvent event = new ClockEvent(p.minute(), p.kind(), p.name(), dateAt(p.minute()));
                for (Consumer<ClockEvent> listener : List.copyOf(listeners)) {
                    listener.accept(event);
                }
                if (p.target() != null) {
                    p.target().accept(event);
                }
            }
        } finally {
            totalMinutes = to;
            advancing = false;
        }
    }

    /**
     * Gesamte vergangene Ingame-Zeit.
     *
     * @return Ingame-Minuten seit Beginn
     */
    public long totalMinutes() {
        return totalMinutes;
    }

    /**
     * Aktuelles Kalenderdatum samt Uhrzeit.
     *
     * @return Kalenderdatum
     */
    public CalendarDate date() {
        return dateAt(totalMinutes);
    }

    /**
     * Aktueller Tagesabschnitt.
     *
     * @return Tagesabschnitt
     */
    public DayPart dayPart() {
        return dayPartAt((int) (totalMinutes % MINUTES_PER_DAY));
    }

    /**
     * Zeitskala der Uhr.
     *
     * @return Ingame-Sekunden pro realer Sekunde
     */
    public double timeScale() {
        return config.timeScale();
    }

    private DayPart dayPartAt(int minuteOfDay) {
        int hour = minuteOfDay / 60;
        if (hour >= config.nightStartHour() || hour < config.dawnStartHour()) {
            return DayPart.NIGHT;
        }
        if (hour >= config.duskStartHour()) {
            return DayPart.DUSK;
        }
        if (hour >= config.dayStartHour()) {
            return DayPart.DAY;
        }
        return DayPart.DAWN;
    }

    private CalendarDate dateAt(long minute) {
        long dayIndex = minute / MINUTES_PER_DAY;
        int minuteOfDay = (int) (minute % MINUTES_PER_DAY);
        Calendar calendar = config.calendar();
        int year = (int) (dayIndex / yearLength) + 1;
        int dayOfYear = (int) (dayIndex % yearLength);
        int month = 0;
        while (dayOfYear >= calendar.monthLengths().get(month)) {
            dayOfYear -= calendar.monthLengths().get(month);
            month++;
        }
        int weekday = (int) (dayIndex % calendar.weekdayNames().size());
        return new CalendarDate(year, month + 1, dayOfYear + 1, weekday, calendar.weekdayNames().get(weekday),
                calendar.monthNames().get(month), minuteOfDay / 60, minuteOfDay % 60, dayIndex);
    }

    private List<Pending> collect(long from, long to) {
        List<Pending> result = new ArrayList<>();
        if (to == from) {
            return result;
        }
        int[] boundaryHours = {config.dawnStartHour(), config.dayStartHour(), config.duskStartHour(),
            config.nightStartHour()};
        DayPart[] parts = {DayPart.DAWN, DayPart.DAY, DayPart.DUSK, DayPart.NIGHT};
        int weekLength = config.calendar().weekdayNames().size();
        long firstDay = from / MINUTES_PER_DAY;
        long lastDay = to / MINUTES_PER_DAY;
        int order = 0;
        for (long day = firstDay; day <= lastDay; day++) {
            long base = day * MINUTES_PER_DAY;
            if (base > from && base <= to) {
                result.add(new Pending(base, EventKind.DAY_CHANGED, "", order++, null));
                if (day % weekLength == 0) {
                    result.add(new Pending(base, EventKind.WEEK_CHANGED, "", order++, null));
                }
                if (dateAt(base).dayOfMonth() == 1) {
                    result.add(new Pending(base, EventKind.MONTH_CHANGED, "", order++, null));
                }
            }
            for (int i = 0; i < boundaryHours.length; i++) {
                long minute = base + boundaryHours[i] * 60L;
                if (minute > from && minute <= to) {
                    result.add(new Pending(minute, EventKind.DAY_PART_CHANGED, parts[i].name(), order++, null));
                }
            }
            for (Window w : windows) {
                long enter = base + w.start();
                if (enter > from && enter <= to) {
                    result.add(new Pending(enter, EventKind.WINDOW_ENTERED, w.id(), order++, w.onEnter()));
                }
                long exit = base + w.end();
                if (exit > from && exit <= to) {
                    result.add(new Pending(exit, EventKind.WINDOW_EXITED, w.id(), order++, w.onExit()));
                }
            }
        }
        result.sort(Comparator.comparingLong(Pending::minute).thenComparing(p -> p.kind().ordinal())
                .thenComparingInt(Pending::order));
        return result;
    }
}
