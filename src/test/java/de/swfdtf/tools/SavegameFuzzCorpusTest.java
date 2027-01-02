package de.swfdtf.tools;

import de.swfdtf.core.SaveCorruptionException;
import de.swfdtf.state.KStateV2Codec;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3263}: Alle korrupten Spielstände des Fuzzing-Corpus (Bit-Flips, abgeschnittene Streams,
 * extreme Zahlenwerte, zu tiefe Verschachtelung) werfen sauber {@link SaveCorruptionException} ohne Absturz
 * oder Endlosschleife; gültige Spielstände laden verlustfrei.
 */
class SavegameFuzzCorpusTest {

    @Test
    @Timeout(10)
    void everyCorruptSaveInCorpusThrowsSaveCorruptionException() {
        List<SavegameFuzzCorpus.Case> corpus = SavegameFuzzCorpus.buildCorpus(3263L);
        assertTrue(corpus.size() >= 100, "erwartet umfangreichen Corpus, gefunden: " + corpus.size());
        SavegameFuzzCorpus.Report report = SavegameFuzzCorpus.run(corpus);
        assertTrue(report.passed(), "Fehlgeschlagene Fuzz-Fälle: " + report.failures());
        assertEquals(corpus.size(), report.rejectedCleanly());
    }

    @Test
    void validKsavAndKStateV2LoadCleanly(@TempDir Path savesDir) throws IOException {
        SaveManager manager = new SaveManager(savesDir);
        SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(
                "slot_1", "Kapitel 1", Instant.parse("2026-01-01T12:00:00Z"),
                "start", "Hallo!", 42.5, "1.0.0", 0, 0, new byte[0]);
        SaveSlotData data = new SaveSlotData(meta, Map.of("gold", 77, "name", "Lena"), null, List.of());
        manager.saveSlot("slot_1", data);

        SaveSlotData loaded = SaveLoader.loadSlot(manager, "slot_1", null);
        assertEquals("slot_1", loaded.metadata().slotId());
        assertEquals(77, loaded.variables().get("gold"));
        assertEquals("Lena", loaded.variables().get("name"));

        byte[] binary = new KStateV2Codec().encode(Map.of("gold", 77, "hero", "Lena"));
        KStateV2Codec.Snapshot snapshot = SaveLoader.loadBinaryKStateV2(binary);
        assertEquals(77, snapshot.values().get("gold"));
        assertEquals("Lena", snapshot.values().get("hero"));

        assertThrows(SaveCorruptionException.class, () -> SaveLoader.loadSlot(manager, "../evil", null));
    }
}
