package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Erzeugt In-Toto-Provenance im Format {@code https://slsa.dev/provenance/v1} als {@code build.slsa.json} und
 * signiert sie auf Wunsch als DSSE-Umschlag mit Ed25519 ({@code #2847}). Das zugehörige JSON-Schema liegt unter
 * {@link #SCHEMA_RESOURCE}.
 *
 * <p>Das Dokument allein belegt kein SLSA-Level 3: dafür muss ein isolierter Build-Dienst es erzeugen und mit
 * einem Schlüssel signieren, den der Build-Schritt nicht lesen kann.</p>
 */
public final class SlsaProvenanceGenerator {

    /** Dateiname der Provenance. */
    public static final String FILE_NAME = "build.slsa.json";
    /** Classpath-Ort des JSON-Schemas. */
    public static final String SCHEMA_RESOURCE = "/de/swfdtf/tools/slsa-provenance-v1.schema.json";
    /** Payload-Typ des DSSE-Umschlags. */
    public static final String PAYLOAD_TYPE = "application/vnd.in-toto+json";
    /** {@code buildType} der KAGAYAKI-Builds. */
    public static final String BUILD_TYPE = "https://github.com/SWFD/KAGAYAKI/buildtypes/gradle/v1";

    private static final Pattern COMMIT = Pattern.compile("[0-9a-f]{40}");

    /**
     * Angaben eines Builds.
     *
     * @param builderId          URI des Builders
     * @param sourceUri          Repository-URI
     * @param gitCommit          Commit-Hash (40 Hex-Zeichen)
     * @param externalParameters vom Aufrufer bestimmte Build-Parameter
     * @param internalParameters vom Builder bestimmte Parameter
     * @param outputs            erzeugte Artefakte
     * @param invocationId       Lauf-Kennung
     * @param startedOn          Build-Beginn
     * @param finishedOn         Build-Ende
     */
    public record Build(String builderId, String sourceUri, String gitCommit, Map<String, String> externalParameters,
                        Map<String, String> internalParameters, List<Path> outputs, String invocationId,
                        Instant startedOn, Instant finishedOn) {

        /** Prüft die Pflichtangaben. */
        public Build {
            URI.create(builderId);
            URI.create(sourceUri);
            if (!COMMIT.matcher(gitCommit).matches()) {
                throw new IllegalArgumentException("Kein Git-Commit-Hash: " + gitCommit);
            }
            if (outputs.isEmpty()) {
                throw new IllegalArgumentException("Keine Output-Artefakte");
            }
            externalParameters = new TreeMap<>(externalParameters);
            internalParameters = new TreeMap<>(internalParameters);
            outputs = List.copyOf(outputs);
            Objects.requireNonNull(invocationId, "invocationId");
            Objects.requireNonNull(startedOn, "startedOn");
            Objects.requireNonNull(finishedOn, "finishedOn");
        }
    }

    private SlsaProvenanceGenerator() {
    }

    /**
     * Schreibt {@code build.slsa.json} mit den SHA-256-Digests aller Outputs.
     *
     * @param build     Build-Angaben
     * @param outputDir Zielverzeichnis
     * @return geschriebene Datei
     * @throws IOException wenn ein Artefakt nicht lesbar ist oder nicht geschrieben werden kann
     */
    public static Path write(Build build, Path outputDir) throws IOException {
        JsonArray subjects = new JsonArray();
        for (Path output : build.outputs()) {
            JsonObject subject = new JsonObject();
            subject.addProperty("name", output.getFileName().toString());
            subject.add("digest", digest("sha256", VpakStreamPackager.sha256(output)));
            subjects.add(subject);
        }
        JsonObject source = new JsonObject();
        source.addProperty("uri", build.sourceUri());
        source.add("digest", digest("gitCommit", build.gitCommit()));
        JsonArray dependencies = new JsonArray();
        dependencies.add(source);

        JsonObject definition = new JsonObject();
        definition.addProperty("buildType", BUILD_TYPE);
        definition.add("externalParameters", object(build.externalParameters()));
        definition.add("internalParameters", object(build.internalParameters()));
        definition.add("resolvedDependencies", dependencies);

        JsonObject builder = new JsonObject();
        builder.addProperty("id", build.builderId());
        JsonObject metadata = new JsonObject();
        metadata.addProperty("invocationId", build.invocationId());
        metadata.addProperty("startedOn", build.startedOn().toString());
        metadata.addProperty("finishedOn", build.finishedOn().toString());
        JsonObject run = new JsonObject();
        run.add("builder", builder);
        run.add("metadata", metadata);

        JsonObject predicate = new JsonObject();
        predicate.add("buildDefinition", definition);
        predicate.add("runDetails", run);
        JsonObject statement = new JsonObject();
        statement.addProperty("_type", "https://in-toto.io/Statement/v1");
        statement.add("subject", subjects);
        statement.addProperty("predicateType", "https://slsa.dev/provenance/v1");
        statement.add("predicate", predicate);

        Files.createDirectories(outputDir);
        return Files.writeString(outputDir.resolve(FILE_NAME),
                new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(statement) + "\n",
                StandardCharsets.UTF_8);
    }

    /**
     * Verpackt eine Provenance-Datei als signierten DSSE-Umschlag neben der Datei ({@code *.dsse.json}).
     *
     * @param provenance Provenance-Datei
     * @param key        privater Ed25519-Schlüssel
     * @param keyId      Kennung des Schlüssels
     * @return geschriebener Umschlag
     * @throws IOException bei Lese-, Schreib- oder Signaturfehlern
     */
    public static Path sign(Path provenance, PrivateKey key, String keyId) throws IOException {
        byte[] payload = Files.readAllBytes(provenance);
        byte[] signature;
        try {
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(key);
            signer.update(preAuthEncoding(payload));
            signature = signer.sign();
        } catch (GeneralSecurityException ex) {
            throw new IOException("Signieren fehlgeschlagen", ex);
        }
        JsonObject entry = new JsonObject();
        entry.addProperty("keyid", keyId);
        entry.addProperty("sig", Base64.getEncoder().encodeToString(signature));
        JsonArray signatures = new JsonArray();
        signatures.add(entry);
        JsonObject envelope = new JsonObject();
        envelope.addProperty("payloadType", PAYLOAD_TYPE);
        envelope.addProperty("payload", Base64.getEncoder().encodeToString(payload));
        envelope.add("signatures", signatures);
        return Files.writeString(provenance.resolveSibling(provenance.getFileName() + ".dsse.json"),
                envelope + "\n", StandardCharsets.UTF_8);
    }

    static byte[] preAuthEncoding(byte[] payload) {
        byte[] head = ("DSSEv1 " + PAYLOAD_TYPE.length() + " " + PAYLOAD_TYPE + " " + payload.length + " ")
                .getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[head.length + payload.length];
        System.arraycopy(head, 0, out, 0, head.length);
        System.arraycopy(payload, 0, out, head.length, payload.length);
        return out;
    }

    private static JsonObject digest(String algorithm, String value) {
        JsonObject digest = new JsonObject();
        digest.addProperty(algorithm, value);
        return digest;
    }

    private static JsonObject object(Map<String, String> values) {
        JsonObject object = new JsonObject();
        values.forEach(object::addProperty);
        return object;
    }
}
