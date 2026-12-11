package de.swfdtf.graphics;

import com.sun.management.ThreadMXBean;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@code #5633}/{@code #5634}: glTF-Import. Die Fixtures bilden die Merkmale der Khronos-Basisbeispiele nach; die
 * Originaldateien liegen nicht im Repo (siehe {@link #localKhronosSamplesImportWhenProvided()}).
 */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class GltfImporterTest {

    private static final float[] TRIANGLE = {0, 0, 0, 1, 0, 0, 0, 1, 0};

    @TempDir
    Path dir;

    private static ByteBuffer bytes(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static ByteBuffer floats(float... values) {
        ByteBuffer b = bytes(values.length * 4);
        for (float v : values) {
            b.putFloat(v);
        }
        return b.flip();
    }

    private static ByteBuffer shorts(int... values) {
        ByteBuffer b = bytes((values.length * 2 + 3) & ~3);
        for (int v : values) {
            b.putShort((short) v);
        }
        return b.position(0).limit(b.capacity());
    }

    private static ByteBuffer concat(ByteBuffer... parts) {
        int size = 0;
        for (ByteBuffer p : parts) {
            size += p.remaining();
        }
        ByteBuffer out = bytes(size);
        for (ByteBuffer p : parts) {
            out.put(p.duplicate());
        }
        return out.flip();
    }

    private static String dataUri(ByteBuffer data) {
        byte[] raw = new byte[data.remaining()];
        data.duplicate().get(raw);
        return "data:application/octet-stream;base64," + Base64.getEncoder().encodeToString(raw);
    }

    private static String view(int offset, int length) {
        return "{\"buffer\":0,\"byteOffset\":" + offset + ",\"byteLength\":" + length + "}";
    }

    private static String accessor(int view, int componentType, int count, String type) {
        return "{\"bufferView\":" + view + ",\"componentType\":" + componentType + ",\"count\":" + count
                + ",\"type\":\"" + type + "\"}";
    }

    private GltfModel gltf(String body, ByteBuffer buffer) throws IOException {
        String json = "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":" + buffer.remaining()
                + ",\"uri\":\"" + dataUri(buffer) + "\"}]," + body + "}";
        Path file = Files.writeString(Files.createTempFile(dir, "m", ".gltf"), json);
        return GltfImporter.load(file);
    }

    private Path glb(String json, ByteBuffer bin) throws IOException {
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int jsonLength = (text.length + 3) & ~3;
        int binLength = (bin.remaining() + 3) & ~3;
        ByteBuffer out = bytes(12 + 8 + jsonLength + 8 + binLength);
        out.putInt(0x46546C67).putInt(2).putInt(out.capacity()).putInt(jsonLength).putInt(0x4E4F534A).put(text);
        while (out.position() < 20 + jsonLength) {
            out.put((byte) ' ');
        }
        out.putInt(binLength).putInt(0x004E4942).put(bin.duplicate());
        return Files.write(Files.createTempFile(dir, "m", ".glb"), out.array());
    }

    @Test
    void triangleWithAndWithoutIndicesAndStripOrder() throws IOException {
        ByteBuffer buffer = concat(shorts(0, 1, 2), floats(TRIANGLE), floats(1, 1, 0));
        GltfModel m = gltf("\"bufferViews\":[" + view(0, 6) + "," + view(8, 48) + "],\"accessors\":["
                + accessor(0, 5123, 3, "SCALAR") + "," + accessor(1, 5126, 3, "VEC3") + ","
                + accessor(1, 5126, 4, "VEC3") + "],\"meshes\":["
                + "{\"primitives\":[{\"attributes\":{\"POSITION\":1},\"indices\":0}]},"
                + "{\"primitives\":[{\"attributes\":{\"POSITION\":1}}]},"
                + "{\"primitives\":[{\"attributes\":{\"POSITION\":2},\"mode\":5}]},"
                + "{\"primitives\":[{\"attributes\":{\"POSITION\":2},\"mode\":6}]}]", buffer);
        for (int mesh = 0; mesh < 2; mesh++) {
            Mesh3D mesh3d = m.toMesh3D(mesh, null);
            assertArrayEquals(TRIANGLE, mesh3d.getPositions());
            assertArrayEquals(new int[] {0, 1, 2}, mesh3d.getIndices());
        }
        assertArrayEquals(new int[] {0, 1, 2, 1, 3, 2}, m.toMesh3D(2, null).getIndices());
        assertArrayEquals(new int[] {0, 1, 2, 0, 2, 3}, m.toMesh3D(3, null).getIndices());
    }

    @Test
    void interleavedGlbAndExternalBufferWithSpacesInName() throws IOException {
        ByteBuffer interleaved = floats(0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 1, 0, 1, 0, 0, 0, 1);
        String body = "\"bufferViews\":[{\"buffer\":0,\"byteLength\":72,\"byteStride\":24}],\"accessors\":["
                + accessor(0, 5126, 3, "VEC3") + ",{\"bufferView\":0,\"byteOffset\":12,\"componentType\":5126,"
                + "\"count\":3,\"type\":\"VEC3\"}],\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0,"
                + "\"NORMAL\":1}}]}]";
        Path binary = glb("{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":72}]," + body + "}",
                interleaved);
        Files.write(dir.resolve("Box With Spaces.bin"), interleaved.array());
        Path external = Files.writeString(dir.resolve("box.gltf"), "{\"asset\":{\"version\":\"2.0\"},\"buffers\":"
                + "[{\"byteLength\":72,\"uri\":\"Box%20With%20Spaces.bin\"}]," + body + "}");
        for (Path file : List.of(binary, external)) {
            GltfModel m = GltfImporter.load(file);
            Mesh3D mesh = m.toMesh3D(0, null);
            assertArrayEquals(TRIANGLE, mesh.getPositions());
            assertArrayEquals(new float[] {0, 0, 1, 0, 0, 1, 0, 0, 1}, mesh.getNormals());
            var attributes = m.meshes().get(0).primitives().get(0).attributes();
            assertSame(attributes.get("POSITION").view(), attributes.get("NORMAL").view());
            assertTrue(attributes.get("POSITION").view().isDirect());
        }
    }

    @Test
    void sparseAccessorAndMorphTargetsWithWeightAnimation() throws IOException {
        ByteBuffer buffer = concat(floats(TRIANGLE), shorts(2), floats(0, 5, 0), floats(0, 0, 1, 0, 0, 1, 0, 0, 1),
                floats(0, 1), floats(0, 1));
        GltfModel m = gltf("\"bufferViews\":[" + view(0, 36) + "," + view(36, 2) + "," + view(40, 12) + ","
                + view(52, 36) + "," + view(88, 8) + "," + view(96, 8) + "],\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\",\"sparse\":{\"count\":1,"
                + "\"indices\":{\"bufferView\":1,\"componentType\":5123},\"values\":{\"bufferView\":2}}},"
                + accessor(3, 5126, 3, "VEC3") + "," + accessor(4, 5126, 2, "SCALAR") + ","
                + accessor(5, 5126, 2, "SCALAR") + "],\"meshes\":[{\"weights\":[0.5],\"primitives\":[{\"attributes\":"
                + "{\"POSITION\":0},\"targets\":[{\"POSITION\":1}]}]}],\"nodes\":[{\"mesh\":0}],\"animations\":[{"
                + "\"samplers\":[{\"input\":2,\"output\":3}],\"channels\":[{\"sampler\":0,\"target\":{\"node\":0,"
                + "\"path\":\"weights\"}}]}]", buffer);
        assertArrayEquals(new float[] {0, 0, 0.5f, 1, 0, 0.5f, 0, 5, 0.5f}, m.toMesh3D(0, null).getPositions());
        float[] weights = m.animations().get(0).channels().get(0).sample(0.25f);
        assertArrayEquals(new float[] {0.25f}, weights, 1e-6f);
        assertEquals(0.25f, m.toMesh3D(0, weights).getPositions()[2], 1e-6f);
    }

    @Test
    void pbrMaterialsTexturesAndNormalizedUvs() throws IOException {
        ByteBuffer buffer = concat(floats(TRIANGLE), shorts(0, 0, 65535, 0, 0, 65535));
        Files.write(dir.resolve("albedo.png"), new byte[] {(byte) 0x89, 'P', 'N', 'G'});
        GltfModel m = gltf("\"bufferViews\":[" + view(0, 36) + "," + view(36, 12) + "],\"accessors\":["
                + accessor(0, 5126, 3, "VEC3") + ",{\"bufferView\":1,\"componentType\":5123,\"normalized\":true,"
                + "\"count\":3,\"type\":\"VEC2\"}],\"images\":[{\"uri\":\"albedo.png\"}],\"textures\":[{\"source\":0}],"
                + "\"materials\":[{\"name\":\"red\",\"pbrMetallicRoughness\":{\"baseColorFactor\":[1,0,0,0.5],"
                + "\"metallicFactor\":0.25,\"roughnessFactor\":0.75,\"baseColorTexture\":{\"index\":0}},"
                + "\"emissiveFactor\":[0,2,1],\"alphaMode\":\"BLEND\",\"doubleSided\":true},{}],\"meshes\":[{"
                + "\"primitives\":[{\"attributes\":{\"POSITION\":0,\"TEXCOORD_0\":1},\"material\":0}]}]", buffer);
        Mesh3D mesh = m.toMesh3D(0, null);
        assertArrayEquals(new float[] {0, 0, 1, 0, 0, 1}, mesh.getUvs(), 1e-6f);
        Material3D red = mesh.getParsedMaterials().get("red");
        assertEquals("red", mesh.getSubMeshes().get(0).materialName());
        assertArrayEquals(new float[] {1, 0, 0, 0.5f}, red.getAlbedoRgba());
        assertEquals(0.25f, red.getMetallic());
        assertEquals(0.75f, red.getRoughness());
        assertEquals(2f, red.getEmissiveFactor());
        assertTrue(red.isTransparent());
        assertEquals("albedo.png", red.getAlbedoTexturePath());
        assertTrue(m.materials().get(0).doubleSided());
        assertEquals(4, m.images().get(0).data().remaining());
        // glTF-Standardwerte
        assertEquals(1f, m.toMaterial3D(1).getMetallic());
        assertEquals(1f, m.toMaterial3D(1).getRoughness());
    }

    @Test
    void skinBecomesSkeletonAndAnimationBecomesClip() throws IOException {
        float h = (float) Math.sqrt(0.5);
        ByteBuffer inverseBind = floats(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1,
                1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, -1, 0, 1);
        ByteBuffer buffer = concat(inverseBind, floats(0, 1), floats(0, 0, 0, 1, 0, 0, h, h));
        GltfModel m = gltf("\"bufferViews\":[" + view(0, 128) + "," + view(128, 8) + "," + view(136, 32) + "],"
                + "\"accessors\":[" + accessor(0, 5126, 2, "MAT4") + "," + accessor(1, 5126, 2, "SCALAR") + ","
                + accessor(2, 5126, 2, "VEC4") + "],\"nodes\":[{\"name\":\"tip\",\"translation\":[0,1,0]},"
                + "{\"name\":\"root\",\"children\":[0]}],\"scenes\":[{\"nodes\":[1]}],"
                + "\"skins\":[{\"joints\":[1,0],\"inverseBindMatrices\":0}],\"animations\":[{\"name\":\"bend\","
                + "\"samplers\":[{\"input\":1,\"output\":2}],\"channels\":[{\"sampler\":0,\"target\":{\"node\":0,"
                + "\"path\":\"rotation\"}}]}]", buffer);
        GltfModel.Rig rig = m.toRig(0);
        assertEquals(2, rig.skeleton().boneCount());
        assertEquals("root", rig.skeleton().boneName(0));
        assertArrayEquals(new int[] {0, 1}, rig.jointToBone());
        ClipAsset clip = m.toClip(0, rig, 30f);
        assertEquals(31, clip.frameCount());
        PoseBuffer pose = new PoseBuffer(rig.skeleton(), 1);
        clip.sample(1f, pose, 0);
        float[] palette = new float[32];
        rig.skeleton().computeSkinningMatrices(pose, 0, palette);
        Vector3f vertex = new Matrix4f().set(palette, 16).transformPosition(new Vector3f(0, 2, 0));
        assertEquals(-1f, vertex.x, 1e-4f);
        assertEquals(1f, vertex.y, 1e-4f);
        Vector3f node = m.worldMatrices(0, 0.5f)[0].transformPosition(new Vector3f(0, 1, 0));
        assertEquals(-h, node.x, 1e-4f);
        assertEquals(1f + h, node.y, 1e-4f);
    }

    @Test
    void stepCubicSplineMatrixNodesAndCameras() throws IOException {
        ByteBuffer buffer = concat(floats(0, 1), floats(0, 0, 0, 2, 0, 0),
                floats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0));
        GltfModel m = gltf("\"bufferViews\":[" + view(0, 8) + "," + view(8, 24) + "," + view(32, 72) + "],"
                + "\"accessors\":[" + accessor(0, 5126, 2, "SCALAR") + "," + accessor(1, 5126, 2, "VEC3") + ","
                + accessor(2, 5126, 6, "VEC3") + "],\"cameras\":[{\"type\":\"perspective\",\"perspective\":{"
                + "\"yfov\":1.0,\"znear\":0.1,\"zfar\":100,\"aspectRatio\":1.5}},{\"type\":\"orthographic\","
                + "\"orthographic\":{\"xmag\":2,\"ymag\":3,\"znear\":0.1,\"zfar\":10}}],\"nodes\":["
                + "{\"camera\":0,\"translation\":[1,2,3]},{\"camera\":1,\"matrix\":[2,0,0,0,0,2,0,0,0,0,2,0,7,0,0,1]},"
                + "{},{}],\"animations\":[{\"samplers\":[{\"input\":0,\"output\":1,\"interpolation\":\"STEP\"},"
                + "{\"input\":0,\"output\":2,\"interpolation\":\"CUBICSPLINE\"}],\"channels\":["
                + "{\"sampler\":0,\"target\":{\"node\":2,\"path\":\"translation\"}},"
                + "{\"sampler\":1,\"target\":{\"node\":3,\"path\":\"translation\"}}]}]", buffer);
        assertEquals(0f, m.worldMatrices(0, 0.9f)[2].m30());
        assertEquals(2f, m.worldMatrices(0, 1f)[2].m30());
        assertEquals(2f, m.worldMatrices(0, 0.5f)[3].m30(), 1e-6f);
        assertArrayEquals(new float[] {7, 0, 0, 0, 0, 0, 1, 2, 2, 2}, m.nodes().get(1).trs(), 1e-5f);
        Camera3D perspective = m.toCamera3D(0);
        assertEquals(Camera3D.ProjectionMode.PERSPECTIVE, perspective.getProjectionMode());
        assertEquals((float) Math.toDegrees(1.0), perspective.getFovDegrees(), 1e-4f);
        assertEquals(new Vector3f(1, 2, 3), perspective.getPosition());
        assertEquals(new Vector3f(1, 2, 2), perspective.getTarget());
        assertEquals(Camera3D.ProjectionMode.ORTHOGRAPHIC, m.toCamera3D(1).getProjectionMode());
        assertEquals(100f, m.cameras().get(0).zfar());
    }

    @Test
    void invalidInputIsRejected() throws IOException {
        Path extension = Files.writeString(dir.resolve("e.gltf"),
                "{\"asset\":{\"version\":\"2.0\"},\"extensionsRequired\":[\"KHR_draco_mesh_compression\"]}");
        Path escape = Files.writeString(dir.resolve("p.gltf"),
                "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":4,\"uri\":\"../secret.bin\"}]}");
        Path cycle = Files.writeString(dir.resolve("c.gltf"),
                "{\"asset\":{\"version\":\"2.0\"},\"nodes\":[{\"children\":[1]},{\"children\":[0]}]}");
        Path truncated = Files.write(dir.resolve("t.glb"), floats(0).array());
        Path overrun = glb("{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":64}]}", floats(TRIANGLE));
        for (Path file : List.of(extension, escape, cycle, truncated, overrun)) {
            assertThrows(IllegalArgumentException.class, () -> GltfImporter.load(file), file.toString());
        }
    }

    @Test
    void importingA200MegabyteGlbAllocatesLessThan50MegabytesOfHeap() throws IOException {
        int vertices = 7_500_000;
        long positionBytes = vertices * 12L;
        long normalBytes = vertices * 12L;
        long indexBytes = vertices * 4L;
        long binLength = positionBytes + normalBytes + indexBytes;
        String json = "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":" + binLength + "}],"
                + "\"bufferViews\":[" + view(0, (int) positionBytes) + ","
                + view((int) positionBytes, (int) normalBytes) + ","
                + view((int) (positionBytes + normalBytes), (int) indexBytes) + "],\"accessors\":["
                + accessor(0, 5126, vertices, "VEC3") + "," + accessor(1, 5126, vertices, "VEC3") + ","
                + accessor(2, 5125, vertices, "SCALAR") + "],\"meshes\":[{\"primitives\":[{\"attributes\":"
                + "{\"POSITION\":0,\"NORMAL\":1},\"indices\":2}]}]}";
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int jsonLength = (text.length + 3) & ~3;
        Path file = dir.resolve("big.glb");
        try (FileChannel out = FileChannel.open(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer head = bytes(28 + jsonLength);
            head.putInt(0x46546C67).putInt(2).putInt((int) (28 + jsonLength + binLength)).putInt(jsonLength)
                    .putInt(0x4E4F534A).put(text);
            while (head.position() < 20 + jsonLength) {
                head.put((byte) ' ');
            }
            head.putInt((int) binLength).putInt(0x004E4942).flip();
            out.write(head);
            ByteBuffer chunk = ByteBuffer.allocateDirect(1 << 20);
            for (long left = binLength; left > 0; left -= chunk.limit()) {
                chunk.clear().limit((int) Math.min(chunk.capacity(), left));
                while (chunk.hasRemaining()) {
                    out.write(chunk);
                }
            }
        }
        assertTrue(Files.size(file) >= 200L * 1024 * 1024, "Datei: " + Files.size(file));
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long before = threads.getCurrentThreadAllocatedBytes();
        GltfModel model = GltfImporter.load(file);
        long allocated = threads.getCurrentThreadAllocatedBytes() - before;
        System.out.println("#5634 GLB " + Files.size(file) + " Bytes: Import allokiert " + allocated + " Bytes Heap");
        assertTrue(allocated < 50L * 1024 * 1024, "Heap-Allokation: " + allocated);
        GltfAccessor positions = model.meshes().get(0).primitives().get(0).attributes().get("POSITION");
        assertTrue(positions.view().isDirect());
        assertEquals(vertices, positions.count());
    }

    /** Läuft nur, wenn {@code KAGAYAKI_GLTF_SAMPLES} auf eine lokale Kopie der Khronos-Beispiele zeigt. */
    @Test
    void localKhronosSamplesImportWhenProvided() throws IOException {
        String samples = System.getenv("KAGAYAKI_GLTF_SAMPLES");
        assumeTrue(samples != null, "KAGAYAKI_GLTF_SAMPLES nicht gesetzt");
        int imported = 0;
        int requiredExtension = 0;
        int withoutTriangles = 0;
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of(samples))) {
            files = walk.filter(p -> p.toString().matches(".*\\.(gltf|glb)")).limit(2000).toList();
        }
        for (Path file : files) {
            GltfModel m;
            try {
                m = GltfImporter.load(file);
            } catch (IllegalArgumentException e) {
                assertTrue(e.getMessage().startsWith("Nicht unterstützte Erweiterungen"), file + ": " + e);
                requiredExtension++;
                continue;
            }
            for (int i = 0; i < m.meshes().size(); i++) {
                if (m.meshes().get(i).primitives().stream().anyMatch(p -> p.mode() >= 4)) {
                    assertNotNull(m.toMesh3D(i, null), file.toString());
                } else {
                    withoutTriangles++;
                }
            }
            for (int i = 0; i < m.skins().size(); i++) {
                GltfModel.Rig rig = m.toRig(i);
                for (int a = 0; a < m.animations().size(); a++) {
                    assertNotNull(m.toClip(a, rig, 30f), file.toString());
                }
            }
            m.worldMatrices(m.animations().isEmpty() ? -1 : 0, 0f);
            imported++;
        }
        System.out.println("Khronos-Beispiele: " + imported + " importiert, " + requiredExtension
                + " mit Pflicht-Erweiterung abgelehnt, " + withoutTriangles + " Meshes ohne Dreiecke");
        assertTrue(imported > 0, "keine Modelle gefunden");
    }
}
