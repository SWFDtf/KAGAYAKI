package de.swfdtf.ai;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetMeta;
import de.swfdtf.assets.ImportSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Herkunftskennzeichnung KI-erzeugter Assets in der {@code .vmeta} und C2PA-Export ({@code #6025}).
 */
class AiProvenanceTest {

    @TempDir
    Path project;

    private final AiProviderRegistry registry = registry();

    private static AiProviderRegistry registry() {
        AiProviderRegistry r = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        r.register(new LocalMockAiProvider("local-mock"));
        return r;
    }

    @Test
    void everyAiAssetCarriesProvenanceAndExportsVerifiableC2paManifest() throws Exception {
        KeyPair signer = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Instant when = Instant.parse("2026-11-30T10:15:30Z");
        Map<String, AiCapability> assets = Map.of(
                "dialog.txt", AiCapability.TEXT_GENERATION,
                "wald.ppm", AiCapability.IMAGE_GENERATION,
                "zwerg.wav", AiCapability.SPEECH_SYNTHESIS);
        for (Map.Entry<String, AiCapability> entry : assets.entrySet()) {
            Path asset = project.resolve(entry.getKey());
            AiResponse response = registry.generate(AiRequest.of(entry.getValue(), "Prompt " + entry.getKey()));
            AiProvenance written = AiProvenance.writeAsset(asset, response, when, "kagayaki.raw");

            AssetMeta meta = AssetMeta.read(AssetMeta.sidecarOf(asset));
            Optional<AiProvenance> stored = AiProvenance.from(meta);
            assertTrue(stored.isPresent(), "Herkunftsdaten fehlen: " + asset);
            assertEquals(written, stored.get());
            assertEquals("local-mock", stored.get().providerId());
            assertEquals(LocalMockAiProvider.MODEL, stored.get().model());
            assertEquals(LocalMockAiProvider.MODEL_VERSION, stored.get().modelVersion());
            assertEquals(when, stored.get().timestamp());
            assertEquals(AiEditKind.GENERATED, stored.get().editKind());
            assertTrue(Files.readString(AssetMeta.sidecarOf(asset)).contains("setting.ai.provenance.model="));

            byte[] bytes = Files.readAllBytes(asset);
            String manifest = C2paManifest.export(bytes, response.contentType(), entry.getKey(), stored.get(),
                    signer, "kagayaki-test");
            C2paManifest.Verification verification = C2paManifest.verify(manifest, bytes, signer.getPublic());
            assertTrue(verification.valid(), verification.problems().toString());

            JsonObject json = JsonParser.parseString(manifest).getAsJsonObject();
            JsonObject action = json.getAsJsonArray("assertions").get(0).getAsJsonObject()
                    .getAsJsonObject("data").getAsJsonArray("actions").get(0).getAsJsonObject();
            assertEquals("c2pa.created", action.get("action").getAsString());
            assertEquals(AiEditKind.GENERATED.digitalSourceType(), action.get("digitalSourceType").getAsString());
            assertEquals(LocalMockAiProvider.MODEL,
                    action.getAsJsonObject("softwareAgent").get("name").getAsString());
        }
        try (var files = Files.list(project)) {
            List<Path> sources = files.filter(p -> !AssetMeta.isSidecar(p)).toList();
            assertEquals(3, sources.size());
            for (Path source : sources) {
                assertTrue(AiProvenance.from(AssetMeta.read(AssetMeta.sidecarOf(source))).isPresent());
            }
        }
    }

    @Test
    void modifyingExistingAssetKeepsGuidAndSettings() throws Exception {
        Path asset = project.resolve("hintergrund.ppm");
        Files.writeString(asset, "P6\n1 1\n255\nabc");
        AssetGuid guid = AssetGuid.newGuid();
        new AssetMeta(guid, "kagayaki.texture.ppm", ImportSettings.of(Map.of("mipmaps", "true")))
                .write(AssetMeta.sidecarOf(asset));

        AiResponse response = registry.generate(AiRequest.of(AiCapability.IMAGE_GENERATION, "Abendstimmung"));
        AiProvenance provenance = AiProvenance.writeAsset(asset, response, Instant.EPOCH, "unused");

        AssetMeta meta = AssetMeta.read(AssetMeta.sidecarOf(asset));
        assertEquals(AiEditKind.MODIFIED, provenance.editKind());
        assertEquals(guid, meta.guid());
        assertEquals("kagayaki.texture.ppm", meta.importerId());
        assertEquals("true", meta.settings().get("mipmaps", null));
        assertEquals(Optional.of(provenance), AiProvenance.from(meta));
    }

    @Test
    void tamperedAssetOrManifestOrForeignKeyFailsVerification() throws Exception {
        KeyPair signer = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        KeyPair other = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        AiResponse response = registry.generate(AiRequest.of(AiCapability.IMAGE_GENERATION, "Apfel"));
        AiProvenance provenance = AiProvenance.of(response, Instant.EPOCH, AiEditKind.MODIFIED);
        byte[] bytes = response.data();
        String manifest = C2paManifest.export(bytes, response.contentType(), "apfel.ppm", provenance, signer, "k1");
        assertTrue(C2paManifest.verify(manifest, bytes, signer.getPublic()).valid());
        assertTrue(manifest.contains("c2pa.edited"));

        byte[] tampered = bytes.clone();
        tampered[tampered.length - 1] ^= 1;
        assertFalse(C2paManifest.verify(manifest, tampered, signer.getPublic()).valid());
        String forged = manifest.replace(LocalMockAiProvider.MODEL, "anderes-modell");
        assertFalse(C2paManifest.verify(forged, bytes, signer.getPublic()).valid());
        String resigned = C2paManifest.export(bytes, response.contentType(), "apfel.ppm", provenance, other, "k2");
        assertFalse(C2paManifest.verify(resigned, bytes, signer.getPublic()).valid());
        assertFalse(C2paManifest.verify("{}", bytes, signer.getPublic()).valid());
        assertFalse(C2paManifest.verify("kein json", bytes, signer.getPublic()).valid());
    }
}
