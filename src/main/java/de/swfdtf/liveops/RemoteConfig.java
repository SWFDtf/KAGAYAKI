package de.swfdtf.liveops;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Ed25519-signierte Ferneinstellungen mit Rückfall auf eingebaute Standardwerte ({@code #5827}).
 *
 * <p>Dokumentformat (UTF-8-JSON):
 * <pre>
 * {"keyId":"live-1","payload":"&lt;Base64 der Nutzlast&gt;","signature":"&lt;Base64 Ed25519(payload-Bytes)&gt;"}
 * Nutzlast: {"configVersion":7,"notBefore":…,"expiresAt":…,"values":{"schluessel":wert,…}}
 * </pre>
 * Signiert werden die exakten Nutzlast-Bytes (keine JSON-Kanonisierung nötig). {@link #load(byte[], long)} prüft
 * Format, vertrauenswürdige Schlüssel-ID, Signatur, Gültigkeitszeitraum und Rollback-Schutz (Version nie kleiner als
 * die zuletzt akzeptierte). Bei jedem Fehler werden die Werte vollständig auf die eingebauten Standardwerte
 * zurückgesetzt; es wird nie eine Ausnahme geworfen. Ferne Werte werden nur für Schlüssel mit eingebautem
 * Standardwert und passendem Typ übernommen.
 */
public final class RemoteConfig {

    private static final byte[] X509_ED25519_PREFIX = {
        0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
    };

    /** Ergebnis des letzten Ladeversuchs. */
    public enum Status {
        /** Noch nichts geladen: Standardwerte. */
        DEFAULTS,
        /** Dokument geprüft und übernommen. */
        APPLIED,
        /** Dokument syntaktisch ungültig. */
        MALFORMED,
        /** Schlüssel-ID nicht vertrauenswürdig. */
        UNKNOWN_KEY,
        /** Signatur ungültig (manipuliertes Dokument). */
        SIGNATURE_INVALID,
        /** Gültigkeitszeitraum hat noch nicht begonnen. */
        NOT_YET_VALID,
        /** Gültigkeitszeitraum abgelaufen. */
        EXPIRED,
        /** Version älter als die zuletzt akzeptierte. */
        ROLLBACK,
        /** Abruf fehlgeschlagen. */
        FETCH_FAILED
    }

    /**
     * SPI: Quelle des Konfigurationsdokuments (z. B. HTTP, Datei, Cache).
     */
    @FunctionalInterface
    public interface Source {
        /**
         * Ruft das Dokument ab.
         *
         * @return Dokument-Bytes
         * @throws IOException bei Abruffehlern
         */
        byte[] fetch() throws IOException;
    }

    private final Map<String, PublicKey> trustedKeys;
    private final Map<String, Object> defaults;
    private volatile Map<String, Object> effective;
    private volatile Status status = Status.DEFAULTS;
    private long acceptedVersion = Long.MIN_VALUE;

    /**
     * Erzeugt die Konfiguration mit eingebauten Standardwerten.
     *
     * @param trustedKeys vertrauenswürdige Ed25519-Schlüssel nach Schlüssel-ID
     * @param defaults Standardwerte ({@code Integer}, {@code Long}, {@code Double}, {@code Boolean}, {@code String})
     * @throws IllegalArgumentException bei nicht unterstützten Standardwert-Typen
     */
    public RemoteConfig(Map<String, PublicKey> trustedKeys, Map<String, Object> defaults) {
        this.trustedKeys = Map.copyOf(trustedKeys);
        for (Map.Entry<String, Object> e : defaults.entrySet()) {
            Object v = e.getValue();
            if (!(v instanceof Integer || v instanceof Long || v instanceof Double || v instanceof Boolean
                    || v instanceof String)) {
                throw new IllegalArgumentException("nicht unterstützter Standardwert-Typ für " + e.getKey());
            }
        }
        this.defaults = Collections.unmodifiableMap(new LinkedHashMap<>(defaults));
        this.effective = this.defaults;
    }

    /**
     * Lädt ein Dokument aus einer Quelle; Abruffehler führen zu {@link Status#FETCH_FAILED} und Standardwerten.
     *
     * @param source Quelle
     * @param nowMillis aktuelle Zeit (Epoch-ms)
     * @return Status
     */
    public Status loadFrom(Source source, long nowMillis) {
        byte[] doc;
        try {
            doc = source.fetch();
        } catch (IOException | RuntimeException e) {
            return reject(Status.FETCH_FAILED);
        }
        return load(doc, nowMillis);
    }

    /**
     * Prüft und übernimmt ein Dokument.
     *
     * @param document Dokument-Bytes
     * @param nowMillis aktuelle Zeit (Epoch-ms)
     * @return Status; bei allem außer {@link Status#APPLIED} gelten die Standardwerte
     */
    public synchronized Status load(byte[] document, long nowMillis) {
        if (document == null) {
            return reject(Status.MALFORMED);
        }
        String keyId;
        byte[] payload;
        byte[] signature;
        try {
            JsonObject envelope = JsonParser.parseString(new String(document, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            keyId = envelope.get("keyId").getAsString();
            payload = Base64.getDecoder().decode(envelope.get("payload").getAsString());
            signature = Base64.getDecoder().decode(envelope.get("signature").getAsString());
        } catch (RuntimeException e) {
            return reject(Status.MALFORMED);
        }
        PublicKey key = trustedKeys.get(keyId);
        if (key == null) {
            return reject(Status.UNKNOWN_KEY);
        }
        if (!verify(key, payload, signature)) {
            return reject(Status.SIGNATURE_INVALID);
        }
        long version;
        long notBefore;
        long expiresAt;
        JsonObject values;
        try {
            JsonObject body = JsonParser.parseString(new String(payload, StandardCharsets.UTF_8)).getAsJsonObject();
            version = body.get("configVersion").getAsLong();
            notBefore = body.has("notBefore") ? body.get("notBefore").getAsLong() : Long.MIN_VALUE;
            expiresAt = body.get("expiresAt").getAsLong();
            values = body.getAsJsonObject("values");
            if (values == null) {
                return reject(Status.MALFORMED);
            }
        } catch (RuntimeException e) {
            return reject(Status.MALFORMED);
        }
        if (nowMillis < notBefore) {
            return reject(Status.NOT_YET_VALID);
        }
        if (nowMillis >= expiresAt) {
            return reject(Status.EXPIRED);
        }
        if (version < acceptedVersion) {
            return reject(Status.ROLLBACK);
        }
        Map<String, Object> merged = new LinkedHashMap<>(defaults);
        for (Map.Entry<String, Object> d : defaults.entrySet()) {
            JsonElement remote = values.get(d.getKey());
            if (remote != null && remote.isJsonPrimitive()) {
                Object converted = convert(remote.getAsJsonPrimitive(), d.getValue());
                if (converted != null) {
                    merged.put(d.getKey(), converted);
                }
            }
        }
        acceptedVersion = version;
        effective = Collections.unmodifiableMap(merged);
        status = Status.APPLIED;
        return status;
    }

    private Status reject(Status reason) {
        effective = defaults;
        status = reason;
        return reason;
    }

    private static boolean verify(PublicKey key, byte[] payload, byte[] signature) {
        try {
            Signature sig = Signature.getInstance("Ed25519");
            sig.initVerify(key);
            sig.update(payload);
            return sig.verify(signature);
        } catch (GeneralSecurityException | RuntimeException e) {
            return false;
        }
    }

    private static Object convert(JsonPrimitive p, Object def) {
        try {
            if (def instanceof Boolean) {
                return p.isBoolean() ? p.getAsBoolean() : null;
            }
            if (def instanceof String) {
                return p.isString() ? p.getAsString() : null;
            }
            if (!p.isNumber()) {
                return null;
            }
            if (def instanceof Integer) {
                double d = p.getAsDouble();
                return d == Math.rint(d) && d >= Integer.MIN_VALUE && d <= Integer.MAX_VALUE ? (Object) (int) d
                        : null;
            }
            if (def instanceof Long) {
                return p.getAsBigDecimal().longValueExact();
            }
            double d = p.getAsDouble();
            return Double.isFinite(d) ? (Object) d : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * Status des letzten Ladeversuchs.
     *
     * @return Status
     */
    public Status status() {
        return status;
    }

    /**
     * Prüft, ob aktuell ausschließlich Standardwerte gelten.
     *
     * @return {@code true}, wenn kein gültiges Dokument übernommen ist
     */
    public boolean usingDefaults() {
        return status != Status.APPLIED;
    }

    /**
     * Ganzzahliger Wert.
     *
     * @param key Schlüssel mit {@code Integer}-Standardwert
     * @return wirksamer Wert
     * @throws IllegalArgumentException bei unbekanntem Schlüssel oder falschem Typ
     */
    public int getInt(String key) {
        return (Integer) typed(key, Integer.class);
    }

    /**
     * Langer ganzzahliger Wert.
     *
     * @param key Schlüssel mit {@code Long}-Standardwert
     * @return wirksamer Wert
     * @throws IllegalArgumentException bei unbekanntem Schlüssel oder falschem Typ
     */
    public long getLong(String key) {
        return (Long) typed(key, Long.class);
    }

    /**
     * Gleitkommawert.
     *
     * @param key Schlüssel mit {@code Double}-Standardwert
     * @return wirksamer Wert
     * @throws IllegalArgumentException bei unbekanntem Schlüssel oder falschem Typ
     */
    public double getDouble(String key) {
        return (Double) typed(key, Double.class);
    }

    /**
     * Wahrheitswert.
     *
     * @param key Schlüssel mit {@code Boolean}-Standardwert
     * @return wirksamer Wert
     * @throws IllegalArgumentException bei unbekanntem Schlüssel oder falschem Typ
     */
    public boolean getBoolean(String key) {
        return (Boolean) typed(key, Boolean.class);
    }

    /**
     * Zeichenkette.
     *
     * @param key Schlüssel mit {@code String}-Standardwert
     * @return wirksamer Wert
     * @throws IllegalArgumentException bei unbekanntem Schlüssel oder falschem Typ
     */
    public String getString(String key) {
        return (String) typed(key, String.class);
    }

    /**
     * Schnappschuss aller wirksamen Werte.
     *
     * @return unveränderliche Abbildung
     */
    public Map<String, Object> snapshot() {
        return effective;
    }

    private Object typed(String key, Class<?> type) {
        Object v = effective.get(key);
        if (v == null || !type.isInstance(v)) {
            throw new IllegalArgumentException("kein " + type.getSimpleName() + "-Standardwert für '" + key + "'");
        }
        return v;
    }

    /**
     * Erzeugt ein signiertes Dokument (Werkzeug für Release-Pipeline und Tests).
     *
     * @param payloadJson Nutzlast-JSON
     * @param keyId Schlüssel-ID
     * @param privateKey privater Ed25519-Schlüssel
     * @return Dokument-Bytes
     * @throws GeneralSecurityException bei Signaturfehlern
     */
    public static byte[] signDocument(String payloadJson, String keyId, PrivateKey privateKey)
            throws GeneralSecurityException {
        Objects.requireNonNull(keyId, "keyId");
        byte[] payload = payloadJson.getBytes(StandardCharsets.UTF_8);
        Signature sig = Signature.getInstance("Ed25519");
        sig.initSign(privateKey);
        sig.update(payload);
        JsonObject envelope = new JsonObject();
        envelope.addProperty("keyId", keyId);
        envelope.addProperty("payload", Base64.getEncoder().encodeToString(payload));
        envelope.addProperty("signature", Base64.getEncoder().encodeToString(sig.sign()));
        return envelope.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Erzeugt einen öffentlichen Ed25519-Schlüssel aus den 32 Rohbytes (RFC 8032), z. B. für eingebettete Schlüssel.
     *
     * @param raw 32 Bytes
     * @return öffentlicher Schlüssel
     * @throws GeneralSecurityException bei ungültigem Schlüssel
     */
    public static PublicKey publicKeyFromRaw(byte[] raw) throws GeneralSecurityException {
        if (raw.length != 32) {
            throw new GeneralSecurityException("Ed25519-Schlüssel muss 32 Bytes lang sein");
        }
        byte[] der = new byte[X509_ED25519_PREFIX.length + 32];
        System.arraycopy(X509_ED25519_PREFIX, 0, der, 0, X509_ED25519_PREFIX.length);
        System.arraycopy(raw, 0, der, X509_ED25519_PREFIX.length, 32);
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(der));
    }
}
