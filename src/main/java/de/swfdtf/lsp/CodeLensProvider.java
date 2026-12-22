package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.List;

/**
 * Code-Lenses über Labels ({@code #5253}): Verweiszähler, „Ab hier abspielen“ und
 * „Test ausführen“ als Befehle.
 *
 * <p>{@code workspace/executeCommand} führt {@value #PLAY_FROM_LABEL} über den {@link PlayFromLabel}-Rückruf aus.
 * Der Rückruf wird vom Host gesetzt, der die Laufzeit kennt (Studio-Bridge). Ohne Host meldet der Befehl einen
 * Fehler, statt still zu scheitern.</p>
 */
final class CodeLensProvider {

    /** Befehl „Ab hier abspielen“; Argumente: Dokument-URI, Labelname. */
    static final String PLAY_FROM_LABEL = "kagayaki.playFromLabel";
    /** Befehl des Verweiszählers; Argumente: Dokument-URI, Labelname. Die Anzeige übernimmt der Client. */
    static final String SHOW_REFERENCES = "kagayaki.showReferences";
    /** Befehl „Test ausführen“ für Labels mit Präfix {@code test_}; ausgeführt vom {@link TestDiscoveryProvider}. */
    static final String RUN_TEST = "kagayaki.runTest";
    /** Alle vom Server angebotenen Befehle, für die Capability {@code executeCommandProvider}. */
    static final List<String> COMMANDS = List.of(PLAY_FROM_LABEL, SHOW_REFERENCES, RUN_TEST);

    private static final String TEST_PREFIX = "test_";

    /**
     * Rückruf, der ein Label in der laufenden Anwendung anspringt.
     */
    @FunctionalInterface
    interface PlayFromLabel {

        /**
         * Startet die Wiedergabe am Label.
         *
         * @param uri   Dokument-URI, in dem das Label deklariert ist
         * @param label Labelname
         * @return {@code true}, wenn der Sprung gelungen ist
         */
        boolean play(String uri, String label);
    }

    private final ProjectIndex index;
    private volatile PlayFromLabel playFromLabel;

    /**
     * Erzeugt den Provider.
     *
     * @param index Projektindex
     */
    CodeLensProvider(ProjectIndex index) {
        this.index = index;
    }

    /**
     * Setzt den Host-Rückruf für {@value #PLAY_FROM_LABEL}.
     *
     * @param handler Rückruf oder {@code null}, um ihn zu entfernen
     */
    void playFromLabel(PlayFromLabel handler) {
        this.playFromLabel = handler;
    }

    /**
     * Liefert die Code-Lenses aller Labels einer Datei.
     *
     * @param uri Dokument-URI
     * @return LSP-Code-Lenses
     */
    JsonArray lenses(String uri) {
        JsonArray out = new JsonArray();
        FileTokenIndex idx = index.of(uri);
        if (idx == null) {
            return out;
        }
        for (FileTokenIndex.Decl d : idx.decls()) {
            if (!"label".equals(d.kind())) {
                continue;
            }
            JsonObject range = rangeOf(d);
            int refs = incomingJumps(d.name());
            out.add(lens(range, refs == 1 ? "1 Verweis" : refs + " Verweise", SHOW_REFERENCES, uri, d.name()));
            out.add(lens(range, "Ab hier abspielen", PLAY_FROM_LABEL, uri, d.name()));
            if (d.name().startsWith(TEST_PREFIX)) {
                out.add(lens(range, "Test ausführen", RUN_TEST, uri, d.name()));
            }
        }
        return out;
    }

    /**
     * Führt einen Befehl aus.
     *
     * @param command   Befehlsname
     * @param arguments Argumente des Befehls
     * @return Ergebnis des Befehls
     * @throws IllegalStateException    wenn kein Host den Rückruf gesetzt hat
     * @throws IllegalArgumentException bei unbekanntem Befehl oder fehlenden Argumenten
     */
    JsonElement execute(String command, JsonArray arguments) {
        if (!COMMANDS.contains(command)) {
            throw new IllegalArgumentException("Unbekannter Befehl: " + command);
        }
        if (!PLAY_FROM_LABEL.equals(command)) {
            throw new IllegalArgumentException("Befehl ist nur als Anzeige verfügbar: " + command);
        }
        if (arguments.size() < 2) {
            throw new IllegalArgumentException(PLAY_FROM_LABEL + " erwartet URI und Labelname");
        }
        PlayFromLabel handler = playFromLabel;
        if (handler == null) {
            throw new IllegalStateException("Keine Laufzeit verbunden: Wiedergabe am Label nicht möglich");
        }
        return new JsonPrimitive(handler.play(arguments.get(0).getAsString(), arguments.get(1).getAsString()));
    }

    private int incomingJumps(String name) {
        int n = 0;
        for (ProjectIndex.RefSite site : index.references(name)) {
            if ("jump".equals(site.ref().role()) || "call".equals(site.ref().role())) {
                n++;
            }
        }
        return n;
    }

    private static JsonObject rangeOf(FileTokenIndex.Decl d) {
        JsonObject range = new JsonObject();
        range.add("start", NavigationService.position(d.line(), d.column()));
        range.add("end", NavigationService.position(d.line(), d.column() + d.length()));
        return range;
    }

    private static JsonObject lens(JsonObject range, String title, String command, String uri, String label) {
        JsonArray args = new JsonArray();
        args.add(uri);
        args.add(label);
        JsonObject cmd = new JsonObject();
        cmd.addProperty("title", title);
        cmd.addProperty("command", command);
        cmd.add("arguments", args);
        JsonObject lens = new JsonObject();
        lens.add("range", range);
        lens.add("command", cmd);
        return lens;
    }
}
