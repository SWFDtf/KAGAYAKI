package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5614}: die Registry lädt ein Plattformmodul aus dem Verzeichnis und prüft dessen
 * Ed25519-Signatur, bevor der Deskriptor verwendet wird.
 */
class PlatformModuleRegistryTest {

    private static final String ID = "example.console-port";
    private static final String DESCRIPTOR = """
            # Beispielmodul
            id=example.console-port
            name=Konsolen-Port Beispiel
            version=1.2.0
            kinds=DESKTOP, web
            """;

    @TempDir
    Path registryDir;

    @Test
    void signedModuleLoadsAndSignatureIsChecked() throws Exception {
        KeyPair publisher = generateKeyPair();
        writeSignedModule(publisher, DESCRIPTOR);

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load(ID);

        assertTrue(result.accepted(), String.valueOf(result.rejection()));
        PlatformModuleDescriptor descriptor = result.descriptor();
        assertNotNull(descriptor);
        assertEquals("Konsolen-Port Beispiel", descriptor.name());
        assertEquals("1.2.0", descriptor.version());
        assertEquals(Set.of(PlatformKind.DESKTOP, PlatformKind.WEB), descriptor.kinds());
    }

    @Test
    void tamperedDescriptorIsRejectedBeforeItIsParsed() throws Exception {
        KeyPair publisher = generateKeyPair();
        writeSignedModule(publisher, DESCRIPTOR);
        Path module = registryDir.resolve(ID + PlatformModuleRegistry.MODULE_SUFFIX);
        Files.writeString(module, DESCRIPTOR.replace("1.2.0", "9.9.9"), StandardCharsets.UTF_8);

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load(ID);

        assertFalse(result.accepted());
        assertNull(result.descriptor());
        assertEquals("Signatur ungültig", result.rejection());
    }

    @Test
    void moduleSignedByUntrustedKeyIsRejected() throws Exception {
        KeyPair publisher = generateKeyPair();
        KeyPair attacker = generateKeyPair();
        writeSignedModule(attacker, DESCRIPTOR);

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load(ID);

        assertEquals("Signatur ungültig", result.rejection());
    }

    @Test
    void moduleWithoutSignatureFileIsRejected() throws Exception {
        KeyPair publisher = generateKeyPair();
        Files.writeString(registryDir.resolve(ID + PlatformModuleRegistry.MODULE_SUFFIX), DESCRIPTOR,
                StandardCharsets.UTF_8);

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load(ID);

        assertEquals("Signatur fehlt", result.rejection());
    }

    @Test
    void pathTraversalInModuleIdIsRejectedWithoutTouchingTheFileSystem() throws Exception {
        KeyPair publisher = generateKeyPair();

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load("../secret");

        assertEquals("Ungültige Modul-ID", result.rejection());
    }

    @Test
    void signedDescriptorWithFileNameMismatchIsRejected() throws Exception {
        KeyPair publisher = generateKeyPair();
        writeSignedModule(publisher, DESCRIPTOR.replace("example.console-port", "other.module"));

        PlatformModuleRegistry.Result result = new PlatformModuleRegistry(registryDir, publisher.getPublic())
                .load(ID);

        assertEquals("Modul-ID passt nicht zum Dateinamen", result.rejection());
    }

    private static KeyPair generateKeyPair() throws Exception {
        return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    private void writeSignedModule(KeyPair signer, String descriptor) throws Exception {
        byte[] content = descriptor.getBytes(StandardCharsets.UTF_8);
        Files.write(registryDir.resolve(ID + PlatformModuleRegistry.MODULE_SUFFIX), content);
        Files.writeString(registryDir.resolve(ID + PlatformModuleRegistry.MODULE_SUFFIX
                + PlatformModuleRegistry.SIGNATURE_SUFFIX),
                PlatformModuleRegistry.sign(content, signer.getPrivate()), StandardCharsets.UTF_8);
    }
}
