package de.swfdtf.tools;

import de.swfdtf.core.PackageSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Signierte {@code .vpak}-Archive werden vor dem Mounten per Ed25519 geprüft ({@code #3225}).
 */
class SignedVpakMountTest {

    @TempDir
    Path work;

    @Test
    void tamperedVpakHeaderThrowsSecurityExceptionBeforeAnyExtraction() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        KeyPair root = generator.generateKeyPair();
        KeyPair publisher = generator.generateKeyPair();
        Instant now = Instant.parse("2026-11-30T00:00:00Z");
        PackageSignatureVerifier.PublisherCertificate cert = PackageSignatureVerifier.PublisherCertificate.issue(
                "Demo-Studio", publisher.getPublic(), now.plusSeconds(3600), root.getPublic(), root.getPrivate());
        PackageSignatureVerifier verifier = new PackageSignatureVerifier(
                new PackageSignatureVerifier.TrustStore().addRoot(root.getPublic()), Clock.fixed(now, ZoneOffset.UTC));

        Path vpak = work.resolve("content.vpak");
        byte[] script = "label start:\n    \"Hallo\"\n".getBytes(StandardCharsets.UTF_8);
        try (VpakV3Writer writer = new VpakV3Writer(vpak, new DeflateFrameCodec(), 4096)) {
            writer.addEntry("scripts/main.vjava", script);
            writer.addEntry("images/bg.bin", new byte[20_000]);
        }
        PackageSignatureVerifier.signFile(vpak, VpakV3Writer.HEADER_SIZE, cert, publisher.getPrivate());
        try (VpakV3Archive archive = VpakV3Archive.openVerified(vpak, verifier)) {
            assertArrayEquals(script, archive.read("scripts/main.vjava"));
        }

        byte[] bytes = Files.readAllBytes(vpak);
        bytes[VpakV3Writer.HEADER_SIZE - 1] ^= 0x01;
        Files.write(vpak, bytes);
        Path extractDir = work.resolve("extracted");
        SecurityException ex = assertThrows(SecurityException.class, () -> {
            try (VpakV3Archive archive = VpakV3Archive.openVerified(vpak, verifier)) {
                Files.createDirectories(extractDir);
                Files.write(extractDir.resolve("main.vjava"), archive.read("scripts/main.vjava"));
            }
        });
        assertTrue(ex.getMessage().contains("Archivkopf manipuliert"), ex.getMessage());
        assertFalse(Files.exists(extractDir), "es darf nichts extrahiert werden");
    }

    @Test
    void unsignedLegacyVpakIsRejectedByVerifiedMount() throws Exception {
        Path project = work.resolve("project");
        Files.createDirectories(project);
        Files.writeString(project.resolve("main.vjava"), "label start:\n    \"x\"\n", StandardCharsets.UTF_8);
        Path vpak = work.resolve("legacy.vpak");
        VpakArchiver.pack(project, vpak);
        KeyPair root = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        PackageSignatureVerifier verifier = new PackageSignatureVerifier(
                new PackageSignatureVerifier.TrustStore().addRoot(root.getPublic()), Clock.systemUTC());
        assertThrows(SecurityException.class, () -> VpakVfsSource.openVerified(vpak, null, verifier));
        assertEquals("legacy.vpak.sig", PackageSignatureVerifier.signatureFileFor(vpak).getFileName().toString());
    }
}
