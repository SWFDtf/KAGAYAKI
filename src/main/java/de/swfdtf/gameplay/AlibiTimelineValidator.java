package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Alibi-Timeline-Abgleich für Detektiv-Fälle ({@code #3059}, {@code DETECTIVE_BOARD}): ordnet
 * Zeugenaussagen und Beweis-Ortsangaben auf einer visuellen Zeitachse von {@code 08:00} bis {@code 24:00} Uhr
 * an, berechnet normierte Positionsbereiche {@code [0..1]} und hebt zeitliche Überschneidungen sowie
 * widersprüchliche Ortsangaben derselben Person zur selben Minute automatisch hervor.
 */
public final class AlibiTimelineValidator {

    /** Beginn der visuellen Zeitachse in Minuten seit Mitternacht ({@code 08:00}). */
    public static final int DAY_START_MINUTE = 8 * 60;
    /** Ende der visuellen Zeitachse in Minuten seit Mitternacht ({@code 24:00}). */
    public static final int DAY_END_MINUTE = 24 * 60;

    /**
     * Einzelne Alibi- oder Beobachtungsangabe auf der Zeitachse.
     *
     * @param id          eindeutige Kennung
     * @param person      betroffene Person
     * @param location    angegebener Aufenthaltsort
     * @param startMinute Beginn in Minuten seit Mitternacht ({@code 480..1440})
     * @param endMinute   Ende in Minuten seit Mitternacht (inklusive, {@code >= startMinute}, {@code <= 1440})
     * @param sourceLabel Herkunft (z. B. Aussage- oder Indizien-ID)
     */
    public record AlibiEntry(
            String id,
            String person,
            String location,
            int startMinute,
            int endMinute,
            String sourceLabel
    ) {
        /** Prüft die Grenzen der Zeitachse und Pflichtfelder. */
        public AlibiEntry {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Alibi-ID darf nicht leer sein");
            }
            if (person == null || person.isBlank()) {
                throw new IllegalArgumentException("Person darf nicht leer sein");
            }
            if (location == null || location.isBlank()) {
                throw new IllegalArgumentException("Ort darf nicht leer sein");
            }
            if (startMinute < DAY_START_MINUTE || endMinute > DAY_END_MINUTE || startMinute > endMinute) {
                throw new IllegalArgumentException("Zeitraum außerhalb 08:00..24:00: "
                        + startMinute + ".." + endMinute);
            }
            person = person.trim();
            location = location.trim();
            sourceLabel = sourceLabel == null ? "" : sourceLabel.trim();
        }

        /**
         * Erzeugt einen Eintrag aus {@code HH:MM}-Zeitangaben zwischen {@code 08:00} und {@code 24:00}.
         *
         * @param id          eindeutige Kennung
         * @param person      betroffene Person
         * @param location    Aufenthaltsort
         * @param startTime   Startzeit im Format {@code HH:MM}
         * @param endTime     Endzeit im Format {@code HH:MM}
         * @param sourceLabel Herkunftsbezeichnung
         * @return neuer Alibi-Eintrag
         */
        public static AlibiEntry of(
                String id,
                String person,
                String location,
                String startTime,
                String endTime,
                String sourceLabel
        ) {
            return new AlibiEntry(id, person, location, parseMinute(startTime), parseMinute(endTime), sourceLabel);
        }

        /**
         * Liefert die normierte Startposition auf der Zeitachse ({@code 0.0} = 08:00, {@code 1.0} = 24:00).
         *
         * @return Startverhältnis
         */
        public double startRatio() {
            return normalizedPosition(startMinute);
        }

        /**
         * Liefert die normierte Endposition auf der Zeitachse ({@code 0.0} = 08:00, {@code 1.0} = 24:00).
         *
         * @return Endverhältnis
         */
        public double endRatio() {
            return normalizedPosition(endMinute);
        }
    }

    /**
     * Zeitliche Überschneidung zweier Aussagen derselben Person.
     *
     * @param first              erster Eintrag
     * @param second             zweiter Eintrag
     * @param overlapStartMinute Beginn der Überschneidung in Minuten (inklusive)
     * @param overlapEndMinute   Ende der Überschneidung in Minuten (inklusive)
     * @param contradiction      {@code true}, wenn sich die Ortsangaben im Überschneidungszeitraum widersprechen
     */
    public record TimelineOverlap(
            AlibiEntry first,
            AlibiEntry second,
            int overlapStartMinute,
            int overlapEndMinute,
            boolean contradiction
    ) {
        /**
         * Formatiert das Überschneidungsintervall als {@code HH:MM-HH:MM}.
         *
         * @return formatierte Zeitspanne
         */
        public String formattedInterval() {
            return formatMinute(overlapStartMinute) + "-" + formatMinute(overlapEndMinute);
        }
    }

    /**
     * Visuelle Hervorhebung eines Überschneidungs- oder Konfliktbereichs auf der 08:00–24:00-Zeitachse.
     *
     * @param person        betroffene Person
     * @param startMinute   Beginn in Minuten
     * @param endMinute     Ende in Minuten
     * @param startRatio    normierte X-Startposition ({@code 0..1})
     * @param endRatio      normierte X-Endposition ({@code 0..1})
     * @param contradiction {@code true} bei Ortswiderspruch, {@code false} bei übereinstimmender Doppelangabe
     * @param entryIds      beteiligte Eintrags-IDs
     */
    public record TimelineHighlight(
            String person,
            int startMinute,
            int endMinute,
            double startRatio,
            double endRatio,
            boolean contradiction,
            List<String> entryIds
    ) {
        /** Kopiert die Eintrags-IDs unveränderlich. */
        public TimelineHighlight {
            entryIds = List.copyOf(entryIds);
        }
    }

    /**
     * Gesamtergebnis des Timeline-Abgleichs.
     *
     * @param entries        alle geprüften Einträge sortiert nach Person und Startzeit
     * @param overlaps       alle zeitlichen Überschneidungen derselben Person
     * @param contradictions alle widersprüchlichen Ortsangaben derselben Person zur selben Minute
     * @param highlights     visuelle Hervorhebungs-Spannen für die 08:00–24:00-Zeitachse
     */
    public record ValidationReport(
            List<AlibiEntry> entries,
            List<TimelineOverlap> overlaps,
            List<TimelineOverlap> contradictions,
            List<TimelineHighlight> highlights
    ) {
        /** Kopiert alle Listen unveränderlich. */
        public ValidationReport {
            entries = List.copyOf(entries);
            overlaps = List.copyOf(overlaps);
            contradictions = List.copyOf(contradictions);
            highlights = List.copyOf(highlights);
        }

        /**
         * Gibt an, ob mindestens ein Ortswiderspruch erkannt wurde.
         *
         * @return {@code true} bei mindestens einem Widerspruch
         */
        public boolean hasContradictions() {
            return !contradictions.isEmpty();
        }

        /**
         * Liefert alle erkannten Widersprüche für eine bestimmte Person.
         *
         * @param person Personenname
         * @return Widersprüche dieser Person
         */
        public List<TimelineOverlap> contradictionsFor(String person) {
            String key = normalizeKey(person);
            List<TimelineOverlap> out = new ArrayList<>();
            for (TimelineOverlap overlap : contradictions) {
                if (normalizeKey(overlap.first().person()).equals(key)) {
                    out.add(overlap);
                }
            }
            return List.copyOf(out);
        }
    }

    private final List<AlibiEntry> entries = new ArrayList<>();

    /** Erzeugt einen leeren Alibi-Timeline-Prüfer. */
    public AlibiTimelineValidator() {
    }

    /**
     * Parst eine Uhrzeit im Format {@code HH:MM} im Bereich {@code 08:00} bis {@code 24:00}.
     *
     * @param hhmm Uhrzeitstring (z. B. {@code "14:30"} oder {@code "24:00"})
     * @return Minuten seit Mitternacht ({@code 480..1440})
     * @throws IllegalArgumentException bei ungültigem Format oder Zeit außerhalb 08:00..24:00
     */
    public static int parseMinute(String hhmm) {
        if (hhmm == null || !hhmm.trim().matches("\\d{1,2}:\\d{2}")) {
            throw new IllegalArgumentException("Ungültiges Zeitformat (erwartet HH:MM): " + hhmm);
        }
        String[] parts = hhmm.trim().split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        if (minute < 0 || minute > 59 || (hour == 24 && minute != 0) || hour > 24) {
            throw new IllegalArgumentException("Ungültige Uhrzeit: " + hhmm);
        }
        int total = hour * 60 + minute;
        if (total < DAY_START_MINUTE || total > DAY_END_MINUTE) {
            throw new IllegalArgumentException("Uhrzeit außerhalb 08:00..24:00: " + hhmm);
        }
        return total;
    }

    /**
     * Formatiert Minuten seit Mitternacht als {@code HH:MM}.
     *
     * @param minute Minuten ({@code 480..1440})
     * @return formatierte Uhrzeit
     */
    public static String formatMinute(int minute) {
        if (minute < DAY_START_MINUTE || minute > DAY_END_MINUTE) {
            throw new IllegalArgumentException("Minute außerhalb 08:00..24:00: " + minute);
        }
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }

    /**
     * Bildet eine Minute innerhalb {@code [08:00, 24:00]} normiert auf {@code [0.0, 1.0]} ab.
     *
     * @param minute Minuten seit Mitternacht ({@code 480..1440})
     * @return normierte Position auf der Zeitachse
     */
    public static double normalizedPosition(int minute) {
        if (minute < DAY_START_MINUTE || minute > DAY_END_MINUTE) {
            throw new IllegalArgumentException("Minute außerhalb 08:00..24:00: " + minute);
        }
        return (minute - DAY_START_MINUTE) / (double) (DAY_END_MINUTE - DAY_START_MINUTE);
    }

    /**
     * Fügt einen Alibi-Eintrag hinzu.
     *
     * @param entry Alibi-Eintrag
     */
    public void addEntry(AlibiEntry entry) {
        entries.add(Objects.requireNonNull(entry, "entry"));
    }

    /**
     * Übernimmt eine Orts-Behauptung aus {@link EvidenceBoardGraph.Claim} mit vollen Stundenangaben
     * ({@code 8..24}) auf die Zeitachse.
     *
     * @param id          eindeutige Eintrags-ID
     * @param claim       Ortsbehauptung ({@code attribute == "location"} oder {@code "ort"})
     * @param sourceLabel Herkunftsbezeichnung
     */
    public void addFromHourClaim(String id, EvidenceBoardGraph.Claim claim, String sourceLabel) {
        Objects.requireNonNull(claim, "claim");
        String attr = claim.attribute().toLowerCase(Locale.ROOT);
        if (!"location".equals(attr) && !"ort".equals(attr)) {
            return;
        }
        int startMin = (int) claim.from() * 60;
        int endMin = (int) claim.to() * 60;
        addEntry(new AlibiEntry(id, claim.subject(), claim.value(), startMin, endMin, sourceLabel));
    }

    /**
     * Entfernt alle Einträge.
     */
    public void clear() {
        entries.clear();
    }

    /**
     * Liefert alle derzeit registrierten Einträge.
     *
     * @return unveränderliche Liste der Einträge
     */
    public List<AlibiEntry> entries() {
        return List.copyOf(entries);
    }

    /**
     * Führt den vollständigen Abgleich über die 08:00–24:00-Zeitachse durch, erkennt sämtliche zeitlichen
     * Überschneidungen und widersprüchlichen Ortsangaben derselben Person zur selben Minute und erzeugt
     * visuelle Hervorhebungen.
     *
     * @return Prüfbericht
     */
    public ValidationReport validate() {
        List<AlibiEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparing((AlibiEntry e) -> normalizeKey(e.person()))
                .thenComparingInt(AlibiEntry::startMinute)
                .thenComparingInt(AlibiEntry::endMinute)
                .thenComparing(AlibiEntry::id));

        Map<String, List<AlibiEntry>> byPerson = new LinkedHashMap<>();
        for (AlibiEntry entry : sorted) {
            byPerson.computeIfAbsent(normalizeKey(entry.person()), k -> new ArrayList<>()).add(entry);
        }

        List<TimelineOverlap> overlaps = new ArrayList<>();
        List<TimelineOverlap> contradictions = new ArrayList<>();
        List<TimelineHighlight> highlights = new ArrayList<>();

        for (List<AlibiEntry> group : byPerson.values()) {
            for (int i = 0; i < group.size(); i++) {
                AlibiEntry a = group.get(i);
                for (int j = i + 1; j < group.size(); j++) {
                    AlibiEntry b = group.get(j);
                    int start = Math.max(a.startMinute(), b.startMinute());
                    int end = Math.min(a.endMinute(), b.endMinute());
                    if (start <= end) {
                        boolean contradiction = !normalizeKey(a.location()).equals(normalizeKey(b.location()));
                        TimelineOverlap overlap = new TimelineOverlap(a, b, start, end, contradiction);
                        overlaps.add(overlap);
                        if (contradiction) {
                            contradictions.add(overlap);
                        }
                        highlights.add(new TimelineHighlight(
                                a.person(),
                                start,
                                end,
                                normalizedPosition(start),
                                normalizedPosition(end),
                                contradiction,
                                List.of(a.id(), b.id())));
                    }
                }
            }
        }

        return new ValidationReport(sorted, overlaps, contradictions, highlights);
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
