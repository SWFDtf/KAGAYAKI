package de.swfdtf.net;

import de.swfdtf.core.EngineLogger;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Remote-Procedure-Calls ({@code #5036}): typisierte Server-, Client- und Multicast-RPCs mit Zuverlässigkeitswahl je
 * Methode, strenger Argument-Validierung und per {@link Proxy} generierten Stubs.
 *
 * <p><b>Modell:</b> Beide Seiten registrieren dieselben Methoden in derselben Reihenfolge ({@link #register}); die
 * laufende Nummer ist die Methoden-ID auf der Leitung, {@link #schemaHash()} dient dem Abgleich. Jede Methode hat
 * ein {@link Target} (wer sie ausführt), eine {@link Reliability} und eine Liste typisierter {@link Arg Argumente}
 * mit Wertebereich bzw. Längengrenze. Ein {@link Side#SERVER}-Endpunkt führt nur {@link Target#SERVER}-Methoden aus;
 * ein {@link Side#CLIENT}-Endpunkt nur {@link Target#CLIENT}- und {@link Target#MULTICAST}-Methoden. Der Server ruft
 * Client-Methoden gezielt ({@link #callTo}) oder an alle Peers ({@link #call}, Multicast) auf.</p>
 *
 * <p><b>Validierung:</b> Eingehende Aufrufe werden vollständig geprüft (bekannte ID, passende Richtung, Argumentzahl,
 * Wertebereiche, endliche Gleitkommazahlen, gültiges UTF-8, Längengrenzen, keine Restbytes). Ein ungültiger Aufruf
 * wird <b>abgelehnt</b>: der Handler läuft nicht, der Vorfall wird gezählt ({@link #rejectedCount()}), als
 * {@link Rejection} gemerkt und über den {@link EngineLogger} als Warnung protokolliert. Beim Senden wird dieselbe
 * Prüfung angewandt ({@link IllegalArgumentException}), damit lokale Fehler nicht erst beim Empfänger auffallen.</p>
 *
 * <p><b>Stubs:</b> {@link #stub(Class)} erzeugt zu einer Schnittstelle, deren Methodennamen registrierten Methoden
 * entsprechen, ein Objekt, das Aufrufe serialisiert und über den {@link Sender} schickt. Parametertypen:
 * {@code boolean}, {@code int}/{@code long}, {@code float}/{@code double}, {@code String}, {@code byte[]}; bei
 * {@link Target#CLIENT}-Methoden steht ein führender {@code int}-Parameter für den Ziel-Peer. Nicht thread-sicher.</p>
 */
public final class NetRpc {

    /** Peer-ID des Servers aus Sicht eines Clients. */
    public static final int SERVER_PEER = 0;

    private static final int MAX_REJECTIONS = 256;

    /** Welche Seite eine Methode ausführt. */
    public enum Target {
        /** Der Client ruft, der Server führt aus. */
        SERVER,
        /** Der Server ruft gezielt einen Client, dieser führt aus. */
        CLIENT,
        /** Der Server ruft alle Clients, jeder führt aus. */
        MULTICAST
    }

    /** Zuverlässigkeit der Übertragung. */
    public enum Reliability {
        /** Zugestellt und in Reihenfolge. */
        RELIABLE,
        /** Darf verloren gehen. */
        UNRELIABLE
    }

    /** Rolle eines Endpunkts. */
    public enum Side {
        /** Autoritativer Server. */
        SERVER,
        /** Client. */
        CLIENT
    }

    /** Typ eines Arguments. */
    public enum ArgKind {
        /** Wahrheitswert. */
        BOOL,
        /** Ganzzahl mit Wertebereich. */
        INT,
        /** Gleitkommazahl (32 Bit, endlich) mit Wertebereich. */
        FLOAT,
        /** UTF-8-Text mit Längengrenze in Bytes. */
        STRING,
        /** Bytefolge mit Längengrenze. */
        BYTES
    }

    /**
     * Typisiertes Argument mit Grenzen.
     *
     * @param name   Name
     * @param kind   Typ
     * @param min    untere Grenze (INT) bzw. {@code 0}
     * @param max    obere Grenze (INT) bzw. maximale Länge (STRING/BYTES)
     * @param minF   untere Grenze (FLOAT)
     * @param maxF   obere Grenze (FLOAT)
     */
    public record Arg(String name, ArgKind kind, long min, long max, double minF, double maxF) {

        /**
         * Validiert das Argument.
         *
         * @throws IllegalArgumentException bei leerem Namen oder vertauschten Grenzen
         */
        public Arg {
            Objects.requireNonNull(kind, "kind");
            if (name == null || name.isBlank() || min > max || minF > maxF) {
                throw new IllegalArgumentException("Ungültiges Argument: " + name);
            }
        }

        /**
         * Wahrheitswert.
         *
         * @param name Name
         * @return Argument
         */
        public static Arg bool(String name) {
            return new Arg(name, ArgKind.BOOL, 0, 1, 0, 0);
        }

        /**
         * Ganzzahl im Bereich {@code [min, max]}.
         *
         * @param name Name
         * @param min  Minimum
         * @param max  Maximum
         * @return Argument
         */
        public static Arg intRange(String name, long min, long max) {
            return new Arg(name, ArgKind.INT, min, max, 0, 0);
        }

        /**
         * Gleitkommazahl im Bereich {@code [min, max]}.
         *
         * @param name Name
         * @param min  Minimum
         * @param max  Maximum
         * @return Argument
         */
        public static Arg floatRange(String name, double min, double max) {
            return new Arg(name, ArgKind.FLOAT, 0, 0, min, max);
        }

        /**
         * UTF-8-Text mit höchstens {@code maxBytes} Bytes.
         *
         * @param name     Name
         * @param maxBytes Längengrenze
         * @return Argument
         */
        public static Arg string(String name, int maxBytes) {
            return new Arg(name, ArgKind.STRING, 0, maxBytes, 0, 0);
        }

        /**
         * Bytefolge mit höchstens {@code maxBytes} Bytes.
         *
         * @param name     Name
         * @param maxBytes Längengrenze
         * @return Argument
         */
        public static Arg bytes(String name, int maxBytes) {
            return new Arg(name, ArgKind.BYTES, 0, maxBytes, 0, 0);
        }
    }

    /** Ausführung einer RPC-Methode. */
    @FunctionalInterface
    public interface Handler {
        /**
         * Führt den (bereits validierten) Aufruf aus.
         *
         * @param peer Absender (auf dem Server die Peer-ID des Clients, auf dem Client {@link #SERVER_PEER})
         * @param args Argumente: {@code Boolean}, {@code Long}, {@code Float}, {@code String}, {@code byte[]}
         */
        void invoke(int peer, Object[] args);
    }

    /** Ausgehender Transport (z. B. {@link KagTransport} je Peer). */
    @FunctionalInterface
    public interface Sender {
        /**
         * Sendet ein serialisiertes RPC-Paket.
         *
         * @param peer        Ziel-Peer
         * @param reliability gewünschte Zuverlässigkeit
         * @param data        Paket (Kopie, darf behalten werden)
         */
        void send(int peer, Reliability reliability, byte[] data);
    }

    /**
     * Abgelehnter eingehender Aufruf.
     *
     * @param peer   Absender
     * @param method Methodenname oder {@code "?"} bei unbekannter ID
     * @param reason Begründung
     */
    public record Rejection(int peer, String method, String reason) {
    }

    /** Registrierte Methode. */
    private record Def(int id, String name, Target target, Reliability reliability, List<Arg> args, Handler handler) {
    }

    /** Fehler beim Dekodieren/Validieren. */
    private static final class Invalid extends Exception {
        private static final long serialVersionUID = 1L;

        Invalid(String message) {
            super(message, null, false, false);
        }
    }

    private final Side side;
    private final Sender sender;
    private final EngineLogger logger;
    private final List<Def> defs = new ArrayList<>();
    private final Map<String, Def> byName = new LinkedHashMap<>();
    private final Set<Integer> peers = new TreeSet<>();
    private final List<Rejection> rejections = new ArrayList<>();
    private long executed;
    private long rejected;
    private long handlerErrors;
    private long sent;

    /**
     * Erzeugt einen Endpunkt.
     *
     * @param side   Rolle
     * @param sender ausgehender Transport
     * @param logger Logger für abgelehnte Aufrufe
     */
    public NetRpc(Side side, Sender sender, EngineLogger logger) {
        this.side = Objects.requireNonNull(side, "side");
        this.sender = Objects.requireNonNull(sender, "sender");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Registriert eine Methode. Die Reihenfolge muss auf Server und Client identisch sein.
     *
     * @param name        eindeutiger Name
     * @param target      ausführende Seite
     * @param reliability Zuverlässigkeit
     * @param args        Argumente (leer erlaubt)
     * @param handler     Ausführung auf der zuständigen Seite ({@code null} auf der aufrufenden Seite)
     * @return Methoden-ID
     * @throws IllegalArgumentException bei doppeltem Namen oder mehr als 65535 Methoden
     */
    public int register(String name, Target target, Reliability reliability, List<Arg> args, Handler handler) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reliability, "reliability");
        if (byName.containsKey(name) || defs.size() >= 0xFFFF) {
            throw new IllegalArgumentException("Methode nicht registrierbar: " + name);
        }
        Def def = new Def(defs.size(), name, target, reliability, List.copyOf(args), handler);
        defs.add(def);
        byName.put(name, def);
        return def.id();
    }

    /**
     * Prüfsumme des Schemas (Namen, Ziele, Zuverlässigkeit, Argumenttypen und -grenzen) zum Abgleich beider Seiten.
     *
     * @return Hash
     */
    public long schemaHash() {
        long h = 0xCBF29CE484222325L;
        for (Def d : defs) {
            h = mix(h, d.name().hashCode());
            h = mix(h, d.target().ordinal() * 31L + d.reliability().ordinal());
            for (Arg a : d.args()) {
                h = mix(h, a.name().hashCode());
                h = mix(h, a.kind().ordinal());
                h = mix(h, a.min());
                h = mix(h, a.max());
                h = mix(h, Double.doubleToLongBits(a.minF()));
                h = mix(h, Double.doubleToLongBits(a.maxF()));
            }
        }
        return h;
    }

    private static long mix(long h, long v) {
        return (h ^ v) * 0x100000001B3L + (v >>> 29);
    }

    /**
     * Fügt auf dem Server einen verbundenen Peer hinzu (Empfänger von Multicasts).
     *
     * @param peer Peer-ID
     */
    public void addPeer(int peer) {
        peers.add(peer);
    }

    /**
     * Entfernt einen Peer.
     *
     * @param peer Peer-ID
     */
    public void removePeer(int peer) {
        peers.remove(peer);
    }

    /**
     * Ruft eine Methode auf: ein Client ruft {@link Target#SERVER}-Methoden, der Server
     * {@link Target#MULTICAST}-Methoden (an alle Peers).
     *
     * @param name Methodenname
     * @param args Argumente
     * @throws IllegalArgumentException bei unbekannter Methode, falscher Richtung oder ungültigen Argumenten
     */
    public void call(String name, Object... args) {
        Def d = def(name);
        boolean ok = side == Side.CLIENT ? d.target() == Target.SERVER : d.target() == Target.MULTICAST;
        if (!ok) {
            throw new IllegalArgumentException(side + " darf " + name + " (" + d.target()
                    + ") nicht über call() rufen");
        }
        byte[] packet = encode(d, args);
        if (side == Side.CLIENT) {
            sent++;
            sender.send(SERVER_PEER, d.reliability(), packet);
        } else {
            for (int p : peers) {
                sent++;
                sender.send(p, d.reliability(), packet.clone());
            }
        }
    }

    /**
     * Ruft eine {@link Target#CLIENT}-Methode gezielt auf einem Client auf (nur Server).
     *
     * @param peer Ziel-Peer
     * @param name Methodenname
     * @param args Argumente
     * @throws IllegalArgumentException bei unbekannter Methode, falscher Richtung oder ungültigen Argumenten
     */
    public void callTo(int peer, String name, Object... args) {
        Def d = def(name);
        if (side != Side.SERVER || d.target() != Target.CLIENT) {
            throw new IllegalArgumentException(name + " ist keine vom Server gezielt aufrufbare Client-Methode");
        }
        sent++;
        sender.send(peer, d.reliability(), encode(d, args));
    }

    private Def def(String name) {
        Def d = byName.get(name);
        if (d == null) {
            throw new IllegalArgumentException("Unbekannte RPC-Methode: " + name);
        }
        return d;
    }

    /**
     * Verarbeitet ein eingehendes RPC-Paket: validiert und führt aus oder lehnt ab und protokolliert.
     *
     * @param peer   Absender
     * @param data   Paket
     * @param length Länge
     * @return {@code true}, wenn der Handler ausgeführt wurde
     */
    public boolean receive(int peer, byte[] data, int length) {
        ByteBuffer bb = ByteBuffer.wrap(data, 0, length);
        Def d = null;
        try {
            int id = bb.remaining() >= 2 ? bb.getShort() & 0xFFFF : -1;
            if (id < 0 || id >= defs.size()) {
                throw new Invalid("unbekannte Methoden-ID " + id);
            }
            d = defs.get(id);
            boolean ok = side == Side.SERVER ? d.target() == Target.SERVER : d.target() != Target.SERVER;
            if (!ok) {
                throw new Invalid("Richtung nicht erlaubt für " + side + " (Ziel " + d.target() + ")");
            }
            if (d.handler() == null) {
                throw new Invalid("kein Handler registriert");
            }
            Object[] args = decode(d, bb);
            if (bb.hasRemaining()) {
                throw new Invalid(bb.remaining() + " Restbytes");
            }
            try {
                d.handler().invoke(peer, args);
                executed++;
                return true;
            } catch (RuntimeException e) {
                handlerErrors++;
                logger.error("NetRpc", "Handler von " + d.name() + " warf " + e, e);
                return false;
            }
        } catch (Invalid e) {
            reject(peer, d == null ? "?" : d.name(), e.getMessage());
            return false;
        } catch (BufferUnderflowException e) {
            reject(peer, d == null ? "?" : d.name(), "Paket zu kurz");
            return false;
        }
    }

    private void reject(int peer, String method, String reason) {
        rejected++;
        if (rejections.size() == MAX_REJECTIONS) {
            rejections.remove(0);
        }
        rejections.add(new Rejection(peer, method, reason));
        logger.warn("NetRpc", "RPC " + method + " von Peer " + peer + " abgelehnt: " + reason);
    }

    private static byte[] encode(Def d, Object[] args) {
        if (args.length != d.args().size()) {
            throw new IllegalArgumentException(d.name() + " erwartet " + d.args().size() + " Argumente, erhielt "
                    + args.length);
        }
        ByteBuffer bb = ByteBuffer.allocate(2 + sizeBound(d, args));
        bb.putShort((short) d.id());
        try {
            for (int i = 0; i < args.length; i++) {
                Arg a = d.args().get(i);
                Object v = args[i];
                switch (a.kind()) {
                    case BOOL -> bb.put((byte) ((Boolean) v ? 1 : 0));
                    case INT -> {
                        long x = ((Number) v).longValue();
                        if (x < a.min() || x > a.max()) {
                            throw new Invalid(a.name() + "=" + x + " außerhalb [" + a.min() + ", " + a.max() + "]");
                        }
                        putVarLong(bb, x);
                    }
                    case FLOAT -> {
                        float f = ((Number) v).floatValue();
                        checkFloat(a, f);
                        bb.putFloat(f);
                    }
                    case STRING -> {
                        byte[] raw = ((String) v).getBytes(StandardCharsets.UTF_8);
                        checkLength(a, raw.length);
                        putVarLong(bb, raw.length);
                        bb.put(raw);
                    }
                    case BYTES -> {
                        byte[] raw = (byte[]) v;
                        checkLength(a, raw.length);
                        putVarLong(bb, raw.length);
                        bb.put(raw);
                    }
                    default -> throw new IllegalStateException();
                }
            }
        } catch (Invalid e) {
            throw new IllegalArgumentException(d.name() + ": " + e.getMessage(), e);
        } catch (ClassCastException | NullPointerException e) {
            throw new IllegalArgumentException(d.name() + ": falscher Argumenttyp", e);
        }
        return Arrays.copyOf(bb.array(), bb.position());
    }

    private static int sizeBound(Def d, Object[] args) {
        int n = 0;
        for (int i = 0; i < args.length; i++) {
            n += 11;
            if (args[i] instanceof String s) {
                n += s.length() * 3;
            } else if (args[i] instanceof byte[] b) {
                n += b.length;
            }
        }
        return n;
    }

    private static Object[] decode(Def d, ByteBuffer bb) throws Invalid {
        Object[] out = new Object[d.args().size()];
        for (int i = 0; i < out.length; i++) {
            Arg a = d.args().get(i);
            switch (a.kind()) {
                case BOOL -> {
                    int b = bb.get();
                    if (b != 0 && b != 1) {
                        throw new Invalid(a.name() + ": ungültiger Wahrheitswert " + b);
                    }
                    out[i] = b == 1;
                }
                case INT -> {
                    long x = getVarLong(bb);
                    if (x < a.min() || x > a.max()) {
                        throw new Invalid(a.name() + "=" + x + " außerhalb [" + a.min() + ", " + a.max() + "]");
                    }
                    out[i] = x;
                }
                case FLOAT -> {
                    float f = bb.getFloat();
                    checkFloat(a, f);
                    out[i] = f;
                }
                case STRING -> {
                    byte[] raw = readBytes(a, bb);
                    try {
                        out[i] = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(raw))
                                .toString();
                    } catch (CharacterCodingException e) {
                        throw new Invalid(a.name() + ": ungültiges UTF-8");
                    }
                }
                case BYTES -> out[i] = readBytes(a, bb);
                default -> throw new IllegalStateException();
            }
        }
        return out;
    }

    private static byte[] readBytes(Arg a, ByteBuffer bb) throws Invalid {
        long len = getVarLong(bb);
        checkLength(a, len);
        if (len > bb.remaining()) {
            throw new Invalid(a.name() + ": Länge " + len + " übersteigt das Paket");
        }
        byte[] raw = new byte[(int) len];
        bb.get(raw);
        return raw;
    }

    private static void checkLength(Arg a, long len) throws Invalid {
        if (len < 0 || len > a.max()) {
            throw new Invalid(a.name() + ": Länge " + len + " über Grenze " + a.max());
        }
    }

    private static void checkFloat(Arg a, float f) throws Invalid {
        if (!Float.isFinite(f)) {
            throw new Invalid(a.name() + ": nicht endlich (" + f + ")");
        }
        if (f < a.minF() || f > a.maxF()) {
            throw new Invalid(a.name() + "=" + f + " außerhalb [" + a.minF() + ", " + a.maxF() + "]");
        }
    }

    private static void putVarLong(ByteBuffer bb, long value) {
        long z = value << 1 ^ value >> 63;
        while ((z & ~0x7FL) != 0) {
            bb.put((byte) (z & 0x7F | 0x80));
            z >>>= 7;
        }
        bb.put((byte) z);
    }

    private static long getVarLong(ByteBuffer bb) throws Invalid {
        long z = 0;
        for (int shift = 0; shift < 70; shift += 7) {
            byte b = bb.get();
            z |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return z >>> 1 ^ -(z & 1);
            }
        }
        throw new Invalid("VarInt zu lang");
    }

    /**
     * Erzeugt einen Stub für eine Schnittstelle, deren Methoden registrierten RPC-Methoden entsprechen.
     *
     * @param iface Schnittstelle (nur {@code void}-Methoden)
     * @param <T>   Schnittstellentyp
     * @return Proxy, der Aufrufe über {@link #call}/{@link #callTo} sendet
     * @throws IllegalArgumentException bei unbekannten Methoden, falscher Parameterzahl oder -typen
     */
    @SuppressWarnings("unchecked")
    public <T> T stub(Class<T> iface) {
        if (!iface.isInterface()) {
            throw new IllegalArgumentException(iface + " ist keine Schnittstelle");
        }
        Set<String> seen = new HashSet<>();
        for (Method m : iface.getMethods()) {
            Def d = byName.get(m.getName());
            if (d == null) {
                throw new IllegalArgumentException("Keine RPC-Methode " + m.getName());
            }
            if (m.getReturnType() != void.class || !seen.add(m.getName())) {
                throw new IllegalArgumentException(m.getName() + ": nur eindeutige void-Methoden");
            }
            boolean peerParam = d.target() == Target.CLIENT;
            Class<?>[] types = m.getParameterTypes();
            if (types.length != d.args().size() + (peerParam ? 1 : 0) || peerParam && types[0] != int.class) {
                throw new IllegalArgumentException(m.getName() + ": Parameterliste passt nicht zur RPC-Definition");
            }
            for (int i = 0; i < d.args().size(); i++) {
                if (!compatible(d.args().get(i).kind(), types[i + (peerParam ? 1 : 0)])) {
                    throw new IllegalArgumentException(m.getName() + ": Typ von " + d.args().get(i).name()
                            + " passt nicht (" + types[i + (peerParam ? 1 : 0)].getSimpleName() + ")");
                }
            }
        }
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "NetRpcStub[" + iface.getSimpleName() + "]";
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> proxy == args[0];
                };
            }
            Def d = byName.get(method.getName());
            Object[] a = args == null ? new Object[0] : args;
            if (d.target() == Target.CLIENT) {
                callTo((Integer) a[0], d.name(), Arrays.copyOfRange(a, 1, a.length));
            } else {
                call(d.name(), a);
            }
            return null;
        };
        return (T) Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] {iface}, handler);
    }

    private static boolean compatible(ArgKind kind, Class<?> type) {
        return switch (kind) {
            case BOOL -> type == boolean.class;
            case INT -> type == int.class || type == long.class;
            case FLOAT -> type == float.class || type == double.class;
            case STRING -> type == String.class;
            case BYTES -> type == byte[].class;
        };
    }

    /**
     * Zuletzt abgelehnte Aufrufe (höchstens 256, älteste zuerst).
     *
     * @return unveränderliche Kopie
     */
    public List<Rejection> rejections() {
        return Collections.unmodifiableList(new ArrayList<>(rejections));
    }

    /**
     * Anzahl abgelehnter eingehender Aufrufe.
     *
     * @return Anzahl
     */
    public long rejectedCount() {
        return rejected;
    }

    /**
     * Anzahl ausgeführter eingehender Aufrufe.
     *
     * @return Anzahl
     */
    public long executedCount() {
        return executed;
    }

    /**
     * Anzahl Handler-Ausnahmen.
     *
     * @return Anzahl
     */
    public long handlerErrorCount() {
        return handlerErrors;
    }

    /**
     * Anzahl gesendeter Pakete (Multicast zählt je Peer).
     *
     * @return Anzahl
     */
    public long sentCount() {
        return sent;
    }
}
