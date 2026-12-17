package de.swfdtf.liveops;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gruppiert Absturzberichte über einen Stacktrace-Fingerabdruck ({@code #5832}).
 *
 * <p>Der Fingerabdruck besteht aus Absturzart, Ausnahmetyp (ohne Meldung), den Engine-Frames
 * ({@code de.swfdtf.*}) als {@code Klasse#Methode} ohne Zeilennummern sowie den Dateinamen des vJava-Stapels.
 * Frames aus Bibliotheken fließen nur ein, wenn keine Engine-Frames vorliegen, und dann ebenfalls ohne Zeilen.
 * Dadurch landen gleichartige Abstürze unabhängig von Zeilenständen in Fremdbibliotheken in einer Gruppe.
 */
public final class CrashGrouping {

    /** Anzahl der Frames, die in den Fingerabdruck eingehen. */
    static final int MAX_FRAMES = 8;

    /** Anzahl der Fallback-Frames, wenn keine Engine-Frames vorliegen. */
    static final int FALLBACK_FRAMES = 3;

    private static final String ENGINE_PACKAGE = "de.swfdtf.";

    private static final Pattern FRAME = Pattern.compile("^\\s*at\\s+([\\w$.]+)\\.([\\w$<>]+)\\(.*\\)\\s*$");

    private CrashGrouping() {
    }

    /**
     * Berechnet den Fingerabdruck eines Berichts.
     *
     * @param report Bericht
     * @return 16 Hexzeichen (gekürzter SHA-256)
     */
    public static String fingerprint(CrashReport report) {
        return hash(normalize(report));
    }

    /**
     * Normalisiert einen Bericht zu der Zeichenkette, aus der der Fingerabdruck entsteht.
     *
     * @param report Bericht
     * @return normalisierte Form
     */
    public static String normalize(CrashReport report) {
        List<String> frames = new ArrayList<>();
        List<String> lines = report.stackTrace().lines().toList();
        for (String line : lines) {
            Matcher m = FRAME.matcher(line);
            if (m.matches() && m.group(1).startsWith(ENGINE_PACKAGE)) {
                frames.add(m.group(1) + "#" + m.group(2));
            }
        }
        if (frames.isEmpty()) {
            for (String line : lines) {
                Matcher m = FRAME.matcher(line);
                if (m.matches()) {
                    frames.add(m.group(1) + "#" + m.group(2));
                    if (frames.size() == FALLBACK_FRAMES) {
                        break;
                    }
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append(report.kind().name()).append('|').append(exceptionType(report.detail())).append('|');
        frames.stream().limit(MAX_FRAMES).forEach(f -> sb.append(f).append(';'));
        sb.append('|');
        for (String script : report.scriptStack()) {
            sb.append(scriptFile(script)).append(';');
        }
        return sb.toString();
    }

    /**
     * Gruppiert Berichte nach Fingerabdruck; Reihenfolge der Gruppen und Berichte bleibt erhalten.
     *
     * @param reports Berichte
     * @return Fingerabdruck → Berichte derselben Gruppe
     */
    public static Map<String, List<CrashReport>> group(Collection<CrashReport> reports) {
        Map<String, List<CrashReport>> groups = new LinkedHashMap<>();
        for (CrashReport report : reports) {
            groups.computeIfAbsent(fingerprint(report), k -> new ArrayList<>()).add(report);
        }
        return groups;
    }

    private static String exceptionType(String detail) {
        int colon = detail.indexOf(": ");
        return (colon >= 0 ? detail.substring(0, colon) : detail).trim();
    }

    private static String scriptFile(String scriptLocation) {
        String head = scriptLocation.trim().split("\\s+", 2)[0];
        int colon = head.lastIndexOf(':');
        return colon > 0 ? head.substring(0, colon) : head;
    }

    private static String hash(String normalized) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(normalized.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
