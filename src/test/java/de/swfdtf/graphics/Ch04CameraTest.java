package de.swfdtf.graphics;

import de.swfdtf.math.DollySpline;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kamera-Ziele des Kapitels 4 ({@code #1658}-{@code #1665}). */
class Ch04CameraTest {

    private static VirtualCamera.State state(Vec3 position, double fov) {
        return new VirtualCamera.State(position, Quat.IDENTITY, fov, 5.0, 2.8);
    }

    private static VirtualCamera camera(String name, int priority, Vec3 position) {
        return new VirtualCamera(name, priority, state(position, 60.0));
    }

    private static double[] screen(VirtualCamera.State s, Vec3 point, double aspect) {
        Vec3 c = s.rotation().inverseRotate(point.sub(s.position()));
        double tanY = Math.tan(Math.toRadians(s.fovDegrees()) * 0.5);
        return new double[] {0.5 + 0.5 * c.x() / (-c.z() * tanY * aspect), 0.5 - 0.5 * c.y() / (-c.z() * tanY)};
    }

    @Test
    void composerTracksMovingTargetOnThirdLine() {
        double aspect = 16.0 / 9.0;
        CameraAimComposer composer = new CameraAimComposer(1.0 / 3.0, 2.0 / 3.0, aspect, 0.3);
        VirtualCamera.State s = state(new Vec3(0, 2, 0), 55.0);
        Vec3 start = new Vec3(-4, 1, -10);
        s = composer.update(s, start, 1.0 / 60);
        assertTrue(Math.abs(screen(s, start, aspect)[0] - 1.0 / 3.0) > 0.01, "gedämpft, kein Sprung");
        for (int i = 1; i <= 360; i++) {
            Vec3 target = start.add(new Vec3(i * 1.5 / 60, 0, 0));
            s = composer.update(s, target, 1.0 / 60);
            if (i > 240) {
                double[] p = screen(s, target, aspect);
                assertEquals(1.0 / 3.0, p[0], 0.003);
                assertEquals(2.0 / 3.0, p[1], 0.003);
            }
        }
    }

    @Test
    void dollyFollowsPlayerThroughBentAlleyContinuously() {
        DollySpline spline = DollySpline.catmullRom(
                new double[] {0, 0, 0, 10, 0, 0, 18, 0, 4, 20, 0, 12, 20, 0, 22}, 3, 64);
        DollyCameraTracker tracker = new DollyCameraTracker(spline, -2.0, new Vec3(0, 3, 0), 1.0);
        Vec3 previous = null;
        double previousDistance = 0.0;
        for (int i = 0; i <= 400; i++) {
            double[] p = spline.positionAtDistance(spline.length() * i / 400.0, new double[3]);
            Vec3 cam = tracker.update(new Vec3(p[0] - 0.8, 0, p[2] + 0.8));
            assertTrue(tracker.distance() >= previousDistance - 0.2, "kein Rücksprung");
            previousDistance = tracker.distance();
            if (previous != null) {
                assertTrue(cam.sub(previous).length() < 0.3, "stetig bei " + i);
            }
            assertEquals(3.0, cam.y(), 1e-9);
            previous = cam;
        }
        assertTrue(previousDistance > spline.length() - 2.0);
    }

    @Test
    void freeLookPassesThreeRingsContinuouslyDifferentiable() {
        FreeLookRig.Ring bottom = new FreeLookRig.Ring(3, -0.5, 70);
        FreeLookRig.Ring middle = new FreeLookRig.Ring(6, 1.5, 55);
        FreeLookRig.Ring top = new FreeLookRig.Ring(2, 5, 40);
        FreeLookRig rig = new FreeLookRig(bottom, middle, top, -40, 60);
        assertEquals(bottom, rig.ringAt(-40));
        assertEquals(middle, rig.ringAt(10));
        assertEquals(top, rig.ringAt(60));
        double h = 1e-5;
        FreeLookRig.Ring a = rig.ringAt(10 - h);
        FreeLookRig.Ring b = rig.ringAt(10 + h);
        assertEquals((middle.radius() - a.radius()) / h, (b.radius() - middle.radius()) / h, 1e-3);
        assertEquals((middle.height() - a.height()) / h, (b.height() - middle.height()) / h, 1e-3);
        assertEquals((middle.fovDegrees() - a.fovDegrees()) / h, (b.fovDegrees() - middle.fovDegrees()) / h, 1e-3);
        double fov = rig.ringAt(-40).fovDegrees();
        for (double pitch = -40; pitch <= 60; pitch += 0.5) {
            double next = rig.state(Vec3.ZERO, 30, pitch).fovDegrees();
            assertTrue(Math.abs(next - fov) < 0.5, "kein FOV-Sprung");
            fov = next;
        }
    }

    @Test
    void clearShotSwitchesWithinCooldownWhenBehindPillar() {
        VirtualCamera front = camera("front", 1, new Vec3(0, 0, 10));
        VirtualCamera side = camera("side", 0, new Vec3(10, 0, 0));
        ClearShotSelector.Occlusion pillar = (from, to) -> from.z() > 5 && Math.abs(to.x()) < 1.0;
        ClearShotSelector selector = new ClearShotSelector(List.of(front, side), pillar, 0.5);
        assertSame(front, selector.update(new Vec3(3, 0, 0), 0.1));
        assertSame(side, selector.update(Vec3.ZERO, 0.1));
        for (int i = 0; i < 20; i++) {
            assertSame(side, selector.update(Vec3.ZERO, 0.1), "kein Flattern");
        }
        ClearShotSelector both = new ClearShotSelector(List.of(front, side),
                (from, to) -> to.x() > 0 ? from.x() > 5 : from.z() > 5, 0.5);
        assertSame(side, both.update(new Vec3(-1, 0, 0), 0.1));
        double occluded = 0.0;
        while (both.update(new Vec3(1, 0, 0), 0.1) == side) {
            occluded += 0.1;
        }
        assertTrue(occluded <= 0.5 + 1e-9);
    }

    @Test
    void impulsesOutsideDissipationDistanceHaveExactlyNoEffect() {
        CameraImpulse.Listener listener = new CameraImpulse.Listener();
        listener.emit(new CameraImpulse.Source(Vec3.ZERO, new Vec3(1, 2, 3), new Vec3(0.1, 0.2, 0.3), 1.0, 8, 20));
        for (double d : new double[] {20.0, 20.001, 500.0}) {
            CameraImpulse.Offset o = listener.offset(new Vec3(d, 0, 0));
            assertEquals(Vec3.ZERO, o.position());
            assertEquals(Vec3.ZERO, o.rotation());
            VirtualCamera.State s = state(new Vec3(d, 0, 0), 60);
            assertSame(s, listener.apply(s));
        }
        double near = listener.offset(new Vec3(2, 0, 0)).position().length();
        double far = listener.offset(new Vec3(15, 0, 0)).position().length();
        assertTrue(near > far && far > 0.0);
        assertTrue(listener.offset(new Vec3(2, 0, 0)).rotation().length() > 0.0);
        listener.advance(0.5);
        assertTrue(listener.offset(new Vec3(2, 0, 0)).position().length() < near);
        listener.advance(0.6);
        assertEquals(Vec3.ZERO, listener.offset(new Vec3(2, 0, 0)).position());
    }

    private static void assertNearPlaneInside(VirtualCamera.State s, double aspect, double near,
                                              java.util.function.Predicate<Vec3> inside) {
        double hh = near * Math.tan(Math.toRadians(s.fovDegrees()) * 0.5);
        for (int i = 0; i < 4; i++) {
            Vec3 local = new Vec3((i & 1) == 0 ? -hh * aspect : hh * aspect, (i & 2) == 0 ? -hh : hh, -near);
            assertTrue(inside.test(s.position().add(s.rotation().rotate(local))));
        }
        assertTrue(inside.test(s.position()));
    }

    @Test
    void confinerKeepsNearPlaneInsideRoomAtMaximumFov() {
        CameraConfiner box = CameraConfiner.box(new Vec3(-5, 0, -5), new Vec3(5, 4, 5));
        for (int yaw = 0; yaw < 360; yaw += 15) {
            Quat q = Quat.fromAxisAngle(new Vec3(0, 1, 0), Math.toRadians(yaw))
                    .mul(Quat.fromAxisAngle(new Vec3(1, 0, 0), 0.4));
            VirtualCamera.State s = box.confine(new VirtualCamera.State(new Vec3(9, -3, 8), q, 170, 1, 2), 2.4, 0.1);
            assertEquals(170.0, s.fovDegrees(), "Sichtfeld bleibt maximal");
            assertNearPlaneInside(s, 2.4, 0.1,
                    p -> Math.abs(p.x()) <= 5 && p.y() >= 0 && p.y() <= 4 && Math.abs(p.z()) <= 5);
        }
        CameraConfiner triangle = CameraConfiner.polygon(new double[] {0, 0, 20, 0, 0, 5});
        VirtualCamera.State s = triangle.confine(state(new Vec3(40, -2, 1), 120), 1.78, 0.2);
        assertEquals(120.0, s.fovDegrees());
        assertNearPlaneInside(s, 1.78, 0.2, p -> p.x() >= 0 && p.y() >= 0 && p.x() / 20 + p.y() / 5 <= 1);
        CameraConfiner tiny = CameraConfiner.box(new Vec3(-0.2, -0.2, -0.2), new Vec3(0.2, 0.2, 0.2));
        VirtualCamera.State narrowed = tiny.confine(state(Vec3.ZERO, 175), 1.78, 0.1);
        assertTrue(narrowed.fovDegrees() < 175);
        assertNearPlaneInside(narrowed, 1.78, 0.1,
                p -> Math.abs(p.x()) <= 0.2 && Math.abs(p.y()) <= 0.2 && Math.abs(p.z()) <= 0.2);
    }

    @Test
    void mixingCameraBlendsNormalizedWeights() {
        Quat quarter = Quat.fromAxisAngle(new Vec3(0, 1, 0), Math.PI / 2);
        Quat negated = new Quat(-quarter.x(), -quarter.y(), -quarter.z(), -quarter.w());
        List<VirtualCamera> cameras = new ArrayList<>();
        cameras.add(camera("a", 0, Vec3.ZERO));
        cameras.add(new VirtualCamera("b", 0, new VirtualCamera.State(new Vec3(4, 2, 0), negated, 40, 5, 2.8)));
        for (int i = 2; i < 8; i++) {
            cameras.add(camera("c" + i, 0, new Vec3(100, 100, 100)));
        }
        MixingCamera mix = new MixingCamera(cameras);
        mix.setWeight(0, 0.5);
        mix.setWeight(1, 0.5);
        VirtualCamera.State s = mix.state();
        assertEquals(new Vec3(2, 1, 0), s.position());
        assertEquals(50.0, s.fovDegrees(), 1e-12);
        Quat half = Quat.fromAxisAngle(new Vec3(0, 1, 0), Math.PI / 4);
        assertEquals(1.0, Math.abs(s.rotation().dot(half)), 1e-12);
        mix.setWeight(0, 3);
        mix.setWeight(1, 3);
        assertEquals(new Vec3(2, 1, 0), mix.state().position());
        cameras.add(camera("nine", 0, Vec3.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new MixingCamera(cameras));
    }

    @Test
    void blendListRunsFourShotsOnTimeAndSignalsEndOnce() {
        VirtualCamera a = camera("a", 0, new Vec3(0, 0, 0));
        VirtualCamera b = camera("b", 0, new Vec3(10, 0, 0));
        VirtualCamera c = camera("c", 0, new Vec3(20, 0, 0));
        VirtualCamera d = camera("d", 0, new Vec3(40, 0, 0));
        List<BlendListCamera.Shot> shots = List.of(
                new BlendListCamera.Shot(a, 1.0, CameraBrain.BlendCurve.CUT, 0),
                new BlendListCamera.Shot(b, 1.0, CameraBrain.BlendCurve.EASE_IN_OUT, 2.0),
                new BlendListCamera.Shot(c, 1.0, CameraBrain.BlendCurve.CUT, 5.0),
                new BlendListCamera.Shot(d, 0.5, CameraBrain.BlendCurve.LINEAR, 1.0));
        AtomicInteger ends = new AtomicInteger();
        BlendListCamera list = new BlendListCamera(shots, ends::incrementAndGet);
        assertEquals(6.5, list.duration(), 1e-12);
        double[][] expected = {
            {0.5, 0}, {1.5, 1.5625}, {2.0, 5}, {3.5, 10}, {4.0, 20}, {4.5, 20}, {5.5, 30}, {6.25, 40}};
        double now = 0.0;
        for (double[] e : expected) {
            double x = list.update(e[0] - now).position().x();
            now = e[0];
            assertEquals(e[1], x, 1e-9, "t=" + e[0]);
        }
        assertEquals(0, ends.get());
        list.update(0.25);
        list.update(3.0);
        assertEquals(1, ends.get());
        assertTrue(list.isFinished());
        BlendListCamera fine = new BlendListCamera(shots, () -> { });
        for (int i = 0; i < 149; i++) {
            fine.update(0.01);
        }
        assertEquals(1.5625, fine.update(0.01).position().x(), 1e-6);
    }
}
