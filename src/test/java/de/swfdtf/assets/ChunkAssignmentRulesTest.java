package de.swfdtf.assets;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests für {@link ChunkAssignmentRules} ({@code #5690}). */
class ChunkAssignmentRulesTest {

    /** Akzeptanz: Japanische Voice-Dateien landen ausschließlich im Chunk {@code voice-ja}. */
    @Test
    void japaneseVoiceFilesLandExclusivelyInVoiceJaChunk() {
        ChunkAssignmentRules rules = ChunkAssignmentRules.parse("""
                # Chunk-Regeln
                default = core
                assets/ch01/** -> ch01
                assets/voice/de/** -> voice-de
                assets/voice/ja/** -> voice-ja
                """);

        Map<String, List<String>> chunks = rules.partition(List.of(
                "assets/ui/logo.png",
                "assets/ch01/bg_park.png",
                "assets/voice/de/ch01_0001_aya.ogg",
                "assets/voice/ja/ch01_0001_aya.ogg",
                "assets/voice/ja/ch01_0002_ken.ogg"
        ));

        assertEquals(List.of("assets/voice/ja/ch01_0001_aya.ogg", "assets/voice/ja/ch01_0002_ken.ogg"),
                chunks.get("voice-ja"));
        assertEquals(List.of("assets/voice/de/ch01_0001_aya.ogg"), chunks.get("voice-de"));
        assertEquals(List.of("assets/ch01/bg_park.png"), chunks.get("ch01"));
        assertEquals(List.of("assets/ui/logo.png"), chunks.get("core"));
        // Keine japanische Voice-Datei darf in einem anderen Chunk liegen.
        for (Map.Entry<String, List<String>> entry : chunks.entrySet()) {
            if (!"voice-ja".equals(entry.getKey())) {
                for (String path : entry.getValue()) {
                    assertEquals(false, path.contains("/voice/ja/"), "Falscher Chunk für " + path);
                }
            }
        }
    }
}
