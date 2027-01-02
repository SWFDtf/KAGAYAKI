package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6062}: Szene mit schneller Kamerarotation erhält eine Warnung.
 */
class XrSceneComfortAnalyzerTest {

    private final XrSceneComfortAnalyzer analyzer = new XrSceneComfortAnalyzer();

    @Test
    void calmSceneScoresPerfectAndIsComfortable() {
        List<XrSceneComfortAnalyzer.CameraKeyframe> frames = List.of(
                new XrSceneComfortAnalyzer.CameraKeyframe(0.0, XrPose.IDENTITY),
                new XrSceneComfortAnalyzer.CameraKeyframe(2.0, XrPose.IDENTITY),
                new XrSceneComfortAnalyzer.CameraKeyframe(4.0, XrPose.at(0.0f, 0.0f, -0.2f)));
        XrSceneComfortAnalyzer.ComfortReport report = analyzer.analyze(frames, List.of());

        assertEquals(100, report.score());
        assertTrue(report.warnings().isEmpty());
        assertTrue(report.comfortable());
    }

    @Test
    void fastCameraRotationTriggersWarningAndLowersScore() {
        Quaternionf rot = new Quaternionf().rotationY((float) Math.toRadians(120.0));
        XrPose rotated = new XrPose(0.0f, 0.0f, 0.0f, rot.x, rot.y, rot.z, rot.w);
        List<XrSceneComfortAnalyzer.CameraKeyframe> frames = List.of(
                new XrSceneComfortAnalyzer.CameraKeyframe(0.0, XrPose.IDENTITY),
                new XrSceneComfortAnalyzer.CameraKeyframe(1.0, rotated));

        XrSceneComfortAnalyzer.ComfortReport report = analyzer.analyze(frames, List.of());

        assertFalse(report.comfortable());
        assertTrue(report.score() < 100);
        assertTrue(report.warnings().stream()
                .anyMatch(w -> "FAST_ROTATION".equals(w.code())
                        && w.severity() == XrSceneComfortAnalyzer.Severity.CRITICAL));
    }

    @Test
    void horizonRollAndIntenseEffectsAreFlagged() {
        Quaternionf rolled = new Quaternionf().rotationZ((float) Math.toRadians(20.0));
        XrPose rollPose = new XrPose(0.0f, 0.0f, 0.0f, rolled.x, rolled.y, rolled.z, rolled.w);
        List<XrSceneComfortAnalyzer.CameraKeyframe> frames = List.of(
                new XrSceneComfortAnalyzer.CameraKeyframe(0.0, XrPose.IDENTITY),
                new XrSceneComfortAnalyzer.CameraKeyframe(2.0, rollPose));
        List<XrSceneComfortAnalyzer.EffectSample> effects = List.of(
                new XrSceneComfortAnalyzer.EffectSample(1.5, "shake", 0.9f));

        XrSceneComfortAnalyzer.ComfortReport report = analyzer.analyze(frames, effects);

        assertTrue(report.warnings().stream().anyMatch(w -> "HORIZON_ROLL".equals(w.code())));
        assertTrue(report.warnings().stream().anyMatch(w -> "INTENSE_EFFECT".equals(w.code())));
        assertFalse(report.comfortable());
    }

    @Test
    void rejectsUnsortedKeyframes() {
        List<XrSceneComfortAnalyzer.CameraKeyframe> bad = List.of(
                new XrSceneComfortAnalyzer.CameraKeyframe(1.0, XrPose.IDENTITY),
                new XrSceneComfortAnalyzer.CameraKeyframe(1.0, XrPose.IDENTITY));
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(bad, List.of()));
    }
}
