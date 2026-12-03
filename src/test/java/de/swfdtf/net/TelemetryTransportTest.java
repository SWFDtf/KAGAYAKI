package de.swfdtf.net;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsExchange;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5834}: Eine Verbindung mit TLS 1.2 oder ungültigem Zertifikat wird abgewiesen; gültiges
 * TLS 1.3 überträgt das GZIP-komprimierte Bündel. Die Zertifikate erzeugt das JDK-Werkzeug {@code keytool}.
 */
class TelemetryTransportTest {

    private static final char[] PASSWORD = "changeit".toCharArray();

    private static Path dir;
    private static KeyStore valid;
    private static KeyStore expired;
    private static KeyStore otherHost;
    private static KeyStore stranger;
    private static KeyStore expiredCaTrust;

    private HttpsServer server;
    private final List<String> protocols = new CopyOnWriteArrayList<>();
    private final List<byte[]> bodies = new CopyOnWriteArrayList<>();

    @BeforeAll
    static void createCertificates(@TempDir Path temp) throws Exception {
        dir = temp;
        valid = keystore("valid", "dns:localhost,ip:127.0.0.1");
        expired = expiredCaSignedKeystore();
        otherHost = keystore("otherhost", "dns:telemetry.invalid");
        stranger = keystore("stranger", "dns:localhost,ip:127.0.0.1");
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void tls13WithTrustedCertificateDeliversCompressedBundle() throws Exception {
        start(valid, "TLSv1.3");
        byte[] bundle = "{\"events\":[1,2,3,4,5,6,7,8]}".repeat(20).getBytes(StandardCharsets.UTF_8);
        new TelemetryTransport(uri(), Duration.ofSeconds(5), trustOf(valid)).send(bundle);
        assertEquals(List.of("TLSv1.3"), protocols);
        assertArrayEquals(bundle, gunzip(bodies.get(0)));
        assertTrue(bodies.get(0).length < bundle.length, "komprimiert");
    }

    @Test
    void tls12OnlyServerIsRejected() throws Exception {
        start(valid, "TLSv1.2");
        TelemetryTransport transport = new TelemetryTransport(uri(), Duration.ofSeconds(5), trustOf(valid));
        assertThrows(IOException.class, () -> transport.send(new byte[] {1, 2, 3}));
        assertTrue(bodies.isEmpty(), "kein Byte Nutzdaten bei TLS 1.2");
    }

    @Test
    void untrustedCertificateIsRejected() throws Exception {
        start(valid, "TLSv1.3");
        TelemetryTransport transport = new TelemetryTransport(uri(), Duration.ofSeconds(5), trustOf(stranger));
        assertThrows(IOException.class, () -> transport.send(new byte[] {1}));
        assertTrue(bodies.isEmpty());
    }

    @Test
    void expiredCertificateIsRejected() throws Exception {
        start(expired, "TLSv1.3");
        TelemetryTransport transport = new TelemetryTransport(uri(), Duration.ofSeconds(5), expiredCaTrust);
        assertThrows(IOException.class, () -> transport.send(new byte[] {1}));
        assertTrue(bodies.isEmpty());
    }

    @Test
    void certificateForOtherHostIsRejected() throws Exception {
        start(otherHost, "TLSv1.3");
        TelemetryTransport transport = new TelemetryTransport(uri(), Duration.ofSeconds(5), trustOf(otherHost));
        assertThrows(IOException.class, () -> transport.send(new byte[] {1}));
        assertTrue(bodies.isEmpty());
    }

    @Test
    void plainHttpEndpointIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new TelemetryTransport(URI.create("http://localhost:1/x"), Duration.ofSeconds(1)));
    }

    @Test
    void batchSenderEncodesQueueEntries() throws Exception {
        start(valid, "TLSv1.3");
        TelemetryTransport transport = new TelemetryTransport(uri(), Duration.ofSeconds(5), trustOf(valid));
        transport.batchSender().send(List.of(new DurableEventQueue.Entry(7, new byte[] {9, 9})));
        byte[] raw = gunzip(bodies.get(0));
        assertEquals(4 + 8 + 4 + 2, raw.length);
        assertEquals(1, java.nio.ByteBuffer.wrap(raw).getInt());
    }

    private void start(KeyStore identity, String protocol) throws Exception {
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(identity, PASSWORD);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(kmf.getKeyManagers(), null, null);
        server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(context) {
            @Override
            public void configure(HttpsParameters params) {
                javax.net.ssl.SSLParameters parameters = context.getDefaultSSLParameters();
                parameters.setProtocols(new String[] {protocol});
                params.setSSLParameters(parameters);
            }
        });
        server.createContext("/ingest", exchange -> {
            try (InputStream in = exchange.getRequestBody()) {
                bodies.add(in.readAllBytes());
            }
            protocols.add(((HttpsExchange) exchange).getSSLSession().getProtocol());
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
    }

    private URI uri() {
        return URI.create("https://localhost:" + server.getAddress().getPort() + "/ingest");
    }

    private static KeyStore trustOf(KeyStore identity) throws Exception {
        KeyStore trust = KeyStore.getInstance("PKCS12");
        trust.load(null, null);
        trust.setCertificateEntry("server", identity.getCertificate("server"));
        return trust;
    }

    private static byte[] gunzip(byte[] data) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new java.io.ByteArrayInputStream(data))) {
            return in.readAllBytes();
        }
    }

    private static KeyStore keystore(String name, String san) throws Exception {
        Path file = dir.resolve(name + ".p12");
        keytool("-genkeypair", "-alias", "server", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=localhost",
                "-ext", "san=" + san, "-validity", "5", "-keystore", file.toString());
        return load(file);
    }

    /** Server-Zertifikat, das von einer Test-CA signiert wurde und bereits seit 25 Tagen abgelaufen ist. */
    private static KeyStore expiredCaSignedKeystore() throws Exception {
        Path ca = dir.resolve("ca.p12");
        Path server = dir.resolve("expired.p12");
        Path csr = dir.resolve("expired.csr");
        Path signed = dir.resolve("expired.pem");
        Path caPem = dir.resolve("ca.pem");
        keytool("-genkeypair", "-alias", "ca", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=Test CA",
                "-ext", "bc:c", "-validity", "365", "-keystore", ca.toString());
        keytool("-genkeypair", "-alias", "server", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=localhost",
                "-keystore", server.toString());
        keytool("-certreq", "-alias", "server", "-keystore", server.toString(), "-file", csr.toString());
        keytool("-gencert", "-alias", "ca", "-keystore", ca.toString(), "-infile", csr.toString(),
                "-outfile", signed.toString(), "-ext", "san=dns:localhost,ip:127.0.0.1", "-startdate", "-30d",
                "-validity", "5", "-rfc");
        keytool("-exportcert", "-alias", "ca", "-keystore", ca.toString(), "-file", caPem.toString(), "-rfc");
        keytool("-importcert", "-alias", "ca", "-file", caPem.toString(), "-keystore", server.toString(),
                "-noprompt");
        keytool("-importcert", "-alias", "server", "-file", signed.toString(), "-keystore", server.toString(),
                "-noprompt");
        expiredCaTrust = KeyStore.getInstance("PKCS12");
        expiredCaTrust.load(null, null);
        expiredCaTrust.setCertificateEntry("ca", load(ca).getCertificate("ca"));
        return load(server);
    }

    private static KeyStore load(Path file) throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(file)) {
            store.load(in, PASSWORD);
        }
        return store;
    }

    private static void keytool(String... arguments) throws Exception {
        List<String> command = new java.util.ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "keytool").toString());
        command.addAll(List.of(arguments));
        command.addAll(List.of("-storetype", "PKCS12", "-storepass", new String(PASSWORD)));
        if (command.contains("-genkeypair")) {
            command.addAll(List.of("-keypass", new String(PASSWORD)));
        }
        if (command.contains("-gencert") || command.contains("-certreq")) {
            command.addAll(List.of("-keypass", new String(PASSWORD)));
        }
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0, "keytool: " + output);
    }
}
