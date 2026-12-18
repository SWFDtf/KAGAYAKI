package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Belegt die SLSA-Provenance ({@code #2847}); das Schema prüft Pythons {@code jsonschema}, falls vorhanden. */
@Timeout(120)
class SlsaProvenanceGeneratorTest {

    private static final String VALIDATE = """
            import json, sys, warnings
            warnings.simplefilter("error")
            from jsonschema import Draft202012Validator as V
            def load(path):
                with open(path, encoding="utf-8") as handle:
                    return json.load(handle)
            schema = load(sys.argv[1])
            V.check_schema(schema)
            errors = [e.message for e in V(schema, format_checker=V.FORMAT_CHECKER).iter_errors(load(sys.argv[2]))]
            print("OK" if not errors else errors)
            """;

    private static Path provenance(Path dir) throws IOException {
        Path jar = Files.writeString(dir.resolve("game.jar"), "abc", StandardCharsets.UTF_8);
        return SlsaProvenanceGenerator.write(new SlsaProvenanceGenerator.Build("https://example.org/builder/v1",
                "git+https://example.org/repo", "0123456789012345678901234567890123456789",
                Map.of("task", "packageStandalone"), Map.of("java", "21"), List.of(jar), "run-1",
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-01T00:05:00Z")), dir.resolve("out"));
    }

    @Test
    void documentContainsBuilderCommitParametersAndDigests(@TempDir Path dir) throws IOException {
        Path file = provenance(dir);

        assertEquals("build.slsa.json", file.getFileName().toString());
        JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        assertEquals("https://slsa.dev/provenance/v1", root.get("predicateType").getAsString());
        JsonObject subject = root.getAsJsonArray("subject").get(0).getAsJsonObject();
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                subject.getAsJsonObject("digest").get("sha256").getAsString());
        JsonObject predicate = root.getAsJsonObject("predicate");
        assertEquals("https://example.org/builder/v1", predicate.getAsJsonObject("runDetails")
                .getAsJsonObject("builder").get("id").getAsString());
        JsonObject definition = predicate.getAsJsonObject("buildDefinition");
        assertEquals("packageStandalone", definition.getAsJsonObject("externalParameters").get("task")
                .getAsString());
        assertEquals("0123456789012345678901234567890123456789", definition
                .getAsJsonArray("resolvedDependencies").get(0).getAsJsonObject().getAsJsonObject("digest")
                .get("gitCommit").getAsString());
        assertThrows(IllegalArgumentException.class, () -> new SlsaProvenanceGenerator.Build("a:b", "a:b", "main",
                Map.of(), Map.of(), List.of(file), "1", Instant.EPOCH, Instant.EPOCH));
    }

    @Test
    void jsonSchemaValidatorAcceptsDocumentWithoutWarnings(@TempDir Path dir) throws IOException {
        Path python = Path.of("/usr/bin/env");
        assumeTrue(Files.isExecutable(python) && hasJsonschema(), "python3 mit jsonschema nötig");
        Path schema = dir.resolve("schema.json");
        try (InputStream in = SlsaProvenanceGenerator.class
                .getResourceAsStream(SlsaProvenanceGenerator.SCHEMA_RESOURCE)) {
            Files.copy(Objects.requireNonNull(in), schema);
        }
        Path script = Files.writeString(dir.resolve("validate.py"), VALIDATE);
        Path file = provenance(dir);

        assertEquals("OK", UniversalMacBundler.run(List.of(python.toString(), "python3", "-I", script.toString(),
                schema.toString(), file.toString())));
        // Gegenprobe: ein fehlendes Pflichtfeld wird abgelehnt.
        Path broken = Files.writeString(dir.resolve("broken.json"),
                Files.readString(file).replace("\"buildType\"", "\"buildtype\""));
        assertTrue(!"OK".equals(UniversalMacBundler.run(List.of(python.toString(), "python3", "-I",
                script.toString(), schema.toString(), broken.toString()))));
    }

    private static boolean hasJsonschema() {
        try {
            UniversalMacBundler.run(List.of("python3", "-I", "-c", "import jsonschema"));
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    @Test
    void dsseEnvelopeSignatureVerifies(@TempDir Path dir) throws IOException, GeneralSecurityException {
        Path file = provenance(dir);
        KeyPair keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();

        Path envelope = SlsaProvenanceGenerator.sign(file, keys.getPrivate(), "test");

        JsonObject root = JsonParser.parseString(Files.readString(envelope)).getAsJsonObject();
        byte[] payload = Base64.getDecoder().decode(root.get("payload").getAsString());
        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(keys.getPublic());
        verifier.update(SlsaProvenanceGenerator.preAuthEncoding(payload));
        assertTrue(verifier.verify(Base64.getDecoder().decode(root.getAsJsonArray("signatures").get(0)
                .getAsJsonObject().get("sig").getAsString())));
    }
}
