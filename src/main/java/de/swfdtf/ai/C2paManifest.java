package de.swfdtf.ai;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Export und Prüfung von C2PA-Manifesten für KI-Assets ({@code #6025}).
 *
 * <p>Das Manifest folgt dem JSON-Manifest-Modell von C2PA 2.x: {@code claim_generator}, {@code title},
 * {@code format}, {@code instance_id} und die Assertions {@code c2pa.actions.v2} (Aktion {@code c2pa.created} bzw.
 * {@code c2pa.edited} mit {@code digitalSourceType}, {@code softwareAgent} und Zeitpunkt) sowie
 * {@code c2pa.hash.data} (SHA-256 der Asset-Bytes). Die Claim-Signatur ist Ed25519 über die kanonischen
 * UTF-8-Bytes des Manifests ohne {@code signature}-Block. Die binäre JUMBF-/COSE-Einbettung mit X.509-Kette
 * erfordert einen externen C2PA-Signierer und ist nicht Teil dieser Referenz.</p>
 */
public final class C2paManifest {

    /** Kennung des Claim-Generators. */
    public static final String CLAIM_GENERATOR = "KAGAYAKI-AiProvenance/1.0";

    /** Label der Aktions-Assertion. */
    public static final String ACTIONS_LABEL = "c2pa.actions.v2";

    /** Label der Hash-Assertion. */
    public static final String HASH_LABEL = "c2pa.hash.data";

    private static final Gson GSON = new Gson();

    /**
     * Prüfergebnis.
     *
     * @param valid {@code true}, wenn keine Probleme gefunden wurden
     * @param problems gefundene Probleme
     */
    public record Verification(boolean valid, List<String> problems) {

        /**
         * Kopiert die Problemliste.
         *
         * @param valid Gültigkeit
         * @param problems Probleme
         */
        public Verification {
            problems = List.copyOf(problems);
        }
    }

    private C2paManifest() {
    }

    /**
     * Erzeugt ein signiertes C2PA-Manifest.
     *
     * @param assetBytes Bytes des Assets
     * @param format MIME-Typ des Assets
     * @param title Titel (z. B. Dateiname)
     * @param provenance Herkunftsdaten
     * @param signer Ed25519-Schlüsselpaar
     * @param keyId Schlüsselkennung
     * @return Manifest als JSON
     * @throws GeneralSecurityException bei Signaturfehlern
     */
    public static String export(byte[] assetBytes, String format, String title, AiProvenance provenance,
                                KeyPair signer, String keyId) throws GeneralSecurityException {
        Objects.requireNonNull(provenance, "provenance");
        JsonObject manifest = new JsonObject();
        manifest.addProperty("claim_generator", CLAIM_GENERATOR);
        manifest.addProperty("title", title);
        manifest.addProperty("format", format);
        manifest.addProperty("instance_id", "xmp:iid:" + UUID.nameUUIDFromBytes(sha256(assetBytes)));

        JsonObject agent = new JsonObject();
        agent.addProperty("name", provenance.model());
        agent.addProperty("version", provenance.modelVersion());
        JsonObject params = new JsonObject();
        params.addProperty("provider", provenance.providerId());
        JsonObject action = new JsonObject();
        action.addProperty("action", provenance.editKind().c2paAction());
        action.addProperty("when", provenance.timestamp().toString());
        action.addProperty("digitalSourceType", provenance.editKind().digitalSourceType());
        action.add("softwareAgent", agent);
        action.add("parameters", params);
        JsonArray actions = new JsonArray();
        actions.add(action);
        JsonObject actionsData = new JsonObject();
        actionsData.add("actions", actions);

        JsonObject hashData = new JsonObject();
        hashData.addProperty("alg", "sha256");
        hashData.addProperty("hash", Base64.getEncoder().encodeToString(sha256(assetBytes)));
        hashData.add("exclusions", new JsonArray());

        JsonArray assertions = new JsonArray();
        assertions.add(assertion(ACTIONS_LABEL, actionsData));
        assertions.add(assertion(HASH_LABEL, hashData));
        manifest.add("assertions", assertions);

        Signature sig = Signature.getInstance("Ed25519");
        sig.initSign(signer.getPrivate());
        sig.update(GSON.toJson(manifest).getBytes(StandardCharsets.UTF_8));
        JsonObject signature = new JsonObject();
        signature.addProperty("alg", "Ed25519");
        signature.addProperty("kid", keyId);
        signature.addProperty("public_key", Base64.getEncoder().encodeToString(signer.getPublic().getEncoded()));
        signature.addProperty("value", Base64.getEncoder().encodeToString(sig.sign()));
        manifest.add("signature", signature);
        return GSON.toJson(manifest);
    }

    /**
     * Prüft ein Manifest gegen die Asset-Bytes und einen vertrauenswürdigen öffentlichen Schlüssel.
     *
     * @param manifestJson Manifest
     * @param assetBytes Bytes des Assets
     * @param trustedKey vertrauenswürdiger Ed25519-Schlüssel
     * @return Prüfergebnis
     */
    public static Verification verify(String manifestJson, byte[] assetBytes, PublicKey trustedKey) {
        List<String> problems = new ArrayList<>();
        JsonObject manifest;
        try {
            manifest = JsonParser.parseString(manifestJson).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            return new Verification(false, List.of("kein gültiges JSON-Manifest: " + e.getMessage()));
        }
        for (String field : List.of("claim_generator", "title", "format", "instance_id")) {
            if (!manifest.has(field)) {
                problems.add("Pflichtfeld fehlt: " + field);
            }
        }
        JsonObject actionsData = assertionData(manifest, ACTIONS_LABEL, problems);
        if (actionsData != null) {
            checkActions(actionsData, problems);
        }
        JsonObject hashData = assertionData(manifest, HASH_LABEL, problems);
        if (hashData != null) {
            String expected = Base64.getEncoder().encodeToString(sha256(assetBytes));
            if (!"sha256".equals(string(hashData, "alg")) || !expected.equals(string(hashData, "hash"))) {
                problems.add("Hash des Assets stimmt nicht mit c2pa.hash.data überein");
            }
        }
        checkSignature(manifest, trustedKey, problems);
        return new Verification(problems.isEmpty(), problems);
    }

    private static void checkActions(JsonObject actionsData, List<String> problems) {
        JsonElement list = actionsData.get("actions");
        if (list == null || !list.isJsonArray() || list.getAsJsonArray().isEmpty()) {
            problems.add("c2pa.actions.v2 ohne Aktionen");
            return;
        }
        for (JsonElement element : list.getAsJsonArray()) {
            if (!element.isJsonObject()) {
                problems.add("Aktion ist kein Objekt");
                continue;
            }
            JsonObject action = element.getAsJsonObject();
            String name = string(action, "action");
            if (!"c2pa.created".equals(name) && !"c2pa.edited".equals(name)) {
                problems.add("unbekannte Aktion: " + name);
            }
            if (string(action, "digitalSourceType") == null || string(action, "when") == null) {
                problems.add("Aktion ohne digitalSourceType/when");
            }
            JsonElement agent = action.get("softwareAgent");
            if (agent == null || !agent.isJsonObject() || string(agent.getAsJsonObject(), "name") == null
                    || string(agent.getAsJsonObject(), "version") == null) {
                problems.add("Aktion ohne softwareAgent (Modell/Version)");
            }
        }
    }

    private static void checkSignature(JsonObject manifest, PublicKey trustedKey, List<String> problems) {
        JsonElement sigElement = manifest.remove("signature");
        if (sigElement == null || !sigElement.isJsonObject()) {
            problems.add("Signatur fehlt");
            return;
        }
        JsonObject signature = sigElement.getAsJsonObject();
        String encodedKey = string(signature, "public_key");
        String value = string(signature, "value");
        if (!"Ed25519".equals(string(signature, "alg")) || encodedKey == null || value == null) {
            problems.add("Signaturblock unvollständig");
            return;
        }
        try {
            PublicKey embedded = KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(encodedKey)));
            if (!embedded.equals(trustedKey)) {
                problems.add("Signaturschlüssel ist nicht vertrauenswürdig");
            }
            Signature sig = Signature.getInstance("Ed25519");
            sig.initVerify(trustedKey);
            sig.update(GSON.toJson(manifest).getBytes(StandardCharsets.UTF_8));
            if (!sig.verify(Base64.getDecoder().decode(value))) {
                problems.add("Claim-Signatur ungültig");
            }
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            problems.add("Signatur nicht prüfbar: " + e.getMessage());
        }
    }

    private static JsonObject assertion(String label, JsonObject data) {
        JsonObject a = new JsonObject();
        a.addProperty("label", label);
        a.add("data", data);
        return a;
    }

    private static JsonObject assertionData(JsonObject manifest, String label, List<String> problems) {
        JsonElement assertions = manifest.get("assertions");
        if (assertions != null && assertions.isJsonArray()) {
            for (JsonElement element : assertions.getAsJsonArray()) {
                if (element.isJsonObject() && label.equals(string(element.getAsJsonObject(), "label"))
                        && element.getAsJsonObject().get("data") instanceof JsonObject data) {
                    return data;
                }
            }
        }
        problems.add("Assertion fehlt: " + label);
        return null;
    }

    private static String string(JsonObject object, String key) {
        JsonElement e = object.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
