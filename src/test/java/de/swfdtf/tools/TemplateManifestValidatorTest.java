package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für Template-Manifest v2 ({@code #3022}): fehlende Pflichtfelder ergeben {@code TMPL_SCHEMA_001},
 * alle offiziellen Vorlagen werden akzeptiert.
 */
class TemplateManifestValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "schema", "id", "name", "engineMinVersion", "genre", "modules", "inputMaps", "assetBudgets"
    })
    void rejectsEveryMissingRequiredFieldWithSchema001(String field) {
        JsonObject json = officialJson();
        json.remove(field);
        TemplateManifestValidator.Result result = TemplateManifestValidator.validate(json.toString());
        assertFalse(result.valid());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.code().equals("TMPL_SCHEMA_001")
                && d.field().equals(field)), result.diagnostics().toString());
        assertTrue(result.manifest().isEmpty());
    }

    @Test
    void rejectsMissingBudgetSubfieldAndMissingFileWithSchema001(@TempDir Path dir) {
        JsonObject json = officialJson();
        json.getAsJsonObject("assetBudgets").remove("audioBytes");
        TemplateManifestValidator.Result result = TemplateManifestValidator.validate(json.toString());
        assertTrue(result.has(TemplateManifestValidator.MISSING_FIELD), result.diagnostics().toString());
        assertEquals("assetBudgets.audioBytes", result.diagnostics().get(0).field());
        assertTrue(TemplateManifestValidator.validate(dir.resolve("template.vjava.json"))
                .has(TemplateManifestValidator.MISSING_FIELD));
    }

    @Test
    void reportsTypedDiagnosticsForOtherSchemaViolations() {
        JsonObject modules = officialJson();
        modules.getAsJsonArray("modules").add("quantum");
        assertTrue(TemplateManifestValidator.validate(modules.toString()).has("TMPL_SCHEMA_003"));

        JsonObject engine = officialJson();
        engine.addProperty("engineMinVersion", "99.0.0");
        assertTrue(TemplateManifestValidator.validate(engine.toString()).has("TMPL_SCHEMA_004"));

        JsonObject inputs = officialJson();
        inputs.getAsJsonObject("inputMaps").add("jump", new JsonArray());
        assertTrue(TemplateManifestValidator.validate(inputs.toString()).has("TMPL_SCHEMA_005"));

        JsonObject budget = officialJson();
        budget.getAsJsonObject("assetBudgets").addProperty("totalBytes", -1);
        assertTrue(TemplateManifestValidator.validate(budget.toString()).has("TMPL_SCHEMA_006"));

        JsonObject typed = officialJson();
        typed.addProperty("modules", "grid");
        assertTrue(TemplateManifestValidator.validate(typed.toString()).has("TMPL_SCHEMA_002"));

        assertTrue(TemplateManifestValidator.validate("[1,2]").has("TMPL_SCHEMA_007"));
        assertTrue(TemplateManifestValidator.validate("{broken").has("TMPL_SCHEMA_007"));
    }

    @ParameterizedTest
    @EnumSource(ProjectTemplateGenerator.TemplateType.class)
    void acceptsAllOfficialTemplatesIncludingGeneratedManifestFile(ProjectTemplateGenerator.TemplateType type,
                                                                    @TempDir Path dir) throws Exception {
        TemplateManifest expected = OfficialTemplateCatalog.manifestFor(type);
        TemplateManifestValidator.Result fromJson = TemplateManifestValidator.validate(expected.toJson());
        assertTrue(fromJson.valid(), fromJson.diagnostics().toString());
        assertEquals(expected, fromJson.manifest().orElseThrow());

        Path root = OfficialTemplateCatalog.materialize(type, dir.resolve(type.name().toLowerCase(Locale.ROOT)));
        Path file = root.resolve(TemplateManifest.FILE_NAME);
        assertTrue(Files.isRegularFile(file));
        TemplateManifestValidator.Result fromFile = TemplateManifestValidator.validate(file);
        assertTrue(fromFile.valid(), fromFile.diagnostics().toString());
        assertTrue(fromFile.manifest().orElseThrow().modules().contains("dialogue"));
    }

    @Test
    void knownModulesCoverGenreKernelModules() {
        assertTrue(TemplateManifestValidator.knownModules().containsAll(
                List.of("physics", "netcode", "grid", "cards", "dialogue")));
    }

    private static JsonObject officialJson() {
        return JsonParser.parseString(OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.FULL_DEMO).toJson()).getAsJsonObject();
    }
}
