package de.swfdtf.xr;

import de.swfdtf.core.BlockingLoopFrameDriver;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Referenzräume und Neuzentrierung ({@code #6028}). */
class XrSpacesTest {

    private static final float DISTANCE = 2.0f;

    private static XrPose head(float x, float y, float z, float yawDeg, float pitchDeg, float rollDeg) {
        Quaternionf q = new Quaternionf().rotationYXZ((float) Math.toRadians(yawDeg),
                (float) Math.toRadians(pitchDeg), (float) Math.toRadians(rollDeg));
        return new XrPose(x, y, z, q.x, q.y, q.z, q.w);
    }

    @Test
    void recenterPutsStageInFrontOfPlayerFromAnyHeadPose() {
        for (int yaw = -180; yaw < 180; yaw += 30) {
            for (int pitch : new int[] {-90, -60, -20, 0, 35, 90}) {
                for (int roll : new int[] {-25, 0, 40}) {
                    XrPose h = head(1.3f, 1.7f, -0.8f, yaw, pitch, roll);
                    XrSpaces spaces = new XrSpaces(DISTANCE, 1.6f);
                    spaces.recenter(h);
                    // Kopf in Szenenkoordinaten: genau DISTANCE vor der Bühne, Höhe über dem Boden unverändert.
                    XrPose scene = spaces.toScene(h);
                    String at = yaw + "/" + pitch + "/" + roll;
                    assertEquals(0, scene.px(), 1e-4, at);
                    assertEquals(1.7f, scene.py(), 1e-4, at);
                    assertEquals(DISTANCE, scene.pz(), 1e-4, at);
                    // Die horizontale Blickrichtung zeigt exakt auf die Bühne, auch bei geneigtem, gerolltem Kopf.
                    if (Math.abs(pitch) < 90) {
                        Vector3f forward = new Quaternionf(scene.qx(), scene.qy(), scene.qz(), scene.qw())
                                .transform(new Vector3f(0, 0, -1));
                        forward.y = 0;
                        assertEquals(-1, forward.normalize().z, 1e-4, at);
                    }
                }
            }
        }
    }

    @Test
    void referenceSpacesExpressPosesAsDefined() {
        XrSpaces spaces = new XrSpaces(DISTANCE, 1.6f);
        XrPose h = head(1, 1.5f, 2, 90, 0, 0);
        XrPose point = XrPose.at(0, 1.5f, 2);
        assertEquals(point, spaces.locate(point, h, XrReferenceSpace.STAGE));
        assertEquals(-0.1f, spaces.locate(point, h, XrReferenceSpace.LOCAL).py(), 1e-5);
        // 90° nach links gedreht: der Punkt 1 m in −X liegt geradeaus.
        XrPose view = spaces.locate(point, h, XrReferenceSpace.VIEW);
        assertArrayEquals(new float[] {0, 0, -1}, new float[] {view.px(), view.py(), view.pz()}, 1e-5f);
        spaces.recenter(h);
        XrPose local = spaces.locate(point, h, XrReferenceSpace.LOCAL);
        assertArrayEquals(new float[] {0, 0, -1}, new float[] {local.px(), local.py(), local.pz()}, 1e-5f);
        assertEquals(point, spaces.locate(point, h, XrReferenceSpace.STAGE));
        assertEquals(view, spaces.locate(point, h, XrReferenceSpace.VIEW));
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void recenterDuringSessionLeavesSceneLogicUntouched() {
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        runtime.setHeadPose(head(0.5f, 1.6f, 0.5f, 120, -10, 5));
        XrSpaces spaces = new XrSpaces(DISTANCE, 1.6f);
        float[] actor = {0.25f, 0, -0.5f};
        int[] logicTicks = {0};
        List<XrPose> sceneEyes = new ArrayList<>();
        XrSession[] session = new XrSession[1];
        session[0] = new XrSession(runtime, "recenter", (frame, views, image) -> {
            logicTicks[0]++;
            actor[0] += 0.001f;
            if (frame == 5) {
                float[] before = actor.clone();
                int ticks = logicTicks[0];
                spaces.recenter(headOf(views));
                assertArrayEquals(before, actor);
                assertEquals(ticks, logicTicks[0]);
            }
            sceneEyes.add(spaces.toScene(views).get(0).pose());
            if (frame >= 10) {
                session[0].requestExit();
            }
        });
        session[0].open();
        session[0].run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));
        assertEquals(0, runtime.errorCount());
        assertEquals(0.25f + 0.001f * logicTicks[0], actor[0], 1e-5);
        XrPose after = sceneEyes.get(sceneEyes.size() - 1);
        assertEquals(-SimulatedXrRuntime.IPD / 2, after.px(), 0.01);
        assertEquals(DISTANCE, after.pz(), 0.01);
    }

    private static XrPose headOf(List<XrView> views) {
        XrPose l = views.get(0).pose();
        XrPose r = views.get(1).pose();
        return new XrPose((l.px() + r.px()) / 2, (l.py() + r.py()) / 2, (l.pz() + r.pz()) / 2,
                l.qx(), l.qy(), l.qz(), l.qw());
    }
}
