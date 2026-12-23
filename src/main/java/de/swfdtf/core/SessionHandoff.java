package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Überträgt einen Szenenzustand als benannte Abschnitte per TCP von Gerät zu Gerät ({@code #5603}, Prototyp).
 *
 * <p>Der Empfänger sendet eine Zufallszahl, der Sender antwortet mit dem Zustand und einem HMAC-SHA256 über beides
 * mit dem gemeinsamen Kopplungsschlüssel. Ungeprüfte Daten werden nie ausgewertet. Die Übertragung ist
 * authentifiziert, aber nicht verschlüsselt.</p>
 */
public final class SessionHandoff {

    /** Größte angenommene Nutzlast in Bytes. */
    public static final int MAX_BYTES = 8 * 1024 * 1024;

    private static final int NONCE_BYTES = 16;
    private static final int MAC_BYTES = 32;
    private static final int APPLIED = 1;

    private SessionHandoff() {
    }

    /** Wendet empfangene Abschnitte auf die Zielsitzung an. */
    @FunctionalInterface
    public interface Applier {
        /**
         * Stellt den Zustand her.
         *
         * @param sections Abschnitte nach Name
         * @throws IOException wenn der Zustand nicht angewendet werden kann
         */
        void apply(Map<String, byte[]> sections) throws IOException;
    }

    /** Wartende Empfängerseite. */
    public static final class Receiver implements AutoCloseable {

        private final ServerSocket server;
        private final byte[] key;

        /**
         * Öffnet den Empfangsport.
         *
         * @param bind       Adresse und Port (Port 0 = frei wählen)
         * @param pairingKey Kopplungsschlüssel, mindestens 16 Bytes
         * @throws IOException wenn der Port nicht geöffnet werden kann
         */
        public Receiver(InetSocketAddress bind, byte[] pairingKey) throws IOException {
            this.key = checkKey(pairingKey);
            this.server = new ServerSocket();
            server.bind(bind);
        }

        /**
         * Tatsächlich belegter Port.
         *
         * @return Port
         */
        public int port() {
            return server.getLocalPort();
        }

        /**
         * Nimmt genau eine Übergabe an und bestätigt sie nach erfolgreichem Anwenden.
         *
         * @param timeout Zeitgrenze je Netzschritt
         * @param applier wendet den Zustand an
         * @throws IOException       bei Netzfehlern oder zu großer Nutzlast
         * @throws SecurityException bei falschem Kopplungsschlüssel
         */
        public void accept(Duration timeout, Applier applier) throws IOException {
            server.setSoTimeout(Math.toIntExact(timeout.toMillis()));
            try (Socket socket = server.accept()) {
                socket.setSoTimeout(Math.toIntExact(timeout.toMillis()));
                byte[] nonce = new byte[NONCE_BYTES];
                new SecureRandom().nextBytes(nonce);
                DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                out.write(nonce);
                out.flush();
                DataInputStream in = new DataInputStream(socket.getInputStream());
                int length = in.readInt();
                if (length < 0 || length > MAX_BYTES) {
                    throw new IOException("Unzulässige Übergabegröße: " + length);
                }
                byte[] body = new byte[length];
                in.readFully(body);
                byte[] mac = new byte[MAC_BYTES];
                in.readFully(mac);
                if (!MessageDigest.isEqual(mac, hmac(key, nonce, body))) {
                    throw new SecurityException("Übergabe abgelehnt: Kopplungsschlüssel passt nicht");
                }
                applier.apply(decode(body));
                out.writeByte(APPLIED);
                out.flush();
            }
        }

        @Override
        public void close() throws IOException {
            server.close();
        }
    }

    /**
     * Sendet den Zustand und wartet, bis das Ziel ihn angewendet hat.
     *
     * @param target     Zieladresse
     * @param pairingKey Kopplungsschlüssel
     * @param sections   Abschnitte nach Name
     * @param timeout    Zeitgrenze je Netzschritt
     * @return Dauer vom Verbindungsaufbau bis zur Bestätigung
     * @throws IOException wenn das Ziel nicht bestätigt
     */
    public static Duration send(InetSocketAddress target, byte[] pairingKey, Map<String, byte[]> sections,
                                Duration timeout) throws IOException {
        byte[] key = checkKey(pairingKey);
        byte[] body = encode(Objects.requireNonNull(sections, "sections"));
        if (body.length > MAX_BYTES) {
            throw new IOException("Übergabe zu groß: " + body.length + " Bytes");
        }
        long start = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(target, Math.toIntExact(timeout.toMillis()));
            socket.setSoTimeout(Math.toIntExact(timeout.toMillis()));
            byte[] nonce = new byte[NONCE_BYTES];
            new DataInputStream(socket.getInputStream()).readFully(nonce);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            out.writeInt(body.length);
            out.write(body);
            out.write(hmac(key, nonce, body));
            out.flush();
            if (socket.getInputStream().read() != APPLIED) {
                throw new IOException("Ziel hat die Übergabe nicht bestätigt");
            }
        }
        return Duration.ofNanos(System.nanoTime() - start);
    }

    private static byte[] checkKey(byte[] key) {
        if (key == null || key.length < 16) {
            throw new IllegalArgumentException("Kopplungsschlüssel braucht mindestens 16 Bytes");
        }
        return key.clone();
    }

    private static byte[] hmac(byte[] key, byte[] nonce, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(nonce);
            return mac.doFinal(body);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] encode(Map<String, byte[]> sections) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(sections.size());
        for (Map.Entry<String, byte[]> section : sections.entrySet()) {
            out.writeUTF(section.getKey());
            out.writeInt(section.getValue().length);
            out.write(section.getValue());
        }
        return bytes.toByteArray();
    }

    private static Map<String, byte[]> decode(byte[] body) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(body));
        Map<String, byte[]> sections = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            String name = in.readUTF();
            int length = in.readInt();
            if (length < 0 || length > body.length) {
                throw new IOException("Beschädigte Übergabe");
            }
            byte[] data = new byte[length];
            in.readFully(data);
            sections.put(name, data);
        }
        return sections;
    }
}
