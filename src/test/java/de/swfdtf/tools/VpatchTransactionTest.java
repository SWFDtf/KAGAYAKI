package de.swfdtf.tools;

import de.swfdtf.StandaloneMain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(120)
class VpatchTransactionTest {

    private static final List<String> NAMES = List.of("a.vpak", "b.vpak", "c.vpak");

    /** Kind-Prozess: wendet die Patches an und bricht bei 50 % Fortschritt ohne jedes Aufräumen ab. */
    public static final class Crasher {
        public static void main(String[] args) throws IOException {
            Path dir = Path.of(args[0]);
            VpatchTransaction.apply(dir, patches(Path.of(args[1])), (done, total) -> {
                if (done * 2 >= total) {
                    Runtime.getRuntime().halt(done < total / 2 + 64 * 1024 ? 77 : 78);
                }
            });
        }
    }

    private static Map<String, Path> patches(Path patchDir) {
        Map<String, Path> patches = new LinkedHashMap<>();
        for (String name : NAMES) {
            patches.put(name, patchDir.resolve(name + ".vpatch"));
        }
        return patches;
    }

    private record Fixture(Path install, Path patchDir, Map<String, byte[]> oldData, Map<String, byte[]> newData) {
    }

    private static Fixture fixture(Path root) throws IOException {
        Path install = Files.createDirectories(root.resolve("install"));
        Path patchDir = Files.createDirectories(root.resolve("patches"));
        Map<String, byte[]> oldData = new LinkedHashMap<>();
        Map<String, byte[]> newData = new LinkedHashMap<>();
        Random random = new Random(2830);
        for (String name : NAMES) {
            byte[] before = new byte[600_000];
            random.nextBytes(before);
            byte[] after = before.clone();
            for (int i = 100_000; i < 500_000; i += 40_000) {
                byte[] noise = new byte[9_000];
                random.nextBytes(noise);
                System.arraycopy(noise, 0, after, i, noise.length);
            }
            Files.write(install.resolve(name), before);
            Path fresh = Files.write(root.resolve(name + ".new"), after);
            VpakDeltaPatcher.createPatch(install.resolve(name), fresh, patchDir.resolve(name + ".vpatch"),
                    FastCdcChunker.forArchives());
            oldData.put(name, before);
            newData.put(name, after);
        }
        return new Fixture(install, patchDir, oldData, newData);
    }

    private static List<String> files(Path dir) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    private static void assertContents(Path dir, Map<String, byte[]> expected) throws IOException {
        for (Map.Entry<String, byte[]> entry : expected.entrySet()) {
            assertArrayEquals(entry.getValue(), Files.readAllBytes(dir.resolve(entry.getKey())), entry.getKey());
        }
    }

    private static int crash(Fixture f) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java")
                .toString(), "-cp", System.getProperty("java.class.path"), Crasher.class.getName(),
                f.install().toString(), f.patchDir().toString()));
        Process process = new ProcessBuilder(command).inheritIO().start();
        try {
            assertTrue(process.waitFor(60, TimeUnit.SECONDS), "Kind-Prozess hängt");
            return process.exitValue();
        } finally {
            process.destroyForcibly();
        }
    }

    @Test
    void crashAtHalfOfThePatchIsRolledBackAtTheNextStart(@TempDir Path root) throws Exception {
        Fixture f = fixture(root);
        assertEquals(77, crash(f), "Abbruch bei 50 % Fortschritt");
        assertTrue(Files.exists(f.install().resolve(VpatchTransaction.JOURNAL)));
        assertArrayEquals(f.newData().get("a.vpak"), Files.readAllBytes(f.install().resolve("a.vpak")),
                "erste Datei war bereits ersetzt");

        // Nächster Start: nur der Startpfad des Spiels, kein direkter recover()-Aufruf.
        StandaloneMain.recoverInterruptedPatch(f.install());

        assertContents(f.install(), f.oldData());
        assertEquals(NAMES, files(f.install()), "keine Journal-, Backup- oder .part-Reste");
        VpatchTransaction.apply(f.install(), patches(f.patchDir()));
        assertContents(f.install(), f.newData());
        assertEquals(NAMES, files(f.install()));
    }

    @Test
    void failingPatchRollsBackImmediatelyAndTraversalIsRejected(@TempDir Path root) throws Exception {
        Fixture f = fixture(root);
        Files.write(f.patchDir().resolve("c.vpak.vpatch"), Files.readAllBytes(f.patchDir().resolve("a.vpak.vpatch")));
        assertThrows(IOException.class, () -> VpatchTransaction.apply(f.install(), patches(f.patchDir())));
        assertContents(f.install(), f.oldData());
        assertEquals(NAMES, files(f.install()));

        Files.writeString(f.install().resolve(VpatchTransaction.JOURNAL), "VPJ1\nF ../escape\n");
        assertThrows(IOException.class, () -> VpatchTransaction.recover(f.install()));
    }

    @Test
    void committedJournalKeepsTheNewStateAndNoJournalIsANoOp(@TempDir Path root) throws Exception {
        Fixture f = fixture(root);
        assertFalse(VpatchTransaction.recover(f.install()));
        Files.write(f.install().resolve("a.vpak" + VpatchTransaction.BACKUP_SUFFIX), new byte[] {1});
        Files.writeString(f.install().resolve(VpatchTransaction.JOURNAL), "VPJ1\nF a.vpak\nCOMMIT\n");
        assertFalse(VpatchTransaction.recover(f.install()));
        assertContents(f.install(), f.oldData());
        assertEquals(NAMES, files(f.install()));
    }
}
