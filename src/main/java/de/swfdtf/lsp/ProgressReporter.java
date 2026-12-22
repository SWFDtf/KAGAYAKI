package de.swfdtf.lsp;

import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * Fortschrittsmeldungen über Work-Done-Tokens ({@code $/progress}, {@code #5262}).
 *
 * <p>Ein Vorgang besteht aus {@link #begin(int)}, beliebig vielen {@link #advance(int)}-Schritten und
 * {@link #end()}. Der Prozentwert wird aus erledigten und gesamten Schritten berechnet und steigt nie: Eine
 * Meldung wird nur gesendet, wenn sich der ganzzahlige Prozentwert erhöht. Die Schrittzahl wird auf die Gesamtzahl
 * begrenzt.</p>
 */
public final class ProgressReporter {

    /** Benachrichtigungsmethode für Fortschritt. */
    public static final String METHOD = "$/progress";

    private final JsonRpcConnection connection;
    private final String token;
    private final String title;
    private int total;
    private int lastPercent = -1;

    /**
     * Erzeugt einen Fortschrittsmelder für ein Work-Done-Token.
     *
     * @param connection Verbindung zum Client
     * @param token      Work-Done-Token, das der Client akzeptiert hat
     * @param title      Titel des Vorgangs, z. B. „Indexierung“
     */
    public ProgressReporter(JsonRpcConnection connection, String token, String title) {
        this.connection = connection;
        this.token = token;
        this.title = title;
    }

    /**
     * Berechnet den ganzzahligen Prozentwert, auf 0 bis 100 begrenzt. Ein leerer Vorgang gilt als vollständig.
     *
     * @param done  erledigte Schritte
     * @param total gesamte Schritte
     * @return Prozentwert
     */
    public static int percentOf(int done, int total) {
        if (total <= 0) {
            return 100;
        }
        return Math.max(0, Math.min(100, (int) ((long) done * 100 / total)));
    }

    /**
     * Startet den Vorgang mit 0 Prozent.
     *
     * @param totalSteps Anzahl der Schritte
     * @throws IOException bei Schreibfehlern
     */
    public void begin(int totalSteps) throws IOException {
        total = Math.max(0, totalSteps);
        lastPercent = 0;
        JsonObject value = value("begin");
        value.addProperty("title", title);
        value.addProperty("percentage", 0);
        value.addProperty("cancellable", false);
        send(value);
    }

    /**
     * Meldet erledigte Schritte; sendet nur bei steigendem Prozentwert.
     *
     * @param done erledigte Schritte insgesamt
     * @throws IOException bei Schreibfehlern
     */
    public void advance(int done) throws IOException {
        int percent = percentOf(Math.min(done, total), total);
        if (percent <= lastPercent) {
            return;
        }
        lastPercent = percent;
        JsonObject value = value("report");
        value.addProperty("percentage", percent);
        value.addProperty("message", Math.min(done, total) + " / " + total);
        send(value);
    }

    /**
     * Beendet den Vorgang mit 100 Prozent.
     *
     * @throws IOException bei Schreibfehlern
     */
    public void end() throws IOException {
        lastPercent = 100;
        send(value("end"));
    }

    private JsonObject value(String kind) {
        JsonObject value = new JsonObject();
        value.addProperty("kind", kind);
        return value;
    }

    private void send(JsonObject value) throws IOException {
        JsonObject params = new JsonObject();
        params.addProperty("token", token);
        params.add("value", value);
        connection.notify(METHOD, params);
    }
}
