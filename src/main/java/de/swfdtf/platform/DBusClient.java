package de.swfdtf.platform;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Minimaler D-Bus-Client über Unix-Sockets in reinem Java ({@code #5453}): Authentifizierung per
 * {@code EXTERNAL}, {@code Hello}, Methodenaufrufe und Signale. Die Klasse ist nicht thread-sicher und wartet
 * synchron; Nachrichten, die nicht zur gerade erwarteten Antwort gehören, werden zwischengespeichert.
 */
final class DBusClient implements Closeable {

    private final SocketChannel channel;
    private final InputStream in;
    private final OutputStream out;
    private final List<DBusCodec.Message> pending = new ArrayList<>();
    private int serial;
    private String uniqueName;

    private DBusClient(SocketChannel channel) {
        this.channel = channel;
        this.in = new BufferedInputStream(Channels.newInputStream(channel));
        this.out = Channels.newOutputStream(channel);
    }

    /**
     * Verbindet mit einer Busadresse der Form {@code unix:path=/pfad[,guid=...]}.
     *
     * @param address Busadresse (mehrere durch Semikolon getrennt, die erste nutzbare gilt)
     * @return verbundener und angemeldeter Client
     * @throws IOException wenn keine Adresse nutzbar ist oder die Anmeldung scheitert
     */
    static DBusClient connect(String address) throws IOException {
        Objects.requireNonNull(address, "address");
        IOException last = new IOException("Keine nutzbare D-Bus-Adresse: " + address);
        for (String candidate : address.split(";")) {
            Path socket = socketPath(candidate);
            if (socket == null) {
                continue;
            }
            try {
                SocketChannel ch = SocketChannel.open(StandardProtocolFamily.UNIX);
                ch.connect(UnixDomainSocketAddress.of(socket));
                DBusClient client = new DBusClient(ch);
                client.authenticate();
                client.hello();
                return client;
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }

    /**
     * Liest den Socketpfad aus einer Adresse.
     *
     * @param address eine einzelne Adresse
     * @return Pfad oder {@code null}, wenn die Adresse kein {@code unix:path=} enthält
     */
    static Path socketPath(String address) {
        if (!address.startsWith("unix:")) {
            return null;
        }
        for (String part : address.substring(5).split(",")) {
            if (part.startsWith("path=")) {
                return Path.of(unescape(part.substring(5)));
            }
        }
        return null;
    }

    private static String unescape(String value) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '%' && i + 2 < value.length()) {
                bytes.write(Integer.parseInt(value.substring(i + 1, i + 3), 16));
                i += 2;
            } else {
                byte[] encoded = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
                bytes.write(encoded, 0, encoded.length);
            }
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /**
     * Liefert die eindeutige Verbindungskennung nach {@code Hello}.
     *
     * @return Kennung, z. B. {@code :1.42}
     */
    String uniqueName() {
        return uniqueName;
    }

    private void authenticate() throws IOException {
        String hex = HexFormat.of().formatHex(Long.toString(currentUid()).getBytes(StandardCharsets.US_ASCII));
        out.write(0);
        out.write(("AUTH EXTERNAL " + hex + "\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
        String reply = readLine();
        if (!reply.startsWith("OK")) {
            throw new IOException("D-Bus-Anmeldung abgelehnt: " + reply);
        }
        out.write("BEGIN\r\n".getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    private String readLine() throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) >= 0) {
            if (b == '\n') {
                return line.toString(StandardCharsets.US_ASCII).strip();
            }
            line.write(b);
        }
        throw new IOException("D-Bus-Verbindung während der Anmeldung beendet");
    }

    private static long currentUid() throws IOException {
        Path home = Path.of(System.getProperty("user.home", "/"));
        try {
            return ((Number) Files.getAttribute(home, "unix:uid")).longValue();
        } catch (UnsupportedOperationException | IllegalArgumentException | IOException e) {
            Process p = new ProcessBuilder("id", "-u").start();
            return Long.parseLong(new String(p.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).strip());
        }
    }

    private void hello() throws IOException {
        DBusCodec.Message reply = call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus",
                "Hello", "", List.of(), 10_000);
        uniqueName = (String) reply.body().get(0);
    }

    /**
     * Ruft eine Methode auf und wartet auf die Antwort.
     *
     * @param destination Zielname
     * @param path        Objektpfad
     * @param iface       Schnittstelle
     * @param member      Methode
     * @param signature   Signatur der Argumente
     * @param args        Argumente
     * @param timeoutMs   Zeitgrenze in Millisekunden
     * @return Antwortnachricht
     * @throws IOException bei Verbindungsfehlern oder wenn der Dienst einen Fehler meldet
     */
    DBusCodec.Message call(String destination, String path, String iface, String member, String signature,
                           List<Object> args, long timeoutMs) throws IOException {
        int id = send(destination, path, iface, member, signature, args);
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (true) {
            DBusCodec.Message m = next(deadline);
            if (m.type() == DBusCodec.METHOD_RETURN && Integer.valueOf(id).equals(m.fields().get(
                    DBusCodec.FIELD_REPLY_SERIAL))) {
                return m;
            }
            if (m.type() == DBusCodec.ERROR && Integer.valueOf(id).equals(m.fields().get(
                    DBusCodec.FIELD_REPLY_SERIAL))) {
                String detail = m.body().isEmpty() ? "" : ": " + m.body().get(0);
                throw new IOException(m.text(DBusCodec.FIELD_ERROR_NAME) + detail);
            }
            pending.add(m);
        }
    }

    /**
     * Sendet einen Methodenaufruf ohne zu warten.
     *
     * @param destination Zielname
     * @param path        Objektpfad
     * @param iface       Schnittstelle
     * @param member      Methode
     * @param signature   Signatur der Argumente
     * @param args        Argumente
     * @return Seriennummer
     * @throws IOException bei Schreibfehlern
     */
    int send(String destination, String path, String iface, String member, String signature, List<Object> args)
            throws IOException {
        Map<Integer, Object> fields = new LinkedHashMap<>();
        fields.put(DBusCodec.FIELD_PATH, path);
        fields.put(DBusCodec.FIELD_DESTINATION, destination);
        fields.put(DBusCodec.FIELD_INTERFACE, iface);
        fields.put(DBusCodec.FIELD_MEMBER, member);
        if (!signature.isEmpty()) {
            fields.put(DBusCodec.FIELD_SIGNATURE, signature);
        }
        int id = ++serial;
        write(new DBusCodec.Message(DBusCodec.METHOD_CALL, id, fields, signature, args));
        return id;
    }

    /**
     * Sendet eine Nachricht.
     *
     * @param m Nachricht
     * @throws IOException bei Schreibfehlern
     */
    void write(DBusCodec.Message m) throws IOException {
        out.write(DBusCodec.encode(m));
        out.flush();
    }

    /**
     * Wartet auf das nächste Signal mit Pfad und Member.
     *
     * @param path      Objektpfad des Signals
     * @param member    Signalname
     * @param timeoutMs Zeitgrenze in Millisekunden
     * @return Signalnachricht
     * @throws IOException      bei Verbindungsfehlern
     * @throws TimeoutException wenn das Signal nicht rechtzeitig eintrifft
     */
    DBusCodec.Message awaitSignal(String path, String member, long timeoutMs) throws IOException, TimeoutException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        for (int i = 0; i < pending.size(); i++) {
            if (matches(pending.get(i), path, member)) {
                return pending.remove(i);
            }
        }
        while (true) {
            DBusCodec.Message m = next(deadline);
            if (matches(m, path, member)) {
                return m;
            }
            pending.add(m);
        }
    }

    /**
     * Wartet auf die nächste eingehende Nachricht (für Dienste, die Aufrufe beantworten).
     *
     * @param timeoutMs Zeitgrenze in Millisekunden
     * @return nächste Nachricht
     * @throws IOException bei Verbindungsfehlern oder Zeitüberschreitung
     */
    DBusCodec.Message receive(long timeoutMs) throws IOException {
        if (!pending.isEmpty()) {
            return pending.remove(0);
        }
        return next(System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs));
    }

    private static boolean matches(DBusCodec.Message m, String path, String member) {
        return m.type() == DBusCodec.SIGNAL && path.equals(m.text(DBusCodec.FIELD_PATH))
                && member.equals(m.text(DBusCodec.FIELD_MEMBER));
    }

    private DBusCodec.Message next(long deadlineNanos) throws IOException {
        long remaining = deadlineNanos - System.nanoTime();
        if (remaining <= 0) {
            throw new IOException("D-Bus-Zeitüberschreitung", new TimeoutException());
        }
        return readWithTimeout(remaining);
    }

    private DBusCodec.Message readWithTimeout(long nanos) throws IOException {
        CompletableFuture<DBusCodec.Message> future = CompletableFuture.supplyAsync(() -> {
            try {
                return DBusCodec.decode(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        try {
            return future.get(nanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            close();
            throw new IOException("D-Bus-Zeitüberschreitung", e);
        } catch (InterruptedException e) {
            close();
            Thread.currentThread().interrupt();
            throw new IOException("D-Bus-Wartezeit unterbrochen", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof UncheckedIOException u) {
                throw u.getCause();
            }
            throw new IOException(e.getCause());
        }
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
