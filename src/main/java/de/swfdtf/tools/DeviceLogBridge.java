package de.swfdtf.tools;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Geräte-Logbrücke ({@code #5488}): zerlegt Log-Zeilen von Geräten und Browsern, filtert sie nach Pegel und
 * leitet sie mit Quellkennzeichnung an eine Senke (z. B. die Studio-Konsole) weiter.
 *
 * <p>Erkannte Formate: {@code logcat} ({@code MM-DD HH:MM:SS.mmm PID TID L TAG: msg}), iOS-Syslog
 * ({@code Mon DD HH:MM:SS host prozess[pid] <Level>: msg}) und Browser-Konsole mit vorangestelltem
 * Pegel ({@code [warn] msg}). Nicht erkannte Zeilen werden unverändert als {@link Level#INFO} weitergeleitet.</p>
 *
 * <p>Diese Klasse liest nur einen übergebenen {@link Reader}. Das Starten von {@code adb logcat}, dem
 * iOS-Syslog oder der Browser-Konsole liegt außerhalb dieser Klasse.</p>
 */
public final class DeviceLogBridge {

    /** Herkunft einer Log-Zeile. */
    public enum Source {
        /** Android-logcat. */
        LOGCAT("logcat"),
        /** iOS-Syslog. */
        IOS_SYSLOG("ios"),
        /** Browser-Konsole. */
        BROWSER_CONSOLE("web");

        private final String label;

        Source(String label) {
            this.label = label;
        }

        /**
         * Kurzkennzeichnung für die Ausgabe.
         *
         * @return Kennzeichnung wie {@code logcat}
         */
        public String label() {
            return label;
        }
    }

    /** Log-Pegel, aufsteigend nach Schwere. */
    public enum Level {
        /** Ausführlich. */
        VERBOSE,
        /** Debug. */
        DEBUG,
        /** Information. */
        INFO,
        /** Warnung. */
        WARN,
        /** Fehler oder Fatal. */
        ERROR
    }

    /**
     * Eine geparste Log-Zeile.
     *
     * @param source  Herkunft
     * @param level   Pegel
     * @param tag     Tag bzw. Prozessname, {@code raw} für unerkannte Zeilen
     * @param message Nachrichtentext
     */
    public record Entry(Source source, Level level, String tag, String message) {

        /**
         * Formatierte Ausgabezeile mit Quellkennzeichnung, z. B. {@code [logcat] WARN MyTag: text}.
         *
         * @return Ausgabezeile
         */
        public String render() {
            return "[" + source.label() + "] " + level + " " + tag + ": " + message;
        }
    }

    private static final Pattern LOGCAT_PATTERN = Pattern.compile(
            "^\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3}\\s+\\d+\\s+\\d+\\s+([VDIWEF])\\s+([^:]+?)\\s*:\\s?(.*)$");
    private static final Pattern IOS_PATTERN = Pattern.compile(
            "^\\w{3}\\s+\\d{1,2} \\d{2}:\\d{2}:\\d{2} \\S+ ([^\\[\\s]+)\\[\\d+\\] <(\\w+)>: ?(.*)$");
    private static final Pattern CONSOLE_PATTERN = Pattern.compile("^\\[(debug|log|info|warn|error)\\]\\s?(.*)$");

    private final Consumer<String> sink;
    private final Level minLevel;

    /**
     * Erstellt eine Brücke.
     *
     * @param sink     Empfänger der formatierten Zeilen, z. B. die Studio-Konsole
     * @param minLevel niedrigster weitergeleiteter Pegel
     */
    public DeviceLogBridge(Consumer<String> sink, Level minLevel) {
        this.sink = sink;
        this.minLevel = minLevel;
    }

    /**
     * Zerlegt eine Zeile anhand des Formats der Herkunft.
     *
     * @param source Herkunft der Zeile
     * @param line   Rohzeile ohne Zeilenende
     * @return geparster Eintrag; unerkannte Zeilen werden als {@code raw}-INFO geliefert
     */
    public static Entry parse(Source source, String line) {
        Matcher matcher = switch (source) {
            case LOGCAT -> LOGCAT_PATTERN.matcher(line);
            case IOS_SYSLOG -> IOS_PATTERN.matcher(line);
            case BROWSER_CONSOLE -> CONSOLE_PATTERN.matcher(line);
        };
        if (!matcher.matches()) {
            return new Entry(source, Level.INFO, "raw", line);
        }
        return switch (source) {
            case LOGCAT -> new Entry(source, logcatLevel(matcher.group(1)), matcher.group(2), matcher.group(3));
            case IOS_SYSLOG -> new Entry(source, iosLevel(matcher.group(2)), matcher.group(1), matcher.group(3));
            case BROWSER_CONSOLE -> new Entry(source, consoleLevel(matcher.group(1)), "console", matcher.group(2));
        };
    }

    /**
     * Verarbeitet eine Zeile: parsen, nach Pegel filtern und an die Senke geben.
     *
     * @param source Herkunft
     * @param line   Rohzeile
     * @return {@code true}, wenn die Zeile weitergeleitet wurde
     */
    public boolean accept(Source source, String line) {
        if (line.isBlank()) {
            return false;
        }
        Entry entry = parse(source, line);
        if (entry.level().compareTo(minLevel) < 0) {
            return false;
        }
        sink.accept(entry.render());
        return true;
    }

    /**
     * Liest einen Stream zeilenweise bis zum Ende und leitet die Zeilen weiter.
     *
     * @param source Herkunft des Streams
     * @param reader Quelle, z. B. die Ausgabe eines Prozesses; wird nach dem Lesen geschlossen
     * @return Anzahl weitergeleiteter Zeilen
     * @throws IOException bei Lesefehlern
     */
    public long pump(Source source, Reader reader) throws IOException {
        long forwarded = 0;
        try (BufferedReader buffered = new BufferedReader(reader)) {
            String line;
            while ((line = buffered.readLine()) != null) {
                if (accept(source, line)) {
                    forwarded++;
                }
            }
        }
        return forwarded;
    }

    private static Level logcatLevel(String letter) {
        return switch (letter) {
            case "V" -> Level.VERBOSE;
            case "D" -> Level.DEBUG;
            case "W" -> Level.WARN;
            case "E", "F" -> Level.ERROR;
            default -> Level.INFO;
        };
    }

    private static Level iosLevel(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "debug" -> Level.DEBUG;
            case "warning" -> Level.WARN;
            case "error", "fault" -> Level.ERROR;
            default -> Level.INFO;
        };
    }

    private static Level consoleLevel(String name) {
        return switch (name) {
            case "debug" -> Level.DEBUG;
            case "warn" -> Level.WARN;
            case "error" -> Level.ERROR;
            default -> Level.INFO;
        };
    }
}
