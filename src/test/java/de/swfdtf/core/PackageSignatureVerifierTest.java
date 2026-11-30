package de.swfdtf.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ed25519-Signaturprüfung für {@code .vpak}-Archive und Plugin-Module ({@code #3225}).
 */
class PackageSignatureVerifierTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");

    @TempDir
    Path work;

    private KeyPair root;
    private KeyPair publisher;
    private PackageSignatureVerifier.PublisherCertificate certificate;
    private PackageSignatureVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        root = generator.generateKeyPair();
        publisher = generator.generateKeyPair();
        certificate = PackageSignatureVerifier.PublisherCertificate.issue("Studio SWFD", publisher.getPublic(),
                NOW.plusSeconds(86_400), root.getPublic(), root.getPrivate());
        verifier = new PackageSignatureVerifier(new PackageSignatureVerifier.TrustStore().addRoot(root.getPublic()),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static byte[] payload(int size) {
        byte[] data = new byte[size];
        new Random(3225).nextBytes(data);
        System.arraycopy("VPAK".getBytes(), 0, data, 0, 4);
        return data;
    }

    @Test
    void validSignatureVerifiesAndReportsPublisher() throws Exception {
        byte[] data = payload(300_000);
        byte[] sig = PackageSignatureVerifier.sign(new ByteArrayInputStream(data), 4096, certificate,
                publisher.getPrivate());
        PackageSignatureVerifier.VerifiedPackage result = verifier.verify(new ByteArrayInputStream(data), sig);
        assertEquals("Studio SWFD", result.publisher());
        assertEquals(data.length, result.bytesRead());
    }

    @Test
    void tamperedHeaderByteFailsImmediatelyAfterReadingOnlyTheHeader() throws Exception {
        byte[] data = payload(1_000_000);
        byte[] sig = PackageSignatureVerifier.sign(new ByteArrayInputStream(data), 4096, certificate,
                publisher.getPrivate());
        data[9] ^= 0x01;
        CountingStream counting = new CountingStream(new ByteArrayInputStream(data));
        SecurityException ex = assertThrows(SecurityException.class, () -> verifier.verify(counting, sig));
        assertTrue(ex.getMessage().contains("Archivkopf manipuliert"), ex.getMessage());
        assertEquals(4096, counting.count, "nach dem Kopf darf nichts mehr gelesen werden");
    }

    @Test
    void tamperedBodyTruncationForgedSignatureUnknownRootAndExpiryAreRejected() throws Exception {
        byte[] data = payload(50_000);
        byte[] sig = PackageSignatureVerifier.sign(new ByteArrayInputStream(data), 1024, certificate,
                publisher.getPrivate());
        byte[] body = data.clone();
        body[40_000] ^= 0x10;
        assertThrows(SecurityException.class, () -> verifier.verify(new ByteArrayInputStream(body), sig));
        byte[] truncated = Arrays.copyOf(data, data.length - 1);
        assertThrows(SecurityException.class, () -> verifier.verify(new ByteArrayInputStream(truncated), sig));

        byte[] forged = sig.clone();
        forged[forged.length - 1] ^= 0x01;
        assertThrows(SecurityException.class, () -> verifier.verify(new ByteArrayInputStream(data), forged));

        PackageSignatureVerifier stranger = new PackageSignatureVerifier(new PackageSignatureVerifier.TrustStore()
                .addRoot(KeyPairGenerator.getInstance("Ed25519").generateKeyPair().getPublic()),
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertThrows(SecurityException.class, () -> stranger.verify(new ByteArrayInputStream(data), sig));

        PackageSignatureVerifier later = new PackageSignatureVerifier(new PackageSignatureVerifier.TrustStore()
                .addRoot(root.getPublic()), Clock.fixed(NOW.plusSeconds(2 * 86_400), ZoneOffset.UTC));
        SecurityException expired = assertThrows(SecurityException.class,
                () -> later.verify(new ByteArrayInputStream(data), sig));
        assertTrue(expired.getMessage().contains("abgelaufen"));

        KeyPair rogue = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        byte[] selfSigned = PackageSignatureVerifier.sign(new ByteArrayInputStream(data), 1024,
                certificate, rogue.getPrivate());
        assertThrows(SecurityException.class, () -> verifier.verify(new ByteArrayInputStream(data), selfSigned));
    }

    @Test
    void verifyFileRequiresDetachedSignature() throws Exception {
        Path file = work.resolve("content.vpak");
        Files.write(file, payload(10_000));
        assertThrows(SecurityException.class, () -> verifier.verifyFile(file));
        Path sigFile = PackageSignatureVerifier.signFile(file, 512, certificate, publisher.getPrivate());
        assertEquals("content.vpak.sig", sigFile.getFileName().toString());
        assertEquals(10_000, verifier.verifyFile(file).bytesRead());
    }

    @Test
    void pluginLoaderRejectsTamperedModuleJarBeforeDefiningAnyLayer() throws Exception {
        Path jar = PluginTestModules.compileModuleJar(work, "plugin.signed", Map.of(
                "module-info.java", "module plugin.signed { }",
                "plugin/signed/SignedPlugin.java", PluginTestModules.pluginSource("plugin.signed", "SignedPlugin",
                        "return \"ok:\" + command;")), List.of(), true);
        Path plugins = work.resolve("plugins");
        Path dir = PluginTestModules.pluginDir(plugins, "signed", "plugin.signed", "plugin.signed.SignedPlugin",
                "", jar);
        Path moduleJar = dir.resolve(PluginModuleLayerLoader.MODULES_DIR).resolve(jar.getFileName());

        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger(), verifier)) {
            assertThrows(SecurityException.class, () -> loader.load(dir), "unsigniertes Modul muss scheitern");
            PackageSignatureVerifier.signFile(moduleJar, 64, certificate, publisher.getPrivate());
            byte[] bytes = Files.readAllBytes(moduleJar);
            bytes[5] ^= 0x01;
            Files.write(moduleJar, bytes);
            assertThrows(SecurityException.class, () -> loader.load(dir));
            assertTrue(loader.plugins().isEmpty());
            bytes[5] ^= 0x01;
            Files.write(moduleJar, bytes);
            PluginModuleLayerLoader.LoadedPlugin loaded = loader.load(dir);
            assertEquals("signed", loaded.manifest().id());
        }
    }

    private static final class CountingStream extends FilterInputStream {

        private long count;

        CountingStream(InputStream in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0) {
                count++;
            }
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int n = super.read(b, off, len);
            if (n > 0) {
                count += n;
            }
            return n;
        }
    }
}
