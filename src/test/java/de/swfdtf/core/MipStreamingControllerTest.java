package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link MipStreamingController} ({@code #1708}) auf CPU-Seite (ohne GL). */
class MipStreamingControllerTest {

    private static final int TEXTURE = 4096;
    private static final long BUDGET = 32L * 1024 * 1024;
    private static final double FRAME_MS = 1000.0 / 60.0;

    @Test
    void sceneEntryUsesFarLessThanHalfTheFullMipChainVram() {
        MipStreamingController controller = new MipStreamingController(BUDGET);
        for (int i = 0; i < 4; i++) {
            controller.register("pbr" + i, TEXTURE, TEXTURE);
        }

        assertEquals(13, controller.levelCount("pbr0"), "4K hat 13 Stufen");
        assertEquals(6, controller.baseLevel("pbr0"));
        assertTrue(controller.residentBytes() * 2 <= controller.fullBytes(),
                "residente Bytes " + controller.residentBytes() + " vs voll " + controller.fullBytes());
    }

    @Test
    void highMipsArriveWithinTwoHundredFiftyMillisecondsAtSixtyHz() {
        MipStreamingController controller = new MipStreamingController(BUDGET);
        for (int i = 0; i < 4; i++) {
            controller.register("pbr" + i, TEXTURE, TEXTURE);
            controller.request("pbr" + i, 1.0, TEXTURE * TEXTURE, true);
        }

        int frames = 0;
        while (!fullyStreamed(controller, 4) && frames < 1000) {
            controller.step();
            frames++;
        }

        assertTrue(fullyStreamed(controller, 4), "nach " + frames + " Frames nicht vollständig");
        assertTrue(frames * FRAME_MS < 250.0, frames + " Frames");
    }

    @Test
    void foregroundTextureLoadsBeforeDistantOne() {
        MipStreamingController controller = new MipStreamingController(BUDGET);
        controller.register("hero", TEXTURE, TEXTURE);
        controller.register("far", TEXTURE, TEXTURE);
        controller.request("far", 1000.0, 10.0, false);
        controller.request("hero", 1.0, TEXTURE * TEXTURE, true);

        List<MipStreamingController.Upload> first = controller.step();

        assertEquals("hero", first.get(0).texture());
        assertTrue(controller.baseLevel("hero") < controller.baseLevel("far"),
                "Vordergrund muss das Budget zuerst bekommen");
    }

    @Test
    void stepStaysWithinBudgetUnlessASingleLevelIsLargerThanIt() {
        long budget = 1L << 20;
        MipStreamingController controller = new MipStreamingController(budget);
        controller.register("hero", TEXTURE, TEXTURE);
        controller.request("hero", 1.0, TEXTURE * TEXTURE, true);

        int frames = 0;
        while (controller.baseLevel("hero") != 0 && frames < 500) {
            List<MipStreamingController.Upload> uploads = controller.step();
            long uploaded = 0;
            for (MipStreamingController.Upload upload : uploads) {
                uploaded += upload.bytes();
            }
            assertTrue(uploaded <= budget || uploads.size() == 1, "Schritt über dem Budget: " + uploaded);
            frames++;
            if (controller.baseLevel("hero") != 0) {
                controller.request("hero", 1.0, TEXTURE * TEXTURE, true);
            }
        }
        assertEquals(0, controller.baseLevel("hero"));
    }

    @Test
    void distantTextureNeedsNoUploadBecauseBaseLevelAlreadySuffices() {
        MipStreamingController controller = new MipStreamingController(BUDGET);
        controller.register("wall", TEXTURE, TEXTURE);
        controller.request("wall", 300.0, 1000.0, false);

        assertTrue(controller.step().isEmpty());
        assertEquals(6, controller.baseLevel("wall"));
    }

    @Test
    void invalidUseIsRejected() {
        MipStreamingController controller = new MipStreamingController(BUDGET);
        controller.register("a", 128, 128);
        assertThrows(IllegalArgumentException.class, () -> controller.register("a", 128, 128));
        assertThrows(IllegalArgumentException.class, () -> controller.request("missing", 1.0, 1.0, true));
        assertThrows(IllegalArgumentException.class, () -> new MipStreamingController(0L));
    }

    private static boolean fullyStreamed(MipStreamingController controller, int count) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add("pbr" + i);
        }
        for (String id : ids) {
            if (controller.baseLevel(id) != 0) {
                return false;
            }
        }
        return true;
    }
}
