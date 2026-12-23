package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch04A5CameraTest {

    private enum Mode { Idle, Aiming, Choice }

    private static VirtualCamera camera(String name, double x, double fov) {
        return new VirtualCamera(name, 0, new VirtualCamera.State(new Vec3(x, 0, 0), Quat.IDENTITY, fov, 10, 2.8));
    }

    private static List<VirtualCamera.State> run() {
        Mode[] mode = {Mode.Idle};
        StateDrivenCamera director = new StateDrivenCamera(() -> mode[0])
                .bind("Idle", camera("wide", 0, 60), CameraBrain.BlendCurve.CUT, 0)
                .bind("Aiming", camera("aim", 4, 30), CameraBrain.BlendCurve.LINEAR, 1.0);
        List<VirtualCamera.State> out = new ArrayList<>();
        for (int frame = 0; frame < 20; frame++) {
            if (frame == 2) {
                mode[0] = Mode.Aiming;
            }
            if (frame == 16) {
                mode[0] = Mode.Choice;
            }
            out.add(director.update(0.1));
        }
        return out;
    }

    @Test
    void stateChangeTriggersBoundBlendProfileDeterministically() {
        List<VirtualCamera.State> a = run();
        assertEquals(a, run());
        assertEquals(60, a.get(1).fovDegrees(), 1e-9);
        assertEquals(45, a.get(6).fovDegrees(), 1e-9);
        assertEquals(2, a.get(6).position().x(), 1e-9);
        assertEquals(30, a.get(19).fovDegrees(), 1e-9);
    }

    @Test
    void lookTargetTransitionHasContinuousAngularVelocity() {
        List<DollyTrack.Waypoint> points = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            points.add(new DollyTrack.Waypoint(new Vec3(i * 4, i % 2, 0), i == 2 ? 3 : 1, i == 3 ? 15 : 0, t -> t * t));
        }
        DollyTrack track = new DollyTrack(points, List.of(
                new DollyTrack.LookKey(2, new Vec3(6, 0, -5), 1),
                new DollyTrack.LookKey(3, new Vec3(16, 3, -4), 1)));
        double step = 0.01;
        double previousRate = -1;
        double maxRate = 0;
        double maxJump = 0;
        for (double s = step; s <= track.length(); s += step) {
            double dot = track.lookDirection(s - step).dot(track.lookDirection(s));
            double rate = Math.acos(Math.min(1, dot)) / step;
            if (previousRate >= 0) {
                maxJump = Math.max(maxJump, Math.abs(rate - previousRate));
            }
            previousRate = rate;
            maxRate = Math.max(maxRate, rate);
        }
        assertTrue(maxRate > 0.1, "Blick schwenkt");
        assertTrue(maxJump < 0.02, "Sprung der Winkelgeschwindigkeit " + maxJump + " bei max " + maxRate);
        double at2 = track.distanceOfWaypoint(2);
        assertEquals(3, track.speedAt(at2), 1e-6);
        assertTrue(track.advance(0, 0.5) > 0.4);
        Vec3 up = track.stateAt(track.distanceOfWaypoint(3), 40).rotation().rotate(Vec3.UNIT_Y);
        assertTrue(Math.abs(up.x()) + Math.abs(up.z()) > 0.1, "Dutch Angle wirkt");
    }
}
