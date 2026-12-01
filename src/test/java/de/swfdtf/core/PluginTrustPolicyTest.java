package de.swfdtf.core;

import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginSecurityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #2850}: Signierte Vertrauensstufen; ein unsigniertes Plugin mit {@code ffi.native}-Anforderung
 * im Manifest wird mit klarer Policy-Verletzung abgewiesen.
 */
class PluginTrustPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @TempDir
    Path work;

    private KeyPair officialPublisher;
    private KeyPair communityPublisher;
    private PackageSignatureVerifier.PublisherCertificate officialCert;
    private PackageSignatureVerifier.PublisherCertificate communityCert;
    private PluginTrustPolicy policy;
    private Path pluginJar;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        KeyPair officialRoot = generator.generateKeyPair();
        KeyPair communityRoot = generator.generateKeyPair();
        officialPublisher = generator.generateKeyPair();
        communityPublisher = generator.generateKeyPair();
        officialCert = PackageSignatureVerifier.PublisherCertificate.issue("KAGAYAKI Official",
                officialPublisher.getPublic(), NOW.plusSeconds(86_400), officialRoot.getPublic(),
                officialRoot.getPrivate());
        communityCert = PackageSignatureVerifier.PublisherCertificate.issue("Community Modder",
                communityPublisher.getPublic(), NOW.plusSeconds(86_400), communityRoot.getPublic(),
                communityRoot.getPrivate());
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        policy = new PluginTrustPolicy(
                new PackageSignatureVerifier(new PackageSignatureVerifier.TrustStore()
                        .addRoot(officialRoot.getPublic()), clock),
                new PackageSignatureVerifier(new PackageSignatureVerifier.TrustStore()
                        .addRoot(communityRoot.getPublic()), clock));
        pluginJar = PluginTestModules.compileModuleJar(work, "plugin.trust", Map.of(
                "module-info.java", "module plugin.trust { }",
                "plugin/trust/TrustPlugin.java", PluginTestModules.pluginSource("plugin.trust", "TrustPlugin",
                        "return \"ok:\" + command;")), List.of(), true);
    }

    private Path plugin(String id, String capabilities) throws Exception {
        return PluginTestModules.pluginDir(work.resolve("plugins"), id, "plugin.trust", "plugin.trust.TrustPlugin",
                capabilities, pluginJar);
    }

    private static Path modulesJar(Path pluginDir) {
        return pluginDir.resolve(PluginModuleLayerLoader.MODULES_DIR).resolve("plugin.trust.jar");
    }

    @Test
    void unsignedPluginRequestingFfiNativeIsRejectedWithClearPolicyViolation() throws Exception {
        Path dir = plugin("native-hack", "fs.read, ffi.native");
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger(), null, policy)) {
            PluginSecurityException ex = assertThrows(PluginSecurityException.class, () -> loader.load(dir));
            assertEquals("native-hack", ex.pluginId());
            assertEquals(PluginCapability.FFI_NATIVE, ex.missingCapability());
            assertEquals("Policy-Verletzung: Plugin 'native-hack' ist UNSIGNED, fordert aber Capability "
                    + "'ffi.native', die mindestens OFFICIAL_SIGNED erfordert", ex.getMessage());
            assertNull(loader.get("native-hack"), "abgewiesenes Plugin wird nicht geladen");
        }
        // Ohne Policy würde dasselbe Plugin geladen (Capability steht im Manifest).
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger())) {
            assertEquals("ok:x", loader.load(dir).plugin().invoke("x"));
        }
    }

    @Test
    void unsignedPluginWithoutDangerousCapabilitiesLoads() throws Exception {
        Path dir = plugin("harmless", "fs.read");
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger(), null, policy)) {
            assertEquals("ok:y", loader.load(dir).plugin().invoke("y"));
        }
        assertEquals(PluginTrustPolicy.TrustLevel.UNSIGNED,
                policy.evaluate(PluginModuleLayerLoader.Manifest.read(
                        dir.resolve(PluginModuleLayerLoader.MANIFEST_FILE)), dir).level());
    }

    @Test
    void communitySignerMayNotUseNetRawButOfficialSignerMayUseFfiNative() throws Exception {
        Path community = plugin("community-net", "net.raw");
        PackageSignatureVerifier.signFile(modulesJar(community), PackageSignatureVerifier.DEFAULT_HEADER_LENGTH,
                communityCert, communityPublisher.getPrivate());
        PluginTrustPolicy.Decision communityDecision = policy.evaluate(manifest(community), community);
        assertEquals(PluginTrustPolicy.TrustLevel.COMMUNITY_SIGNED, communityDecision.level());
        assertEquals(List.of("Community Modder"), communityDecision.signers());
        assertFalse(communityDecision.allowed());
        PluginSecurityException ex = assertThrows(PluginSecurityException.class,
                () -> policy.enforce(manifest(community), community));
        assertEquals(PluginCapability.NET_RAW, ex.missingCapability());
        assertTrue(ex.getMessage().contains("COMMUNITY_SIGNED"), ex.getMessage());

        Path official = plugin("official-native", "ffi.native, net.raw");
        PackageSignatureVerifier.signFile(modulesJar(official), PackageSignatureVerifier.DEFAULT_HEADER_LENGTH,
                officialCert, officialPublisher.getPrivate());
        PluginTrustPolicy.Decision officialDecision = policy.enforce(manifest(official), official);
        assertEquals(PluginTrustPolicy.TrustLevel.OFFICIAL_SIGNED, officialDecision.level());
        assertTrue(officialDecision.allowed());
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(new EngineLogger(), null, policy)) {
            assertNotNull(loader.load(official));
        }

        // Manipuliertes JAR nach dem Signieren fällt auf UNSIGNED zurück → ffi.native abgewiesen.
        byte[] bytes = Files.readAllBytes(modulesJar(official));
        bytes[bytes.length / 2] ^= 0x5A;
        Files.write(modulesJar(official), bytes);
        assertEquals(PluginTrustPolicy.TrustLevel.UNSIGNED, policy.evaluate(manifest(official), official).level());
        assertThrows(PluginSecurityException.class, () -> policy.enforce(manifest(official), official));
    }

    private static PluginModuleLayerLoader.Manifest manifest(Path dir) throws Exception {
        return PluginModuleLayerLoader.Manifest.read(dir.resolve(PluginModuleLayerLoader.MANIFEST_FILE));
    }
}
