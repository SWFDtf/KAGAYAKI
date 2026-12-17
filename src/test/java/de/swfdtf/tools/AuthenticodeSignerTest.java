package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Timeout(120)
class AuthenticodeSignerTest {

    private static final char[] PASS = "testpass".toCharArray();

    @TempDir
    static Path work;

    private static PrivateKey key;
    private static List<X509Certificate> chain;
    private static X509Certificate root;

    private static void run(Path dir, String... command) throws IOException, InterruptedException {
        int code = exit(dir, command);
        assertEquals(0, code, String.join(" ", command));
    }

    private static int exit(Path dir, String... command) throws IOException, InterruptedException {
        Path log = Files.createTempFile(dir, "cmd", ".log");
        Process process = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(60, TimeUnit.SECONDS), command[0]);
            return process.exitValue();
        } finally {
            process.destroyForcibly();
        }
    }

    private static void keytool(String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool")
                .toString()));
        command.addAll(List.of(args));
        command.addAll(List.of("-keystore", "ks.p12", "-storetype", "PKCS12", "-storepass", "testpass"));
        run(work, command.toArray(String[]::new));
    }

    private static void issue(String alias, int days, String eku) throws IOException, InterruptedException {
        keytool("-genkeypair", "-alias", alias, "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=Test " + alias);
        keytool("-certreq", "-alias", alias, "-file", alias + ".csr");
        keytool("-gencert", "-alias", "root", "-infile", alias + ".csr", "-outfile", alias + ".pem", "-rfc",
                "-validity", Integer.toString(days), "-ext", "eku:c=" + eku, "-ext", "ku:c=digitalSignature");
    }

    private static String pem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n" + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der)
                + "\n-----END " + type + "-----\n";
    }

    @BeforeAll
    static void createTestPki() throws Exception {
        boolean openssl;
        try {
            openssl = new ProcessBuilder("openssl", "version").start().waitFor(10, TimeUnit.SECONDS);
        } catch (IOException ex) {
            openssl = false;
        }
        assumeTrue(openssl, "openssl dient als unabhängige TSA");
        keytool("-genkeypair", "-alias", "root", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=Test Root",
                "-validity", "3650", "-ext", "bc:c=ca:true");
        keytool("-exportcert", "-alias", "root", "-rfc", "-file", "root.pem");
        issue("leaf", 2, "codeSigning");
        issue("tsa", 3000, "timeStamping");

        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(work.resolve("ks.p12"))) {
            store.load(in, PASS);
        }
        java.security.cert.CertificateFactory factory = java.security.cert.CertificateFactory.getInstance("X.509");
        root = (X509Certificate) store.getCertificate("root");
        X509Certificate leaf;
        try (InputStream in = Files.newInputStream(work.resolve("leaf.pem"))) {
            leaf = (X509Certificate) factory.generateCertificate(in);
        }
        key = (PrivateKey) store.getKey("leaf", PASS);
        chain = List.of(leaf, root);
        Files.writeString(work.resolve("tsa.key"), pem("PRIVATE KEY", store.getKey("tsa", PASS).getEncoded()));
        Files.writeString(work.resolve("serial"), "01\n");
        Files.writeString(work.resolve("tsa.cnf"), """
                [tsa]
                default_tsa = t
                [t]
                serial = serial
                signer_cert = tsa.pem
                signer_key = tsa.key
                signer_digest = sha256
                certs = root.pem
                default_policy = 1.2.3.4.1
                digests = sha256
                ess_cert_id_alg = sha256
                """);
    }

    private static byte[] tsaReply(byte[] request) throws IOException {
        try {
            Files.write(work.resolve("req.tsq"), request);
            run(work, "openssl", "ts", "-reply", "-config", "tsa.cnf", "-queryfile", "req.tsq", "-out", "resp.tsr");
            return Files.readAllBytes(work.resolve("resp.tsr"));
        } catch (InterruptedException ex) {
            throw new IOException(ex);
        }
    }

    /** Minimale PE32+-Datei ohne Sektionen mit 16 Datenverzeichnissen. */
    private static Path pe(Path file) throws IOException {
        ByteBuffer pe = ByteBuffer.allocate(1029).order(ByteOrder.LITTLE_ENDIAN);
        pe.putShort(0, (short) 0x5A4D).putInt(0x3C, 0x40).putInt(0x40, 0x4550)
                .putShort(0x44, (short) 0x8664).putShort(0x54, (short) 240).putShort(0x58, (short) 0x20B)
                .putInt(0x58 + 108, 16);
        for (int i = 400; i < pe.capacity(); i++) {
            pe.put(i, (byte) i);
        }
        return Files.write(file, pe.array());
    }

    @Test
    void timestampChainStaysValidAfterLeafExpiryWithoutNetwork(@TempDir Path dir) throws Exception {
        Path exe = pe(dir.resolve("launcher.exe"));
        AuthenticodeSigner.sign(exe, key, chain, AuthenticodeSignerTest::tsaReply);
        Instant later = Instant.now().plus(Duration.ofDays(30));
        assertTrue(chain.get(0).getNotAfter().toInstant().isBefore(later), "Blattzertifikat ist dann abgelaufen");

        AuthenticodeSigner.Verification result = AuthenticodeSigner.verify(exe, Set.of(root), later);

        assertNotNull(result.timestamp());
        assertEquals("CN=Test tsa", result.authority().getSubjectX500Principal().getName());
        assertEquals("CN=Test leaf", result.signer().getSubjectX500Principal().getName());

        byte[] signed = Files.readAllBytes(exe);
        signed[500] ^= 1;
        Path tampered = Files.write(dir.resolve("tampered.exe"), signed);
        assertThrows(GeneralSecurityException.class,
                () -> AuthenticodeSigner.verify(tampered, Set.of(root), later));
        assertThrows(GeneralSecurityException.class, () -> AuthenticodeSigner.verify(exe, Set.of(chain.get(0)), later));
    }

    @Test
    void withoutTimestampTheSignatureExpiresWithTheLeaf(@TempDir Path dir) throws Exception {
        Path exe = pe(dir.resolve("plain.exe"));
        AuthenticodeSigner.sign(exe, key, chain, null);
        AuthenticodeSigner.verify(exe, Set.of(root), Instant.now());
        assertThrows(GeneralSecurityException.class,
                () -> AuthenticodeSigner.verify(exe, Set.of(root), Instant.now().plus(Duration.ofDays(30))));
    }

    @Test
    void timestampIsFetchedOverHttpFromALoopbackTsa(@TempDir Path dir) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/tsa", exchange -> {
            byte[] reply = tsaReply(exchange.getRequestBody().readAllBytes());
            exchange.sendResponseHeaders(200, reply.length);
            exchange.getResponseBody().write(reply);
            exchange.close();
        });
        server.start();
        try {
            Path exe = pe(dir.resolve("http.exe"));
            URI url = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/tsa");
            AuthenticodeSigner.sign(exe, key, chain, AuthenticodeSigner.http(url));
            assertNotNull(AuthenticodeSigner.verify(exe, Set.of(root), Instant.now()).timestamp());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void opensslAcceptsTheEmbeddedPkcs7(@TempDir Path dir) throws Exception {
        Path exe = pe(dir.resolve("ext.exe"));
        AuthenticodeSigner.sign(exe, key, chain, AuthenticodeSignerTest::tsaReply);
        byte[] file = Files.readAllBytes(exe);
        int table = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN).getInt(0x58 + 112 + 32);
        byte[] pkcs7 = java.util.Arrays.copyOfRange(file, table + 8, file.length);
        Files.write(dir.resolve("sig.p7"), pkcs7);
        String ca = work.resolve("root.pem").toString();
        long later = Instant.now().plus(Duration.ofDays(30)).getEpochSecond();
        String[] smime = {"openssl", "smime", "-verify", "-inform", "DER", "-in", "sig.p7", "-CAfile", ca,
            "-purpose", "any", "-binary", "-out", "content.bin"};
        run(dir, smime);
        // Ohne Zeitstempel-Logik lehnt openssl dieselbe Kette nach Ablauf des Blattzertifikats ab.
        List<String> expired = new ArrayList<>(List.of(smime));
        expired.addAll(List.of("-attime", Long.toString(later)));
        assertTrue(exit(dir, expired.toArray(String[]::new)) != 0);

        // Zeitstempel-Token unabhängig prüfen: gehört zur Signatur und gilt auch zum späteren Zeitpunkt.
        Asn1Der.Node signerInfo = Asn1Der.parse(pkcs7).child(1).child(0).child(4).child(0);
        byte[] signature = signerInfo.child(5).content();
        Files.write(dir.resolve("token.der"), signerInfo.child(6).child(0).child(1).child(0).encoded());
        String digest = java.util.HexFormat.of()
                .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(signature));
        run(dir, "openssl", "ts", "-verify", "-token_in", "-in", "token.der", "-digest", digest, "-sha256",
                "-CAfile", ca, "-untrusted", work.resolve("tsa.pem").toString(), "-attime", Long.toString(later));
    }
}
