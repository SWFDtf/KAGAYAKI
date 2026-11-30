package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Deterministischer CycloneDX-1.5-SBOM-Generator mit Lizenzprüfung und Ed25519-Signatur ({@code #3224}).
 *
 * <p>Erfasst alle JVM-Bibliotheken und LWJGL-Natives eines Klassenpfads (Gradle-Cache-Layout
 * {@code files-2.1/<group>/<artifact>/<version>/<sha1>/<datei>.jar}) inklusive Classifier
 * (z. B. {@code natives-macos-arm64}) und SHA-256. Die Ausgabe ist bit-reproduzierbar: Komponenten sortiert nach
 * Package-URL, Zeitstempel aus {@code SOURCE_DATE_EPOCH} (bzw. explizit übergeben), Serien-UUID aus dem
 * Inhalts-Hash. Optional wird das Dokument per JSON-Signature-Format (JSF, {@code "signature"} mit
 * {@code algorithm = Ed25519}) über die kanonische Serialisierung ohne Signaturfeld signiert. Eine
 * {@link LicensePolicy} meldet Komponenten ohne bekannte oder mit nicht erlaubter Lizenz.</p>
 */
public final class CycloneDxSbomGenerator {

    /** Unterstützte CycloneDX-Spezifikationsversion. */
    public static final String SPEC_VERSION = "1.5";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Bekannte Lizenzen nach Maven-Gruppe (SPDX-IDs). */
    private static final Map<String, String> KNOWN_LICENSES = Map.of(
            "org.lwjgl", "BSD-3-Clause",
            "org.joml", "MIT",
            "com.google.code.gson", "Apache-2.0",
            "com.google.errorprone", "Apache-2.0",
            "de.swfdtf", "MIT");

    private CycloneDxSbomGenerator() {
    }

    /**
     * Eine Komponente der Stückliste.
     *
     * @param group      Maven-Gruppe
     * @param name       Artefaktname
     * @param version    Version
     * @param classifier Classifier (z. B. {@code natives-linux}) oder leer
     * @param sha256     SHA-256 der Datei (hex)
     * @param license    SPDX-Lizenz-ID oder {@code NOASSERTION}
     */
    public record Component(String group, String name, String version, String classifier, String sha256,
                            String license) {

        /**
         * Validiert die Pflichtfelder.
         *
         * @param group      Gruppe
         * @param name       Name
         * @param version    Version
         * @param classifier Classifier
         * @param sha256     Hash
         * @param license    Lizenz
         */
        public Component {
            Objects.requireNonNull(group, "group");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(version, "version");
            classifier = classifier == null ? "" : classifier;
            Objects.requireNonNull(sha256, "sha256");
            license = license == null ? "NOASSERTION" : license;
        }

        /**
         * Package-URL ({@code pkg:maven/...}) inklusive Classifier.
         *
         * @return purl
         */
        public String purl() {
            return "pkg:maven/" + group + "/" + name + "@" + version
                    + (classifier.isEmpty() ? "" : "?classifier=" + classifier);
        }

        /**
         * Ob es sich um native Bibliotheken handelt.
         *
         * @return {@code true} bei Classifier {@code natives-*}
         */
        public boolean nativeLibrary() {
            return classifier.startsWith("natives-");
        }
    }

    /**
     * Lizenz-Richtlinie: erlaubte SPDX-IDs.
     *
     * @param allowed erlaubte Lizenzen
     */
    public record LicensePolicy(Set<String> allowed) {

        /**
         * Kopiert die Menge.
         *
         * @param allowed erlaubte Lizenzen
         */
        public LicensePolicy {
            allowed = Set.copyOf(allowed);
        }

        /**
         * Standardrichtlinie für Engine-Builds (permissive Lizenzen).
         *
         * @return Richtlinie
         */
        public static LicensePolicy permissive() {
            return new LicensePolicy(Set.of("MIT", "Apache-2.0", "BSD-2-Clause", "BSD-3-Clause", "Zlib", "ISC"));
        }

        /**
         * Liefert alle Verstöße.
         *
         * @param components Komponenten
         * @return Beschreibungen (leer = erfüllt)
         */
        public List<String> violations(List<Component> components) {
            List<String> result = new ArrayList<>();
            for (Component c : components) {
                if (!allowed.contains(c.license())) {
                    result.add(c.purl() + ": Lizenz " + c.license() + " nicht erlaubt");
                }
            }
            return result;
        }
    }

    /**
     * Ermittelt eine Komponente aus einer JAR im Gradle-/Maven-Cache-Layout.
     *
     * @param jar JAR-Datei
     * @return Komponente
     * @throws IOException wenn die Datei nicht gelesen werden kann oder das Layout unbekannt ist
     */
    public static Component fromCacheJar(Path jar) throws IOException {
        Path versionDir = jar.getParent() == null ? null : jar.getParent().getParent();
        if (versionDir == null || versionDir.getParent() == null || versionDir.getParent().getParent() == null) {
            throw new IOException("Unbekanntes Cache-Layout: " + jar);
        }
        String version = versionDir.getFileName().toString();
        String artifact = versionDir.getParent().getFileName().toString();
        String group = versionDir.getParent().getParent().getFileName().toString();
        String file = jar.getFileName().toString();
        String prefix = artifact + "-" + version;
        if (!file.startsWith(prefix) || !file.endsWith(".jar")) {
            throw new IOException("Dateiname passt nicht zu " + prefix + ": " + file);
        }
        String rest = file.substring(prefix.length(), file.length() - 4);
        String classifier = rest.startsWith("-") ? rest.substring(1) : "";
        return new Component(group, artifact, version, classifier, sha256(jar), KNOWN_LICENSES.get(group));
    }

    /**
     * Erzeugt die (unsignierte) Stückliste.
     *
     * @param rootName    Name der Hauptkomponente
     * @param rootVersion Version der Hauptkomponente
     * @param components  Abhängigkeiten
     * @param timestamp   Build-Zeitstempel (deterministisch, z. B. aus {@code SOURCE_DATE_EPOCH})
     * @return CycloneDX-JSON
     */
    public static String generate(String rootName, String rootVersion, List<Component> components,
                                  Instant timestamp) {
        return GSON.toJson(document(rootName, rootVersion, components, timestamp)) + "\n";
    }

    /**
     * Erzeugt eine mit Ed25519 signierte Stückliste (JSF-Signatur im Feld {@code signature}).
     *
     * @param rootName    Name der Hauptkomponente
     * @param rootVersion Version
     * @param components  Abhängigkeiten
     * @param timestamp   Build-Zeitstempel
     * @param privateKey  privater Ed25519-Schlüssel
     * @param publicKey   zugehöriger öffentlicher Schlüssel (wird eingebettet)
     * @return signiertes CycloneDX-JSON
     * @throws GeneralSecurityException bei Kryptofehlern
     */
    public static String generateSigned(String rootName, String rootVersion, List<Component> components,
                                        Instant timestamp, PrivateKey privateKey, PublicKey publicKey)
            throws GeneralSecurityException {
        JsonObject doc = document(rootName, rootVersion, components, timestamp);
        Signature signer = Signature.getInstance("Ed25519");
        signer.initSign(privateKey);
        signer.update(GSON.toJson(doc).getBytes(StandardCharsets.UTF_8));
        JsonObject signature = new JsonObject();
        signature.addProperty("algorithm", "Ed25519");
        JsonObject jwk = new JsonObject();
        jwk.addProperty("kty", "OKP");
        jwk.addProperty("crv", "Ed25519");
        jwk.addProperty("x509", Base64.getEncoder().encodeToString(publicKey.getEncoded()));
        signature.add("publicKey", jwk);
        signature.addProperty("value", Base64.getUrlEncoder().withoutPadding().encodeToString(signer.sign()));
        doc.add("signature", signature);
        return GSON.toJson(doc) + "\n";
    }

    /**
     * Prüft die eingebettete Ed25519-Signatur einer Stückliste gegen einen erwarteten Schlüssel.
     *
     * @param bomJson   signiertes CycloneDX-JSON
     * @param publicKey erwarteter öffentlicher Schlüssel
     * @return {@code true}, wenn Signatur vorhanden und gültig
     * @throws GeneralSecurityException bei Kryptofehlern
     */
    public static boolean verifySignature(String bomJson, PublicKey publicKey) throws GeneralSecurityException {
        JsonObject doc = JsonParser.parseString(bomJson).getAsJsonObject();
        JsonElement signature = doc.remove("signature");
        if (signature == null || !signature.isJsonObject()) {
            return false;
        }
        String value = signature.getAsJsonObject().get("value").getAsString();
        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(publicKey);
        verifier.update(GSON.toJson(doc).getBytes(StandardCharsets.UTF_8));
        try {
            return verifier.verify(Base64.getUrlDecoder().decode(value));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Ermittelt den Build-Zeitstempel aus {@code SOURCE_DATE_EPOCH} (Sekunden) oder einem Fallback.
     *
     * @param sourceDateEpoch Wert der Umgebungsvariablen oder {@code null}
     * @param fallback        Fallback-Zeitpunkt
     * @return Zeitstempel (Sekundengenauigkeit)
     */
    public static Instant buildTimestamp(String sourceDateEpoch, Instant fallback) {
        if (sourceDateEpoch != null && !sourceDateEpoch.isBlank()) {
            return Instant.ofEpochSecond(Long.parseLong(sourceDateEpoch.trim()));
        }
        return Instant.ofEpochSecond(fallback.getEpochSecond());
    }

    /**
     * SHA-256 einer Datei.
     *
     * @param file Datei
     * @return Hash (hex, klein)
     * @throws IOException bei Lesefehlern
     */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest = newSha256();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Kommandozeile für {@code ./gradlew sbom}: {@code <bom.json> <name> <version> [--key <pkcs8> --pub <x509>]
     * <jar>...}. Zeitstempel aus {@code SOURCE_DATE_EPOCH} (sonst Epoche 0); mit Schlüsselpaar (DER-Dateien) wird
     * signiert. Exit-Code 2 bei Lizenzverstößen.
     *
     * @param args Argumente
     * @throws Exception bei Ein-/Ausgabe- oder Kryptofehlern
     */
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("Aufruf: <bom.json> <name> <version> [--key <pkcs8> --pub <x509>] <jar>...");
            System.exit(1);
            return;
        }
        Path output = Path.of(args[0]);
        Path keyFile = null;
        Path pubFile = null;
        List<Component> components = new ArrayList<>();
        for (int i = 3; i < args.length; i++) {
            if (args[i].equals("--key") && i + 1 < args.length) {
                keyFile = Path.of(args[++i]);
            } else if (args[i].equals("--pub") && i + 1 < args.length) {
                pubFile = Path.of(args[++i]);
            } else if (args[i].endsWith(".jar")) {
                components.add(fromCacheJar(Path.of(args[i])));
            }
        }
        Instant timestamp = buildTimestamp(System.getenv("SOURCE_DATE_EPOCH"), Instant.EPOCH);
        String json;
        if (keyFile != null && pubFile != null) {
            KeyFactory factory = KeyFactory.getInstance("Ed25519");
            PrivateKey key = factory.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyFile)));
            PublicKey pub = factory.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(pubFile)));
            json = generateSigned(args[1], args[2], components, timestamp, key, pub);
        } else {
            json = generate(args[1], args[2], components, timestamp);
        }
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(output, json, StandardCharsets.UTF_8);
        List<String> violations = LicensePolicy.permissive().violations(components);
        System.out.println("SBOM mit " + components.size() + " Komponenten geschrieben"
                + (keyFile != null && pubFile != null ? " (signiert)" : "") + ": " + output);
        violations.forEach(v -> System.out.println("LIZENZ: " + v));
        if (!violations.isEmpty()) {
            System.exit(2);
        }
    }

    private static JsonObject document(String rootName, String rootVersion, List<Component> components,
                                       Instant timestamp) {
        List<Component> sorted = new ArrayList<>(components);
        sorted.sort(Comparator.comparing(Component::purl));
        Set<String> seen = new TreeSet<>();
        JsonArray array = new JsonArray();
        StringBuilder identity = new StringBuilder(rootName).append('@').append(rootVersion);
        for (Component c : sorted) {
            if (!seen.add(c.purl())) {
                continue;
            }
            identity.append('|').append(c.purl()).append('#').append(c.sha256());
            JsonObject o = new JsonObject();
            o.addProperty("type", "library");
            o.addProperty("bom-ref", c.purl());
            o.addProperty("group", c.group());
            o.addProperty("name", c.name());
            o.addProperty("version", c.version());
            o.addProperty("purl", c.purl());
            JsonArray hashes = new JsonArray();
            JsonObject hash = new JsonObject();
            hash.addProperty("alg", "SHA-256");
            hash.addProperty("content", c.sha256());
            hashes.add(hash);
            o.add("hashes", hashes);
            JsonArray licenses = new JsonArray();
            JsonObject license = new JsonObject();
            JsonObject id = new JsonObject();
            if (c.license().equals("NOASSERTION")) {
                id.addProperty("name", "NOASSERTION");
            } else {
                id.addProperty("id", c.license());
            }
            license.add("license", id);
            licenses.add(license);
            o.add("licenses", licenses);
            if (c.nativeLibrary()) {
                JsonArray props = new JsonArray();
                JsonObject prop = new JsonObject();
                prop.addProperty("name", "kagayaki:native-platform");
                prop.addProperty("value", c.classifier().substring("natives-".length()));
                props.add(prop);
                o.add("properties", props);
            }
            array.add(o);
        }
        JsonObject doc = new JsonObject();
        doc.addProperty("bomFormat", "CycloneDX");
        doc.addProperty("specVersion", SPEC_VERSION);
        doc.addProperty("serialNumber", "urn:uuid:"
                + UUID.nameUUIDFromBytes(identity.toString().getBytes(StandardCharsets.UTF_8)));
        doc.addProperty("version", 1);
        JsonObject metadata = new JsonObject();
        metadata.addProperty("timestamp", DateTimeFormatter.ISO_INSTANT.format(
                Instant.ofEpochSecond(timestamp.getEpochSecond())));
        JsonObject tool = new JsonObject();
        tool.addProperty("type", "application");
        tool.addProperty("name", "kagayaki-sbom");
        tool.addProperty("version", rootVersion);
        JsonArray toolComponents = new JsonArray();
        toolComponents.add(tool);
        JsonObject tools = new JsonObject();
        tools.add("components", toolComponents);
        metadata.add("tools", tools);
        JsonObject root = new JsonObject();
        root.addProperty("type", "application");
        root.addProperty("bom-ref", "pkg:maven/de.swfdtf/" + rootName + "@" + rootVersion);
        root.addProperty("name", rootName);
        root.addProperty("version", rootVersion);
        metadata.add("component", root);
        doc.add("metadata", metadata);
        doc.add("components", array);
        return doc;
    }

    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
