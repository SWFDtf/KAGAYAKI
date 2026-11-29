package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AZDO-Sprite-Batcher ({@code #1425}): bündelt beliebig viele dynamische Sprites zu genau einem
 * {@code glMultiDrawArraysIndirect}-Aufruf pro Material-Bucket.
 *
 * <p>Pro Frame werden Sprites in Structure-of-Arrays-Stagingpuffer gesammelt, per Counting-Sort nach Bucket in den
 * persistent gemappten Instanz-SSBO geschrieben (Triple-Buffer: Frame {@code n} schreibt Ringsegment
 * {@code n % 3} erst, nachdem die Fence von Frame {@code n − 3} signalisiert hat) und je Bucket ein
 * {@code DrawArraysIndirectCommand {count = 4, instanceCount, first = 0, baseInstance}} erzeugt. Texturen
 * liegen in {@code GL_TEXTURE_2D_ARRAY}s; die {@link TextureArrayIndirection} vergibt je Größe ein Array und darin
 * Ebenen, die Ebene steht in den Instanzdaten. Ein Material-Bucket ist (Pipeline, Textur-Array).</p>
 *
 * <p>Nach der Konstruktion arbeitet der Batcher allokationsfrei. Die GL-Aufrufe liegen hinter
 * {@link IndirectDrawBackend}; {@link RecordingBackend} ist die headless Referenz mit direkt allokierten
 * Puffern anstelle von {@code glBufferStorage(..., GL_MAP_PERSISTENT_BIT | GL_MAP_COHERENT_BIT)}.</p>
 */
public final class MultiDrawIndirectBatcher {

    /** Floats pro Sprite-Instanz: {@code rect (x, y, w, h)}, {@code params (rotation, layer, rgba, depth)}. */
    public static final int INSTANCE_FLOATS = 8;
    /** Bytes pro Sprite-Instanz ({@code std430}). */
    public static final int INSTANCE_BYTES = INSTANCE_FLOATS * Float.BYTES;
    /** Ints pro {@code DrawArraysIndirectCommand}. */
    public static final int COMMAND_INTS = 4;
    /** Bytes pro {@code DrawArraysIndirectCommand}. */
    public static final int COMMAND_BYTES = COMMAND_INTS * Integer.BYTES;
    /** Anzahl der Ringsegmente (Triple-Buffering). */
    public static final int FRAMES_IN_FLIGHT = 3;
    /** Vertices pro Sprite (Triangle-Strip). */
    public static final int VERTICES_PER_SPRITE = 4;

    /** GLSL-4.60-Vertex-Shader: liest die Instanz per {@code gl_BaseInstance + gl_InstanceID} aus dem SSBO. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 460 core
            struct SpriteInstance {
                vec4 rect;
                vec4 params;
            };
            layout(std430, binding = 0) readonly buffer SpriteInstances {
                SpriteInstance instances[];
            };
            uniform mat4 uProjection;
            out vec2 vUv;
            flat out float vLayer;
            out vec4 vColor;

            void main() {
                SpriteInstance s = instances[gl_BaseInstance + gl_InstanceID];
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vec2 local = (corner - 0.5) * s.rect.zw;
                float c = cos(s.params.x);
                float sn = sin(s.params.x);
                vec2 rotated = vec2(c * local.x - sn * local.y, sn * local.x + c * local.y);
                vec2 world = s.rect.xy + s.rect.zw * 0.5 + rotated;
                vUv = corner;
                vLayer = s.params.y;
                vColor = unpackUnorm4x8(floatBitsToUint(s.params.z));
                gl_Position = uProjection * vec4(world, s.params.w, 1.0);
            }
            """;

    /** GLSL-4.60-Fragment-Shader mit {@code sampler2DArray}-Indirektion. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 460 core
            uniform sampler2DArray uTextures;
            in vec2 vUv;
            flat in float vLayer;
            in vec4 vColor;
            out vec4 fragColor;

            void main() {
                fragColor = texture(uTextures, vec3(vUv, vLayer)) * vColor;
            }
            """;

    /**
     * Position einer Textur in einem Textur-Array.
     *
     * @param arrayIndex Index des {@code GL_TEXTURE_2D_ARRAY}
     * @param layer      Ebene im Array
     */
    public record TextureSlot(int arrayIndex, int layer) {
    }

    /** Vergibt Textur-Array-Ebenen: ein Array je Texturgröße, bei vollem Array ein weiteres gleicher Größe. */
    public static final class TextureArrayIndirection {
        private final int maxLayers;
        private final Map<String, TextureSlot> slots = new HashMap<>();
        private final List<int[]> arrays = new ArrayList<>();

        /**
         * Erzeugt eine Indirektion.
         *
         * @param maxLayers maximale Ebenen je Array (z. B. {@code GL_MAX_ARRAY_TEXTURE_LAYERS = 2048})
         * @throws IllegalArgumentException wenn {@code maxLayers < 1}
         */
        public TextureArrayIndirection(int maxLayers) {
            if (maxLayers < 1) {
                throw new IllegalArgumentException("maxLayers < 1");
            }
            this.maxLayers = maxLayers;
        }

        /**
         * Registriert eine Textur (idempotent je Schlüssel).
         *
         * @param key    Asset-Schlüssel
         * @param width  Breite in Pixeln
         * @param height Höhe in Pixeln
         * @return Array und Ebene
         * @throws IllegalArgumentException wenn derselbe Schlüssel mit anderer Größe registriert wird
         */
        public TextureSlot register(String key, int width, int height) {
            TextureSlot existing = slots.get(key);
            if (existing != null) {
                int[] a = arrays.get(existing.arrayIndex());
                if (a[0] != width || a[1] != height) {
                    throw new IllegalArgumentException("Textur " + key + " bereits mit anderer Größe registriert");
                }
                return existing;
            }
            for (int i = 0; i < arrays.size(); i++) {
                int[] a = arrays.get(i);
                if (a[0] == width && a[1] == height && a[2] < maxLayers) {
                    TextureSlot slot = new TextureSlot(i, a[2]++);
                    slots.put(key, slot);
                    return slot;
                }
            }
            arrays.add(new int[]{width, height, 1});
            TextureSlot slot = new TextureSlot(arrays.size() - 1, 0);
            slots.put(key, slot);
            return slot;
        }

        /**
         * Liefert die Anzahl der Textur-Arrays.
         *
         * @return Anzahl
         */
        public int arrayCount() {
            return arrays.size();
        }

        /**
         * Liefert die belegten Ebenen eines Arrays.
         *
         * @param arrayIndex Array
         * @return Ebenen
         */
        public int layerCount(int arrayIndex) {
            return arrays.get(arrayIndex)[2];
        }
    }

    /** GL-Schnittstelle des Batchers (GL 4.6: {@code glBufferStorage}, {@code glFenceSync}, MDI). */
    public interface IndirectDrawBackend {

        /**
         * Legt einen persistent und kohärent gemappten Puffer an und liefert die Abbildung.
         *
         * @param bytes Größe in Bytes
         * @param kind  {@code "instances"} (SSBO) oder {@code "commands"} ({@code GL_DRAW_INDIRECT_BUFFER})
         * @return gemappter Speicher (native Bytereihenfolge)
         */
        ByteBuffer mapPersistentBuffer(int bytes, String kind);

        /**
         * Wartet auf die Fence des Frames, der zuletzt das Ringsegment beschrieben hat
         * ({@code glClientWaitSync}).
         *
         * @param slot Ringsegment {@code 0..2}
         */
        void waitForSlot(int slot);

        /**
         * Bindet Pipeline und Textur-Array eines Material-Buckets.
         *
         * @param material Material-Bucket
         */
        void bindMaterial(int material);

        /**
         * Führt {@code glMultiDrawArraysIndirect(GL_TRIANGLE_STRIP, offset, drawCount, 0)} aus.
         *
         * @param material          Material-Bucket (nur Diagnose)
         * @param commandByteOffset Byte-Offset im Command-Puffer
         * @param drawCount         Anzahl der Commands
         */
        void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount);

        /**
         * Setzt die Fence für ein Ringsegment ({@code glFenceSync}).
         *
         * @param slot Ringsegment {@code 0..2}
         */
        void fenceSlot(int slot);
    }

    /** Headless Referenz-Backend: direkt allokierte Puffer, protokolliert Draw-Calls ohne Allokation. */
    public static final class RecordingBackend implements IndirectDrawBackend {
        private final int[] drawMaterials;
        private final long[] drawOffsets;
        private final int[] drawCounts;
        private int draws;
        private int binds;
        private final boolean[] fenced = new boolean[FRAMES_IN_FLIGHT];
        private int waitsOnFencedSlots;
        private int fences;
        private ByteBuffer commands;
        private ByteBuffer instances;

        /**
         * Erzeugt ein Backend.
         *
         * @param maxDrawsPerFrame Kapazität des Draw-Protokolls
         */
        public RecordingBackend(int maxDrawsPerFrame) {
            this.drawMaterials = new int[maxDrawsPerFrame];
            this.drawOffsets = new long[maxDrawsPerFrame];
            this.drawCounts = new int[maxDrawsPerFrame];
        }

        @Override
        public ByteBuffer mapPersistentBuffer(int bytes, String kind) {
            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
            if ("commands".equals(kind)) {
                commands = buffer;
            } else {
                instances = buffer;
            }
            return buffer;
        }

        @Override
        public void waitForSlot(int slot) {
            draws = 0;
            binds = 0;
            if (fenced[slot]) {
                waitsOnFencedSlots++;
                fenced[slot] = false;
            }
        }

        @Override
        public void bindMaterial(int material) {
            binds++;
        }

        @Override
        public void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount) {
            drawMaterials[draws] = material;
            drawOffsets[draws] = commandByteOffset;
            drawCounts[draws] = drawCount;
            draws++;
        }

        @Override
        public void fenceSlot(int slot) {
            fenced[slot] = true;
            fences++;
        }

        /**
         * Liefert die Draw-Calls des laufenden/letzten Frames.
         *
         * @return Anzahl
         */
        public int drawCalls() {
            return draws;
        }

        /**
         * Liefert die Material-Binds des laufenden/letzten Frames.
         *
         * @return Anzahl
         */
        public int materialBinds() {
            return binds;
        }

        /**
         * Liefert das Material eines protokollierten Draw-Calls.
         *
         * @param i Draw-Index
         * @return Material-Bucket
         */
        public int drawMaterial(int i) {
            return drawMaterials[i];
        }

        /**
         * Liefert den Command-Byte-Offset eines protokollierten Draw-Calls.
         *
         * @param i Draw-Index
         * @return Byte-Offset
         */
        public long drawOffset(int i) {
            return drawOffsets[i];
        }

        /**
         * Liefert die Command-Anzahl eines protokollierten Draw-Calls.
         *
         * @param i Draw-Index
         * @return {@code drawCount}
         */
        public int drawCount(int i) {
            return drawCounts[i];
        }

        /**
         * Liefert, wie oft vor dem Beschreiben eines Segments auf dessen Fence gewartet wurde.
         *
         * @return Anzahl
         */
        public int waitsOnFencedSlots() {
            return waitsOnFencedSlots;
        }

        /**
         * Liefert die Anzahl gesetzter Fences.
         *
         * @return Anzahl
         */
        public int fences() {
            return fences;
        }

        /**
         * Liefert den gemappten Command-Puffer.
         *
         * @return Puffer
         */
        public ByteBuffer commandBuffer() {
            return commands;
        }

        /**
         * Liefert den gemappten Instanz-SSBO.
         *
         * @return Puffer
         */
        public ByteBuffer instanceBuffer() {
            return instances;
        }
    }

    private final int maxSprites;
    private final IndirectDrawBackend backend;
    private final List<String> materialNames = new ArrayList<>();
    private final Map<String, Integer> materialIds = new HashMap<>();
    private final int maxMaterials;
    private final float[] staging;
    private final int[] stagingMaterial;
    private final int[] bucketCounts;
    private final int[] bucketOffsets;
    private final int[] bucketCursor;
    private final FloatBuffer instanceView;
    private final IntBuffer commandView;
    private long frame;
    private int slot;
    private int count;
    private boolean inFrame;
    private int lastDrawCalls;
    private int lastBuckets;

    /**
     * Erzeugt einen Batcher und mappt die persistenten Ringpuffer.
     *
     * @param maxSprites   maximale Sprites pro Frame
     * @param maxMaterials maximale Material-Buckets
     * @param backend      GL-Backend
     * @throws IllegalArgumentException bei nicht positiven Kapazitäten
     */
    public MultiDrawIndirectBatcher(int maxSprites, int maxMaterials, IndirectDrawBackend backend) {
        if (maxSprites <= 0 || maxMaterials <= 0) {
            throw new IllegalArgumentException("Kapazitäten müssen positiv sein");
        }
        this.maxSprites = maxSprites;
        this.maxMaterials = maxMaterials;
        this.backend = Objects.requireNonNull(backend, "backend");
        this.staging = new float[maxSprites * INSTANCE_FLOATS];
        this.stagingMaterial = new int[maxSprites];
        this.bucketCounts = new int[maxMaterials];
        this.bucketOffsets = new int[maxMaterials];
        this.bucketCursor = new int[maxMaterials];
        this.instanceView = backend.mapPersistentBuffer(FRAMES_IN_FLIGHT * maxSprites * INSTANCE_BYTES, "instances")
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        this.commandView = backend.mapPersistentBuffer(FRAMES_IN_FLIGHT * maxMaterials * COMMAND_BYTES, "commands")
                .order(ByteOrder.nativeOrder()).asIntBuffer();
    }

    /**
     * Registriert einen Material-Bucket (Pipeline + Textur-Array), idempotent.
     *
     * @param pipeline   Pipeline-/Shader-Name inkl. Blendmodus
     * @param arrayIndex Textur-Array
     * @return dichte Bucket-ID
     * @throws IllegalStateException wenn {@code maxMaterials} überschritten wird
     */
    public int registerMaterial(String pipeline, int arrayIndex) {
        String key = pipeline + "#" + arrayIndex;
        Integer id = materialIds.get(key);
        if (id != null) {
            return id;
        }
        if (materialNames.size() >= maxMaterials) {
            throw new IllegalStateException("Mehr als " + maxMaterials + " Material-Buckets");
        }
        materialNames.add(key);
        materialIds.put(key, materialNames.size() - 1);
        return materialNames.size() - 1;
    }

    /**
     * Beginnt einen Frame: wählt das Ringsegment und wartet auf dessen Fence.
     *
     * @throws IllegalStateException wenn bereits ein Frame läuft
     */
    public void beginFrame() {
        if (inFrame) {
            throw new IllegalStateException("beginFrame ohne endFrame");
        }
        inFrame = true;
        slot = (int) (frame % FRAMES_IN_FLIGHT);
        count = 0;
        backend.waitForSlot(slot);
    }

    /**
     * Reiht ein Sprite ein.
     *
     * @param material Material-Bucket
     * @param x        linke Kante
     * @param y        obere Kante
     * @param width    Breite
     * @param height   Höhe
     * @param rotation Rotation in Bogenmaß um die Mitte
     * @param layer    Ebene im Textur-Array des Materials
     * @param rgba     gepackte Farbe {@code 0xAABBGGRR} ({@code unpackUnorm4x8})
     * @param depth    Tiefe
     * @throws IllegalStateException     außerhalb eines Frames oder bei voller Kapazität
     * @throws IllegalArgumentException bei unbekanntem Material
     */
    public void submit(int material, float x, float y, float width, float height, float rotation, int layer,
                       int rgba, float depth) {
        if (!inFrame || count >= maxSprites) {
            throw new IllegalStateException(inFrame ? "Sprite-Kapazität erschöpft" : "submit außerhalb eines Frames");
        }
        if (material < 0 || material >= materialNames.size()) {
            throw new IllegalArgumentException("Unbekanntes Material " + material);
        }
        int o = count * INSTANCE_FLOATS;
        staging[o] = x;
        staging[o + 1] = y;
        staging[o + 2] = width;
        staging[o + 3] = height;
        staging[o + 4] = rotation;
        staging[o + 5] = layer;
        staging[o + 6] = Float.intBitsToFloat(rgba);
        staging[o + 7] = depth;
        stagingMaterial[count] = material;
        count++;
    }

    /**
     * Beendet den Frame: sortiert nach Bucket in den SSBO, schreibt die Indirect-Commands, gibt genau einen
     * Multi-Draw pro nicht leerem Bucket aus und setzt die Fence.
     *
     * @return Anzahl der Draw-Calls
     * @throws IllegalStateException ohne laufenden Frame
     */
    public int endFrame() {
        if (!inFrame) {
            throw new IllegalStateException("endFrame ohne beginFrame");
        }
        int materials = materialNames.size();
        Arrays.fill(bucketCounts, 0, materials, 0);
        for (int i = 0; i < count; i++) {
            bucketCounts[stagingMaterial[i]]++;
        }
        int running = 0;
        for (int m = 0; m < materials; m++) {
            bucketOffsets[m] = running;
            bucketCursor[m] = running;
            running += bucketCounts[m];
        }
        int slotBaseInstance = slot * maxSprites;
        FloatBuffer view = instanceView;
        for (int i = 0; i < count; i++) {
            int dst = (slotBaseInstance + bucketCursor[stagingMaterial[i]]++) * INSTANCE_FLOATS;
            int src = i * INSTANCE_FLOATS;
            for (int k = 0; k < INSTANCE_FLOATS; k++) {
                view.put(dst + k, staging[src + k]);
            }
        }
        int commandBase = slot * maxMaterials;
        int drawCalls = 0;
        int buckets = 0;
        for (int m = 0; m < materials; m++) {
            if (bucketCounts[m] == 0) {
                continue;
            }
            int c = (commandBase + buckets) * COMMAND_INTS;
            commandView.put(c, VERTICES_PER_SPRITE);
            commandView.put(c + 1, bucketCounts[m]);
            commandView.put(c + 2, 0);
            commandView.put(c + 3, slotBaseInstance + bucketOffsets[m]);
            backend.bindMaterial(m);
            backend.multiDrawArraysIndirect(m, (long) (commandBase + buckets) * COMMAND_BYTES, 1);
            buckets++;
            drawCalls++;
        }
        backend.fenceSlot(slot);
        lastDrawCalls = drawCalls;
        lastBuckets = buckets;
        frame++;
        inFrame = false;
        return drawCalls;
    }

    /**
     * Liefert die Anzahl der im laufenden/letzten Frame eingereihten Sprites.
     *
     * @return Sprites
     */
    public int spriteCount() {
        return count;
    }

    /**
     * Liefert die Draw-Calls des letzten Frames.
     *
     * @return Anzahl
     */
    public int lastDrawCalls() {
        return lastDrawCalls;
    }

    /**
     * Liefert die nicht leeren Buckets des letzten Frames.
     *
     * @return Anzahl
     */
    public int lastBucketCount() {
        return lastBuckets;
    }

    /**
     * Liefert das Ringsegment des laufenden/letzten Frames.
     *
     * @return {@code 0..2}
     */
    public int currentSlot() {
        return slot;
    }

    /**
     * Liefert die Anzahl der abgeschlossenen Frames.
     *
     * @return Frames
     */
    public long frameCount() {
        return frame;
    }

    /**
     * Liefert die Kapazität an Sprites pro Frame (= Instanzen pro Ringsegment).
     *
     * @return Kapazität
     */
    public int maxSprites() {
        return maxSprites;
    }
}
