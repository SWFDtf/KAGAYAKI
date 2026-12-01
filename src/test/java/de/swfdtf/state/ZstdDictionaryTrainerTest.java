package de.swfdtf.state;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #2231}: Kleine Save-Deltas (&lt;4 KiB) schrumpfen gegenüber Standard-GZIP um mindestens 45 %
 * im Benchmark. Zusätzlich: {@link ZstdBlockCodec} ist verlustfrei und mit dem Referenz-Werkzeug {@code zstd}
 * kompatibel.
 */
class ZstdDictionaryTrainerTest {

    private static final String[] CHARACTERS = {
        "snow_white", "queen", "huntsman", "prince", "mirror", "dwarf_doc", "dwarf_grumpy", "dwarf_happy",
        "dwarf_sleepy", "dwarf_bashful", "dwarf_sneezy", "dwarf_dopey"};
    private static final String[] ATTRIBUTES = {"trust", "affinity", "fear", "met", "gift_count", "last_chapter"};
    private static final String[] ENUMS = {
        "EXPRESSION_HAPPY", "EXPRESSION_SAD", "EXPRESSION_ANGRY", "EXPRESSION_NEUTRAL", "POSE_STANDING",
        "POSE_SITTING", "WEATHER_SNOW", "WEATHER_CLEAR", "TIME_NIGHT", "TIME_DAY"};
    private static final String[] PLACES = {
        "castle_garden", "forest_escape", "dwarf_cottage", "poisoned_apple", "glass_coffin", "wedding_feast",
        "mirror_hall"};

    private static List<String> labels() {
        List<String> labels = new ArrayList<>();
        for (int c = 1; c <= 7; c++) {
            for (String place : PLACES) {
                labels.add("chapter_0" + c + "_" + place);
            }
        }
        return labels;
    }

    private static List<String> keys() {
        List<String> keys = new ArrayList<>();
        for (String c : CHARACTERS) {
            for (String a : ATTRIBUTES) {
                keys.add("route." + c + "." + a);
            }
            keys.add("sprite." + c + ".expression");
        }
        for (int i = 0; i < 40; i++) {
            keys.add(String.format("flag.event_%03d_seen", i));
        }
        keys.add("scene.weather");
        keys.add("scene.time");
        return keys;
    }

    /** Ein Save-Delta wie es der Auto-Save zwischen zwei Checkpoints schreibt (JSON, zufällige Werte). */
    private static byte[] saveDelta(Random rnd, List<String> keys, List<String> labels) {
        StringBuilder sb = new StringBuilder("{\"type\":\"delta\",\"slot\":\"auto_").append(1 + rnd.nextInt(3))
                .append("\",\"label\":\"").append(labels.get(rnd.nextInt(labels.size())))
                .append("\",\"line\":").append(rnd.nextInt(5000))
                .append(",\"playtime\":").append(rnd.nextInt(100_000)).append(",\"set\":{");
        int changes = 1 + rnd.nextInt(rnd.nextInt(10) == 0 ? 60 : 8);
        for (int i = 0; i < changes; i++) {
            String key = keys.get(rnd.nextInt(keys.size()));
            sb.append(i > 0 ? "," : "").append('"').append(key).append("\":");
            if (key.startsWith("flag.")) {
                sb.append(rnd.nextBoolean());
            } else if (key.startsWith("sprite.") || key.startsWith("scene.")) {
                sb.append('"').append(ENUMS[rnd.nextInt(ENUMS.length)]).append('"');
            } else {
                sb.append(rnd.nextInt(200) - 50);
            }
        }
        sb.append("},\"unset\":[");
        int unset = rnd.nextInt(3);
        for (int i = 0; i < unset; i++) {
            sb.append(i > 0 ? "," : "").append("\"tmp.choice_").append(rnd.nextInt(100)).append('"');
        }
        return sb.append("]}").toString().getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] trainDictionary(List<String> keys, List<String> labels) {
        List<String> tokens = new ArrayList<>(keys);
        tokens.addAll(labels);
        tokens.addAll(Arrays.asList(ENUMS));
        ZstdDictionaryTrainer trainer = new ZstdDictionaryTrainer().addTokens(tokens);
        Random training = new Random(42);
        for (int i = 0; i < 400; i++) {
            trainer.addSample(saveDelta(training, keys, labels));
        }
        return trainer.train();
    }

    private static int gzipSize(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(data);
        }
        return out.size();
    }

    @Test
    void smallSaveDeltasShrinkAtLeast45PercentVersusGzip() throws IOException {
        List<String> keys = keys();
        List<String> labels = labels();
        byte[] dictionary = trainDictionary(keys, labels);
        assertTrue(dictionary.length <= ZstdDictionaryTrainer.DEFAULT_DICTIONARY_SIZE);
        Random heldOut = new Random(7);
        long gzipTotal = 0;
        long zstdTotal = 0;
        int largest = 0;
        for (int i = 0; i < 500; i++) {
            byte[] delta = saveDelta(heldOut, keys, labels);
            assertTrue(delta.length < 4096, "Delta < 4 KiB");
            largest = Math.max(largest, delta.length);
            byte[] frame = ZstdBlockCodec.compress(delta, dictionary);
            assertArrayEquals(delta, ZstdBlockCodec.decompress(frame, dictionary));
            gzipTotal += gzipSize(delta);
            zstdTotal += frame.length;
        }
        double reduction = 1.0 - (double) zstdTotal / gzipTotal;
        System.out.printf("#2231 GZIP %d B, Zstd+Wörterbuch %d B, Ersparnis %.1f %% (größtes Delta %d B)%n",
                gzipTotal, zstdTotal, reduction * 100, largest);
        assertTrue(reduction >= 0.45, "Ersparnis gegenüber GZIP: " + reduction);
    }

    @Test
    void codecRoundTripsVariousInputsAndRejectsGarbage() {
        Random rnd = new Random(1);
        byte[] random = new byte[300_000];
        rnd.nextBytes(random);
        byte[] text = "Spieglein, Spieglein an der Wand. ".repeat(10_000).getBytes(StandardCharsets.UTF_8);
        for (byte[] input : List.of(new byte[0], new byte[] {1}, new byte[200_000], random, text)) {
            assertArrayEquals(input, ZstdBlockCodec.decompress(ZstdBlockCodec.compress(input)));
        }
        assertTrue(ZstdBlockCodec.compress(text).length < text.length / 20);
        assertThrows(IllegalArgumentException.class, () -> ZstdBlockCodec.decompress(new byte[] {1, 2, 3, 4, 5, 6}));
    }

    @Test
    void framesDecodeWithReferenceZstdTool(@TempDir Path dir) throws Exception {
        Optional<Path> zstd = findZstd();
        Assumptions.assumeTrue(zstd.isPresent(), "zstd-CLI nicht installiert");
        List<String> keys = keys();
        List<String> labels = labels();
        byte[] dictionary = trainDictionary(keys, labels);
        Path dictFile = Files.write(dir.resolve("save.dict"), dictionary);
        Random rnd = new Random(99);
        for (int i = 0; i < 5; i++) {
            byte[] delta = saveDelta(rnd, keys, labels);
            Path in = Files.write(dir.resolve("d" + i + ".zst"), ZstdBlockCodec.compress(delta, dictionary));
            Path out = dir.resolve("d" + i + ".json");
            run(zstd.get().toString(), "-q", "-d", "-f", "-D", dictFile.toString(), in.toString(), "-o",
                    out.toString());
            assertArrayEquals(delta, Files.readAllBytes(out));
        }
        byte[] big = "KAGAYAKI ".repeat(40_000).getBytes(StandardCharsets.UTF_8);
        Path bigIn = Files.write(dir.resolve("big.zst"), ZstdBlockCodec.compress(big));
        Path bigOut = dir.resolve("big.bin");
        run(zstd.get().toString(), "-q", "-d", "-f", bigIn.toString(), "-o", bigOut.toString());
        assertArrayEquals(big, Files.readAllBytes(bigOut));
    }

    private static void run(String... command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        assertTrue(process.waitFor(30, TimeUnit.SECONDS));
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
    }

    private static Optional<Path> findZstd() {
        String path = System.getenv("PATH");
        List<String> dirs = new ArrayList<>(path == null ? List.of() : Arrays.asList(path.split(File.pathSeparator)));
        dirs.add("/opt/homebrew/bin");
        dirs.add("/usr/local/bin");
        for (String d : dirs) {
            Path candidate = Path.of(d, "zstd");
            if (Files.isExecutable(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }
}
