package de.swfdtf.tools;

import de.swfdtf.state.ZstdBlockCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(180)
class ZstdAssetDictionariesTest {

    /**
     * Zeilen echter Demo-Skripte (eingefrorene Kopie, damit Demo-Änderungen den Test nicht verschieben);
     * Trainings- und Prüfmenge stammen aus verschiedenen Kapiteldateien.
     */
    private static List<String> linePool(boolean heldOut) throws IOException {
        List<Path> scripts;
        try (Stream<Path> walk = Stream.concat(Files.walk(Path.of("src/test/resources/zstd-corpus/project")),
                Files.walk(Path.of("src/test/resources/zstd-corpus/akt2")))) {
            scripts = walk.filter(p -> p.toString().endsWith(".vjava")).sorted().toList();
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < scripts.size(); i++) {
            if (i % 2 == (heldOut ? 1 : 0)) {
                Files.readAllLines(scripts.get(i)).stream().filter(l -> !l.isBlank()).forEach(lines::add);
            }
        }
        return lines;
    }

    private static Map<String, byte[]> scripts(List<String> pool, int count, long seed) {
        Random random = new Random(seed);
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            StringBuilder text = new StringBuilder("label szene_" + i + ":\n");
            int lines = 10 + random.nextInt(14);
            for (int k = 0; k < lines; k++) {
                String line = pool.get(random.nextInt(pool.size())) + "\n";
                if ((text.toString() + line).getBytes(StandardCharsets.UTF_8).length >= 2048) {
                    break;
                }
                text.append(line);
            }
            files.put("scripts/szene_" + i + ".vjava", text.toString().getBytes(StandardCharsets.UTF_8));
        }
        return files;
    }

    /** Gesamtgröße mit dem echten {@code zstd}-Werkzeug (Standardstufe, ohne Wörterbuch) oder -1. */
    private static long referenceZstd(Path dir, Map<String, byte[]> files) throws IOException, InterruptedException {
        Path tool = Path.of("/opt/homebrew/bin/zstd");
        if (!Files.isExecutable(tool)) {
            tool = Path.of("/usr/bin/zstd");
        }
        if (!Files.isExecutable(tool)) {
            return -1;
        }
        Path in = Files.createDirectories(dir.resolve("in"));
        Path out = Files.createDirectories(dir.resolve("out"));
        List<String> command = new ArrayList<>(List.of(tool.toString(), "-q", "--no-check", "--output-dir-flat",
                out.toString()));
        int i = 0;
        for (byte[] data : files.values()) {
            command.add(Files.write(in.resolve(i++ + ".vjava"), data).toString());
        }
        Process process = new ProcessBuilder(command).inheritIO().start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue());
        long total = 0;
        try (Stream<Path> list = Files.list(out)) {
            for (Path file : list.toList()) {
                total += Files.size(file);
            }
        }
        return total;
    }

    @Test
    void dictionaryRaisesTheRatioOfThousandSmallScriptsByAtLeast35Percent(@TempDir Path dir) throws Exception {
        Map<String, byte[]> training = scripts(linePool(false), 1000, 1);
        Map<String, byte[]> heldOut = scripts(linePool(true), 1000, 2);
        assertEquals(1000, heldOut.size());
        assertTrue(heldOut.values().stream().allMatch(d -> d.length < 2048));
        byte[] dictionary = ZstdAssetDictionaries.train(training).get(ZstdAssetDictionaries.AssetClass.VJAVA);

        long raw = 0;
        long plain = 0;
        long withDictionary = 0;
        for (byte[] data : heldOut.values()) {
            raw += data.length;
            plain += ZstdBlockCodec.compress(data).length;
            byte[] packed = ZstdAssetDictionaries.compress(data, dictionary);
            assertArrayEquals(data, ZstdAssetDictionaries.decompress(packed, dictionary));
            withDictionary += packed.length;
        }
        long reference = referenceZstd(dir, heldOut);
        // Ohne echtes zstd-Werkzeug gäbe es keinen ehrlichen Vergleich „gegen Standard-Zstd“.
        org.junit.jupiter.api.Assumptions.assumeTrue(reference > 0, "zstd-Werkzeug fehlt");
        long baseline = reference;
        double gain = (double) baseline / withDictionary - 1.0;
        System.out.printf("#2828 raw=%d zstd(rein Java)=%d zstd(CLI)=%d mit-zdict=%d Ratio %.2f -> %.2f (+%.0f %%),"
                        + " inkl. Wörterbuch %.2f%n", raw, plain, reference, withDictionary, (double) raw / baseline,
                (double) raw / withDictionary, gain * 100, (double) raw / (withDictionary + dictionary.length));
        assertTrue(gain >= 0.35, "Gewinn " + gain);
    }

    @Test
    void realZstdDecodesTheHuffmanFrames(@TempDir Path dir) throws Exception {
        Path tool = Path.of("/opt/homebrew/bin/zstd");
        if (!Files.isExecutable(tool)) {
            tool = Path.of("/usr/bin/zstd");
        }
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isExecutable(tool), "zstd-Werkzeug fehlt");
        Map<String, byte[]> files = scripts(linePool(true), 60, 4);
        List<byte[]> samples = new ArrayList<>(files.values());
        // Große Probe mit vier Huffman-Strömen und eine ohne Wörterbuch-Treffer.
        StringBuilder large = new StringBuilder();
        samples.forEach(s -> large.append(new String(s, StandardCharsets.UTF_8)));
        samples.add(large.toString().getBytes(StandardCharsets.UTF_8));
        byte[] noise = new byte[4000];
        Random random = new Random(5);
        for (int i = 0; i < noise.length; i++) {
            noise[i] = (byte) ('a' + random.nextInt(random.nextInt(20) + 1));
        }
        samples.add(noise);
        byte[] dictionary = ZstdAssetDictionaries.train(files).get(ZstdAssetDictionaries.AssetClass.VJAVA);
        Path dict = Files.write(dir.resolve("vjava.zdict"), dictionary);
        List<String> command = new ArrayList<>(List.of(tool.toString(), "-q", "-d", "-D", dict.toString(),
                "--output-dir-flat", Files.createDirectories(dir.resolve("out")).toString()));
        for (int i = 0; i < samples.size(); i++) {
            byte[] packed = ZstdAssetDictionaries.compress(samples.get(i), dictionary);
            assertArrayEquals(samples.get(i), ZstdAssetDictionaries.decompress(packed, dictionary), "#" + i);
            command.add(Files.write(dir.resolve(i + ".zst"), packed).toString());
        }
        Process process = new ProcessBuilder(command).inheritIO().start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue());
        for (int i = 0; i < samples.size(); i++) {
            assertArrayEquals(samples.get(i), Files.readAllBytes(dir.resolve("out/" + i)), "zstd #" + i);
        }
    }

    @Test
    void packedArchiveContainsBothDictionariesAndReadsBack(@TempDir Path dir) throws IOException {
        Map<String, byte[]> files = scripts(linePool(false), 50, 3);
        for (int i = 0; i < 40; i++) {
            files.put("dialog/d" + i + ".json", ("{\"speaker\":\"erzaehler\",\"id\":" + i
                    + ",\"text\":\"Es war einmal.\"}").getBytes(StandardCharsets.UTF_8));
        }
        files.put("data/raw.bin", new byte[] {1, 2, 3});
        Path vpak = dir.resolve("dict.vpak");
        ZstdAssetDictionaries.pack(files, vpak);
        try (VpakV3Archive archive = VpakV3Archive.open(vpak)) {
            assertTrue(archive.exists("vjava.zdict"));
            assertTrue(archive.exists("json.zdict"));
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                assertArrayEquals(file.getValue(), archive.read(file.getKey()), file.getKey());
            }
        }
    }
}
