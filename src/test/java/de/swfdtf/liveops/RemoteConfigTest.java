package de.swfdtf.liveops;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.EdECPublicKey;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5827}: ein manipuliertes Konfigurationsdokument wird verworfen; das Spiel startet mit den
 * eingebauten Standardwerten.
 */
class RemoteConfigTest {

    private static KeyPair trusted;
    private static KeyPair attacker;
    private static final long NOW = 1_800_000_000_000L;

    @BeforeAll
    static void keys() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("Ed25519");
        trusted = gen.generateKeyPair();
        attacker = gen.generateKeyPair();
    }

    private static Map<String, Object> defaults() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("maxPlayers", 4);
        d.put("eventBanner", false);
        d.put("dropRate", 0.05);
        d.put("motd", "Willkommen");
        d.put("seasonEndMillis", 0L);
        return d;
    }

    private static RemoteConfig newConfig() {
        return new RemoteConfig(Map.of("live-1", trusted.getPublic()), defaults());
    }

    private static String payload(long version, long expiresAt) {
        return "{\"configVersion\":" + version + ",\"notBefore\":" + (NOW - 1000) + ",\"expiresAt\":" + expiresAt
                + ",\"values\":{\"maxPlayers\":8,\"eventBanner\":true,\"dropRate\":0.5,\"motd\":\"Sommerfest\","
                + "\"seasonEndMillis\":1900000000000,\"unknownKey\":1}}";
    }

    private static void assertDefaults(RemoteConfig c) {
        assertTrue(c.usingDefaults());
        assertEquals(4, c.getInt("maxPlayers"));
        assertFalse(c.getBoolean("eventBanner"));
        assertEquals(0.05, c.getDouble("dropRate"));
        assertEquals("Willkommen", c.getString("motd"));
        assertEquals(0L, c.getLong("seasonEndMillis"));
    }

    @Test
    void validSignedDocumentIsApplied() throws Exception {
        RemoteConfig c = newConfig();
        assertDefaults(c);
        byte[] doc = RemoteConfig.signDocument(payload(1, NOW + 60_000), "live-1", trusted.getPrivate());
        assertEquals(RemoteConfig.Status.APPLIED, c.load(doc, NOW));
        assertEquals(8, c.getInt("maxPlayers"));
        assertTrue(c.getBoolean("eventBanner"));
        assertEquals(0.5, c.getDouble("dropRate"));
        assertEquals("Sommerfest", c.getString("motd"));
        assertEquals(1_900_000_000_000L, c.getLong("seasonEndMillis"));
        assertFalse(c.snapshot().containsKey("unknownKey"), "nur Schlüssel mit eingebautem Standardwert");
    }

    @Test
    void tamperedDocumentIsDiscardedAndGameStartsWithDefaults() throws Exception {
        byte[] doc = RemoteConfig.signDocument(payload(1, NOW + 60_000), "live-1", trusted.getPrivate());
        JsonObject envelope = JsonParser.parseString(new String(doc, StandardCharsets.UTF_8)).getAsJsonObject();
        String original = new String(Base64.getDecoder().decode(envelope.get("payload").getAsString()),
                StandardCharsets.UTF_8);
        envelope.addProperty("payload", Base64.getEncoder().encodeToString(
                original.replace("\"maxPlayers\":8", "\"maxPlayers\":999").getBytes(StandardCharsets.UTF_8)));
        byte[] tampered = envelope.toString().getBytes(StandardCharsets.UTF_8);

        RemoteConfig c = newConfig();
        assertEquals(RemoteConfig.Status.SIGNATURE_INVALID, c.load(tampered, NOW));
        assertDefaults(c);

        // Auch nach zuvor gültiger Konfiguration fällt ein manipuliertes Dokument auf die Standardwerte zurück.
        RemoteConfig warm = newConfig();
        assertEquals(RemoteConfig.Status.APPLIED, warm.load(doc, NOW));
        assertEquals(RemoteConfig.Status.SIGNATURE_INVALID, warm.load(tampered, NOW));
        assertDefaults(warm);

        // Bit-Flip in der Signatur.
        JsonObject flipped = JsonParser.parseString(new String(doc, StandardCharsets.UTF_8)).getAsJsonObject();
        byte[] sig = Base64.getDecoder().decode(flipped.get("signature").getAsString());
        sig[5] ^= 0x01;
        flipped.addProperty("signature", Base64.getEncoder().encodeToString(sig));
        assertEquals(RemoteConfig.Status.SIGNATURE_INVALID,
                c.load(flipped.toString().getBytes(StandardCharsets.UTF_8), NOW));
        assertDefaults(c);
    }

    @Test
    void foreignKeyExpiryRollbackGarbageAndFetchErrorsFallBackToDefaults() throws Exception {
        RemoteConfig c = newConfig();
        byte[] foreign = RemoteConfig.signDocument(payload(1, NOW + 60_000), "live-1", attacker.getPrivate());
        assertEquals(RemoteConfig.Status.SIGNATURE_INVALID, c.load(foreign, NOW));
        byte[] unknownKey = RemoteConfig.signDocument(payload(1, NOW + 60_000), "other", trusted.getPrivate());
        assertEquals(RemoteConfig.Status.UNKNOWN_KEY, c.load(unknownKey, NOW));
        byte[] expired = RemoteConfig.signDocument(payload(1, NOW - 1), "live-1", trusted.getPrivate());
        assertEquals(RemoteConfig.Status.EXPIRED, c.load(expired, NOW));
        byte[] future = RemoteConfig.signDocument(payload(1, NOW + 60_000), "live-1", trusted.getPrivate());
        assertEquals(RemoteConfig.Status.NOT_YET_VALID, c.load(future, NOW - 10_000));
        assertEquals(RemoteConfig.Status.MALFORMED, c.load("{nicht json".getBytes(StandardCharsets.UTF_8), NOW));
        assertEquals(RemoteConfig.Status.MALFORMED, c.load(null, NOW));
        assertEquals(RemoteConfig.Status.FETCH_FAILED, c.loadFrom(() -> {
            throw new IOException("offline");
        }, NOW));
        assertDefaults(c);

        assertEquals(RemoteConfig.Status.APPLIED, c.load(RemoteConfig.signDocument(payload(5, NOW + 60_000),
                "live-1", trusted.getPrivate()), NOW));
        assertEquals(RemoteConfig.Status.ROLLBACK, c.load(RemoteConfig.signDocument(payload(4, NOW + 60_000),
                "live-1", trusted.getPrivate()), NOW));
        assertDefaults(c);
    }

    @Test
    void wrongValueTypesKeepDefaultsAndRawKeysAreSupported() throws Exception {
        RemoteConfig c = newConfig();
        String body = "{\"configVersion\":1,\"expiresAt\":" + (NOW + 1000)
                + ",\"values\":{\"maxPlayers\":\"acht\",\"eventBanner\":1,\"dropRate\":true,\"motd\":5}}";
        assertEquals(RemoteConfig.Status.APPLIED, c.load(RemoteConfig.signDocument(body, "live-1",
                trusted.getPrivate()), NOW));
        assertEquals(4, c.getInt("maxPlayers"));
        assertFalse(c.getBoolean("eventBanner"));
        assertEquals("Willkommen", c.getString("motd"));

        byte[] raw = rawPublicKey((EdECPublicKey) trusted.getPublic());
        RemoteConfig embedded = new RemoteConfig(Map.of("live-1", RemoteConfig.publicKeyFromRaw(raw)), defaults());
        assertEquals(RemoteConfig.Status.APPLIED, embedded.load(RemoteConfig.signDocument(payload(1, NOW + 1000),
                "live-1", trusted.getPrivate()), NOW));
        assertEquals(8, embedded.getInt("maxPlayers"));
    }

    private static byte[] rawPublicKey(EdECPublicKey key) {
        byte[] encoded = key.getEncoded();
        byte[] raw = new byte[32];
        System.arraycopy(encoded, encoded.length - 32, raw, 0, 32);
        return raw;
    }
}
