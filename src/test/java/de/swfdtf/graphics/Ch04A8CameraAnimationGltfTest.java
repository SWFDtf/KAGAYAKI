package de.swfdtf.graphics;

import com.google.gson.JsonParser;
import de.swfdtf.graphics.CameraAnimationGltf.Key;
import de.swfdtf.graphics.CameraAnimationGltf.Track;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CameraAnimationGltf} (Kapitel 4, Ziel #1800). */
class Ch04A8CameraAnimationGltfTest {

    private static final double TOL = 1.0e-3;
    private static final double YFOV = 0.9;

    private static final List<Key> RAIL = List.of(
            new Key(0.0, new Vec3(0.0, 1.6, 5.0), new Vec3(0.0, 0.0, -1.0)),
            new Key(1.25, new Vec3(2.0, 1.6, 3.0), new Vec3(1.0, 0.0, -1.0)),
            new Key(2.5, new Vec3(4.0, 2.0, 1.0), new Vec3(0.3, -0.2, -1.0)));

    @TempDir
    Path tempDir;

    @Test
    void ch04a8_1800_roundTripKeepsCameraPathTimesAndVerticalFovWithinTolerance() throws IOException {
        Path file = tempDir.resolve("rail.gltf");
        CameraAnimationGltf.write(file, YFOV, RAIL);

        Track track = CameraAnimationGltf.read(file);

        assertEquals(YFOV, track.yfovRadians(), TOL);
        assertEquals(RAIL.size(), track.keys().size());
        for (int i = 0; i < RAIL.size(); i++) {
            Key expected = RAIL.get(i);
            Key actual = track.keys().get(i);
            assertEquals(expected.time(), actual.time(), 1.0e-6);
            assertVecEquals(expected.position(), actual.position());
            assertVecEquals(expected.forward().normalize(), actual.forward());
        }
    }

    @Test
    void ch04a8_1800_parentNodeTransformIsEvaluatedOnImport() throws IOException {
        String json = CameraAnimationGltf.export(YFOV, RAIL);
        String withParent = json
                .replace("{\"name\":\"Camera\",\"camera\":0}",
                        "{\"name\":\"Rig\",\"children\":[1],\"translation\":[10.0,0.0,0.0]},"
                                + "{\"name\":\"Camera\",\"camera\":0}")
                .replace("\"node\":0", "\"node\":1");
        Path file = tempDir.resolve("parented.gltf");
        Files.writeString(file, withParent);

        Track track = CameraAnimationGltf.read(file);

        for (int i = 0; i < RAIL.size(); i++) {
            Vec3 base = RAIL.get(i).position();
            assertVecEquals(new Vec3(base.x() + 10.0, base.y(), base.z()), track.keys().get(i).position());
        }
    }

    @Test
    void ch04a8_1800_quaternionSignsStayContinuousAcrossKeys() {
        List<Key> flipping = List.of(
                new Key(0.0, Vec3.ZERO, new Vec3(0.0, 0.0, -1.0)),
                new Key(1.0, Vec3.ZERO, new Vec3(0.0, 0.0, 1.0)),
                new Key(2.0, Vec3.ZERO, new Vec3(0.0, 0.0, -1.0)));
        String json = CameraAnimationGltf.export(YFOV, flipping);
        ByteBuffer bin = binaryBuffer(json);
        int rotationOffset = 3 * 4 + 3 * 12;

        float[] previous = null;
        for (int i = 0; i < 3; i++) {
            float[] q = new float[4];
            for (int c = 0; c < 4; c++) {
                q[c] = bin.getFloat(rotationOffset + (i * 4 + c) * 4);
            }
            if (previous != null) {
                float dot = 0.0f;
                for (int c = 0; c < 4; c++) {
                    dot += q[c] * previous[c];
                }
                assertTrue(dot >= 0.0f, "Quaternionvorzeichen springt bei Key " + i);
            }
            previous = q;
        }
    }

    @Test
    void ch04a8_1800_invalidTracksAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CameraAnimationGltf.export(YFOV, List.of()));
        assertThrows(IllegalArgumentException.class, () -> CameraAnimationGltf.export(0.0, RAIL));
        assertThrows(IllegalArgumentException.class, () -> CameraAnimationGltf.export(YFOV, List.of(
                new Key(1.0, Vec3.ZERO, Vec3.UNIT_Z), new Key(1.0, Vec3.ZERO, Vec3.UNIT_Z))));
        assertThrows(IllegalArgumentException.class,
                () -> new Key(0.0, Vec3.ZERO, Vec3.ZERO));
    }

    private static ByteBuffer binaryBuffer(String json) {
        String uri = JsonParser.parseString(json).getAsJsonObject()
                .getAsJsonArray("buffers").get(0).getAsJsonObject().get("uri").getAsString();
        byte[] bytes = Base64.getDecoder().decode(uri.substring(uri.indexOf(',') + 1));
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static void assertVecEquals(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x(), actual.x(), TOL);
        assertEquals(expected.y(), actual.y(), TOL);
        assertEquals(expected.z(), actual.z(), TOL);
    }
}
