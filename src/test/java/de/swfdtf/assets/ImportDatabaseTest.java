package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der transaktionalen {@link ImportDatabase} auf dem absturzsicheren {@link DurableKvStore} ({@code #5622}).
 */
class ImportDatabaseTest {

    @TempDir
    Path tmp;

    private static ImportRecord record(AssetGuid guid, String path, int revision) {
        TreeMap<String, ContentHash> artifacts = new TreeMap<>();
        for (int i = 0; i < 3; i++) {
            artifacts.put("artifact-" + i + ".bin", ContentHash.of(bytes(path + "#" + i + "@" + revision)));
        }
        return new ImportRecord(guid, path, "test.importer", 1 + revision % 3,
                ContentHash.of(bytes("settings@" + revision)), ContentHash.of(bytes(path + "@" + revision)),
                artifacts);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static Map<AssetGuid, ImportRecord> snapshot(ImportDatabase db) {
        Map<AssetGuid, ImportRecord> out = new TreeMap<>();
        for (ImportRecord r : db.records()) {
            out.put(r.guid(), r);
        }
        return out;
    }

    private static Map<AssetGuid, ImportRecord> load(Path file) throws IOException {
        try (ImportDatabase db = ImportDatabase.openFile(file)) {
            return snapshot(db);
        }
    }

    @Test
    void storesRecordsUnderProjectPathAndSurvivesReopen() throws IOException {
        AssetGuid a = AssetGuid.newGuid();
        AssetGuid b = AssetGuid.newGuid();
        try (ImportDatabase db = ImportDatabase.open(tmp)) {
            db.begin().put(record(a, "bg/park.png", 0)).put(record(b, "bg/street.png", 0)).commit();
            assertEquals(2, db.size());
        }
        assertTrue(Files.isRegularFile(tmp.resolve(".kagayaki/import.db")));
        try (ImportDatabase db = ImportDatabase.open(tmp)) {
            assertEquals(record(a, "bg/park.png", 0), db.get(a).orElseThrow());
            assertTrue(db.get(a).orElseThrow().isUpToDate(1, ContentHash.of(bytes("settings@0")),
                    ContentHash.of(bytes("bg/park.png@0"))));
            assertFalse(db.get(a).orElseThrow().isUpToDate(2, ContentHash.of(bytes("settings@0")),
                    ContentHash.of(bytes("bg/park.png@0"))));
            db.begin().remove(a).commit();
            assertTrue(db.get(a).isEmpty());
            assertEquals(0L, db.discardedTailBytes());
        }
        assertEquals(1, load(tmp.resolve(ImportDatabase.RELATIVE_PATH)).size());
    }

    /**
     * Akzeptanz {@code #5622}: Ein Absturz mitten im Batch (an jeder Byte-Position des Batch-Datensatzes
     * abgerissene Datei, zerstörte Prüfsumme, Müll am Ende) hinterlässt keine inkonsistenten Einträge — nach dem
     * Wiederöffnen ist exakt der Zustand vor dem Batch sichtbar, nie eine Mischung.
     */
    @Test
    void survivesSimulatedCrashMidBatchWithoutInconsistentEntries() throws IOException {
        Path dbFile = tmp.resolve("work/import.db");
        List<AssetGuid> guids = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            guids.add(AssetGuid.newGuid());
        }
        try (ImportDatabase db = ImportDatabase.openFile(dbFile)) {
            ImportDatabase.Batch batch = db.begin();
            for (int i = 0; i < 10; i++) {
                batch.put(record(guids.get(i), "assets/a" + i + ".png", 0));
            }
            batch.commit();
        }
        byte[] afterFirst = Files.readAllBytes(dbFile);
        Map<AssetGuid, ImportRecord> stateBefore = load(dbFile);

        try (ImportDatabase db = ImportDatabase.openFile(dbFile)) {
            ImportDatabase.Batch batch = db.begin();
            for (int i = 0; i < 5; i++) {
                batch.put(record(guids.get(i), "assets/a" + i + ".png", 1));
            }
            batch.remove(guids.get(8)).remove(guids.get(9));
            for (int i = 10; i < 20; i++) {
                batch.put(record(guids.get(i), "assets/b" + i + ".png", 0));
            }
            batch.commit();
        }
        byte[] afterSecond = Files.readAllBytes(dbFile);
        Map<AssetGuid, ImportRecord> stateAfter = load(dbFile);
        assertEquals(18, stateAfter.size());
        assertNotEquals(stateBefore, stateAfter);

        Path crashed = tmp.resolve("crash/import.db");
        Files.createDirectories(crashed.getParent());
        int checked = 0;
        for (int len = afterFirst.length; len < afterSecond.length; len++) {
            Files.write(crashed, Arrays.copyOf(afterSecond, len));
            try (ImportDatabase db = ImportDatabase.openFile(crashed)) {
                assertEquals(stateBefore, snapshot(db), "Abriss bei Byte " + len);
                assertEquals(len - afterFirst.length, db.discardedTailBytes());
                // Nach der Wiederherstellung muss weiter geschrieben werden können.
                if (len == afterFirst.length + 7) {
                    db.begin().put(record(guids.get(19), "assets/late.png", 2)).commit();
                }
            }
            checked++;
        }
        assertTrue(checked > 1000, "Batch-Datensatz zu klein für aussagekräftigen Test: " + checked);
        Files.write(crashed, Arrays.copyOf(afterSecond, afterFirst.length + 7));
        assertEquals(stateBefore, load(crashed));

        byte[] flipped = afterSecond.clone();
        flipped[afterFirst.length + (afterSecond.length - afterFirst.length) / 2] ^= 0x10;
        Files.write(crashed, flipped);
        assertEquals(stateBefore, load(crashed), "CRC-Fehler im Batch muss den ganzen Batch verwerfen");

        byte[] garbage = Arrays.copyOf(afterSecond, afterSecond.length + 37);
        for (int i = afterSecond.length; i < garbage.length; i++) {
            garbage[i] = (byte) (i * 31);
        }
        Files.write(crashed, garbage);
        assertEquals(stateAfter, load(crashed));
    }

    @Test
    void failureBeforeCommitLeavesNothingVisible() throws IOException {
        AssetGuid a = AssetGuid.newGuid();
        try (ImportDatabase db = ImportDatabase.open(tmp)) {
            db.begin().put(record(a, "a.png", 0)).commit();
            ImportDatabase.Batch batch = db.begin();
            assertThrows(IllegalStateException.class, () -> fillThenCrash(batch, a));
            assertEquals(2, batch.size());
            batch.rollback();
            assertThrows(IllegalStateException.class, batch::commit);
            assertEquals(Map.of(a, record(a, "a.png", 0)), snapshot(db));
        }
        assertEquals(Map.of(a, record(a, "a.png", 0)), load(tmp.resolve(ImportDatabase.RELATIVE_PATH)));
    }

    private static void fillThenCrash(ImportDatabase.Batch batch, AssetGuid existing) {
        batch.put(record(existing, "a.png", 1));
        batch.put(record(AssetGuid.newGuid(), "b.png", 0));
        throw new IllegalStateException("Importer-Absturz mitten im Batch");
    }

    @Test
    void compactionIsAtomicAndShrinksLog() throws IOException {
        Path dbFile = tmp.resolve("import.db");
        AssetGuid a = AssetGuid.newGuid();
        Map<AssetGuid, ImportRecord> expected;
        try (DurableKvStore store = DurableKvStore.open(tmp.resolve("kv.db"))) {
            for (int i = 0; i < 200; i++) {
                store.begin().put("k" + (i % 5), bytes("value-" + i)).commit();
            }
            long before = store.logSizeBytes();
            store.compact();
            assertTrue(store.logSizeBytes() < before / 10, "Kompaktierung muss das Log schrumpfen");
            assertEquals("value-199", new String(store.get("k4").orElseThrow(), StandardCharsets.UTF_8));
        }
        try (ImportDatabase db = ImportDatabase.openFile(dbFile)) {
            db.begin().put(record(a, "a.png", 0)).commit();
            db.compact();
            expected = snapshot(db);
        }
        // Liegengebliebene temporäre Datei eines abgebrochenen Kompaktierens wird ignoriert und entfernt.
        Files.write(dbFile.resolveSibling("import.db.compact"), bytes("halb geschrieben"));
        assertEquals(expected, load(dbFile));
        assertFalse(Files.exists(dbFile.resolveSibling("import.db.compact")));
        try (DurableKvStore store = DurableKvStore.open(dbFile)) {
            assertEquals(List.of(a.toString()), store.keys());
        }
    }

    @Test
    void rejectsForeignFiles() throws IOException {
        Path file = tmp.resolve("foreign.db");
        Files.write(file, bytes("NOT A STORE FILE"));
        assertThrows(IOException.class, () -> DurableKvStore.open(file));
    }
}
