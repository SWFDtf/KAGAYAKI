package de.swfdtf.lsp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Interaktiver REPL-Server für vJava ({@code #5325}): zeilenbasiertes Protokoll über Textströme oder TCP.
 *
 * <p>Befehle: {@code :type <ausdruck>} liefert den Typ eines Ausdrucks, {@code <ausdruck>} liefert den Wert,
 * {@code :help} zeigt die Befehle, {@code :quit} beendet die Sitzung. Die Auswertung erfolgt über einen
 * injizierten {@link Evaluator}; so bleibt das Paket {@code lsp} frei von Abhängigkeiten auf {@code state}, und der
 * Spielzustand wird vom Aufrufer eingebunden.</p>
 *
 * <p>Terminal und TCP-Clients (z. B. eine VSCode-Erweiterung) sprechen dasselbe Zeilenprotokoll. Antworten sind
 * einzeilig; Fehler beginnen mit {@code Fehler:}.</p>
 */
public final class VJavaReplServer {

    /** Prompt, der im interaktiven Modus vor jeder Eingabe ausgegeben wird. */
    public static final String PROMPT = "vjava> ";

    /** Auswertung eines vJava-Ausdrucks gegen den aktuellen Zustand. */
    @FunctionalInterface
    public interface Evaluator {
        /**
         * Wertet einen Ausdruck aus.
         *
         * @param expression Ausdruck als Text
         * @return Ergebnis (darf {@code null} sein)
         * @throws Exception bei ungültigem Ausdruck oder Laufzeitfehler
         */
        Object evaluate(String expression) throws Exception;
    }

    private static final String HELP = ":type <ausdruck> | <ausdruck> | :help | :quit";

    private final Evaluator evaluator;

    /**
     * Erzeugt einen REPL-Server.
     *
     * @param evaluator Auswertung der Ausdrücke
     */
    public VJavaReplServer(Evaluator evaluator) {
        this.evaluator = evaluator;
    }

    /**
     * Verarbeitet genau eine Eingabezeile und liefert die Antwort.
     *
     * @param line Eingabezeile
     * @return einzeilige Antwort; leer für leere Eingaben
     */
    public String execute(String line) {
        String input = line == null ? "" : line.strip();
        if (input.isEmpty()) {
            return "";
        }
        if (input.equals(":help")) {
            return HELP;
        }
        try {
            if (input.startsWith(":type ")) {
                String expr = input.substring(":type ".length()).strip();
                Object value = evaluator.evaluate(expr);
                return expr + " : " + typeName(value);
            }
            if (input.startsWith(":")) {
                return "Fehler: unbekannter Befehl " + input;
            }
            return format(evaluator.evaluate(input));
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return "Fehler: " + message.replace('\n', ' ');
        }
    }

    /**
     * Führt die REPL-Schleife über Reader und Writer aus, bis {@code :quit} oder das Eingabe-Ende erreicht ist.
     *
     * @param in  Eingabe (Zeilen)
     * @param out Ausgabe
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public void run(Reader in, Writer out) throws IOException {
        BufferedReader reader = new BufferedReader(in);
        String line;
        out.write(PROMPT);
        out.flush();
        while ((line = reader.readLine()) != null) {
            String input = line.strip();
            if (input.equals(":quit") || input.equals(":q")) {
                break;
            }
            String reply = execute(line);
            if (!reply.isEmpty()) {
                out.write(reply);
                out.write('\n');
            }
            out.write(PROMPT);
            out.flush();
        }
    }

    /**
     * Nimmt genau einen TCP-Client entgegen und bedient ihn mit dem Zeilenprotokoll.
     *
     * @param server lauschender Server-Socket
     * @throws IOException bei Socket-Fehlern
     */
    public void serve(ServerSocket server) throws IOException {
        try (Socket client = server.accept()) {
            Reader in = new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8);
            Writer out = new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8);
            run(in, out);
            out.flush();
        }
    }

    /**
     * Liefert den vJava-Typnamen eines Wertes.
     *
     * @param value Wert
     * @return Typname (z. B. {@code String}, {@code Integer}, {@code null})
     */
    static String typeName(Object value) {
        return value == null ? "null" : value.getClass().getSimpleName();
    }

    private static String format(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String s) {
            return "\"" + s + "\"";
        }
        return String.valueOf(value);
    }
}
