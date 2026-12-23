package de.swfdtf.lsp;

import com.google.gson.JsonObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Selbstdiagnose des Sprachservers ({@code #5383}): Anfrage {@code vjava/serverStatus} liefert einen Klartext-Bericht
 * mit Version, Projektmodell, Indexstatus, Cache-Größen und letzten Fehlern. Der Bericht besteht aus Zeilen der Form
 * {@code Feld: Wert}, enthält keine Steuerzeichen und lässt sich dadurch unverändert in Fehlerberichte kopieren.
 */
final class ServerStatusReport {

    /** Anfrage-Methode des Sprachservers. */
    static final String METHOD = "vjava/serverStatus";

    /** Maximale Anzahl gemerkter Fehlermeldungen. */
    static final int ERROR_LIMIT = 10;

    /** Maximale Länge einer Fehlermeldung im Bericht in Zeichen. */
    static final int MESSAGE_LIMIT = 200;

    private ServerStatusReport() {
    }

    /**
     * Momentaufnahme des Serverzustands.
     *
     * @param version         Engine-Version
     * @param state           Lebenszyklus-Zustand des Servers
     * @param workspaceFolders Anzahl der Workspace-Ordner
     * @param openDocuments   Anzahl geöffneter Dokumente
     * @param projectRoots    Wurzeln der erkannten Projektmodelle
     * @param indexedFiles    Anzahl der Dateien in der Analysedatenbank
     * @param indexPersisted  {@code true}, wenn die persistente Indexablage aktiv ist
     * @param memoEntries     Anzahl abgeleiteter Cache-Einträge
     * @param heapUsedBytes   belegter Heap in Byte
     * @param heapMaxBytes    maximaler Heap in Byte
     * @param recentErrors    letzte Fehlermeldungen, älteste zuerst
     */
    record Snapshot(String version, String state, int workspaceFolders, int openDocuments,
                    List<String> projectRoots, int indexedFiles, boolean indexPersisted, int memoEntries,
                    long heapUsedBytes, long heapMaxBytes, List<String> recentErrors) {
    }

    /**
     * Merkt die letzten Fehlermeldungen des Servers in begrenzter Länge.
     */
    static final class ErrorLog {

        private final Deque<String> entries = new ArrayDeque<>();

        /**
         * Hält eine Fehlermeldung fest; die ältesten Einträge fallen über {@link #ERROR_LIMIT} hinaus weg.
         *
         * @param message Fehlermeldung, {@code null} wird als unbekannter Fehler festgehalten
         */
        synchronized void record(String message) {
            entries.addLast(clean(message));
            while (entries.size() > ERROR_LIMIT) {
                entries.removeFirst();
            }
        }

        /**
         * Liefert die gemerkten Meldungen.
         *
         * @return Kopie der Meldungen, älteste zuerst
         */
        synchronized List<String> recent() {
            return new ArrayList<>(entries);
        }

        private static String clean(String message) {
            String text = message == null ? "unbekannter Fehler" : message.replaceAll("\\s+", " ").strip();
            if (text.isEmpty()) {
                text = "unbekannter Fehler";
            }
            return text.length() > MESSAGE_LIMIT ? text.substring(0, MESSAGE_LIMIT) + "..." : text;
        }
    }

    /**
     * Formatiert eine Momentaufnahme als Klartext-Bericht.
     *
     * @param snapshot Momentaufnahme
     * @return Bericht mit einer Zeile je Feld, ohne Steuerzeichen außer Zeilenumbruch
     */
    static String format(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot must not be null");
        StringBuilder out = new StringBuilder();
        line(out, "Version", snapshot.version());
        line(out, "Zustand", snapshot.state());
        line(out, "Workspace-Ordner", Integer.toString(snapshot.workspaceFolders()));
        line(out, "Geöffnete Dokumente", Integer.toString(snapshot.openDocuments()));
        line(out, "Projektmodelle", Integer.toString(snapshot.projectRoots().size()));
        line(out, "Projektwurzeln", snapshot.projectRoots().isEmpty() ? "keine" : String.join(", ",
                snapshot.projectRoots()));
        line(out, "Indexstatus", String.format(Locale.ROOT, "%d Dateien, Persistenz %s", snapshot.indexedFiles(),
                snapshot.indexPersisted() ? "aktiv" : "aus"));
        line(out, "Cache-Einträge", Integer.toString(snapshot.memoEntries()));
        line(out, "Heap belegt", String.format(Locale.ROOT, "%d MiB von %d MiB",
                snapshot.heapUsedBytes() >> 20, snapshot.heapMaxBytes() >> 20));
        line(out, "Letzte Fehler", snapshot.recentErrors().isEmpty() ? "keine" : Integer.toString(
                snapshot.recentErrors().size()));
        for (String error : snapshot.recentErrors()) {
            out.append("  - ").append(error).append('\n');
        }
        return out.toString();
    }

    /**
     * Beantwortet eine {@code vjava/serverStatus}-Anfrage.
     *
     * @param snapshot Momentaufnahme
     * @return JSON mit dem Feld {@code text}, das den Klartext-Bericht enthält
     */
    static JsonObject request(Snapshot snapshot) {
        JsonObject result = new JsonObject();
        result.addProperty("text", format(snapshot));
        return result;
    }

    private static void line(StringBuilder out, String key, String value) {
        out.append(key).append(": ").append(value).append('\n');
    }
}
