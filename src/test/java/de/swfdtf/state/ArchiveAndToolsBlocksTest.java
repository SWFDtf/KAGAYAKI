package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchiveAndToolsBlocksTest {

    private static final PrintStream SINK = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);

    @Test
    void exportedBranchImportsIntoAnEmptyProfile() throws IOException {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash root = dag.commitState(Map.of("n", 0), List.of(), TimelineNode.ChoiceEdge.none("prolog")).id();
        var choice = new TimelineNode.ChoiceEdge("m", 1, "go");
        ContentHash tip = dag.commitState(Map.of("n", 1), List.of(root), choice).id();
        dag.commitState(Map.of("n", 9), List.of(root), TimelineNode.ChoiceEdge.none("other"));
        byte[] file = TimelineSubtreeExporter.export(dag, tip, Map.of("thumb", new byte[] {7}));
        MerkleTimelineDag empty = new MerkleTimelineDag();
        var imported = TimelineSubtreeExporter.importInto(empty, file);
        assertEquals(tip, imported.tip());
        assertEquals(2, empty.nodeCount());
        assertEquals(dag.state(tip), empty.state(tip));
        assertArrayEquals(new byte[] {7}, imported.attachments().get("thumb"));
        file[10] ^= 1;
        assertThrows(IOException.class, () -> TimelineSubtreeExporter.importInto(new MerkleTimelineDag(), file));
    }

    @Test
    void twoHundredChaosScenariosNeverLeaveAMixedSave() {
        for (int scenario = 0; scenario < 200; scenario++) {
            Random random = new Random(scenario);
            MerkleSyncClient.InMemoryCloud cloud = new MerkleSyncClient.InMemoryCloud();
            CloudSyncChaosProxy proxy = new CloudSyncChaosProxy(cloud, random, 0.2);
            MerkleSyncClient client = new MerkleSyncClient(proxy);
            List<byte[]> versions = new ArrayList<>();
            byte[] save = new byte[100_000];
            random.nextBytes(save);
            for (int version = 0; version < 3; version++) {
                save = save.clone();
                save[random.nextInt(save.length)]++;
                versions.add(save);
                try {
                    client.upload("s", save);
                } catch (RuntimeException fault) {
                    // The next upload or the final retry repairs it.
                }
                if (cloud.root("s").isPresent()) {
                    byte[] remote = cloud.download("s");
                    assertTrue(versions.stream().anyMatch(v -> java.util.Arrays.equals(v, remote)),
                            "scenario " + scenario);
                }
            }
            new MerkleSyncClient(cloud).upload("s", save);
            assertArrayEquals(save, cloud.download("s"), "scenario " + scenario);
        }
    }

    @Test
    void pluginCodecIsFoundWithoutEnginePatch() {
        StateCodecRegistry registry = new StateCodecRegistry();
        var tags = StateCodecProvider.registerAll(registry, getClass().getClassLoader());
        assertEquals(HexGridCodecExample.Hex.class, tags.get("example:hex"));
        var codec = registry.codecFor(HexGridCodecExample.Hex.class);
        var hex = new HexGridCodecExample.Hex(2, -3);
        assertEquals(hex, codec.decode(codec.encode(hex)));
    }

    @Test
    void oneProfileCannotOpenAnothersSave(@TempDir Path dir) throws Exception {
        MultiTenantProfileKeyring keyring =
                new MultiTenantProfileKeyring(dir, new Argon2id.Params(1, 64, 1, 32));
        byte[] a = keyring.key("A", "pw");
        byte[] b = keyring.key("B", "pw");
        assertArrayEquals(a, keyring.key("A", "pw"));
        byte[] save = SealedSaveEnvelope.seal(0, b, new byte[0], new byte[] {1});
        assertThrows(SealedSaveEnvelope.OpenException.class, () -> SealedSaveEnvelope.open(save, 0, a));
        save[save.length - 1] ^= 1;
        assertThrows(SealedSaveEnvelope.OpenException.class, () -> SealedSaveEnvelope.open(save, 0, b));
        assertThrows(IllegalArgumentException.class, () -> keyring.key("../A", "pw"));
    }

    @Test
    void generatedStubCompilesAndMarksOnlyChangedTypes(@TempDir Path dir) throws IOException {
        Path before = Files.writeString(dir.resolve("old"),
                "record a.Hero\nfield hp int required\nfield name java.lang.String required\n");
        Path after = Files.writeString(dir.resolve("new"),
                "record a.Hero\nfield hp long required\nfield name java.lang.String required\nfield mp int optional\n");
        assertEquals(0, SchemaBackwardCompatGenerator.run(
                new String[] {before.toString(), after.toString(), "1", "2", dir.toString()}, SINK, SINK));
        Path source = dir.resolve("HeroV1ToV2.java");
        assertEquals(1, Files.readAllLines(source).stream().filter(line -> line.contains("TODO")).count());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-classpath", System.getProperty("java.class.path"), "-d", dir.toString(), source.toString()));
    }

    @Test
    void downgradeNamesEveryLostField() {
        var newer = SchemaEvolutionValidator.Snapshot.parse(
                "record r\nfield hp int required\nfield mana int optional\n");
        var older = SchemaEvolutionValidator.Snapshot.parse("record r\nfield hp int required\n");
        var result = CrossSaveDowngradeExport.export(Map.of("hp", 1, "mana", 2), newer, older);
        assertEquals(Map.of("hp", 1), result.state());
        assertEquals(1, result.warnings().size());
        assertTrue(result.warnings().get(0).contains("mana"));
        assertThrows(IllegalArgumentException.class, () -> CrossSaveDowngradeExport.export(Map.of(), newer, older));
    }

    @Test
    void largeBufferSpillsOnlyCiphertext(@TempDir Path dir) throws IOException {
        byte[] secret = "SECRET-SAVE-DATA".repeat(20_000).getBytes(StandardCharsets.US_ASCII);
        try (EncryptedTempSpillBuffer buffer = new EncryptedTempSpillBuffer(dir, 1024)) {
            buffer.write(secret, 0, 100_000);
            buffer.write(secret, 100_000, secret.length - 100_000);
            assertTrue(buffer.spilled());
            assertFalse(new String(buffer.fileBytes(), StandardCharsets.ISO_8859_1).contains("SECRET"));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            buffer.writeTo(out);
            assertArrayEquals(secret, out.toByteArray());
        }
        try (Stream<Path> left = Files.list(dir)) {
            assertEquals(0, left.count());
        }
    }

    @Test
    void tenThousandRandomSyncHistoriesConverge() {
        assertEquals(0, CloudSyncConflictSimulatorCli.run(new String[0], SINK));
    }

    @Test
    void desyncReportIsSelfContainedAndHighlightsTheFirstField() {
        String html = ReplayChecksumDiffReportHtml.render(new TreeMap<>(Map.of(1L, 5L, 2L, 6L)),
                Map.of(1L, 5L, 2L, 7L), Map.of("gold", 1), Map.of("gold", 2), List.of("<script>"));
        assertTrue(html.contains("First differing tick: 2"));
        assertTrue(html.contains("<tr class=\"first\"><td>gold</td>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertFalse(html.contains("http") || html.contains("src=") || html.contains("<script"));
    }

    @Test
    void archivedRunShrinksAndComesBack(@TempDir Path dir) throws IOException {
        Path run = Files.createDirectory(dir.resolve("run"));
        byte[] content = "{\"flag\":true,\"label\":\"chapter\"}\n".repeat(500).getBytes(StandardCharsets.UTF_8);
        Files.write(run.resolve("a.ksav"), content);
        Files.write(run.resolve("b.ksav"), content);
        Path archive = dir.resolve("run.varchive");
        SaveRunArchiver.archive(run, archive);
        assertTrue(Files.size(archive) <= content.length * 2L * 4 / 10);
        assertFalse(Files.exists(run.resolve("a.ksav")));
        SaveRunArchiver.restore(archive, run);
        assertArrayEquals(content, Files.readAllBytes(run.resolve("b.ksav")));
    }
}
