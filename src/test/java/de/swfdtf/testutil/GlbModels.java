package de.swfdtf.testutil;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Erzeugt gültige glTF-2.0-Binärdateien (GLB) ohne Fremdbibliothek. Die Geometrie ist ein Würfel mit Kantenlänge 1
 * um den Ursprung; pro Seite werden eigene Vertices mit Normalen geschrieben.
 */
public final class GlbModels {

    private static final int FLOAT = 5126;
    private static final int UNSIGNED_SHORT = 5123;
    private static final int ARRAY_BUFFER = 34962;
    private static final int ELEMENT_ARRAY_BUFFER = 34963;
    private static final int GLB_MAGIC = 0x46546C67;
    private static final int CHUNK_JSON = 0x4E4F534A;
    private static final int CHUNK_BIN = 0x004E4942;

    private static final float[] FACE_POSITIONS = {
        // +X
        0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f,
        // -X
        -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f,
        // +Y
        -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
        // -Y
        -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f,
        // +Z
        -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
        // -Z
        0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
    };
    private static final float[] FACE_NORMALS = {
        1, 0, 0, -1, 0, 0, 0, 1, 0, 0, -1, 0, 0, 0, 1, 0, 0, -1,
    };
    private static final float[] FACE_UVS = {0, 1, 1, 1, 1, 0, 0, 0};
    private static final int[] FACE_INDICES = {0, 1, 2, 0, 2, 3};

    private GlbModels() {
    }

    /**
     * Texturierter Würfel: POSITION, NORMAL, TEXCOORD_0, Indizes, ein Material mit {@code baseColorFactor}
     * {@code [0.8, 0.4, 0.2, 1]} und eine eingebettete 4x4-PNG-Textur (Schachbrett).
     *
     * @return GLB-Bytes
     */
    public static byte[] texturedCube() {
        byte[] png = checkerPng();
        String json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"GlbModels\"},"
                + "\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
                + "\"nodes\":[{\"name\":\"cube\",\"mesh\":0}],"
                + "\"meshes\":[{\"name\":\"cube\",\"primitives\":[{\"attributes\":"
                + "{\"POSITION\":0,\"NORMAL\":1,\"TEXCOORD_0\":2},\"indices\":3,\"material\":0,\"mode\":4}]}],"
                + "\"materials\":[{\"name\":\"crate\",\"pbrMetallicRoughness\":{"
                + "\"baseColorFactor\":[0.8,0.4,0.2,1],\"baseColorTexture\":{\"index\":0},"
                + "\"metallicFactor\":0,\"roughnessFactor\":1}}],"
                + "\"textures\":[{\"source\":0}],"
                + "\"images\":[{\"bufferView\":4,\"mimeType\":\"image/png\"}],"
                + "\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":" + FLOAT + ",\"count\":24,\"type\":\"VEC3\","
                + "\"min\":[-0.5,-0.5,-0.5],\"max\":[0.5,0.5,0.5]},"
                + "{\"bufferView\":1,\"componentType\":" + FLOAT + ",\"count\":24,\"type\":\"VEC3\"},"
                + "{\"bufferView\":2,\"componentType\":" + FLOAT + ",\"count\":24,\"type\":\"VEC2\"},"
                + "{\"bufferView\":3,\"componentType\":" + UNSIGNED_SHORT + ",\"count\":36,\"type\":\"SCALAR\"}],"
                + "\"bufferViews\":[" + view(0, 288, ARRAY_BUFFER) + "," + view(288, 288, ARRAY_BUFFER) + ","
                + view(576, 192, ARRAY_BUFFER) + "," + view(768, 72, ELEMENT_ARRAY_BUFFER) + ","
                + "{\"buffer\":0,\"byteOffset\":840,\"byteLength\":" + png.length + "}],"
                + "\"buffers\":[{\"byteLength\":" + (840 + png.length) + "}]}";
        ByteBuffer bin = ByteBuffer.allocate(840 + png.length).order(ByteOrder.LITTLE_ENDIAN);
        putCube(bin, true);
        bin.position(840).put(png);
        return glb(json, bin.array());
    }

    /**
     * Tisch aus Platte und vier Beinen: ein Wurzelknoten mit fünf Kindknoten, jeder mit Translation und Skalierung
     * (Platte {@code (0, 0.75, 0)}, Beine an den Ecken der Platte). Alle Knoten teilen sich einen Würfel-Mesh und ein
     * Holz-Material ohne Textur.
     *
     * @return GLB-Bytes
     */
    public static byte[] table() {
        String json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"GlbModels\"},"
                + "\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
                + "\"nodes\":["
                + "{\"name\":\"table\",\"children\":[1,2,3,4,5],\"translation\":[0,0,0]},"
                + "{\"name\":\"top\",\"mesh\":0,\"translation\":[0,0.75,0],\"scale\":[1.2,0.05,0.8]},"
                + "{\"name\":\"leg_front_left\",\"mesh\":0,\"translation\":[-0.55,0.375,-0.35],"
                + "\"scale\":[0.05,0.75,0.05]},"
                + "{\"name\":\"leg_front_right\",\"mesh\":0,\"translation\":[0.55,0.375,-0.35],"
                + "\"scale\":[0.05,0.75,0.05]},"
                + "{\"name\":\"leg_back_left\",\"mesh\":0,\"translation\":[-0.55,0.375,0.35],"
                + "\"scale\":[0.05,0.75,0.05]},"
                + "{\"name\":\"leg_back_right\",\"mesh\":0,\"translation\":[0.55,0.375,0.35],"
                + "\"scale\":[0.05,0.75,0.05]}],"
                + "\"meshes\":[{\"name\":\"box\",\"primitives\":[{\"attributes\":{\"POSITION\":0,\"NORMAL\":1},"
                + "\"indices\":2,\"material\":0,\"mode\":4}]}],"
                + "\"materials\":[{\"name\":\"wood\",\"pbrMetallicRoughness\":{"
                + "\"baseColorFactor\":[0.55,0.35,0.2,1],\"metallicFactor\":0,\"roughnessFactor\":0.8}}],"
                + "\"accessors\":["
                + "{\"bufferView\":0,\"componentType\":" + FLOAT + ",\"count\":24,\"type\":\"VEC3\","
                + "\"min\":[-0.5,-0.5,-0.5],\"max\":[0.5,0.5,0.5]},"
                + "{\"bufferView\":1,\"componentType\":" + FLOAT + ",\"count\":24,\"type\":\"VEC3\"},"
                + "{\"bufferView\":2,\"componentType\":" + UNSIGNED_SHORT + ",\"count\":36,\"type\":\"SCALAR\"}],"
                + "\"bufferViews\":[" + view(0, 288, ARRAY_BUFFER) + "," + view(288, 288, ARRAY_BUFFER) + ","
                + view(576, 72, ELEMENT_ARRAY_BUFFER) + "],"
                + "\"buffers\":[{\"byteLength\":648}]}";
        ByteBuffer bin = ByteBuffer.allocate(648).order(ByteOrder.LITTLE_ENDIAN);
        putCube(bin, false);
        return glb(json, bin.array());
    }

    private static String view(int offset, int length, int target) {
        return "{\"buffer\":0,\"byteOffset\":" + offset + ",\"byteLength\":" + length + ",\"target\":" + target + "}";
    }

    /** Schreibt Positionen (0), Normalen (288), UVs (576, nur texturiert) und Indizes (768 bzw. 576). */
    private static void putCube(ByteBuffer bin, boolean textured) {
        for (float v : FACE_POSITIONS) {
            bin.putFloat(v);
        }
        for (int face = 0; face < 6; face++) {
            for (int corner = 0; corner < 4; corner++) {
                bin.putFloat(FACE_NORMALS[face * 3]).putFloat(FACE_NORMALS[face * 3 + 1])
                        .putFloat(FACE_NORMALS[face * 3 + 2]);
            }
        }
        if (textured) {
            for (int face = 0; face < 6; face++) {
                for (float uv : FACE_UVS) {
                    bin.putFloat(uv);
                }
            }
        }
        int indexOffset = textured ? 768 : 576;
        bin.position(indexOffset);
        for (int face = 0; face < 6; face++) {
            for (int index : FACE_INDICES) {
                bin.putShort((short) (face * 4 + index));
            }
        }
        bin.position(0);
    }

    private static byte[] checkerPng() {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                image.setRGB(x, y, ((x + y) % 2 == 0 ? Color.WHITE : Color.DARK_GRAY).getRGB());
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    /** Baut den GLB-Container: Header, JSON-Chunk (mit Leerzeichen aufgefüllt), BIN-Chunk (mit Nullen aufgefüllt). */
    private static byte[] glb(String json, byte[] bin) {
        byte[] jsonBytes = pad(json.getBytes(StandardCharsets.UTF_8), (byte) ' ');
        byte[] binBytes = pad(bin, (byte) 0);
        int total = 12 + 8 + jsonBytes.length + 8 + binBytes.length;
        ByteBuffer out = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(GLB_MAGIC).putInt(2).putInt(total);
        out.putInt(jsonBytes.length).putInt(CHUNK_JSON).put(jsonBytes);
        out.putInt(binBytes.length).putInt(CHUNK_BIN).put(binBytes);
        return out.array();
    }

    private static byte[] pad(byte[] data, byte filler) {
        int padded = (data.length + 3) & ~3;
        byte[] out = new byte[padded];
        Arrays.fill(out, filler);
        System.arraycopy(data, 0, out, 0, data.length);
        return out;
    }
}
