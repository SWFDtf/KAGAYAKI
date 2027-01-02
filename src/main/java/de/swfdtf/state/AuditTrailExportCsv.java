package de.swfdtf.state;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Chronological RFC 4180 export of profile events for QA sign-off ({@code #2400}). */
public final class AuditTrailExportCsv {

    /**
     * One event.
     *
     * @param time   time, {@code null} if the profile does not record it
     * @param type   for example {@code achievement}, {@code ending}, {@code migration}
     * @param id     id
     * @param detail free text
     */
    public record Event(Instant time, String type, String id, String detail) {
    }

    private AuditTrailExportCsv() {
    }

    /**
     * All unlocked achievements of a profile.
     *
     * @param store profile
     * @return events
     */
    public static List<Event> achievements(AchievementProfileStore store) {
        List<Event> events = new ArrayList<>();
        store.unlockedSnapshot().keySet().forEach(id ->
                events.add(new Event(store.unlockTime(id).orElse(null), "achievement", id, "")));
        return events;
    }

    /**
     * Writes the table; events without time come first.
     *
     * @param events events
     * @return CSV with header and CRLF line ends
     */
    public static String toCsv(List<Event> events) {
        StringBuilder out = new StringBuilder("time,type,id,detail\r\n");
        events.stream()
                .sorted(Comparator.comparing(Event::time, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(Event::type).thenComparing(Event::id))
                .forEach(event -> out.append(event.time() == null ? "" : event.time().toString()).append(',')
                        .append(quote(event.type())).append(',').append(quote(event.id())).append(',')
                        .append(quote(event.detail())).append("\r\n"));
        return out.toString();
    }

    private static String quote(String field) {
        // A leading formula sign would be executed by spreadsheet programs.
        String safe = !field.isEmpty() && "=+-@".indexOf(field.charAt(0)) >= 0 ? "'" + field : field;
        return safe.chars().anyMatch(c -> c == ',' || c == '"' || c == '\r' || c == '\n')
                ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }
}
