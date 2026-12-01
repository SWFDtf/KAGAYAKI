package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link MerkleSyncClient} ({@code #2238}).
 */
class MerkleSyncClientTest {

    private static final String[] WORDS = {"Schneewittchen", "Spiegel", "Zwerge", "Wald", "Apfel", "Königin",
        "Jäger", "Schloss", "Prinz", "Brunnen", "sagte", "leise", "und", "der", "die", "das", "nicht", "wieder"};

    private static TreeMap<String, Object> bigState() {
        SplittableRandom random = new SplittableRandom(2238);
        TreeMap<String, Object> state = new TreeMap<>();
        for (int i = 0; i < 20_000; i++) {
            StringBuilder line = new StringBuilder();
            while (line.length() < 80) {
                line.append(WORDS[random.nextInt(WORDS.length)]).append(' ');
            }
            state.put(String.format("history.%05d", i), line.toString());
        }
        for (int i = 0; i < 400; i++) {
            state.put("var.flag_" + i, random.nextInt(1000));
        }
        state.put("script.pc", 123_456);
        state.put("script.label", "kapitel_4_wald");
        state.put("persistent.read_lines", 20_000);
        return state;
    }

    /**
     * Akzeptanz {@code #2238}: Nach einer einzelnen Dialogzeile werden weniger als 8 KiB Nutzdaten statt des
     * 2-MB-Gesamtsaves hochgeladen; die Cloud rekonstruiert den neuen Save bit-genau.
     */
    @Test
    void singleDialogLineUploadsLessThanEightKibOfPayload() {
        KStateV2Codec codec = new KStateV2Codec();
        TreeMap<String, Object> state = bigState();
        byte[] before = codec.encode(state);
        assertTrue(before.length >= 2_000_000, "Gesamtsave muss ≥ 2 MB sein: " + before.length);

        MerkleSyncClient.InMemoryCloud cloud = new MerkleSyncClient.InMemoryCloud();
        MerkleSyncClient client = new MerkleSyncClient(cloud);
        MerkleSyncClient.UploadReport initial = client.upload("slot_1", before);
        assertEquals(before.length, initial.payloadBytes());
        assertTrue(initial.totalChunks() >= before.length / MerkleSyncClient.MAX_CHUNK);

        // Eine Dialogzeile: neuer Verlaufseintrag (Einfügung mitten im sortierten Save), Programmzähler,
        // Label-Zeile und Gelesen-Zähler ändern sich.
        state.put("history.20000", "Spiegel, Spiegel an der Wand, wer ist die Schönste im ganzen Land?");
        state.put("script.pc", 123_457);
        state.put("persistent.read_lines", 20_001);
        byte[] after = codec.encode(state);

        MerkleSyncClient.UploadReport delta = client.upload("slot_1", after);
        System.out.println("[#2238] Save " + after.length + " B, Chunks " + delta.totalChunks() + ", übertragen "
                + delta.uploadedChunks() + " (Delta " + delta.deltaChunks() + "), Nutzdaten " + delta.payloadBytes()
                + " B, Protokoll " + delta.protocolBytes() + " B");
        assertTrue(delta.payloadBytes() < 8 * 1024, "Nutzdaten " + delta.payloadBytes() + " B");
        assertTrue(delta.uploadedChunks() < delta.totalChunks());
        assertEquals(before.length + delta.payloadBytes(), cloud.receivedPayloadBytes());
        assertArrayEquals(after, cloud.download("slot_1"));
        assertEquals(state, codec.decode(cloud.download("slot_1")).values());

        MerkleSyncClient.UploadReport same = client.upload("slot_1", after);
        assertEquals(0, same.payloadBytes());
        assertEquals(0, same.uploadedChunks());
    }

    /** Chunk-Grenzen respektieren 16–64 KiB; Delta-Kodierung ist verlustfrei. */
    @Test
    void chunkBoundsAndDeltaRoundTrip() {
        byte[] data = new KStateV2Codec().encode(bigState());
        MerkleSyncClient.Manifest manifest = MerkleSyncClient.manifest("s", data);
        long sum = 0;
        for (int i = 0; i < manifest.chunks().size(); i++) {
            MerkleSyncClient.ChunkRef ref = manifest.chunks().get(i);
            assertEquals(sum, ref.offset());
            assertTrue(ref.length() <= MerkleSyncClient.MAX_CHUNK);
            if (i < manifest.chunks().size() - 1) {
                assertTrue(ref.length() >= MerkleSyncClient.MIN_CHUNK);
            }
            sum += ref.length();
        }
        assertEquals(data.length, sum);

        SplittableRandom random = new SplittableRandom(1);
        byte[] base = new byte[50_000];
        random.nextBytes(base);
        byte[] target = new byte[50_500];
        System.arraycopy(base, 0, target, 0, 20_000);
        for (int i = 20_000; i < 20_500; i++) {
            target[i] = (byte) random.nextInt();
        }
        System.arraycopy(base, 20_000, target, 20_500, 30_000);
        byte[] delta = MerkleSyncClient.encodeDelta(base, target);
        assertTrue(delta.length < 600, "Delta " + delta.length);
        assertArrayEquals(target, MerkleSyncClient.applyDelta(base, delta));
        assertArrayEquals(new byte[0], MerkleSyncClient.applyDelta(base, MerkleSyncClient.encodeDelta(base,
                new byte[0])));
        byte[] tiny = {1, 2, 3};
        assertArrayEquals(tiny, MerkleSyncClient.applyDelta(base, MerkleSyncClient.encodeDelta(base, tiny)));
    }
}
