package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link ModLockFile} (#2842): eingefrorene Hashes, topologische Ladereihenfolge und Verweigerung bei
 * manipulierter Mod-JAR vor jeder Initialisierung.
 */
class ModLockFileTest {

    @TempDir
    Path dir;

    private Map<String, Path> writeMods() throws Exception {
        Path base = dir.resolve("base.jar");
        Path ui = dir.resolve("ui.jar");
        Path gfx = dir.resolve("gfx.jar");
        Files.writeString(base, "base-content");
        Files.writeString(ui, "ui-content");
        Files.writeString(gfx, "gfx-content");
        return Map.of("base", base, "ui", ui, "gfx", gfx);
    }

    private static Map<String, String> versions() {
        return Map.of("base", "1.0.0", "ui", "2.1.0", "gfx", "0.3.1");
    }

    private static Map<String, List<String>> dependencies() {
        return Map.of("ui", List.of("base"), "gfx", List.of("base", "ui"));
    }

    @Test
    void lockFreezesHashesAndLoadOrderAndRoundTripsJson() throws Exception {
        Map<String, Path> jars = writeMods();
        List<ModLockFile.Entry> lock = ModLockFile.lock(versions(), dependencies(), jars);
        assertEquals(List.of("base", "ui", "gfx"), lock.stream().map(ModLockFile.Entry::id).toList());
        assertEquals(List.of(0, 1, 2), lock.stream().map(ModLockFile.Entry::loadOrder).toList());
        assertEquals(CycloneDxSbomGenerator.sha256(jars.get("ui")), lock.get(1).sha256());

        String json = ModLockFile.toJson(lock);
        assertEquals(lock, ModLockFile.fromJson(json));
    }

    @Test
    void tamperedModJarIsRefusedBeforeAnyInitialization() throws Exception {
        Map<String, Path> jars = writeMods();
        List<ModLockFile.Entry> lock = ModLockFile.lock(versions(), dependencies(), jars);
        Files.writeString(jars.get("ui"), "ui-MANIPULIERT");

        List<String> initialized = new ArrayList<>();
        ModLockFile.HashMismatchException error = assertThrows(ModLockFile.HashMismatchException.class,
                () -> ModLockFile.loadVerified(lock, jars, entry -> initialized.add(entry.id())));
        assertTrue(error.getMessage().contains("ui"), "Fehlermeldung nennt die Mod");
        assertTrue(initialized.isEmpty(), "keine Mod darf vor der Prüfung initialisiert werden");
    }

    @Test
    void unknownModJarIsRefused() throws Exception {
        Map<String, Path> jars = writeMods();
        List<ModLockFile.Entry> lock = ModLockFile.lock(versions(), dependencies(), jars);
        Path extra = dir.resolve("extra.jar");
        Files.writeString(extra, "extra");
        Map<String, Path> withExtra = new java.util.HashMap<>(jars);
        withExtra.put("evil", extra);
        assertThrows(ModLockFile.HashMismatchException.class, () -> ModLockFile.verify(lock, withExtra));
    }

    @Test
    void cleanPackLoadsInLockOrder() throws Exception {
        Map<String, Path> jars = writeMods();
        List<ModLockFile.Entry> lock = ModLockFile.lock(versions(), dependencies(), jars);
        List<String> initialized = new ArrayList<>();
        ModLockFile.loadVerified(lock, jars, entry -> initialized.add(entry.id()));
        assertEquals(List.of("base", "ui", "gfx"), initialized);
    }

    @Test
    void invalidIdentifiersAndCyclesAreRejected() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new ModLockFile.Entry("../evil", "1.0.0", "0".repeat(64), 0));
        Map<String, Path> jars = writeMods();
        assertThrows(IllegalArgumentException.class, () -> ModLockFile.lock(
                Map.of("base", "1.0.0", "ui", "1.0.0"),
                Map.of("base", List.of("ui"), "ui", List.of("base")),
                Map.of("base", jars.get("base"), "ui", jars.get("ui"))));
    }
}
