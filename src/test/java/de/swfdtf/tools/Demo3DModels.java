package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Erzeugt die Modelle von {@code 3d-dem/}: Kristall und goldener Schluessel, je ein Netz mit flachen Flaechen und
 * einer Schleifen-Animation {@code idle} (drehen und schweben). {@code Demo3DGameTest} prueft, dass die abgelegten
 * Dateien dem Generator entsprechen; {@link #main} schreibt sie neu.
 */
public final class Demo3DModels {

    private static final float SECONDS = 3;

    private Demo3DModels() {
    }

    /**
     * Schreibt die Modelle nach {@code 3d-dem/assets/models/}.
     *
     * @param args ungenutzt
     * @throws IOException wenn nicht geschrieben werden kann
     */
    public static void main(String[] args) throws IOException {
        Path folder = Files.createDirectories(Path.of("3d-dem", "assets", "models"));
        Files.write(folder.resolve("kristall.glb"), kristall());
        Files.write(folder.resolve("schluessel.glb"), schluessel());
    }

    static byte[] kristall() {
        List<float[]> triangles = new ArrayList<>();
        float[][] ring = {{0.3f, 0, 0}, {0, 0, -0.3f}, {-0.3f, 0, 0}, {0, 0, 0.3f}};
        for (int i = 0; i < 4; i++) {
            float[] a = ring[i];
            float[] b = ring[(i + 1) % 4];
            triangles.add(new float[] {a[0], 0, a[2], b[0], 0, b[2], 0, 0.5f, 0});
            triangles.add(new float[] {b[0], 0, b[2], a[0], 0, a[2], 0, -0.5f, 0});
        }
        return glb("kristall", triangles, new float[] {0.12f, 0.6f, 1, 1});
    }

    static byte[] schluessel() {
        List<float[]> triangles = new ArrayList<>();
        // Ring aus vier Stegen, darunter Schaft und zwei Barte.
        box(triangles, -0.22f, 0.36f, 0.22f, 0.46f);
        box(triangles, -0.22f, 0.02f, 0.22f, 0.12f);
        box(triangles, -0.22f, 0.12f, -0.12f, 0.36f);
        box(triangles, 0.12f, 0.12f, 0.22f, 0.36f);
        box(triangles, -0.05f, -0.5f, 0.05f, 0.02f);
        box(triangles, 0.05f, -0.5f, 0.2f, -0.4f);
        box(triangles, 0.05f, -0.3f, 0.16f, -0.2f);
        return glb("schluessel", triangles, new float[] {1, 0.66f, 0.06f, 1});
    }

    /** Quader in der XY-Ebene, 0,1 tief. */
    private static void box(List<float[]> out, float x0, float y0, float x1, float y1) {
        float z0 = -0.05f;
        float z1 = 0.05f;
        quad(out, new float[] {x0, y0, z1}, new float[] {x1, y0, z1}, new float[] {x1, y1, z1},
                new float[] {x0, y1, z1});
        quad(out, new float[] {x1, y0, z0}, new float[] {x0, y0, z0}, new float[] {x0, y1, z0},
                new float[] {x1, y1, z0});
        quad(out, new float[] {x1, y0, z1}, new float[] {x1, y0, z0}, new float[] {x1, y1, z0},
                new float[] {x1, y1, z1});
        quad(out, new float[] {x0, y0, z0}, new float[] {x0, y0, z1}, new float[] {x0, y1, z1},
                new float[] {x0, y1, z0});
        quad(out, new float[] {x0, y1, z1}, new float[] {x1, y1, z1}, new float[] {x1, y1, z0},
                new float[] {x0, y1, z0});
        quad(out, new float[] {x0, y0, z0}, new float[] {x1, y0, z0}, new float[] {x1, y0, z1},
                new float[] {x0, y0, z1});
    }

    private static void quad(List<float[]> out, float[] a, float[] b, float[] c, float[] d) {
        out.add(new float[] {a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2]});
        out.add(new float[] {a[0], a[1], a[2], c[0], c[1], c[2], d[0], d[1], d[2]});
    }

    private static byte[] glb(String name, List<float[]> triangles, float[] color) {
        int count = triangles.size() * 3;
        int keys = 9;
        int positions = count * 12;
        int length = positions * 2 + keys * (4 + 16 + 12);
        ByteBuffer bin = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
        float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (float[] t : triangles) {
            for (int i = 0; i < 9; i++) {
                bin.putFloat(t[i]);
                min[i % 3] = Math.min(min[i % 3], t[i]);
                max[i % 3] = Math.max(max[i % 3], t[i]);
            }
        }
        for (float[] t : triangles) {
            float ux = t[3] - t[0];
            float uy = t[4] - t[1];
            float uz = t[5] - t[2];
            float vx = t[6] - t[0];
            float vy = t[7] - t[1];
            float vz = t[8] - t[2];
            float nx = uy * vz - uz * vy;
            float ny = uz * vx - ux * vz;
            float nz = ux * vy - uy * vx;
            float size = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            for (int i = 0; i < 3; i++) {
                bin.putFloat(nx / size).putFloat(ny / size).putFloat(nz / size);
            }
        }
        for (int k = 0; k < keys; k++) {
            bin.putFloat(SECONDS * k / (keys - 1));
        }
        for (int k = 0; k < keys; k++) {
            double half = Math.PI * k / (keys - 1);
            bin.putFloat(0).putFloat((float) StrictMath.sin(half)).putFloat(0).putFloat((float) StrictMath.cos(half));
        }
        for (int k = 0; k < keys; k++) {
            bin.putFloat(0).putFloat(0.95f + 0.15f * (float) StrictMath.sin(2 * Math.PI * k / (keys - 1))).putFloat(0);
        }
        int times = positions * 2;
        int turns = times + keys * 4;
        int moves = turns + keys * 16;
        String json = "{\"asset\":{\"version\":\"2.0\",\"generator\":\"Demo3DModels\"},"
                + "\"scene\":0,\"scenes\":[{\"nodes\":[0]}],"
                + "\"nodes\":[{\"name\":\"" + name + "\",\"mesh\":0,\"translation\":[0,0.95,0]}],"
                + "\"meshes\":[{\"primitives\":[{\"attributes\":{\"POSITION\":0,\"NORMAL\":1},\"material\":0,"
                + "\"mode\":4}]}],"
                + "\"materials\":[{\"pbrMetallicRoughness\":{\"baseColorFactor\":" + list(color)
                + ",\"metallicFactor\":0,\"roughnessFactor\":1},\"doubleSided\":true}],"
                + "\"animations\":[{\"name\":\"idle\",\"samplers\":[{\"input\":2,\"output\":3},"
                + "{\"input\":2,\"output\":4}],\"channels\":["
                + "{\"sampler\":0,\"target\":{\"node\":0,\"path\":\"rotation\"}},"
                + "{\"sampler\":1,\"target\":{\"node\":0,\"path\":\"translation\"}}]}],"
                + "\"accessors\":[" + accessor(0, count, "VEC3", ",\"min\":" + list(min) + ",\"max\":" + list(max))
                + "," + accessor(1, count, "VEC3", "")
                + "," + accessor(2, keys, "SCALAR", ",\"min\":[0],\"max\":[" + SECONDS + "]")
                + "," + accessor(3, keys, "VEC4", "") + "," + accessor(4, keys, "VEC3", "") + "],"
                + "\"bufferViews\":[" + view(0, positions) + "," + view(positions, positions) + ","
                + view(times, keys * 4) + "," + view(turns, keys * 16) + "," + view(moves, keys * 12) + "],"
                + "\"buffers\":[{\"byteLength\":" + length + "}]}";
        byte[] text = json.getBytes(StandardCharsets.UTF_8);
        int padded = text.length + 3 & ~3;
        ByteBuffer out = ByteBuffer.allocate(12 + 8 + padded + 8 + length).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(0x46546C67).putInt(2).putInt(out.capacity());
        out.putInt(padded).putInt(0x4E4F534A).put(text);
        while (out.position() < 20 + padded) {
            out.put((byte) ' ');
        }
        out.putInt(length).putInt(0x004E4942).put(bin.array());
        return out.array();
    }

    private static String accessor(int view, int count, String type, String extra) {
        return "{\"bufferView\":" + view + ",\"componentType\":5126,\"count\":" + count + ",\"type\":\"" + type
                + "\"" + extra + "}";
    }

    private static String view(int offset, int length) {
        return "{\"buffer\":0,\"byteOffset\":" + offset + ",\"byteLength\":" + length + "}";
    }

    private static String list(float[] values) {
        StringBuilder out = new StringBuilder("[");
        for (float value : values) {
            out.append(out.length() > 1 ? "," : "").append(String.format(Locale.ROOT, "%.4f", value));
        }
        return out.append(']').toString();
    }
}
