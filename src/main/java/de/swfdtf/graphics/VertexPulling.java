package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Vertex-Pulling-Layout und gemeinsamer Shadercode ({@code #4649}): Vertex-, Instanz- und Materialdaten liegen in
 * Buffern; der Vertex-Shader liest sie über 64-Bit-Zeiger ({@link PointerBlock} als Push-Constants) bzw. in
 * OpenGL über Buffer-Texturen. Die Pipeline enthält <b>keinen</b> Vertex-Input-Binding-Eintrag.
 */
public final class VertexPulling {

    /** Floats je Vertex: Position(3), Normale(3), UV(2). */
    public static final int VERTEX_FLOATS = 8;
    /** Floats je Instanz: Modellmatrix spaltenweise(16), Material-Index(1), Padding(3). */
    public static final int INSTANCE_FLOATS = 20;
    /** Floats je Material: Farbe RGBA. */
    public static final int MATERIAL_FLOATS = 4;
    /** Größe des {@link PointerBlock} in Bytes. */
    public static final int POINTER_BLOCK_BYTES = 24;

    /** Anzahl der Vertex-Input-Bindings der Pulling-Pipeline ({@code pVertexBindingDescriptions}). */
    public static final int VERTEX_INPUT_BINDING_COUNT = 0;

    /** Vulkan-GLSL der Zeigerzugriffe ({@code GL_EXT_buffer_reference}); dokumentiert, wird hier nicht kompiliert. */
    public static final String VULKAN_GLSL = String.join("\n",
            "#version 450",
            "#extension GL_EXT_buffer_reference : require",
            "layout(buffer_reference, std430) readonly buffer Vertices { float v[]; };",
            "layout(buffer_reference, std430) readonly buffer Instances { float i[]; };",
            "layout(buffer_reference, std430) readonly buffer Materials { vec4 m[]; };",
            "layout(push_constant) uniform Push { Vertices vertices; Instances instances; Materials materials; } pc;",
            "void main() {",
            "    int base = gl_VertexIndex * 8;",
            "    vec3 pos = vec3(pc.vertices.v[base], pc.vertices.v[base + 1], pc.vertices.v[base + 2]);",
            "}");

    /** Gemeinsame GLSL-Funktion der Beleuchtung (identisch im Attribut- und im Pulling-Pfad). */
    public static final String SHADE_GLSL = String.join("\n",
            "vec3 kShade(mat4 model, vec3 nrm, vec4 color, vec3 light) {",
            "    vec3 n = normalize(mat3(model) * nrm);",
            "    float d = max(dot(n, normalize(light)), 0.0);",
            "    return color.rgb * (0.2 + 0.8 * d);",
            "}");

    /** GLSL-330-Vertex-Shader des Pulling-Pfads (Buffer-Texturen, keinerlei Vertex-Attribute). */
    public static final String GL_VERTEX_SHADER = String.join("\n",
            "#version 330 core",
            "uniform samplerBuffer uVertices;",
            "uniform samplerBuffer uInstances;",
            "uniform samplerBuffer uMaterials;",
            "uniform mat4 uViewProj;",
            "uniform vec3 uLight;",
            "out vec3 vColor;",
            "out vec2 vUv;",
            SHADE_GLSL,
            "void main() {",
            "    vec4 a = texelFetch(uVertices, gl_VertexID * 2);",
            "    vec4 b = texelFetch(uVertices, gl_VertexID * 2 + 1);",
            "    int i = gl_InstanceID * 5;",
            "    mat4 model = mat4(texelFetch(uInstances, i), texelFetch(uInstances, i + 1),",
            "                      texelFetch(uInstances, i + 2), texelFetch(uInstances, i + 3));",
            "    vec4 color = texelFetch(uMaterials, int(texelFetch(uInstances, i + 4).x));",
            "    vColor = kShade(model, vec3(a.w, b.x, b.y), color, uLight);",
            "    vUv = b.zw;",
            "    gl_Position = uViewProj * (model * vec4(a.xyz, 1.0));",
            "}");

    /** GLSL-330-Fragment-Shader (gemeinsam für beide Pfade). */
    public static final String GL_FRAGMENT_SHADER = String.join("\n",
            "#version 330 core",
            "in vec3 vColor;",
            "in vec2 vUv;",
            "out vec4 outColor;",
            "void main() {",
            "    outColor = vec4(vColor * (0.85 + 0.15 * fract(vUv.x * 4.0)), 1.0);",
            "}");

    private VertexPulling() {
    }

    /**
     * Die drei Zeiger, die als Push-Constants an den Shader gehen.
     *
     * @param vertices Geräteadresse der Vertexdaten
     * @param instances Geräteadresse der Instanzdaten
     * @param materials Geräteadresse der Materialdaten
     */
    public record PointerBlock(long vertices, long instances, long materials) {

        /**
         * Serialisiert den Block als Push-Constant-Bytes (3 × 64 Bit, Little Endian).
         *
         * @return 24 Bytes
         */
        public byte[] toBytes() {
            return ByteBuffer.allocate(POINTER_BLOCK_BYTES).order(ByteOrder.LITTLE_ENDIAN).putLong(vertices)
                    .putLong(instances).putLong(materials).array();
        }

        /**
         * Liest einen Block aus Push-Constant-Bytes.
         *
         * @param bytes 24 Bytes
         * @return Block
         */
        public static PointerBlock fromBytes(byte[] bytes) {
            ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            return new PointerBlock(b.getLong(), b.getLong(), b.getLong());
        }
    }

    /**
     * Emuliert den Shader-Zugriff: liest die Attribute eines Vertex ausschließlich über die Zeiger.
     *
     * @param space Adressraum der GPU
     * @param pointers Zeigerblock
     * @param vertexIndex Vertex-Index
     * @return {@code float[8]}: Position, Normale, UV
     */
    public static float[] fetchVertex(DeviceAddressSpace space, PointerBlock pointers, int vertexIndex) {
        float[] out = new float[VERTEX_FLOATS];
        long base = pointers.vertices() + (long) vertexIndex * VERTEX_FLOATS * 4L;
        for (int i = 0; i < VERTEX_FLOATS; i++) {
            out[i] = space.loadFloat(base + i * 4L);
        }
        return out;
    }

    /**
     * Emuliert den Shader-Zugriff auf die Materialfarbe einer Instanz.
     *
     * @param space Adressraum der GPU
     * @param pointers Zeigerblock
     * @param instance Instanz-Index
     * @return RGBA-Farbe
     */
    public static float[] fetchMaterial(DeviceAddressSpace space, PointerBlock pointers, int instance) {
        long ib = pointers.instances() + (long) instance * INSTANCE_FLOATS * 4L;
        int material = (int) space.loadFloat(ib + 16 * 4L);
        long mb = pointers.materials() + (long) material * MATERIAL_FLOATS * 4L;
        float[] out = new float[MATERIAL_FLOATS];
        for (int i = 0; i < MATERIAL_FLOATS; i++) {
            out[i] = space.loadFloat(mb + i * 4L);
        }
        return out;
    }
}
