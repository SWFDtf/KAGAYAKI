package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reine Mathematik-Belege der Kapitel-4-Grafikziele. */
class Ch04GraphicsMathTest {

    @Test
    void snowFillsJointsBeforeStoneTops() {
        assertEquals(0f, SnowHeightSplat.snowCoverage(0f, 0f), 1e-6f);
        assertTrue(SnowHeightSplat.snowCoverage(0.3f, 0.1f) > 0.99f);
        assertTrue(SnowHeightSplat.snowCoverage(0.3f, 0.8f) < 0.01f);
        assertEquals(1f, SnowHeightSplat.snowCoverage(1f, 1f), 1e-6f);
    }

    @Test
    void triplanarWeightsPickTheFacingProjection() {
        assertArrayEquals(new double[] {1, 0, 0}, TriplanarMapping.weights(1, 0, 0, 4), 1e-12);
        assertArrayEquals(new double[] {0, 1, 0}, TriplanarMapping.weights(0, 2, 0, 4), 1e-12);
    }

    @Test
    void surfacesUnderRoofGetNoSnow() {
        WeatherSurfaceOverlay weather = new WeatherSurfaceOverlay(0, 0, 0.5f, 8, 8);
        weather.addOccluder(0, 0, 2, 4, 3);
        assertEquals(0.0f, weather.snowMask(1, 0, 1, 1, 1));
        assertEquals(1.0f, weather.snowMask(3, 0, 1, 1, 1), 1e-6f);
        assertEquals(1.0f, weather.snowMask(1, 3, 1, 1, 1), 1e-6f);
    }

    @Test
    void draggingEdgeHandleChangesExtentsOnly() {
        Vector3f center = new Vector3f(1, 2, 3);
        Quaternionf rotation = new Quaternionf().rotationY(0.6f);
        InfluenceVolumeGizmo gizmo = new InfluenceVolumeGizmo(center, rotation, new Vector3f(1, 1, 1), 0.5f);
        InfluenceVolumeGizmo.Edge edge = new InfluenceVolumeGizmo.Edge(1, 1, 1);
        Vector3f[] s = gizmo.edgeSegment(edge, false);
        Vector3f mid = new Vector3f(s[0]).add(s[1]).mul(0.5f);
        Vector3f eye = new Vector3f(mid).add(0, 0, 10);
        assertNotNull(gizmo.pick(eye, new Vector3f(mid).sub(eye), 0.05f));
        Vector3f before = gizmo.falloffPreview().get(0);
        // Kante entlang Y: Querachsen sind Z und X
        gizmo.drag(edge, rotation.transform(new Vector3f(3, 0, 2)).add(center));
        assertEquals(center, gizmo.center());
        assertEquals(3f, gizmo.extents().x, 1e-5f);
        assertEquals(1f, gizmo.extents().y, 0f);
        assertEquals(2f, gizmo.extents().z, 1e-5f);
        assertTrue(gizmo.falloffPreview().get(0).distance(before) > 0.5f);
        InfluenceVolumeGizmo portal = new InfluenceVolumeGizmo(center, rotation, new Vector3f(1, 2, 0), 0f);
        portal.drag(new InfluenceVolumeGizmo.Edge(1, 1, 1), rotation.transform(new Vector3f(4, 0, 1)).add(center));
        assertEquals(0f, portal.extents().z, 0f);
        assertEquals(4f, portal.extents().x, 1e-5f);
    }

    private static float headYaw(PoseBuffer pose) {
        Quaternionf q = new Quaternionf();
        for (int bone = 1; bone <= 2; bone++) {
            q.mul(new Quaternionf(pose.get(3, 0, bone), pose.get(4, 0, bone), pose.get(5, 0, bone),
                    pose.get(6, 0, bone)));
        }
        Vector3f f = q.transform(new Vector3f(0, 0, 1));
        return (float) Math.toDegrees(Math.atan2(f.x, f.z));
    }

    private static void animate(PoseBuffer pose) {
        pose.setBindPose(0);
        Quaternionf q = new Quaternionf().rotationY((float) Math.toRadians(10));
        pose.setBone(0, 1, 0, 1, 0, q.x, q.y, q.z, q.w, 1, 1, 1);
    }

    @Test
    void headYawNeverExceedsLimitAndBlendsBack() {
        float[] bind = new float[30];
        for (int b = 0; b < 3; b++) {
            bind[b * 10 + 6] = 1;
            bind[b * 10 + 7] = 1;
            bind[b * 10 + 8] = 1;
            bind[b * 10 + 9] = 1;
        }
        float[] inverse = new float[48];
        for (int b = 0; b < 3; b++) {
            new Matrix4f().get(inverse, b * 16);
        }
        SkeletonAsset skeleton = new SkeletonAsset("npc", new String[] {"root", "neck", "head"},
                new int[] {-1, 0, 1}, bind, inverse);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        HeadLookAtLayer layer = new HeadLookAtLayer(70, 8);
        float previous = 10;
        for (int frame = 0; frame < 600; frame++) {
            animate(pose);
            // Ziel wandert rundum, auch hinter die Figur
            layer.apply(pose, 0, 1, 2, 1f / 60, true, frame * 0.05f);
            float yaw = headYaw(pose);
            assertTrue(Math.abs(yaw) <= 70.01f, "yaw " + yaw);
            assertTrue(Math.abs(yaw - previous) < 25f, "Sprung " + previous + " -> " + yaw);
            previous = yaw;
        }
        for (int frame = 0; frame < 120; frame++) {
            animate(pose);
            layer.apply(pose, 0, 1, 2, 1f / 60, false, 0);
            float yaw = headYaw(pose);
            assertTrue(Math.abs(yaw - previous) < 12f, "weiches Ausblenden");
            previous = yaw;
        }
        assertEquals(0f, layer.weight());
        assertEquals(10f, previous, 1e-3f);
    }

    @Test
    void feetRestOnDifferentStairSteps() {
        FootPlacementIk3D ik = new FootPlacementIk3D(0.45, 0.43, 0.08);
        FootPlacementIk3D.Ground stairs = (x, z) -> new FootPlacementIk3D.Hit(x < 0 ? 0.0 : 0.18,
                new Vector3d(0, 1, 0));
        Vector3d left = new Vector3d(-0.1, 0.96, 0.05);
        Vector3d right = new Vector3d(0.1, 0.96, -0.02);
        FootPlacementIk3D.Result result = ik.solve(left, right, stairs);
        assertTrue(result.pelvisOffset() <= 0);
        assertSole(left, result.pelvisOffset(), result.left(), 0.0);
        assertSole(right, result.pelvisOffset(), result.right(), 0.18);
    }

    private static void assertSole(Vector3d hip, double offset, FootPlacementIk3D.Leg leg, double stepY) {
        Quaterniond thigh = new Quaterniond(leg.hip());
        Vector3d p = thigh.transform(new Vector3d(0, -0.45, 0)).add(hip).add(0, offset, 0);
        Quaterniond shin = new Quaterniond(thigh).mul(leg.knee());
        p.add(shin.transform(new Vector3d(0, -0.43, 0)));
        Quaterniond foot = new Quaterniond(shin).mul(leg.ankle());
        p.add(foot.transform(new Vector3d(0, -0.08, 0)));
        assertEquals(stepY, p.y, 0.002);
        assertEquals(hip.x, p.x, 0.002);
        assertEquals(hip.z, p.z, 0.002);
    }

    @Test
    void lensDistortionIsExactlyInvertible() {
        for (double focal : new double[] {14, 35, 85}) {
            LensEffectsPass.Lens lens = LensEffectsPass.Lens.forFocalLength(focal, 1, 16.0 / 9);
            for (double x = -16.0 / 9; x <= 16.0 / 9; x += 0.37) {
                for (double y = -1; y <= 1; y += 0.29) {
                    double[] source = LensEffectsPass.toSource(lens, x, y);
                    assertArrayEquals(new double[] {x, y},
                            LensEffectsPass.toOutput(lens, source[0], source[1]), 1e-12);
                }
            }
        }
    }

    @Test
    void skinShadowShiftsTowardsRedViolet() {
        ToonRampShading toon = new ToonRampShading(new float[] {0, 0, 1, 1}, new float[] {0.78f, 0.45f, 0.62f});
        float[] skin = {0.92f, 0.72f, 0.62f};
        float[] shadow = toon.shade(skin, -1, new float[3], 0);
        float max = Math.max(shadow[0], Math.max(shadow[1], shadow[2]));
        float min = Math.min(shadow[0], Math.min(shadow[1], shadow[2]));
        // Rot dominiert, Blau über Grün: Farbton zwischen 300 und 360 Grad, klar gesättigt
        assertTrue(shadow[0] > shadow[2] && shadow[2] > shadow[1]);
        assertTrue((max - min) / max > 0.4f);
        assertArrayEquals(skin, toon.shade(skin, 1, new float[3], 0), 1e-6f);
    }
}
