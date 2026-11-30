package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5826}: zyklische oder unerfüllbare Abhängigkeiten werden mit verständlicher Meldung statt
 * Absturz abgelehnt; gültige Mods erhalten eine topologische Ladereihenfolge.
 */
class ModResolverTest {

    private static ModManifest mod(String toml) throws ModManifestException {
        return ModManifest.parse("test/mod.toml", toml);
    }

    private static ModManifest mod(String id, String version, String deps) throws ModManifestException {
        return mod("id = \"" + id + "\"\nversion = \"" + version + "\"\n[dependencies]\n" + deps);
    }

    @Test
    void parsesManifestWithCommentsTablesAndRanges() throws Exception {
        ModManifest m = mod("""
                # Beispiel-Mod
                id = "better_ui"      # Kennung
                version = "1.2.3"
                name = "Better UI #1"

                [dependencies]
                core_pack = ">=1.0.0, <2.0.0"
                fonts = "^0.3.1"

                [conflicts]
                old_ui = "*"
                """);
        assertEquals("better_ui", m.id());
        assertEquals("1.2.3", m.version().toString());
        assertEquals("Better UI #1", m.name());
        assertTrue(m.dependencies().get("core_pack").matches(ModManifest.Version.parse("1.9.9")));
        assertFalse(m.dependencies().get("core_pack").matches(ModManifest.Version.parse("2.0.0")));
        assertTrue(m.dependencies().get("fonts").matches(ModManifest.Version.parse("0.3.9")));
        assertFalse(m.dependencies().get("fonts").matches(ModManifest.Version.parse("0.4.0")));
        assertTrue(m.conflicts().get("old_ui").matches(ModManifest.Version.parse("9.9.9")));
    }

    @Test
    void validGraphProducesTopologicalLoadOrder() throws Exception {
        ModManifest core = mod("core", "1.0.0", "");
        ModManifest ui = mod("ui", "2.1.0", "core = \">=1.0.0\"\n");
        ModManifest story = mod("story", "0.5.0", "core = \"*\"\nui = \"~2.1.0\"\n");
        ModManifest music = mod("music", "1.0.0", "core = \"=1.0.0\"\n");
        ModResolver.Resolution r = ModResolver.resolve(List.of(story, music, ui, core));
        assertTrue(r.ok(), r.problems().toString());
        List<String> order = r.loadOrder().stream().map(ModManifest::id).toList();
        assertEquals(List.of("core", "music", "ui", "story"), order);
    }

    @Test
    void cyclicDependenciesAreRejectedWithReadableMessage() throws Exception {
        ModManifest a = mod("a", "1.0.0", "b = \"*\"\n");
        ModManifest b = mod("b", "1.0.0", "c = \"*\"\n");
        ModManifest c = mod("c", "1.0.0", "a = \"*\"\n");
        ModManifest d = mod("d", "1.0.0", "a = \"*\"\n");
        ModResolver.Resolution r = assertDoesNotThrow(() -> ModResolver.resolve(List.of(a, b, c, d)));
        assertFalse(r.ok());
        assertTrue(r.loadOrder().isEmpty());
        assertTrue(r.problems().contains(
                "Zyklische Abhängigkeit: a → b → c → a. Mindestens eine dieser Abhängigkeiten muss entfernt werden."),
                r.problems().toString());
        assertTrue(r.problems().stream().anyMatch(p -> p.startsWith("Mod 'd' kann nicht geladen werden")));

        ModResolver.Resolution self = ModResolver.resolve(List.of(mod("x", "1.0.0", "x = \"*\"\n")));
        assertEquals(List.of("Zyklische Abhängigkeit: 'x' hängt von sich selbst ab."), self.problems());
    }

    @Test
    void unsatisfiableDependenciesAndConflictsAreRejectedWithReadableMessage() throws Exception {
        ModManifest core = mod("core", "1.4.0", "");
        ModManifest needsNew = mod("needs_new", "1.0.0", "core = \">=2.0.0\"\n");
        ModManifest needsMissing = mod("needs_missing", "1.0.0", "physics = \"^1.0.0\"\n");
        ModManifest hater = mod("id = \"hater\"\nversion = \"1.0.0\"\n[conflicts]\ncore = \"<1.5.0\"\n");
        ModResolver.Resolution r = ModResolver.resolve(List.of(core, needsNew, needsMissing, hater));
        assertFalse(r.ok());
        assertEquals(List.of(
                "Mod 'needs_missing' 1.0.0 benötigt 'physics' (^1.0.0), aber 'physics' ist nicht installiert.",
                "Mod 'needs_new' 1.0.0 benötigt 'core' (>=2.0.0), installiert ist aber Version 1.4.0.",
                "Mod 'hater' 1.0.0 ist unverträglich mit 'core' 1.4.0 (Konflikt '<1.5.0'); bitte einen der beiden"
                        + " entfernen."), r.problems());

        ModResolver.Resolution dup = ModResolver.resolve(List.of(core, mod("core", "1.5.0", "")));
        assertTrue(dup.problems().get(0).contains("doppelt installiert"));
    }

    @Test
    void directoryResolutionReportsSyntaxErrorsInsteadOfCrashing(@TempDir Path tmp) throws Exception {
        Files.createDirectories(tmp.resolve("good"));
        Files.writeString(tmp.resolve("good/mod.toml"), "id = \"good\"\nversion = \"1.0.0\"\n");
        Files.createDirectories(tmp.resolve("broken"));
        Files.writeString(tmp.resolve("broken/mod.toml"), "id = \"broken\"\nversion = 1.0\n");
        Files.createDirectories(tmp.resolve("noversion"));
        Files.writeString(tmp.resolve("noversion/mod.toml"), "id = \"nv\"\n");
        ModResolver.Resolution r = assertDoesNotThrow(() -> ModResolver.resolveDirectory(tmp));
        assertFalse(r.ok());
        assertEquals(2, r.problems().size(), r.problems().toString());
        assertTrue(r.problems().get(0).startsWith("broken/mod.toml:2: erwartet"), r.problems().get(0));
        assertEquals("noversion/mod.toml: Pflichtfeld 'version' fehlt", r.problems().get(1));

        Files.delete(tmp.resolve("broken/mod.toml"));
        Files.delete(tmp.resolve("noversion/mod.toml"));
        ModResolver.Resolution ok = ModResolver.resolveDirectory(tmp);
        assertTrue(ok.ok());
        assertEquals("good", ok.loadOrder().get(0).id());

        assertThrows(ModManifestException.class, () -> mod("id = \"Bad Id\"\nversion = \"1.0.0\"\n"));
        assertThrows(ModManifestException.class, () -> mod("id = \"a\"\nversion = \"1.0.0\"\n[deps]\n"));
        assertThrows(ModManifestException.class, () -> mod("a", "1.0.0", "b = \">=x\"\n"));
    }
}
