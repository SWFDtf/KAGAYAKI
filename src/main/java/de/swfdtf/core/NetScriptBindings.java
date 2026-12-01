package de.swfdtf.core;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Multiplayer-Skriptbefehle für {@code .vjava} ({@code #5049}).
 *
 * <p>Ein Netz-Skript läuft vollständig ohne Java-Code: Es deklariert typisierte Parameter, server-autoritative
 * {@code @replicated}-Variablen und RPCs, startet per {@code host}/{@code join} eine TCP-Sitzung und wartet mit
 * {@code await} auf Lobby- oder Zustandsbedingungen. Die Syntax folgt vJava (Einrückungsblöcke mit {@code :},
 * {@code $}-Zuweisungen, {@code //}-Kommentare):</p>
 *
 * <pre>
 * param string role
 * param int port
 * &#64;replicated int ja = 0
 * rpc abstimmen(bool stimme):
 *     if stimme:
 *         $ ja = ja + 1
 * if role == "host":
 *     host port
 * else:
 *     join "127.0.0.1", port
 * await lobby.players == 2
 * rpc abstimmen(true)
 * log "Ja-Stimmen: " + ja
 * </pre>
 *
 * <p><b>Befehle:</b> {@code param <typ> <name>}, {@code @replicated <typ> <name> = <ausdruck>},
 * {@code default <name> = <ausdruck>} (lokal), {@code $ <name> = <ausdruck>}, {@code if/elif/else},
 * {@code rpc <name>(<typ> <p>, …):} (Definition), {@code rpc <name>(<args>)} (Aufruf), {@code host <port>},
 * {@code join <adresse>, <port>}, {@code await <bedingung>}, {@code log <ausdruck>}. Typen: {@code int},
 * {@code bool}, {@code string}. Lobby-Abfragen: {@code lobby.players}, {@code lobby.playerId},
 * {@code lobby.isHost}, {@code lobby.connected}; in RPC-Rümpfen zusätzlich {@code rpc.sender}.</p>
 *
 * <p><b>Typprüfung:</b> {@link #compile(String, String)} prüft statisch Zuweisungs-, Bedingungs- und RPC-Argumenttypen,
 * unbekannte Namen und schreibgeschützte Ziele und meldet Fehler mit Zeilennummer als {@link NetScriptException}.
 * Der Host prüft eingehende RPC-Argumente zur Laufzeit erneut gegen die Signatur.</p>
 *
 * <p><b>Semantik:</b> RPCs laufen immer auf dem Host (Server-Autorität). Nur der Host schreibt
 * {@code @replicated}-Variablen; jede Änderung wird an alle Clients gesendet. Wire-Format: UTF-8-Zeilen
 * ({@code WELCOME}, {@code LOBBY}, {@code SET}, {@code RPC}, {@code ERR}) über TCP.</p>
 */
public final class NetScriptBindings {

    /** Log-Präfix, mit dem der Host seinen gebundenen Port meldet ({@code HOSTED port=1234}). */
    public static final String HOSTED_PREFIX = "HOSTED port=";

    /** Standard-Zeitlimit für {@code await}, {@code join} und das Warten des Hosts auf Client-Abmeldungen. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(20);

    private NetScriptBindings() {
    }

    /** Skript-Werttypen. */
    public enum ValueType {
        /** Ganzzahl ({@code long}). */
        INT,
        /** Wahrheitswert. */
        BOOL,
        /** Zeichenkette. */
        STRING;

        static ValueType parse(String token, int line) {
            return switch (token) {
                case "int" -> INT;
                case "bool" -> BOOL;
                case "string" -> STRING;
                default -> throw new NetScriptException(line, "Unbekannter Typ '" + token + "'");
            };
        }

        static ValueType of(Object value) {
            if (value instanceof Long) {
                return INT;
            }
            if (value instanceof Boolean) {
                return BOOL;
            }
            return STRING;
        }

        String keyword() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Typ- oder Laufzeitfehler eines Netz-Skripts mit Zeilennummer. */
    public static final class NetScriptException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /** 1-basierte Zeilennummer des Fehlers ({@code 0} = unbekannt). */
        private final int line;

        /**
         * Erzeugt einen Fehler.
         *
         * @param line    1-basierte Zeile ({@code 0} = unbekannt)
         * @param message Beschreibung
         */
        public NetScriptException(int line, String message) {
            super("Zeile " + line + ": " + message);
            this.line = line;
        }

        /**
         * Liefert die Zeilennummer.
         *
         * @return 1-basierte Zeile
         */
        public int line() {
            return line;
        }
    }

    /**
     * Laufzeitoptionen.
     *
     * @param timeout  Zeitlimit je {@code await}/{@code join} und für das Abmelden der Clients am Host-Ende
     * @param log      Senke für {@code log}-Ausgaben und Sitzungsmeldungen
     * @param onHosted Rückruf mit dem tatsächlich gebundenen Host-Port
     */
    public record Options(Duration timeout, Consumer<String> log, IntConsumer onHosted) {

        /** Normalisiert {@code null}-Werte. */
        public Options {
            timeout = timeout != null ? timeout : DEFAULT_TIMEOUT;
            log = log != null ? log : line -> { };
            onHosted = onHosted != null ? onHosted : port -> { };
        }

        /**
         * Standardoptionen ohne Log-Senke.
         *
         * @return Optionen
         */
        public static Options defaults() {
            return new Options(DEFAULT_TIMEOUT, null, null);
        }
    }

    /**
     * Ergebnis eines Skriptlaufs.
     *
     * @param replicated Endstand aller {@code @replicated}-Variablen
     * @param playerId   eigene Spieler-ID ({@code 0} = Host)
     * @param host       ob diese Instanz Host war
     * @param log        alle {@code log}-Ausgaben in Reihenfolge
     */
    public record RunResult(Map<String, Object> replicated, int playerId, boolean host, List<String> log) {

        /** Kopiert die Sammlungen unveränderlich. */
        public RunResult {
            replicated = Collections.unmodifiableMap(new LinkedHashMap<>(replicated));
            log = List.copyOf(log);
        }
    }

    /**
     * Kompiliert und typprüft ein Netz-Skript.
     *
     * @param name   Skriptname für Meldungen
     * @param source Quelltext
     * @return ausführbares Skript
     * @throws NetScriptException bei Syntax- oder Typfehlern
     */
    public static Script compile(String name, String source) {
        Objects.requireNonNull(source, "source");
        List<Line> lines = Line.split(source);
        Parser parser = new Parser(lines);
        List<Stmt> top = parser.parseBlock(0, true);
        Script script = new Script(name != null ? name : "<netscript>", parser.params, parser.replicated,
                parser.rpcs, top);
        new Checker(script).check();
        return script;
    }

    /**
     * Startet ein Netz-Skript als eigenständigen Prozess: {@code <skript.vjava> [key=value …] [--timeout=sek]}.
     * Ausgaben gehen zeilenweise auf {@code System.out}.
     *
     * @param args Kommandozeile
     * @throws IOException wenn die Skriptdatei nicht lesbar ist
     */
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException("Aufruf: NetScriptBindings <skript.vjava> [key=value ...]");
        }
        Path file = Path.of(args[0]);
        Map<String, String> params = new LinkedHashMap<>();
        Duration timeout = DEFAULT_TIMEOUT;
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--timeout=")) {
                timeout = Duration.ofSeconds(Long.parseLong(arg.substring("--timeout=".length())));
                continue;
            }
            int eq = arg.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Parameter ohne '=': " + arg);
            }
            params.put(arg.substring(0, eq), arg.substring(eq + 1));
        }
        PrintStream out = System.out;
        Script script = compile(file.getFileName().toString(), Files.readString(file, StandardCharsets.UTF_8));
        try {
            RunResult result = script.run(params, new Options(timeout, line -> {
                out.println(line);
                out.flush();
            }, null));
            out.println("FINISHED player=" + result.playerId() + " replicated=" + result.replicated());
        } catch (NetScriptException ex) {
            out.println("FAILED " + ex.getMessage());
        }
        out.flush();
    }

    /** Kompiliertes, typgeprüftes Netz-Skript; jeder {@link #run}-Aufruf ist eine eigene Netzwerk-Instanz. */
    public static final class Script {

        private final String name;
        private final Map<String, Decl> params;
        private final Map<String, Decl> replicated;
        private final Map<String, RpcDef> rpcs;
        private final List<Stmt> body;

        private Script(String name, Map<String, Decl> params, Map<String, Decl> replicated,
                       Map<String, RpcDef> rpcs, List<Stmt> body) {
            this.name = name;
            this.params = params;
            this.replicated = replicated;
            this.rpcs = rpcs;
            this.body = body;
        }

        /**
         * Liefert den Skriptnamen.
         *
         * @return Name
         */
        public String name() {
            return name;
        }

        /**
         * Liefert die deklarierten Parametertypen.
         *
         * @return Parametername → Typ
         */
        public Map<String, ValueType> parameterTypes() {
            Map<String, ValueType> out = new LinkedHashMap<>();
            params.forEach((k, v) -> out.put(k, v.type()));
            return out;
        }

        /**
         * Liefert die RPC-Signaturen.
         *
         * @return RPC-Name → Parametertypen
         */
        public Map<String, List<ValueType>> rpcSignatures() {
            Map<String, List<ValueType>> out = new LinkedHashMap<>();
            rpcs.forEach((k, v) -> out.put(k, v.paramTypes()));
            return out;
        }

        /**
         * Führt das Skript blockierend aus.
         *
         * @param paramValues Parameterwerte als Text (werden gegen die deklarierten Typen geprüft)
         * @param options     Laufzeitoptionen
         * @return Endstand
         * @throws NetScriptException bei Laufzeitfehlern, Zeitüberschreitung oder Typfehlern in Parametern
         */
        public RunResult run(Map<String, String> paramValues, Options options) {
            Objects.requireNonNull(paramValues, "paramValues");
            Options opts = options != null ? options : Options.defaults();
            try (Session session = new Session(this, paramValues, opts)) {
                return session.execute();
            }
        }
    }

    // ------------------------------------------------------------------ Laufzeit

    /** Eine laufende Netzwerk-Instanz (Host oder Client). */
    private static final class Session implements AutoCloseable {

        private final Script script;
        private final Options options;
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition changed = lock.newCondition();
        private final Map<String, Object> params = new LinkedHashMap<>();
        private final Map<String, Object> replicated = new LinkedHashMap<>();
        private final List<String> logLines = new CopyOnWriteArrayList<>();
        private final List<Peer> peers = new CopyOnWriteArrayList<>();
        private ServerSocket server;
        private Socket clientSocket;
        private BufferedWriter clientOut;
        private boolean host;
        private boolean networked;
        private boolean connected;
        private int playerId;
        private int players = 1;
        private int nextPeerId = 1;
        private int currentSender;
        private String remoteError;

        Session(Script script, Map<String, String> values, Options options) {
            this.script = script;
            this.options = options;
            for (Decl decl : script.params.values()) {
                String raw = values.get(decl.name());
                if (raw == null) {
                    throw new NetScriptException(decl.line(), "Parameter '" + decl.name() + "' fehlt");
                }
                params.put(decl.name(), Wire.parseParam(decl, raw));
            }
        }

        RunResult execute() {
            lock.lock();
            try {
                Frame frame = new Frame(null);
                for (Decl decl : script.replicated.values()) {
                    replicated.put(decl.name(), eval(decl.init(), frame));
                }
                exec(script.body, frame);
                if (host) {
                    awaitClientsLeft();
                }
                return new RunResult(replicated, playerId, host, logLines);
            } finally {
                lock.unlock();
            }
        }

        private void awaitClientsLeft() {
            long deadline = System.nanoTime() + options.timeout().toNanos();
            while (!peers.isEmpty()) {
                long left = deadline - System.nanoTime();
                if (left <= 0L) {
                    return;
                }
                try {
                    changed.awaitNanos(left);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }

        private void exec(List<Stmt> stmts, Frame frame) {
            for (Stmt stmt : stmts) {
                exec(stmt, frame);
            }
        }

        private void exec(Stmt stmt, Frame frame) {
            switch (stmt) {
                case Stmt.Assign a -> assign(a, eval(a.value(), frame), frame);
                case Stmt.Local l -> frame.locals.put(l.name(), eval(l.value(), frame));
                case Stmt.If i -> {
                    for (int k = 0; k < i.conditions().size(); k++) {
                        if ((Boolean) eval(i.conditions().get(k), frame)) {
                            exec(i.bodies().get(k), new Frame(frame));
                            return;
                        }
                    }
                    exec(i.elseBody(), new Frame(frame));
                }
                case Stmt.Host h -> startHost(h, (Long) eval(h.port(), frame));
                case Stmt.Join j -> join(j, (String) eval(j.address(), frame), (Long) eval(j.port(), frame));
                case Stmt.RpcCall c -> callRpc(c, frame);
                case Stmt.Await w -> await(w, frame);
                case Stmt.Log g -> log(Wire.display(eval(g.value(), frame)));
            }
        }

        private void assign(Stmt.Assign a, Object value, Frame frame) {
            Frame owner = frame.owner(a.name());
            if (owner != null) {
                owner.locals.put(a.name(), value);
                return;
            }
            if (networked && !host) {
                throw new NetScriptException(a.line(),
                        "Nur der Host darf @replicated-Variable '" + a.name() + "' setzen (RPC verwenden)");
            }
            replicated.put(a.name(), value);
            if (host) {
                broadcast("SET\t" + a.name() + "\t" + Wire.encode(value));
            }
            changed.signalAll();
        }

        private void startHost(Stmt.Host h, long port) {
            if (networked) {
                throw new NetScriptException(h.line(), "Sitzung bereits aktiv");
            }
            try {
                server = new ServerSocket();
                server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), (int) port));
            } catch (IOException ex) {
                throw new NetScriptException(h.line(), "host fehlgeschlagen: " + ex.getMessage());
            }
            host = true;
            networked = true;
            connected = true;
            playerId = 0;
            players = 1;
            int bound = server.getLocalPort();
            log(HOSTED_PREFIX + bound);
            options.onHosted().accept(bound);
            Thread accept = new Thread(this::acceptLoop, "netscript-accept-" + bound);
            accept.setDaemon(true);
            accept.start();
        }

        private void acceptLoop() {
            while (!server.isClosed()) {
                Socket socket;
                try {
                    socket = server.accept();
                } catch (IOException ex) {
                    return;
                }
                Peer peer;
                lock.lock();
                try {
                    peer = new Peer(nextPeerId++, socket);
                    peers.add(peer);
                    players = 1 + peers.size();
                    peer.send("WELCOME\t" + peer.id);
                    for (Map.Entry<String, Object> e : replicated.entrySet()) {
                        peer.send("SET\t" + e.getKey() + "\t" + Wire.encode(e.getValue()));
                    }
                    broadcast("LOBBY\t" + players);
                    log("Spieler " + peer.id + " verbunden (" + players + " in der Lobby)");
                    changed.signalAll();
                } catch (IOException ex) {
                    closeQuietly(socket);
                    continue;
                } finally {
                    lock.unlock();
                }
                Thread reader = new Thread(() -> hostRead(peer), "netscript-peer-" + peer.id);
                reader.setDaemon(true);
                reader.start();
            }
        }

        private void hostRead(Peer peer) {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(peer.socket.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    handleRpcLine(peer, line);
                }
            } catch (IOException ignored) {
                // Verbindung beendet
            } finally {
                lock.lock();
                try {
                    peers.remove(peer);
                    players = 1 + peers.size();
                    broadcast("LOBBY\t" + players);
                    changed.signalAll();
                } finally {
                    lock.unlock();
                }
                closeQuietly(peer.socket);
            }
        }

        private void handleRpcLine(Peer peer, String line) {
            String[] parts = line.split("\t", -1);
            if (parts.length < 2 || !"RPC".equals(parts[0])) {
                return;
            }
            lock.lock();
            try {
                RpcDef def = script.rpcs.get(parts[1]);
                if (def == null) {
                    peer.trySend("ERR\tUnbekannter RPC '" + parts[1] + "'");
                    return;
                }
                if (parts.length - 2 != def.paramNames().size()) {
                    peer.trySend("ERR\tRPC '" + def.name() + "' erwartet " + def.paramNames().size() + " Argumente");
                    return;
                }
                List<Object> args = new ArrayList<>();
                for (int i = 0; i < def.paramNames().size(); i++) {
                    Object value = Wire.decode(parts[i + 2]);
                    if (value == null || ValueType.of(value) != def.paramTypes().get(i)) {
                        peer.trySend("ERR\tRPC '" + def.name() + "': Argument " + (i + 1) + " ist kein "
                                + def.paramTypes().get(i).keyword());
                        return;
                    }
                    args.add(value);
                }
                invokeLocal(def, args, peer.id);
            } catch (NetScriptException ex) {
                log("RPC-Fehler: " + ex.getMessage());
                peer.trySend("ERR\t" + Wire.escape(ex.getMessage()));
            } finally {
                lock.unlock();
            }
        }

        private void invokeLocal(RpcDef def, List<Object> args, int sender) {
            Frame frame = new Frame(null);
            for (int i = 0; i < args.size(); i++) {
                frame.locals.put(def.paramNames().get(i), args.get(i));
            }
            int previous = currentSender;
            currentSender = sender;
            try {
                exec(def.body(), frame);
            } finally {
                currentSender = previous;
            }
        }

        private void join(Stmt.Join j, String address, long port) {
            if (networked) {
                throw new NetScriptException(j.line(), "Sitzung bereits aktiv");
            }
            long deadline = System.nanoTime() + options.timeout().toNanos();
            IOException last = null;
            while (clientSocket == null && System.nanoTime() < deadline) {
                Socket socket = new Socket();
                try {
                    socket.connect(new InetSocketAddress(address, (int) port), 1000);
                    socket.setTcpNoDelay(true);
                    clientSocket = socket;
                } catch (IOException ex) {
                    last = ex;
                    closeQuietly(socket);
                    sleepUnlocked(100);
                }
            }
            if (clientSocket == null) {
                throw new NetScriptException(j.line(), "join fehlgeschlagen: "
                        + (last != null ? last.getMessage() : "Zeitüberschreitung"));
            }
            try {
                clientOut = new BufferedWriter(
                        new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8));
            } catch (IOException ex) {
                throw new NetScriptException(j.line(), "join fehlgeschlagen: " + ex.getMessage());
            }
            networked = true;
            Thread reader = new Thread(this::clientRead, "netscript-client");
            reader.setDaemon(true);
            reader.start();
            waitUntil(j.line(), () -> connected, "Verbindungsaufbau");
            log("verbunden mit " + address + ":" + port + " als Spieler " + playerId);
        }

        private void clientRead() {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    handleClientLine(line);
                }
            } catch (IOException ignored) {
                // Verbindung beendet
            } finally {
                lock.lock();
                try {
                    connected = false;
                    changed.signalAll();
                } finally {
                    lock.unlock();
                }
            }
        }

        private void handleClientLine(String line) {
            String[] parts = line.split("\t", -1);
            lock.lock();
            try {
                switch (parts[0]) {
                    case "WELCOME" -> {
                        playerId = Integer.parseInt(parts[1]);
                        connected = true;
                    }
                    case "LOBBY" -> players = Integer.parseInt(parts[1]);
                    case "SET" -> {
                        Decl decl = script.replicated.get(parts[1]);
                        Object value = Wire.decode(parts[2]);
                        if (decl != null && value != null && ValueType.of(value) == decl.type()) {
                            replicated.put(parts[1], value);
                        }
                    }
                    case "ERR" -> {
                        remoteError = Wire.unescape(parts[1]);
                        log("Host meldet Fehler: " + remoteError);
                    }
                    default -> {
                        // unbekannte Nachricht ignorieren
                    }
                }
                changed.signalAll();
            } finally {
                lock.unlock();
            }
        }

        private void callRpc(Stmt.RpcCall c, Frame frame) {
            RpcDef def = script.rpcs.get(c.name());
            List<Object> args = new ArrayList<>();
            for (Expr arg : c.args()) {
                args.add(eval(arg, frame));
            }
            if (!networked || host) {
                invokeLocal(def, args, playerId);
                return;
            }
            if (!connected) {
                throw new NetScriptException(c.line(), "rpc '" + c.name() + "' ohne Verbindung");
            }
            StringBuilder sb = new StringBuilder("RPC\t").append(c.name());
            for (Object arg : args) {
                sb.append('\t').append(Wire.encode(arg));
            }
            try {
                clientOut.write(sb.append('\n').toString());
                clientOut.flush();
            } catch (IOException ex) {
                throw new NetScriptException(c.line(), "rpc-Versand fehlgeschlagen: " + ex.getMessage());
            }
        }

        private void await(Stmt.Await w, Frame frame) {
            waitUntil(w.line(), () -> (Boolean) eval(w.condition(), frame), "await");
        }

        private void waitUntil(int line, BooleanSupplier condition, String what) {
            long deadline = System.nanoTime() + options.timeout().toNanos();
            while (!condition.getAsBoolean()) {
                long left = deadline - System.nanoTime();
                if (left <= 0L) {
                    throw new NetScriptException(line, "Zeitüberschreitung bei " + what);
                }
                try {
                    changed.awaitNanos(Math.min(left, TimeUnit.MILLISECONDS.toNanos(200)));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new NetScriptException(line, "unterbrochen bei " + what);
                }
            }
        }

        private void sleepUnlocked(long millis) {
            lock.unlock();
            try {
                Thread.sleep(millis);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                lock.lock();
            }
        }

        private Object eval(Expr expr, Frame frame) {
            return switch (expr) {
                case Expr.Lit lit -> lit.value();
                case Expr.Var v -> lookup(v, frame);
                case Expr.Unary u -> {
                    Object x = eval(u.operand(), frame);
                    yield "!".equals(u.op()) ? (Object) !(Boolean) x : (Object) (-(Long) x);
                }
                case Expr.Binary b -> binary(b, frame);
            };
        }

        private Object lookup(Expr.Var v, Frame frame) {
            Frame owner = frame.owner(v.name());
            if (owner != null) {
                return owner.locals.get(v.name());
            }
            return switch (v.name()) {
                case "lobby.players" -> (long) players;
                case "lobby.playerId" -> (long) playerId;
                case "lobby.isHost" -> host;
                case "lobby.connected" -> connected;
                case "rpc.sender" -> (long) currentSender;
                default -> replicated.containsKey(v.name()) ? replicated.get(v.name()) : params.get(v.name());
            };
        }

        private Object binary(Expr.Binary b, Frame frame) {
            String op = b.op();
            if ("&&".equals(op)) {
                return (Boolean) eval(b.left(), frame) && (Boolean) eval(b.right(), frame);
            }
            if ("||".equals(op)) {
                return (Boolean) eval(b.left(), frame) || (Boolean) eval(b.right(), frame);
            }
            Object l = eval(b.left(), frame);
            Object r = eval(b.right(), frame);
            switch (op) {
                case "==":
                    return l.equals(r);
                case "!=":
                    return !l.equals(r);
                case "+":
                    if (l instanceof Long a && r instanceof Long c) {
                        return a + c;
                    }
                    return Wire.display(l) + Wire.display(r);
                default:
                    break;
            }
            long a = (Long) l;
            long c = (Long) r;
            return switch (op) {
                case "-" -> a - c;
                case "*" -> a * c;
                case "/" -> {
                    if (c == 0L) {
                        throw new NetScriptException(b.line(), "Division durch 0");
                    }
                    yield a / c;
                }
                case "%" -> {
                    if (c == 0L) {
                        throw new NetScriptException(b.line(), "Division durch 0");
                    }
                    yield a % c;
                }
                case "<" -> a < c;
                case "<=" -> a <= c;
                case ">" -> a > c;
                case ">=" -> a >= c;
                default -> throw new NetScriptException(b.line(), "Unbekannter Operator " + op);
            };
        }

        private void broadcast(String line) {
            for (Peer peer : peers) {
                peer.trySend(line);
            }
        }

        private void log(String line) {
            logLines.add(line);
            options.log().accept(line);
        }

        @Override
        public void close() {
            if (server != null) {
                try {
                    server.close();
                } catch (IOException ignored) {
                    // bereits geschlossen
                }
            }
            for (Peer peer : peers) {
                closeQuietly(peer.socket);
            }
            if (clientSocket != null) {
                closeQuietly(clientSocket);
            }
        }

        private static void closeQuietly(Socket socket) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // bereits geschlossen
            }
        }
    }

    /** Verbundener Client aus Host-Sicht. */
    private static final class Peer {

        private final int id;
        private final Socket socket;
        private final BufferedWriter out;

        Peer(int id, Socket socket) throws IOException {
            this.id = id;
            this.socket = socket;
            socket.setTcpNoDelay(true);
            this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        synchronized void send(String line) throws IOException {
            out.write(line);
            out.write('\n');
            out.flush();
        }

        void trySend(String line) {
            try {
                send(line);
            } catch (IOException ignored) {
                // Verbindung wird vom Lesethread aufgeräumt
            }
        }
    }

    /** Lokaler Gültigkeitsbereich (Blöcke und RPC-Rümpfe). */
    private static final class Frame {

        private final Frame parent;
        private final Map<String, Object> locals = new LinkedHashMap<>();

        Frame(Frame parent) {
            this.parent = parent;
        }

        Frame owner(String name) {
            for (Frame f = this; f != null; f = f.parent) {
                if (f.locals.containsKey(name)) {
                    return f;
                }
            }
            return null;
        }
    }

    /** Wire-Kodierung typisierter Werte. */
    private static final class Wire {

        private Wire() {
        }

        static String encode(Object value) {
            return switch (ValueType.of(value)) {
                case INT -> "i:" + value;
                case BOOL -> "b:" + value;
                case STRING -> "s:" + escape((String) value);
            };
        }

        static Object decode(String token) {
            if (token.length() < 2 || token.charAt(1) != ':') {
                return null;
            }
            String body = token.substring(2);
            try {
                return switch (token.charAt(0)) {
                    case 'i' -> Long.parseLong(body);
                    case 'b' -> "true".equals(body) ? Boolean.TRUE : "false".equals(body) ? Boolean.FALSE : null;
                    case 's' -> unescape(body);
                    default -> null;
                };
            } catch (NumberFormatException ex) {
                return null;
            }
        }

        static Object parseParam(Decl decl, String raw) {
            switch (decl.type()) {
                case INT:
                    try {
                        return Long.parseLong(raw.trim());
                    } catch (NumberFormatException ex) {
                        throw new NetScriptException(decl.line(), "Parameter '" + decl.name() + "' ist kein int: "
                                + raw);
                    }
                case BOOL:
                    if (!"true".equals(raw.trim()) && !"false".equals(raw.trim())) {
                        throw new NetScriptException(decl.line(), "Parameter '" + decl.name() + "' ist kein bool: "
                                + raw);
                    }
                    return Boolean.parseBoolean(raw.trim());
                default:
                    return raw;
            }
        }

        static String display(Object value) {
            return String.valueOf(value);
        }

        static String escape(String s) {
            return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
        }

        static String unescape(String s) {
            StringBuilder sb = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c == '\\' && i + 1 < s.length()) {
                    char n = s.charAt(++i);
                    sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }
    }

    // ------------------------------------------------------------------ AST

    /** Deklaration (Parameter oder replizierte Variable). */
    private record Decl(int line, String name, ValueType type, Expr init) {
    }

    /** RPC-Definition. */
    private record RpcDef(int line, String name, List<String> paramNames, List<ValueType> paramTypes,
                          List<Stmt> body) {
    }

    /** Anweisungen. */
    private sealed interface Stmt {

        int line();

        record Assign(int line, String name, Expr value) implements Stmt {
        }

        record Local(int line, String name, Expr value) implements Stmt {
        }

        record If(int line, List<Expr> conditions, List<List<Stmt>> bodies, List<Stmt> elseBody) implements Stmt {
        }

        record Host(int line, Expr port) implements Stmt {
        }

        record Join(int line, Expr address, Expr port) implements Stmt {
        }

        record RpcCall(int line, String name, List<Expr> args) implements Stmt {
        }

        record Await(int line, Expr condition) implements Stmt {
        }

        record Log(int line, Expr value) implements Stmt {
        }
    }

    /** Ausdrücke. */
    private sealed interface Expr {

        int line();

        record Lit(int line, Object value) implements Expr {
        }

        record Var(int line, String name) implements Expr {
        }

        record Unary(int line, String op, Expr operand) implements Expr {
        }

        record Binary(int line, String op, Expr left, Expr right) implements Expr {
        }
    }

    // ------------------------------------------------------------------ Parser

    /** Vorverarbeitete Quellzeile. */
    private record Line(int number, int indent, String text) {

        static List<Line> split(String source) {
            List<Line> out = new ArrayList<>();
            String[] raw = source.split("\r?\n", -1);
            for (int i = 0; i < raw.length; i++) {
                String text = stripComment(raw[i]);
                if (text.isBlank()) {
                    continue;
                }
                int indent = 0;
                int pos = 0;
                while (pos < text.length() && (text.charAt(pos) == ' ' || text.charAt(pos) == '\t')) {
                    indent += text.charAt(pos) == '\t' ? 4 : 1;
                    pos++;
                }
                out.add(new Line(i + 1, indent, text.strip()));
            }
            return out;
        }

        private static String stripComment(String line) {
            boolean inString = false;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '\\' && inString) {
                    i++;
                } else if (c == '"') {
                    inString = !inString;
                } else if (!inString && c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/') {
                    return line.substring(0, i);
                }
            }
            return line;
        }
    }

    /** Zeilen- und Ausdrucksparser. */
    private static final class Parser {

        private final List<Line> lines;
        private int pos;
        private final Map<String, Decl> params = new LinkedHashMap<>();
        private final Map<String, Decl> replicated = new LinkedHashMap<>();
        private final Map<String, RpcDef> rpcs = new LinkedHashMap<>();

        Parser(List<Line> lines) {
            this.lines = lines;
        }

        List<Stmt> parseBlock(int indent, boolean topLevel) {
            List<Stmt> out = new ArrayList<>();
            while (pos < lines.size()) {
                Line line = lines.get(pos);
                if (line.indent() < indent) {
                    break;
                }
                if (line.indent() > indent) {
                    throw new NetScriptException(line.number(), "Unerwartete Einrückung");
                }
                pos++;
                Stmt stmt = parseStatement(line, topLevel);
                if (stmt != null) {
                    out.add(stmt);
                }
            }
            return out;
        }

        private List<Stmt> parseChildBlock(Line header) {
            if (pos >= lines.size() || lines.get(pos).indent() <= header.indent()) {
                throw new NetScriptException(header.number(), "Leerer Block nach ':'");
            }
            return parseBlock(lines.get(pos).indent(), false);
        }

        private Stmt parseStatement(Line line, boolean topLevel) {
            String t = line.text();
            int n = line.number();
            String keyword = firstWord(t);
            switch (keyword) {
                case "param" -> {
                    requireTop(topLevel, line, "param");
                    String[] parts = t.substring(5).trim().split("\\s+");
                    if (parts.length != 2) {
                        throw new NetScriptException(n, "Erwartet: param <typ> <name>");
                    }
                    declare(params, new Decl(n, ident(parts[1], n), ValueType.parse(parts[0], n), null));
                    return null;
                }
                case "@replicated" -> {
                    requireTop(topLevel, line, "@replicated");
                    String rest = t.substring("@replicated".length()).trim();
                    int eq = rest.indexOf('=');
                    if (eq < 0) {
                        throw new NetScriptException(n, "@replicated braucht einen Startwert");
                    }
                    String[] parts = rest.substring(0, eq).trim().split("\\s+");
                    if (parts.length != 2) {
                        throw new NetScriptException(n, "Erwartet: @replicated <typ> <name> = <wert>");
                    }
                    Expr init = new ExprParser(rest.substring(eq + 1), n).parseAll();
                    declare(replicated, new Decl(n, ident(parts[1], n), ValueType.parse(parts[0], n), init));
                    return null;
                }
                case "default" -> {
                    String rest = t.substring(7).trim();
                    int eq = rest.indexOf('=');
                    if (eq < 0) {
                        throw new NetScriptException(n, "Erwartet: default <name> = <wert>");
                    }
                    return new Stmt.Local(n, ident(rest.substring(0, eq).trim(), n),
                            new ExprParser(rest.substring(eq + 1), n).parseAll());
                }
                case "$" -> {
                    String rest = t.substring(1).trim();
                    int eq = rest.indexOf('=');
                    if (eq <= 0 || (eq + 1 < rest.length() && rest.charAt(eq + 1) == '=')) {
                        throw new NetScriptException(n, "Erwartet: $ <name> = <wert>");
                    }
                    return new Stmt.Assign(n, ident(rest.substring(0, eq).trim(), n),
                            new ExprParser(rest.substring(eq + 1), n).parseAll());
                }
                case "if" -> {
                    return parseIf(line);
                }
                case "elif", "else" -> throw new NetScriptException(n, "'" + keyword + "' ohne vorheriges if");
                case "rpc" -> {
                    return parseRpc(line, topLevel);
                }
                case "host" -> {
                    return new Stmt.Host(n, new ExprParser(t.substring(4), n).parseAll());
                }
                case "join" -> {
                    List<Expr> args = new ExprParser(t.substring(4), n).parseList();
                    if (args.size() != 2) {
                        throw new NetScriptException(n, "Erwartet: join <adresse>, <port>");
                    }
                    return new Stmt.Join(n, args.get(0), args.get(1));
                }
                case "await" -> {
                    return new Stmt.Await(n, new ExprParser(t.substring(5), n).parseAll());
                }
                case "log" -> {
                    return new Stmt.Log(n, new ExprParser(t.substring(3), n).parseAll());
                }
                default -> throw new NetScriptException(n, "Unbekannter Befehl '" + keyword + "'");
            }
        }

        private Stmt parseIf(Line header) {
            List<Expr> conditions = new ArrayList<>();
            List<List<Stmt>> bodies = new ArrayList<>();
            List<Stmt> elseBody = List.of();
            conditions.add(new ExprParser(headerBody(header, "if"), header.number()).parseAll());
            bodies.add(parseChildBlock(header));
            while (pos < lines.size() && lines.get(pos).indent() == header.indent()) {
                Line next = lines.get(pos);
                String kw = firstWord(next.text());
                if ("elif".equals(kw)) {
                    pos++;
                    conditions.add(new ExprParser(headerBody(next, "elif"), next.number()).parseAll());
                    bodies.add(parseChildBlock(next));
                } else if ("else".equals(kw)) {
                    pos++;
                    if (!"else:".equals(next.text().replace(" ", ""))) {
                        throw new NetScriptException(next.number(), "Erwartet: else:");
                    }
                    elseBody = parseChildBlock(next);
                    break;
                } else {
                    break;
                }
            }
            return new Stmt.If(header.number(), conditions, bodies, elseBody);
        }

        private Stmt parseRpc(Line line, boolean topLevel) {
            String t = line.text();
            int n = line.number();
            String rest = t.substring(3).trim();
            int open = rest.indexOf('(');
            int close = rest.lastIndexOf(')');
            if (open <= 0 || close < open) {
                throw new NetScriptException(n, "Erwartet: rpc <name>(...)");
            }
            String name = ident(rest.substring(0, open).trim(), n);
            String inner = rest.substring(open + 1, close);
            String tail = rest.substring(close + 1).trim();
            if (":".equals(tail)) {
                requireTop(topLevel, line, "rpc-Definition");
                List<String> names = new ArrayList<>();
                List<ValueType> types = new ArrayList<>();
                if (!inner.isBlank()) {
                    for (String p : inner.split(",")) {
                        String[] parts = p.trim().split("\\s+");
                        if (parts.length != 2) {
                            throw new NetScriptException(n, "RPC-Parameter: <typ> <name>");
                        }
                        types.add(ValueType.parse(parts[0], n));
                        names.add(ident(parts[1], n));
                    }
                }
                if (rpcs.containsKey(name)) {
                    throw new NetScriptException(n, "RPC '" + name + "' doppelt definiert");
                }
                RpcDef def = new RpcDef(n, name, List.copyOf(names), List.copyOf(types), parseChildBlock(line));
                rpcs.put(name, def);
                return null;
            }
            if (!tail.isEmpty()) {
                throw new NetScriptException(n, "Unerwartet nach rpc-Aufruf: " + tail);
            }
            List<Expr> args = inner.isBlank() ? List.of() : new ExprParser(inner, n).parseList();
            return new Stmt.RpcCall(n, name, args);
        }

        private static String headerBody(Line line, String keyword) {
            String t = line.text();
            if (!t.endsWith(":")) {
                throw new NetScriptException(line.number(), "'" + keyword + "' muss mit ':' enden");
            }
            return t.substring(keyword.length(), t.length() - 1);
        }

        private static void requireTop(boolean topLevel, Line line, String what) {
            if (!topLevel) {
                throw new NetScriptException(line.number(), what + " nur auf oberster Ebene erlaubt");
            }
        }

        private void declare(Map<String, Decl> target, Decl decl) {
            if (params.containsKey(decl.name()) || replicated.containsKey(decl.name())) {
                throw new NetScriptException(decl.line(), "'" + decl.name() + "' doppelt deklariert");
            }
            target.put(decl.name(), decl);
        }

        private static String firstWord(String t) {
            if (t.startsWith("$")) {
                return "$";
            }
            int end = 0;
            while (end < t.length() && !Character.isWhitespace(t.charAt(end)) && t.charAt(end) != ':') {
                end++;
            }
            return t.substring(0, end);
        }

        private static String ident(String s, int line) {
            if (!s.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new NetScriptException(line, "Ungültiger Name '" + s + "'");
            }
            return s;
        }
    }

    /** Rekursiv-absteigender Ausdrucksparser. */
    private static final class ExprParser {

        private final String src;
        private final int line;
        private int pos;

        ExprParser(String src, int line) {
            this.src = src;
            this.line = line;
        }

        Expr parseAll() {
            Expr e = parseOr();
            skipWs();
            if (pos < src.length()) {
                throw new NetScriptException(line, "Unerwartet: '" + src.substring(pos).trim() + "'");
            }
            return e;
        }

        List<Expr> parseList() {
            List<Expr> out = new ArrayList<>();
            out.add(parseOr());
            skipWs();
            while (pos < src.length() && src.charAt(pos) == ',') {
                pos++;
                out.add(parseOr());
                skipWs();
            }
            if (pos < src.length()) {
                throw new NetScriptException(line, "Unerwartet: '" + src.substring(pos).trim() + "'");
            }
            return out;
        }

        private Expr parseOr() {
            Expr left = parseAnd();
            while (match("||") || matchWord("or")) {
                left = new Expr.Binary(line, "||", left, parseAnd());
            }
            return left;
        }

        private Expr parseAnd() {
            Expr left = parseCompare();
            while (match("&&") || matchWord("and")) {
                left = new Expr.Binary(line, "&&", left, parseCompare());
            }
            return left;
        }

        private Expr parseCompare() {
            Expr left = parseAdd();
            for (String op : new String[] {"==", "!=", "<=", ">=", "<", ">"}) {
                if (match(op)) {
                    return new Expr.Binary(line, op, left, parseAdd());
                }
            }
            return left;
        }

        private Expr parseAdd() {
            Expr left = parseMul();
            while (true) {
                if (match("+")) {
                    left = new Expr.Binary(line, "+", left, parseMul());
                } else if (match("-")) {
                    left = new Expr.Binary(line, "-", left, parseMul());
                } else {
                    return left;
                }
            }
        }

        private Expr parseMul() {
            Expr left = parseUnary();
            while (true) {
                String op = match("*") ? "*" : match("/") ? "/" : match("%") ? "%" : null;
                if (op == null) {
                    return left;
                }
                left = new Expr.Binary(line, op, left, parseUnary());
            }
        }

        private Expr parseUnary() {
            skipWs();
            if (pos < src.length() && src.charAt(pos) == '!' && !src.startsWith("!=", pos)) {
                pos++;
                return new Expr.Unary(line, "!", parseUnary());
            }
            if (matchWord("not")) {
                return new Expr.Unary(line, "!", parseUnary());
            }
            if (match("-")) {
                return new Expr.Unary(line, "-", parseUnary());
            }
            return parsePrimary();
        }

        private Expr parsePrimary() {
            skipWs();
            if (pos >= src.length()) {
                throw new NetScriptException(line, "Ausdruck erwartet");
            }
            char c = src.charAt(pos);
            if (c == '(') {
                pos++;
                Expr inner = parseOr();
                if (!match(")")) {
                    throw new NetScriptException(line, "')' erwartet");
                }
                return inner;
            }
            if (c == '"') {
                return new Expr.Lit(line, readString());
            }
            if (Character.isDigit(c)) {
                int start = pos;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                    pos++;
                }
                return new Expr.Lit(line, Long.parseLong(src.substring(start, pos)));
            }
            if (Character.isLetter(c) || c == '_') {
                int start = pos;
                while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos))
                        || src.charAt(pos) == '_' || src.charAt(pos) == '.')) {
                    pos++;
                }
                String word = src.substring(start, pos);
                return switch (word) {
                    case "true" -> new Expr.Lit(line, Boolean.TRUE);
                    case "false" -> new Expr.Lit(line, Boolean.FALSE);
                    default -> new Expr.Var(line, word);
                };
            }
            throw new NetScriptException(line, "Unerwartetes Zeichen '" + c + "'");
        }

        private String readString() {
            StringBuilder sb = new StringBuilder();
            pos++;
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\' && pos < src.length()) {
                    char n = src.charAt(pos++);
                    sb.append(n == 'n' ? '\n' : n == 't' ? '\t' : n);
                } else {
                    sb.append(c);
                }
            }
            throw new NetScriptException(line, "Nicht abgeschlossene Zeichenkette");
        }

        private boolean match(String token) {
            skipWs();
            if (src.startsWith(token, pos)) {
                pos += token.length();
                return true;
            }
            return false;
        }

        private boolean matchWord(String word) {
            skipWs();
            int end = pos + word.length();
            if (src.startsWith(word, pos) && (end >= src.length() || !Character.isLetterOrDigit(src.charAt(end)))) {
                pos = end;
                return true;
            }
            return false;
        }

        private void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }
    }

    // ------------------------------------------------------------------ Typprüfung

    /** Statische Typprüfung. */
    private static final class Checker {

        private enum Kind { PARAM, REPLICATED, LOCAL, BUILTIN }

        private record Sym(ValueType type, Kind kind) {
        }

        private final Script script;

        Checker(Script script) {
            this.script = script;
        }

        void check() {
            Map<String, Sym> globals = new LinkedHashMap<>();
            script.params.values().forEach(d -> globals.put(d.name(), new Sym(d.type(), Kind.PARAM)));
            globals.put("lobby.players", new Sym(ValueType.INT, Kind.BUILTIN));
            globals.put("lobby.playerId", new Sym(ValueType.INT, Kind.BUILTIN));
            globals.put("lobby.isHost", new Sym(ValueType.BOOL, Kind.BUILTIN));
            globals.put("lobby.connected", new Sym(ValueType.BOOL, Kind.BUILTIN));
            for (Decl d : script.replicated.values()) {
                expect(d.init(), d.type(), globals, "Startwert von '" + d.name() + "'");
                globals.put(d.name(), new Sym(d.type(), Kind.REPLICATED));
            }
            for (RpcDef def : script.rpcs.values()) {
                Map<String, Sym> scope = new LinkedHashMap<>(globals);
                scope.put("rpc.sender", new Sym(ValueType.INT, Kind.BUILTIN));
                for (int i = 0; i < def.paramNames().size(); i++) {
                    scope.put(def.paramNames().get(i), new Sym(def.paramTypes().get(i), Kind.LOCAL));
                }
                checkBlock(def.body(), scope);
            }
            checkBlock(script.body, new LinkedHashMap<>(globals));
        }

        private void checkBlock(List<Stmt> stmts, Map<String, Sym> scope) {
            for (Stmt stmt : stmts) {
                checkStmt(stmt, scope);
            }
        }

        private void checkStmt(Stmt stmt, Map<String, Sym> scope) {
            switch (stmt) {
                case Stmt.Assign a -> {
                    Sym target = scope.get(a.name());
                    if (target == null) {
                        throw new NetScriptException(a.line(), "Unbekannte Variable '" + a.name() + "'");
                    }
                    if (target.kind() == Kind.PARAM || target.kind() == Kind.BUILTIN) {
                        throw new NetScriptException(a.line(), "'" + a.name() + "' ist schreibgeschützt");
                    }
                    expect(a.value(), target.type(), scope, "Zuweisung an '" + a.name() + "'");
                }
                case Stmt.Local l -> {
                    if (scope.containsKey(l.name())) {
                        throw new NetScriptException(l.line(), "'" + l.name() + "' ist bereits deklariert");
                    }
                    scope.put(l.name(), new Sym(typeOf(l.value(), scope), Kind.LOCAL));
                }
                case Stmt.If i -> {
                    for (int k = 0; k < i.conditions().size(); k++) {
                        expect(i.conditions().get(k), ValueType.BOOL, scope, "if-Bedingung");
                        checkBlock(i.bodies().get(k), new LinkedHashMap<>(scope));
                    }
                    checkBlock(i.elseBody(), new LinkedHashMap<>(scope));
                }
                case Stmt.Host h -> expect(h.port(), ValueType.INT, scope, "host-Port");
                case Stmt.Join j -> {
                    expect(j.address(), ValueType.STRING, scope, "join-Adresse");
                    expect(j.port(), ValueType.INT, scope, "join-Port");
                }
                case Stmt.RpcCall c -> {
                    RpcDef def = script.rpcs.get(c.name());
                    if (def == null) {
                        throw new NetScriptException(c.line(), "Unbekannter RPC '" + c.name() + "'");
                    }
                    if (def.paramTypes().size() != c.args().size()) {
                        throw new NetScriptException(c.line(), "RPC '" + c.name() + "' erwartet "
                                + def.paramTypes().size() + " Argumente, erhalten " + c.args().size());
                    }
                    for (int i = 0; i < c.args().size(); i++) {
                        expect(c.args().get(i), def.paramTypes().get(i), scope,
                                "Argument " + (i + 1) + " von rpc '" + c.name() + "'");
                    }
                }
                case Stmt.Await w -> expect(w.condition(), ValueType.BOOL, scope, "await-Bedingung");
                case Stmt.Log g -> typeOf(g.value(), scope);
            }
        }

        private void expect(Expr expr, ValueType expected, Map<String, Sym> scope, String what) {
            ValueType actual = typeOf(expr, scope);
            if (actual != expected) {
                throw new NetScriptException(expr.line(), "Typfehler in " + what + ": erwartet "
                        + expected.keyword() + ", gefunden " + actual.keyword());
            }
        }

        private ValueType typeOf(Expr expr, Map<String, Sym> scope) {
            return switch (expr) {
                case Expr.Lit lit -> ValueType.of(lit.value());
                case Expr.Var v -> {
                    Sym sym = scope.get(v.name());
                    if (sym == null) {
                        throw new NetScriptException(v.line(), "Unbekannter Name '" + v.name() + "'");
                    }
                    yield sym.type();
                }
                case Expr.Unary u -> {
                    ValueType want = "!".equals(u.op()) ? ValueType.BOOL : ValueType.INT;
                    expect(u.operand(), want, scope, "Operand von '" + u.op() + "'");
                    yield want;
                }
                case Expr.Binary b -> binaryType(b, scope);
            };
        }

        private ValueType binaryType(Expr.Binary b, Map<String, Sym> scope) {
            ValueType l = typeOf(b.left(), scope);
            ValueType r = typeOf(b.right(), scope);
            switch (b.op()) {
                case "&&", "||" -> {
                    requireBoth(b, l, r, ValueType.BOOL);
                    return ValueType.BOOL;
                }
                case "==", "!=" -> {
                    if (l != r) {
                        throw new NetScriptException(b.line(), "Typfehler: Vergleich " + l.keyword() + " "
                                + b.op() + " " + r.keyword());
                    }
                    return ValueType.BOOL;
                }
                case "<", "<=", ">", ">=" -> {
                    requireBoth(b, l, r, ValueType.INT);
                    return ValueType.BOOL;
                }
                case "+" -> {
                    if (l == ValueType.STRING || r == ValueType.STRING) {
                        return ValueType.STRING;
                    }
                    requireBoth(b, l, r, ValueType.INT);
                    return ValueType.INT;
                }
                default -> {
                    requireBoth(b, l, r, ValueType.INT);
                    return ValueType.INT;
                }
            }
        }

        private static void requireBoth(Expr.Binary b, ValueType l, ValueType r, ValueType want) {
            if (l != want || r != want) {
                throw new NetScriptException(b.line(), "Typfehler: '" + b.op() + "' erwartet " + want.keyword()
                        + ", gefunden " + l.keyword() + " und " + r.keyword());
            }
        }
    }
}
