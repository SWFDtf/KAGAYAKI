package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless-Belege für {@code #5604}; die Dialogszene der Engine prüft {@code EInkDialogueGpuTest}. */
class EInkRefreshTest {

    private static EInkImage solid(int size, int value) {
        byte[] data = new byte[size * size];
        Arrays.fill(data, (byte) value);
        return new EInkImage(size, size, data);
    }

    @Test
    void ditheringKeepsBrightnessAndUsesOnlyTwoLevels() {
        ByteBuffer rgba = ByteBuffer.allocate(64 * 64 * 4);
        while (rgba.hasRemaining()) {
            rgba.put((byte) 128);
        }
        EInkImage image = new EInkRenderProfile(2).convert(rgba, 64, 64, false);
        long sum = 0;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                assertTrue(image.at(x, y) == 0 || image.at(x, y) == 255);
                sum += image.at(x, y);
            }
        }
        assertEquals(128, sum / 4096.0, 8);
    }

    @Test
    void fastWaveformGhostsButControllerDoesNot() {
        EInkImage black = solid(64, 0);
        EInkImage white = solid(64, 255);
        EInkPanelSimulator naive = new EInkPanelSimulator(64, 64, 0.2);
        naive.drive(black, 0, 0, 64, 64, EInkPanelSimulator.Waveform.FAST);
        naive.drive(white, 0, 0, 64, 64, EInkPanelSimulator.Waveform.FAST);
        assertTrue(naive.maxGhost(white) > 5, "Simulator muss Ghosting zeigen können");

        EInkPanelSimulator panel = new EInkPanelSimulator(64, 64, 0.2);
        EInkRefreshController controller = new EInkRefreshController(panel, 100);
        for (EInkImage frame : new EInkImage[]{black, white, black, white}) {
            controller.show(frame);
            assertEquals(0.0, panel.maxGhost(frame));
        }
        assertEquals(0, controller.show(white));
    }
}
