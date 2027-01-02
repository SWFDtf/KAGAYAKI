package de.swfdtf.state;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortabilityBlocksTest {

    @Test
    void playStationPromptsBecomeDesktopGlyphs() {
        var mapper = new CrossSavePlatformIdMapper()
                .map("glyphs", Map.of("ps5", "ps-cross", "desktop", "xbox-a"))
                .map("ach.end", Map.of("steam", "ACH_END", "itch", "end-1"));
        var loaded = mapper.translate(Map.of("prompt", "ps-cross", "ach", List.of("ACH_END"), "gold", 3), "desktop");
        assertEquals("xbox-a", loaded.get("prompt"));
        assertEquals(3, loaded.get("gold"));
        assertEquals(List.of("end-1"), mapper.translate(Map.of("ach", List.of("ACH_END")), "itch").get("ach"));
    }

    @Test
    void shadowCopyNamesTheFrameOfTheLeak() {
        int[] hidden = {0};
        var detector = new ShadowSimulationDesyncDetector<Integer>(Map.of("x", 0), (state, input) -> {
            int leak = input == 7 ? hidden[0]++ : 0;
            state.put("x", (Integer) state.get("x") + input + leak);
        });
        for (int i = 1; i <= 6; i++) {
            assertEquals(OptionalLong.empty(), detector.tick(1));
        }
        assertEquals(OptionalLong.of(7), detector.tick(7));
    }

    @Test
    void physicsStateSurvivesBitExact() {
        Vector2f position = new Vector2f(0.1f, -1234.5678f);
        Vector3f velocity = new Vector3f(1f / 3, Float.MIN_VALUE, -0f);
        Quaternionf rotation = new Quaternionf().rotateXYZ(0.1f, 0.2f, 0.3f);
        Matrix4f matrix = new Matrix4f().rotate(rotation).translate(velocity);
        ByteBuffer buffer = ByteBuffer.allocateDirect(100);
        MinigamePhysicsSnapshotAdapter.write(buffer, position);
        MinigamePhysicsSnapshotAdapter.write(buffer, velocity);
        MinigamePhysicsSnapshotAdapter.write(buffer, rotation);
        MinigamePhysicsSnapshotAdapter.write(buffer, matrix);
        assertEquals(100, buffer.position());
        buffer.flip();
        Vector2f p = new Vector2f();
        Vector3f v = new Vector3f();
        Quaternionf q = new Quaternionf();
        Matrix4f m = new Matrix4f();
        MinigamePhysicsSnapshotAdapter.read(buffer, p);
        MinigamePhysicsSnapshotAdapter.read(buffer, v);
        MinigamePhysicsSnapshotAdapter.read(buffer, q);
        MinigamePhysicsSnapshotAdapter.read(buffer, m);
        assertEquals(position, p);
        assertEquals(velocity, v);
        assertEquals(rotation, q);
        assertEquals(matrix, m);
    }

    @Test
    void fiveHundredNewNodesNeedOneAnswer() {
        MerkleTimelineDag server = new MerkleTimelineDag();
        MerkleTimelineDag client = new MerkleTimelineDag();
        List<ContentHash> parent = List.of();
        List<ContentHash> known = new ArrayList<>();
        for (int i = 0; i < 1500; i++) {
            ContentHash id = server.commitState(Map.of("n", i), parent, TimelineNode.ChoiceEdge.none("s")).id();
            if (i < 1000) {
                client.commitState(Map.of("n", i), parent, TimelineNode.ChoiceEdge.none("s"));
                known.add(id);
            }
            parent = List.of(id);
        }
        var answer = CloudDeltaPackNegotiator.respond(server, CloudDeltaPackNegotiator.request(known));
        assertEquals(500, answer.size());
        for (TimelineNode node : answer) {
            client.commit(server.payload(node.payloadHash()).orElseThrow(), node.parents(), node.edge());
        }
        assertEquals(1500, client.nodeCount());
    }

    @Test
    void writeProtectedArchiveIsReadWithoutNewFiles(@TempDir Path dir) throws IOException {
        Path saves = Files.createDirectory(dir.resolve("dvd"));
        new SaveRepository.FileSaveRepository(saves).write("slot1", new byte[] {5});
        var writable = Files.getPosixFilePermissions(saves);
        Files.setPosixFilePermissions(saves, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            ReadOnlySaveMount mount = new ReadOnlySaveMount(saves);
            assertArrayEquals(new byte[] {5}, mount.read("slot1").orElseThrow());
            assertEquals(List.of("slot1"), mount.listSlotIds());
            assertThrows(IOException.class, () -> mount.write("slot1", new byte[0]));
            assertThrows(IOException.class, () -> mount.delete("slot1"));
            try (Stream<Path> files = Files.list(saves)) {
                assertEquals(1, files.count());
            }
        } finally {
            Files.setPosixFilePermissions(saves, writable);
        }
    }

    @Test
    void onlyPinnedVersionsWaitForReclamation() {
        SnapshotPinRegistry<String> registry = new SnapshotPinRegistry<>();
        List<String> freed = new ArrayList<>();
        long a = registry.publish("a", () -> freed.add("a"));
        long b = registry.publish("b", () -> freed.add("b"));
        try (var handle = registry.pin(a)) {
            registry.retire(a);
            registry.retire(b);
            assertEquals(List.of("b"), freed);
            assertEquals("a", handle.root());
            assertThrows(IllegalStateException.class, () -> registry.pin(a));
            handle.close();
        }
        assertEquals(List.of("b", "a"), freed);
        assertEquals(0, registry.liveVersions());
    }

    @Test
    void sameChallengeCodeStartsBitIdentical() {
        String code = CommunityChallengeSeedBox.code(42, Map.of("gold", 10, "hard", true));
        KStateV2Codec codec = new KStateV2Codec();
        assertArrayEquals(codec.encode(CommunityChallengeSeedBox.open(code)),
                codec.encode(CommunityChallengeSeedBox.open(code)));
        assertEquals(42L, CommunityChallengeSeedBox.open(code).get("seed"));
        assertNotEquals(code, CommunityChallengeSeedBox.code(43, Map.of("gold", 10, "hard", true)));
        char swapped = code.charAt(20) == 'A' ? 'B' : 'A';
        assertThrows(IllegalArgumentException.class,
                () -> CommunityChallengeSeedBox.open(code.substring(0, 20) + swapped + code.substring(21)));
    }

    @Test
    void referenceListsEveryTypeSorted() {
        String markdown = document("record Zed(@FieldId(2) String name, @FieldId(1) int hp) { }",
                "record Abc(@FieldId(1) boolean seen) { }");
        assertTrue(markdown.indexOf("## Abc") < markdown.indexOf("## Zed"));
        assertTrue(markdown.contains("| 1 | hp | `int` | 0 |\n| 2 | name | `java.lang.String` | null |"));
        assertTrue(markdown.contains("| 1 | seen | `boolean` | false |"));
        assertEquals(markdown, document("record Abc(@FieldId(1) boolean seen) { }",
                "record Zed(@FieldId(2) String name, @FieldId(1) int hp) { }"));
    }

    private static String document(String... records) {
        List<SimpleJavaFileObject> sources = new ArrayList<>();
        for (String record : records) {
            String name = record.substring(7, record.indexOf('('));
            sources.add(new SimpleJavaFileObject(URI.create("string:///" + name + ".java"),
                    SimpleJavaFileObject.Kind.SOURCE) {
                @Override
                public CharSequence getCharContent(boolean ignore) {
                    return "import de.swfdtf.state.FieldId;\n" + record;
                }
            });
        }
        List<TypeElement> types = new ArrayList<>();
        String[] result = new String[1];
        var task = ToolProvider.getSystemJavaCompiler().getTask(null, null, null,
                List.of("-proc:only", "-classpath", System.getProperty("java.class.path")), null, sources);
        task.setProcessors(List.of(new AbstractProcessor() {
            @Override
            public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
                round.getRootElements().forEach(element -> types.add((TypeElement) element));
                if (round.processingOver()) {
                    result[0] = SchemaDocMarkdownPublisher.render("1.0", types);
                }
                return false;
            }

            @Override
            public Set<String> getSupportedAnnotationTypes() {
                return Set.of("*");
            }

            @Override
            public SourceVersion getSupportedSourceVersion() {
                return SourceVersion.latest();
            }
        }));
        assertTrue(task.call());
        return result[0];
    }

    @Test
    void badgesSurviveCloudSyncAndCannotBeChanged() throws Exception {
        byte[] key = new byte[32];
        byte[] save = SealedSaveEnvelope.seal(0, key, SaveSlotBadges.encode(Set.of("star", "route:a")), new byte[9]);
        MerkleSyncClient.InMemoryCloud cloud = new MerkleSyncClient.InMemoryCloud();
        new MerkleSyncClient(cloud).upload("s", save);
        byte[] synced = cloud.download("s");
        SealedSaveEnvelope.open(synced, 0, key);
        assertEquals(Set.of("star", "route:a"), SaveSlotBadges.peek(synced));
        int at = new String(synced, java.nio.charset.StandardCharsets.ISO_8859_1).indexOf("star");
        synced[at] = 'x';
        assertThrows(SealedSaveEnvelope.OpenException.class, () -> SealedSaveEnvelope.open(synced, 0, key));
    }
}
