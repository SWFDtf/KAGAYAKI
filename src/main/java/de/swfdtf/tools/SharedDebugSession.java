package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import de.swfdtf.parser.ConditionEvaluator;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/**
 * Geteilte Debugging-Sitzung zweier Studio-Instanzen ({@code #1319}): Breakpoints, Pause-Zustand,
 * Watch-Ergebnisse und {@code Step Over} als zeilenweises JSON über TCP.
 *
 * <p>Der Host besitzt Laufzeit und Debugger. Befehle des Clients werden erst in {@link Host#poll()} auf dem
 * Laufzeit-Thread ausgeführt. Ein Client muss zuerst das Sitzungs-Token senden. Gelauscht wird nur auf der
 * übergebenen Adresse.</p>
 */
public final class SharedDebugSession {

    private static final Gson GSON = new Gson();

    /**
     * Nachricht des Protokolls.
     *
     * @param type        {@code hello}, {@code breakpoints}, {@code paused}, {@code stepOver},
     *                    {@code addBreakpoint} oder {@code removeBreakpoint}
     * @param token       Sitzungs-Token (nur {@code hello})
     * @param label       Label
     * @param index       Anweisungsindex
     * @param location    Quelldatei:Zeile der angehaltenen Anweisung
     * @param watches     Watch-Ausdruck zu Ergebnis
     * @param breakpoints Einträge {@code label:index}
     */
    public record Message(String type, String token, String label, int index, String location,
                          Map<String, String> watches, List<String> breakpoints) {

        static Message command(String type, String label, int index) {
            return new Message(type, null, label, index, null, null, null);
        }
    }

    private SharedDebugSession() {
    }

    private static void send(PrintWriter out, Message message) {
        out.println(GSON.toJson(message));
    }

    private static void readLoop(BufferedReader in, Consumer<Message> handler) {
        Thread thread = new Thread(() -> {
            try {
                for (String line = in.readLine(); line != null; line = in.readLine()) {
                    handler.accept(GSON.fromJson(line, Message.class));
                }
            } catch (IOException | JsonSyntaxException ex) {
                // Verbindung beendet oder unbrauchbar: Leser endet.
            }
        }, "shared-debug-reader");
        thread.setDaemon(true);
        thread.start();
    }

    /** Host-Seite. */
    public static final class Host implements AutoCloseable {
        private final ScriptDebugger debugger;
        private final ScriptRuntime runtime;
        private final ServerSocket server;
        private final String token;
        private final List<String> watches;
        private final Queue<Message> commands = new ConcurrentLinkedQueue<>();
        private volatile PrintWriter out;
        private volatile Socket peer;

        /**
         * Öffnet die Sitzung.
         *
         * @param debugger Debugger, bereits mit {@code runtime} verbunden
         * @param runtime  Laufzeit
         * @param address  Bindeadresse
         * @param token    Sitzungs-Token
         * @param watches  Watch-Ausdrücke
         * @throws IOException wenn nicht gelauscht werden kann
         */
        public Host(ScriptDebugger debugger, ScriptRuntime runtime, InetAddress address, String token,
                    List<String> watches) throws IOException {
            this.debugger = Objects.requireNonNull(debugger, "debugger");
            this.runtime = Objects.requireNonNull(runtime, "runtime");
            this.token = Objects.requireNonNull(token, "token");
            this.watches = List.copyOf(watches);
            this.server = new ServerSocket(0, 1, address);
            debugger.addStopListener(this::publishPause);
            debugger.addPauseListener(r -> {
                if (debugger.getPausedStatement().isEmpty()) {
                    publishPause();
                }
            });
            Thread accept = new Thread(this::accept, "shared-debug-accept");
            accept.setDaemon(true);
            accept.start();
        }

        /**
         * Liefert den Port.
         *
         * @return Port
         */
        public int port() {
            return server.getLocalPort();
        }

        private void accept() {
            try {
                while (!server.isClosed()) {
                    Socket socket = server.accept();
                    socket.setSoTimeout(5000);
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    Message hello;
                    try {
                        hello = GSON.fromJson(in.readLine(), Message.class);
                    } catch (IOException | JsonSyntaxException ex) {
                        hello = null;
                    }
                    if (hello == null || !token.equals(hello.token())) {
                        socket.close();
                        continue;
                    }
                    socket.setSoTimeout(0);
                    peer = socket;
                    out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                    publishBreakpoints();
                    readLoop(in, commands::add);
                }
            } catch (IOException ex) {
                // Server geschlossen.
            }
        }

        /** Führt eingegangene Client-Befehle auf dem aufrufenden Laufzeit-Thread aus. */
        public void poll() {
            for (Message m = commands.poll(); m != null; m = commands.poll()) {
                switch (m.type()) {
                    case "stepOver" -> debugger.stepOver(runtime);
                    case "addBreakpoint" -> {
                        debugger.addBreakpoint(m.label(), m.index());
                        publishBreakpoints();
                    }
                    case "removeBreakpoint" -> {
                        debugger.removeBreakpoint(m.label(), m.index());
                        publishBreakpoints();
                    }
                    default -> {
                        // Unbekannte Befehle werden verworfen.
                    }
                }
            }
        }

        /** Sendet die aktuelle Breakpoint-Liste. */
        public void publishBreakpoints() {
            PrintWriter writer = out;
            if (writer != null) {
                send(writer, new Message("breakpoints", null, null, 0, null, null, debugger.getBreakpoints().stream()
                        .map(b -> b.label() + ":" + b.statementIndex()).sorted().toList()));
            }
        }

        private void publishPause() {
            PrintWriter writer = out;
            if (writer == null) {
                return;
            }
            Map<String, String> results = new LinkedHashMap<>();
            for (String watch : watches) {
                try {
                    results.put(watch, String.valueOf(ConditionEvaluator.evaluate(watch, runtime.getStateStore(),
                            runtime.getPersistentAccess())));
                } catch (RuntimeException ex) {
                    results.put(watch, "<Fehler: " + ex.getMessage() + ">");
                }
            }
            String location = debugger.getPausedStatement()
                    .or(this::executedStatement)
                    .map(s -> s.sourceFile() + ":" + s.lineNumber())
                    .orElse("");
            send(writer, new Message("paused", null, runtime.getCurrentLabel(), runtime.getStatementIndex(),
                    location, results, null));
        }

        private java.util.Optional<VJavaAst.Statement> executedStatement() {
            VJavaAst.LabelNode label = runtime.getProjectAst().labels().get(runtime.getCurrentLabel());
            // Wartende Anweisungen (Dialog, Menü, Eingabe) stehen noch unter dem Anweisungsindex.
            int index = runtime.getStatementIndex();
            return label != null && index >= 0 && index < label.statements().size()
                    ? java.util.Optional.of(label.statements().get(index)) : java.util.Optional.empty();
        }

        @Override
        public void close() throws IOException {
            server.close();
            if (peer != null) {
                peer.close();
            }
        }
    }

    /** Client-Seite. */
    public static final class Client implements AutoCloseable {
        private final Socket socket;
        private final PrintWriter out;
        private final List<String> breakpoints = new ArrayList<>();
        private volatile Message pause;

        /**
         * Verbindet sich mit einem Host.
         *
         * @param host     Adresse
         * @param port     Port
         * @param token    Sitzungs-Token
         * @param listener wird nach jeder Nachricht gerufen (Leser-Thread)
         * @throws IOException bei Verbindungsfehlern
         */
        public Client(InetAddress host, int port, String token, Consumer<Message> listener) throws IOException {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            send(out, new Message("hello", token, null, 0, null, null, null));
            readLoop(new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)), m -> {
                if ("paused".equals(m.type())) {
                    pause = m;
                } else if ("breakpoints".equals(m.type())) {
                    synchronized (breakpoints) {
                        breakpoints.clear();
                        breakpoints.addAll(m.breakpoints());
                    }
                }
                listener.accept(m);
            });
        }

        /**
         * Liefert den letzten Pause-Zustand.
         *
         * @return Nachricht oder {@code null}, solange nicht angehalten wurde
         */
        public Message pause() {
            return pause;
        }

        /**
         * Liefert die gespiegelte Breakpoint-Liste.
         *
         * @return Einträge {@code label:index}
         */
        public List<String> breakpoints() {
            synchronized (breakpoints) {
                return List.copyOf(breakpoints);
            }
        }

        /** Fordert Step Over an. */
        public void stepOver() {
            send(out, Message.command("stepOver", null, 0));
        }

        /**
         * Setzt einen Breakpoint auf dem Host.
         *
         * @param label Label
         * @param index Anweisungsindex
         */
        public void addBreakpoint(String label, int index) {
            send(out, Message.command("addBreakpoint", label, index));
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
