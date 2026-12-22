package de.swfdtf.platform;

import de.swfdtf.platform.SceneFrameRatePolicy.FrameRateRange;
import de.swfdtf.platform.SceneFrameRatePolicy.Scene;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Bildratenwahl je Szene ({@code #5474} Android, {@code #5477} iOS) mit simulierten Gerätefähigkeiten.
 * Der Frame-Zähler auf einem echten 120-Hz-Gerät bzw. ProMotion-iPhone ist damit nicht belegt.
 */
class SceneFrameRatePolicyTest {

    private static final float[] DEVICE_120HZ = {60f, 90f, 120f};

    @Test
    void androidDialogueUsesSixtyAndAnimationUsesFullRateOnA120HzDevice() {
        assertEquals(60f, SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, DEVICE_120HZ));
        assertEquals(120f, SceneFrameRatePolicy.androidRateHz(Scene.ANIMATION, DEVICE_120HZ));
    }

    @Test
    void androidClampsToWhatTheDisplaySupports() {
        float[] sixtyOnly = {60f};
        assertEquals(60f, SceneFrameRatePolicy.androidRateHz(Scene.ANIMATION, sixtyOnly));
        float[] noSixty = {48f, 72f, 120f};
        assertEquals(72f, SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, noSixty));
        assertThrows(IllegalArgumentException.class,
                () -> SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, new float[0]));
    }

    @Test
    void requesterSendsOnlyWhenTheSceneChangesTheRate() {
        List<Float> sent = new ArrayList<>();
        FrameRateRequester<Float> requester = new FrameRateRequester<>(sent::add);

        assertTrue(requester.request(SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, DEVICE_120HZ)));
        assertFalse(requester.request(SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, DEVICE_120HZ)));
        assertTrue(requester.request(SceneFrameRatePolicy.androidRateHz(Scene.ANIMATION, DEVICE_120HZ)));
        assertTrue(requester.request(SceneFrameRatePolicy.androidRateHz(Scene.DIALOGUE, DEVICE_120HZ)));

        assertEquals(List.of(60f, 120f, 60f), sent);
        assertEquals(Float.valueOf(60f), requester.last());
    }

    @Test
    void iosProMotionAnimationRequestsOneHundredTwentyAndStaticScenesDrop() {
        assertEquals(new FrameRateRange(120, 120, 120), SceneFrameRatePolicy.iosRange(Scene.ANIMATION, 120));
        assertEquals(new FrameRateRange(10, 10, 10), SceneFrameRatePolicy.iosRange(Scene.STATIC, 120));
        assertEquals(new FrameRateRange(30, 60, 60), SceneFrameRatePolicy.iosRange(Scene.DIALOGUE, 120));
    }

    @Test
    void iosRangeIsClampedToTheDisplayMaximum() {
        assertEquals(new FrameRateRange(60, 60, 60), SceneFrameRatePolicy.iosRange(Scene.ANIMATION, 60));
        assertEquals(new FrameRateRange(20, 20, 20), SceneFrameRatePolicy.iosRange(Scene.DIALOGUE, 20));
        assertThrows(IllegalArgumentException.class, () -> SceneFrameRatePolicy.iosRange(Scene.STATIC, 0));
    }

    @Test
    void frameRateRangeRejectsInconsistentBounds() {
        assertThrows(IllegalArgumentException.class, () -> new FrameRateRange(60, 30, 30));
        assertThrows(IllegalArgumentException.class, () -> new FrameRateRange(0, 60, 60));
    }
}
