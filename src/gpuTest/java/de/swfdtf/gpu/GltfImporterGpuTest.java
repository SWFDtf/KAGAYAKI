package de.swfdtf.gpu;

import com.sun.management.ThreadMXBean;
import de.swfdtf.graphics.GltfGpuMesh;
import de.swfdtf.graphics.GltfImporter;
import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.Material3D;
import de.swfdtf.graphics.Mesh3D;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #5633} (Render-Parität) und {@code #5634} (Upload ohne Zwischenkopie) auf echtem OpenGL. */
@Timeout(value = 3, unit = TimeUnit.MINUTES)
class GltfImporterGpuTest {

    private static final int SIZE = 64;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 position;
            layout(location = 2) in vec2 uv;
            out vec2 vUv;
            void main() {
                vUv = uv;
                gl_Position = vec4(position, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D albedo;
            uniform vec4 baseColor;
            out vec4 color;
            void main() {
                color = texture(albedo, vUv) * baseColor;
            }
            """;

    @TempDir
    Path dir;

    private static byte[] png(int width, int height, byte[] rgba) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        for (int y = 0; y < height; y++) {
            raw.write(0);
            raw.write(rgba, y * width * 4, width * 4);
        }
        Deflater deflater = new Deflater();
        deflater.setInput(raw.toByteArray());
        deflater.finish();
        byte[] compressed = new byte[1024];
        int length = deflater.deflate(compressed);
        deflater.end();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 26, '\n'});
        chunk(out, "IHDR", ByteBuffer.allocate(13).putInt(width).putInt(height)
                .put(new byte[] {8, 6, 0, 0, 0}).array(), 13);
        chunk(out, "IDAT", compressed, length);
        chunk(out, "IEND", new byte[0], 0);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data, int length) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data, 0, length);
        out.write(ByteBuffer.allocate(4).putInt(length).array());
        out.write(name);
        out.write(data, 0, length);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    /** Texturiertes Quad (interleaved Position/UV, u16-Indizes, externes PNG, getöntes Material). */
    private Path texturedQuad() throws IOException {
        ByteBuffer bin = ByteBuffer.allocate(80 + 12).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : new float[] {-1, -1, 0, 0, 1, 1, -1, 0, 1, 1, 1, 1, 0, 1, 0, -1, 1, 0, 0, 0}) {
            bin.putFloat(v);
        }
        for (int i : new int[] {0, 1, 2, 0, 2, 3}) {
            bin.putShort((short) i);
        }
        byte[] pixels = {-1, 0, 0, -1, 0, -1, 0, -1, 0, 0, -1, -1, -1, -1, -1, -1};
        String json = "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":92,\"uri\":"
                + "\"data:application/octet-stream;base64," + Base64.getEncoder().encodeToString(bin.array())
                + "\"}],\"bufferViews\":[{\"buffer\":0,\"byteLength\":80,\"byteStride\":20},"
                + "{\"buffer\":0,\"byteOffset\":80,\"byteLength\":12}],\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":5126,\"count\":4,\"type\":\"VEC3\"},"
                + "{\"bufferView\":0,\"byteOffset\":12,\"componentType\":5126,\"count\":4,\"type\":\"VEC2\"},"
                + "{\"bufferView\":1,\"componentType\":5123,\"count\":6,\"type\":\"SCALAR\"}],"
                + "\"images\":[{\"uri\":\"albedo.png\"}],\"textures\":[{\"source\":0}],"
                + "\"materials\":[{\"pbrMetallicRoughness\":{\"baseColorFactor\":[1,1,0.5,1],"
                + "\"baseColorTexture\":{\"index\":0}}}],\"meshes\":[{\"primitives\":[{\"attributes\":"
                + "{\"POSITION\":0,\"TEXCOORD_0\":1},\"indices\":2,\"material\":0}]}]}";
        Files.write(dir.resolve("albedo.png"), png(2, 2, pixels));
        return Files.writeString(dir.resolve("quad.gltf"), json);
    }

    @Test
    void zeroCopyPathAndEngineMeshRenderIdenticallyAndCorrectly() throws IOException {
        GltfModel model = GltfImporter.load(texturedQuad());
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA8, SIZE, SIZE, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, SIZE, SIZE);
            int program = GlPassSupport.program(VERTEX, FRAGMENT);
            GL20.glUseProgram(program);
            GL20.glUniform4fv(GL20.glGetUniformLocation(program, "baseColor"), model.materials().get(0).baseColor());
            int albedo = decode(model.images().get(0).data());

            float[] direct;
            try (GltfGpuMesh mesh = new GltfGpuMesh(model, 0)) {
                assertEquals(92, mesh.uploadedBytes());
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, albedo);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                mesh.draw(0);
                direct = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
            }

            // Referenzpfad: Engine-Formate Mesh3D und Material3D, getrennte Puffer, Textur über den Materialpfad
            Mesh3D engine = model.toMesh3D(0, null);
            Material3D material = engine.getParsedMaterials().get(engine.getSubMeshes().get(0).materialName());
            GL20.glUniform4fv(GL20.glGetUniformLocation(program, "baseColor"), material.getAlbedoRgba());
            byte[] file = Files.readAllBytes(dir.resolve(material.getAlbedoTexturePath()));
            int engineAlbedo = decode(ByteBuffer.allocateDirect(file.length).put(0, file));
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, engineAlbedo);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            attribute(0, 3, engine.getPositions());
            attribute(2, 2, engine.getUvs());
            int indices = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, engine.getIndices(), GL15.GL_STATIC_DRAW);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDrawElements(GL11.GL_TRIANGLES, engine.getIndices().length, GL11.GL_UNSIGNED_INT, 0L);
            float[] reference = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
            assertArrayEquals(reference, direct, 1f / 255f);

            // glTF: UV (0,0) ist oben links; Textur oben rot/grün, unten blau/weiß, Blaukanal halbiert
            assertPixel(direct, 8, 56, 1f, 0f, 0f);
            assertPixel(direct, 56, 56, 0f, 1f, 0f);
            assertPixel(direct, 8, 8, 0f, 0f, 0.5f);
            assertPixel(direct, 56, 8, 1f, 1f, 0.5f);
            gl.assertNoGlError();
            GL30.glDeleteFramebuffers(fbo);
        }
    }

    private static void assertPixel(float[] rgba, int x, int y, float r, float g, float b) {
        int o = (y * SIZE + x) * 4;
        assertEquals(r, rgba[o], 0.01f, "R bei " + x + "/" + y);
        assertEquals(g, rgba[o + 1], 0.01f, "G bei " + x + "/" + y);
        assertEquals(b, rgba[o + 2], 0.01f, "B bei " + x + "/" + y);
    }

    private static void attribute(int location, int components, float[] data) {
        int buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(location);
        GL20.glVertexAttribPointer(location, components, GL11.GL_FLOAT, false, 0, 0L);
    }

    private static int decode(ByteBuffer encoded) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(encoded, w, h, stack.mallocInt(1), 4);
            assertTrue(pixels != null, "PNG: " + STBImage.stbi_failure_reason());
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w.get(0), h.get(0), 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, pixels);
            STBImage.stbi_image_free(pixels);
            return texture;
        }
    }

    @Test
    void jointAndWeightAttributesReachTheSkinningShader() throws IOException {
        // linke Bildhälfte, Gelenk 1 (u8) mit Gewicht 1 verschiebt sie im Shader nach rechts
        ByteBuffer bin = ByteBuffer.allocate(36 + 12 + 48).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : new float[] {-1, -1, 0, 0, -1, 0, -1, 1, 0}) {
            bin.putFloat(v);
        }
        for (int i = 0; i < 3; i++) {
            bin.put(new byte[] {1, 0, 0, 0});
        }
        for (int i = 0; i < 3; i++) {
            bin.putFloat(1).putFloat(0).putFloat(0).putFloat(0);
        }
        String json = "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":96,\"uri\":"
                + "\"data:application/octet-stream;base64," + Base64.getEncoder().encodeToString(bin.array())
                + "\"}],\"bufferViews\":[{\"buffer\":0,\"byteLength\":36},{\"buffer\":0,\"byteOffset\":36,"
                + "\"byteLength\":12},{\"buffer\":0,\"byteOffset\":48,\"byteLength\":48}],\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":5126,\"count\":3,\"type\":\"VEC3\"},"
                + "{\"bufferView\":1,\"componentType\":5121,\"count\":3,\"type\":\"VEC4\"},"
                + "{\"bufferView\":2,\"componentType\":5126,\"count\":3,\"type\":\"VEC4\"}],\"meshes\":[{"
                + "\"primitives\":[{\"attributes\":{\"POSITION\":0,\"JOINTS_0\":1,\"WEIGHTS_0\":2}}]}]}";
        GltfModel model = GltfImporter.load(Files.writeString(dir.resolve("skin.gltf"), json));
        String vertex = """
                #version 330 core
                layout(location = 0) in vec3 position;
                layout(location = 4) in uvec4 joints;
                layout(location = 5) in vec4 weights;
                uniform float shift[2];
                void main() {
                    gl_Position = vec4(position.x + shift[joints.x] * weights.x, position.yz, 1.0);
                }
                """;
        String fragment = """
                #version 330 core
                out vec4 color;
                void main() {
                    color = vec4(1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA8, SIZE, SIZE, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, SIZE, SIZE);
            int program = GlPassSupport.program(vertex, fragment);
            GL20.glUseProgram(program);
            GL20.glUniform1fv(GL20.glGetUniformLocation(program, "shift"), new float[] {0f, 1f});
            try (GltfGpuMesh mesh = new GltfGpuMesh(model, 0)) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                mesh.draw(0);
            }
            float[] image = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
            assertPixel(image, 40, 8, 1f, 1f, 1f);
            assertPixel(image, 8, 8, 0f, 0f, 0f);
            gl.assertNoGlError();
        }
    }

    @Test
    void uploadingA200MegabyteGlbNeedsLessThan50MegabytesOfHeap() throws IOException {
        int vertices = 7_500_000;
        long binLength = vertices * 28L;
        String json = "{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"byteLength\":" + binLength + "}],"
                + "\"bufferViews\":[{\"buffer\":0,\"byteLength\":" + vertices * 12L + "},{\"buffer\":0,\"byteOffset\":"
                + vertices * 12L + ",\"byteLength\":" + vertices * 12L + "},{\"buffer\":0,\"byteOffset\":"
                + vertices * 24L + ",\"byteLength\":" + vertices * 4L + "}],\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":5126,\"count\":" + vertices + ",\"type\":\"VEC3\"},"
                + "{\"bufferView\":1,\"componentType\":5126,\"count\":" + vertices + ",\"type\":\"VEC3\"},"
                + "{\"bufferView\":2,\"componentType\":5125,\"count\":" + vertices + ",\"type\":\"SCALAR\"}],"
                + "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0,\"NORMAL\":1},\"indices\":2}]}]}";
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int jsonLength = (text.length + 3) & ~3;
        Path file = dir.resolve("big.glb");
        try (FileChannel out = FileChannel.open(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer head = ByteBuffer.allocate(28 + jsonLength).order(ByteOrder.LITTLE_ENDIAN);
            head.putInt(0x46546C67).putInt(2).putInt((int) (28 + jsonLength + binLength)).putInt(jsonLength)
                    .putInt(0x4E4F534A).put(text);
            while (head.position() < 20 + jsonLength) {
                head.put((byte) ' ');
            }
            head.putInt((int) binLength).putInt(0x004E4942).flip();
            out.write(head);
            ByteBuffer chunk = ByteBuffer.allocateDirect(1 << 20);
            int value = 0;
            for (long left = binLength; left > 0; left -= chunk.limit()) {
                chunk.clear().limit((int) Math.min(chunk.capacity(), left));
                // Muster, damit der Readback echte Dateiinhalte prüft
                while (chunk.hasRemaining()) {
                    chunk.put((byte) value++);
                }
                chunk.flip();
                while (chunk.hasRemaining()) {
                    out.write(chunk);
                }
            }
        }
        assertTrue(Files.size(file) >= 200L * 1024 * 1024);
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
            long before = threads.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            GltfModel model = GltfImporter.load(file);
            try (GltfGpuMesh mesh = new GltfGpuMesh(model, 0)) {
                GL11.glFinish();
                long nanos = System.nanoTime() - start;
                long allocated = threads.getCurrentThreadAllocatedBytes() - before;
                System.out.println("#5634 Import+Upload " + mesh.uploadedBytes() + " Bytes: " + allocated
                        + " Bytes Heap, " + nanos + " ns auf " + gl.renderer());
                assertEquals(binLength, mesh.uploadedBytes());
                assertTrue(allocated < 50L * 1024 * 1024, "Heap-Allokation: " + allocated);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, mesh.bufferIds().get(0));
                ByteBuffer tail = ByteBuffer.allocateDirect(16);
                GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, vertices * 12L - 16, tail);
                for (int i = 0; i < 16; i++) {
                    assertEquals((byte) (vertices * 12L - 16 + i), tail.get(i));
                }
                gl.assertNoGlError();
            }
        }
    }
}
