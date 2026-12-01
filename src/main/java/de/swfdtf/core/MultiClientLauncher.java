package de.swfdtf.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Multi-Instanz-Testmodus für das Studio ({@code #5050}).
 *
 * <p>Startet einen Server und mehrere Clients als <b>getrennte JVM-Prozesse</b>, die jeweils ein
 * {@link NetScriptBindings}-Skript ausführen. Der Server bindet einen freien Loopback-Port und meldet ihn per
 * {@value NetScriptBindings#HOSTED_PREFIX}…; sobald diese Zeile erscheint, werden die Clients mit diesem Port gestartet
 * und verbinden sich automatisch. Die Ausgaben aller Prozesse laufen in eine gemeinsame, zeitlich geordnete
 * {@link SharedLogView} (Quelle {@code server}, {@code client-1}, …), die das Studio an seine Log-Konsole hängt.</p>
 *
 * <p>{@link #launchLocalSession(int)} ist die Ein-Klick-Aktion (Studio-Palette {@code net.multiclient}).</p>
 */
public final class MultiClientLauncher implements AutoCloseable {

    /** Klassenpfad-Ressource des eingebauten Lobby-Skripts. */
    public static final String LOBBY_RESOURCE = "/de/swfdtf/core/netscript/multi_client_lobby.vjava";

    /** Quellname des Servers in der Log-Ansicht. */
    public static final String SERVER_SOURCE = "server";

    private final SharedLogView view;
    private final List<Process> processes = new CopyOnWriteArrayList<>();
    private final Duration scriptTimeout;
    private volatile boolean closed;

    /**
     * Zeile der gemeinsamen Log-Ansicht.
     *
     * @param nanos  Empfangszeitpunkt ({@link System#nanoTime()})
     * @param source Prozessquelle ({@code server}, {@code client-1}, …)
     * @param text   Ausgabezeile
     */
    public record LogLine(long nanos, String source, String text) {

        /**
         * Formatiert die Zeile als {@code [quelle] text}.
         *
         * @return formatierte Zeile
         */
        public String format() {
            return "[" + source + "] " + text;
        }
    }

    /** Thread-sichere, gemeinsame Log-Ansicht aller gestarteten Instanzen. */
    public static final class SharedLogView {

        private final List<LogLine> lines = new ArrayList<>();
        private final List<Consumer<LogLine>> listeners = new CopyOnWriteArrayList<>();

        /** Erzeugt eine leere Ansicht. */
        public SharedLogView() {
        }

        /**
         * Hängt eine Zeile an und benachrichtigt Listener.
         *
         * @param source Quelle
         * @param text   Text
         */
        public void append(String source, String text) {
            LogLine line;
            synchronized (lines) {
                line = new LogLine(System.nanoTime(), source, text);
                lines.add(line);
                lines.notifyAll();
            }
            for (Consumer<LogLine> listener : listeners) {
                listener.accept(line);
            }
        }

        /**
         * Registriert einen Listener für neue Zeilen.
         *
         * @param listener Listener
         */
        public void addListener(Consumer<LogLine> listener) {
            listeners.add(Objects.requireNonNull(listener, "listener"));
        }

        /**
         * Liefert eine Momentaufnahme aller Zeilen in Empfangsreihenfolge.
         *
         * @return Zeilen
         */
        public List<LogLine> lines() {
            synchronized (lines) {
                return List.copyOf(lines);
            }
        }

        /**
         * Liefert die Zeilen einer Quelle.
         *
         * @param source Quelle
         * @return Texte
         */
        public List<String> linesFrom(String source) {
            return lines().stream().filter(l -> l.source().equals(source)).map(LogLine::text).toList();
        }

        /**
         * Wartet, bis {@code count} Zeilen das Prädikat erfüllen.
         *
         * @param predicate Prädikat
         * @param count     benötigte Anzahl
         * @param timeout   Zeitlimit
         * @return {@code true}, wenn erreicht
         * @throws InterruptedException bei Unterbrechung
         */
        public boolean await(Predicate<LogLine> predicate, int count, Duration timeout) throws InterruptedException {
            long deadline = System.nanoTime() + timeout.toNanos();
            synchronized (lines) {
                while (lines.stream().filter(predicate).count() < count) {
                    long left = deadline - System.nanoTime();
                    if (left <= 0L) {
                        return false;
                    }
                    TimeUnit.NANOSECONDS.timedWait(lines, left);
                }
                return true;
            }
        }
    }

    /**
     * Erzeugt einen Launcher mit 30 s Skript-Zeitlimit je Instanz.
     */
    public MultiClientLauncher() {
        this(Duration.ofSeconds(30));
    }

    /**
     * Erzeugt einen Launcher.
     *
     * @param scriptTimeout Zeitlimit, das jede Instanz für {@code join}/{@code await} erhält
     */
    public MultiClientLauncher(Duration scriptTimeout) {
        this.scriptTimeout = Objects.requireNonNull(scriptTimeout, "scriptTimeout");
        this.view = new SharedLogView();
    }

    /**
     * Liefert die gemeinsame Log-Ansicht.
     *
     * @return Log-Ansicht
     */
    public SharedLogView logView() {
        return view;
    }

    /**
     * Ein-Klick-Aktion: startet einen Server und {@code clientCount} Clients mit dem eingebauten Lobby-Skript; alle
     * Clients verbinden sich automatisch.
     *
     * @param clientCount Anzahl Clients (≥ 1)
     * @return gemeinsame Log-Ansicht
     * @throws IOException wenn Skript oder Prozesse nicht angelegt werden können
     */
    public SharedLogView launchLocalSession(int clientCount) throws IOException {
        String source;
        try (InputStream in = MultiClientLauncher.class.getResourceAsStream(LOBBY_RESOURCE)) {
            if (in == null) {
                throw new IOException("Lobby-Skript fehlt: " + LOBBY_RESOURCE);
            }
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Path script = Files.createTempFile("kagayaki-lobby-", ".vjava");
        script.toFile().deleteOnExit();
        Files.writeString(script, source, StandardCharsets.UTF_8);
        return launch(script, clientCount, Map.of("spieler", Integer.toString(clientCount + 1)));
    }

    /**
     * Startet Server und Clients für ein beliebiges Netz-Skript. Der Server erhält {@code role=host port=0}, jeder
     * Client {@code role=client port=<server-port>}, alle zusätzlich {@code extraParams}.
     *
     * @param script      Skriptdatei
     * @param clientCount Anzahl Clients (≥ 1)
     * @param extraParams weitere Skript-Parameter
     * @return gemeinsame Log-Ansicht
     * @throws IOException wenn der Server-Prozess nicht startet
     */
    public SharedLogView launch(Path script, int clientCount, Map<String, String> extraParams) throws IOException {
        Objects.requireNonNull(script, "script");
        if (clientCount < 1) {
            throw new IllegalArgumentException("clientCount muss >= 1 sein");
        }
        NetScriptBindings.compile(script.getFileName().toString(), Files.readString(script, StandardCharsets.UTF_8));
        Map<String, String> serverParams = new LinkedHashMap<>(extraParams);
        serverParams.put("role", "host");
        serverParams.put("port", "0");
        Process server = start(script, serverParams);
        pump(server, SERVER_SOURCE, line -> {
            if (line.startsWith(NetScriptBindings.HOSTED_PREFIX)) {
                String port = line.substring(NetScriptBindings.HOSTED_PREFIX.length()).trim();
                startClients(script, clientCount, extraParams, port);
            }
        });
        return view;
    }

    private void startClients(Path script, int clientCount, Map<String, String> extraParams, String port) {
        for (int i = 1; i <= clientCount; i++) {
            Map<String, String> params = new LinkedHashMap<>(extraParams);
            params.put("role", "client");
            params.put("port", port);
            String source = "client-" + i;
            try {
                pump(start(script, params), source, line -> { });
            } catch (IOException ex) {
                view.append(source, "Start fehlgeschlagen: " + ex.getMessage());
            }
        }
    }

    private Process start(Path script, Map<String, String> params) throws IOException {
        if (closed) {
            throw new IOException("Launcher geschlossen");
        }
        List<String> cmd = new ArrayList<>();
        cmd.add(javaExecutable());
        cmd.add("-Xmx64m");
        cmd.add("-cp");
        cmd.add(System.getProperty("java.class.path"));
        cmd.add(NetScriptBindings.class.getName());
        cmd.add(script.toAbsolutePath().toString());
        params.forEach((k, v) -> cmd.add(k + "=" + v));
        cmd.add("--timeout=" + Math.max(1L, scriptTimeout.toSeconds()));
        Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        processes.add(process);
        return process;
    }

    private void pump(Process process, String source, Consumer<String> onLine) {
        Thread t = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    view.append(source, line);
                    onLine.accept(line);
                }
            } catch (IOException ignored) {
                // Prozess beendet
            }
            view.append(source, "<beendet>");
        }, "multiclient-" + source);
        t.setDaemon(true);
        t.start();
    }

    private static String javaExecutable() {
        return ProcessHandle.current().info().command()
                .orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    }

    /**
     * Liefert alle gestarteten Prozesse (Server zuerst).
     *
     * @return Prozesse
     */
    public List<Process> processes() {
        return List.copyOf(processes);
    }

    /**
     * Wartet, bis alle gestarteten Prozesse beendet sind.
     *
     * @param timeout Zeitlimit
     * @return {@code true}, wenn alle beendet sind
     * @throws InterruptedException bei Unterbrechung
     */
    public boolean awaitAll(Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        for (Process p : processes) {
            long left = deadline - System.nanoTime();
            if (left <= 0L || !p.waitFor(left, TimeUnit.NANOSECONDS)) {
                return false;
            }
        }
        return true;
    }

    /** Beendet alle noch laufenden Instanzen. */
    @Override
    public void close() {
        closed = true;
        for (Process p : processes) {
            p.destroy();
        }
    }
}
