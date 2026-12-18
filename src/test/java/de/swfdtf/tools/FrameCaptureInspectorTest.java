package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für Frame-Capture, Dekodierung und Viewer ({@code #4645}). */
class FrameCaptureInspectorTest {

    private static final int DRAWS_A = 120;
    private static final int DRAWS_B = 80;

    private static void press(UiNodeProbe root, TextButton button) {
        Rect2f b = button.getBounds();
        root.press(b.x() + b.width() / 2, b.y() + b.height() / 2);
    }

    /** Hilfsklasse, damit {@code press} ohne Zugriff auf geschützte Methoden auskommt. */
    private record UiNodeProbe(FrameCaptureInspector inspector) {
        void press(float x, float y) {
            inspector.dispatchMouseDown(x, y, 0);
            inspector.dispatchMouseUp(x, y, 0);
        }
    }

    private static float[] colorOf(int draw) {
        return new float[] {draw % 7 / 6.0f, draw % 11 / 10.0f, draw % 13 / 12.0f};
    }

    /** Zeichnet {@code cols × rows} Rechtecke der Kantenlänge {@code cell} Pixel; Draw {@code i} in Zelle {@code i}. */
    private static RenderCommandBuffer grid(int cols, int rows, int cell, int width, int height) {
        RenderCommandBuffer buffer = new RenderCommandBuffer();
        buffer.clear(0f, 0f, 0f, 1f).blend(RenderBlendMode.REPLACE);
        for (int i = 0; i < cols * rows; i++) {
            float x0 = ndc(i % cols * cell, width);
            float x1 = ndc(i % cols * cell + cell, width);
            float y0 = ndc(i / cols * cell, height);
            float y1 = ndc(i / cols * cell + cell, height);
            float[] c = colorOf(i);
            buffer.drawTriangles(
                    x0, y0, c[0], c[1], c[2], 1f, x1, y0, c[0], c[1], c[2], 1f, x1, y1, c[0], c[1], c[2], 1f,
                    x0, y0, c[0], c[1], c[2], 1f, x1, y1, c[0], c[1], c[2], 1f, x0, y1, c[0], c[1], c[2], 1f);
        }
        return buffer;
    }

    private static float ndc(int pixel, int size) {
        return pixel * 2.0f / size - 1.0f;
    }

    private static FrameCapture captureFrame(CapturingRenderDevice device, RenderTarget a, RenderTarget b) {
        device.beginCapture("test-frame");
        device.submit(grid(12, 10, 10, 120, 100), a);
        device.submit(grid(8, 10, 8, 64, 80), b);
        return device.endCapture();
    }

    private static boolean machineIsQuiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    @Test
    void decodesEveryFormatFromRawBytes() {
        float[] px = new float[4];
        AttachmentFormat.RGBA8_UNORM.decode(new byte[] {0, (byte) 255, 51, 102}, 0, px);
        assertArrayEq(new float[] {0f, 1f, 0.2f, 0.4f}, px, 1e-6f);
        AttachmentFormat.BGRA8_UNORM.decode(new byte[] {51, 0, (byte) 255, 102}, 0, px);
        assertArrayEq(new float[] {1f, 0f, 0.2f, 0.4f}, px, 1e-6f);
        AttachmentFormat.RGBA8_SRGB.decode(new byte[] {(byte) 188, 0, (byte) 255, (byte) 128}, 0, px);
        assertEquals(0.5f, px[0], 0.004f);
        assertEquals(0f, px[1], 0f);
        assertEquals(1f, px[2], 1e-6f);
        assertEquals(128 / 255f, px[3], 1e-6f);
        AttachmentFormat.R8_UNORM.decode(new byte[] {(byte) 255}, 0, px);
        assertArrayEq(new float[] {1f, 0f, 0f, 1f}, px, 0f);
        AttachmentFormat.RG8_UNORM.decode(new byte[] {(byte) 255, 51}, 0, px);
        assertArrayEq(new float[] {1f, 0.2f, 0f, 1f}, px, 1e-6f);

        ByteBuffer half = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : new float[] {0.25f, -1.5f, 65504f, 0.0009765625f, 3.0f, 0.5f, 7.0f, 1.0f}) {
            half.putShort(Float.floatToFloat16(v));
        }
        AttachmentFormat.RGBA16F.decode(half.array(), 0, px);
        assertArrayEq(new float[] {0.25f, -1.5f, 65504f, 0.0009765625f}, px, 0f);
        AttachmentFormat.RGBA16F.decode(half.array(), 1, px);
        assertArrayEq(new float[] {3.0f, 0.5f, 7.0f, 1.0f}, px, 0f);
        AttachmentFormat.R16F.decode(half.array(), 2, px);
        assertEquals(65504f, px[0], 0f);

        ByteBuffer wide = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : new float[] {1.5f, -2.25f, 1e6f, 0.125f, 42.5f}) {
            wide.putFloat(v);
        }
        AttachmentFormat.RGBA32F.decode(wide.array(), 0, px);
        assertArrayEq(new float[] {1.5f, -2.25f, 1e6f, 0.125f}, px, 0f);
        AttachmentFormat.R32F.decode(wide.array(), 4, px);
        assertEquals(42.5f, px[0], 0f);
        AttachmentFormat.DEPTH32F.decode(wide.array(), 3, px);
        assertArrayEq(new float[] {0.125f, 0.125f, 0.125f, 1f}, px, 0f);
    }

    private static void assertArrayEq(float[] expected, float[] actual, float delta) {
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], delta, "Kanal " + i);
        }
    }

    @Test
    void captureOfA200DrawFrameIsFastAndEveryAttachmentIsDecodedCorrectly() {
        CapturingRenderDevice device = new CapturingRenderDevice(new Gl33RenderDevice());
        long best = Long.MAX_VALUE;
        FrameCapture capture = null;
        RenderTarget a = null;
        RenderTarget b = null;
        for (int run = 0; run < 5; run++) {
            a = device.createRenderTarget(120, 100, RenderTargetFormat.RGBA8);
            b = device.createRenderTarget(64, 80, RenderTargetFormat.RGBA16F);
            capture = captureFrame(device, a, b);
            best = Math.min(best, capture.captureNanos());
        }
        System.out.printf("FrameCapture: 200 Draws in %.2f ms (best of 5)%n", best / 1e6);
        if (machineIsQuiet()) {
            assertTrue(best < 2_000_000_000L, "Capture dauerte " + best / 1e6 + " ms");
        }
        assertEquals(DRAWS_A + DRAWS_B, capture.drawCount());
        assertEquals(0, capture.dispatchCount());
        assertEquals(2, capture.passes().size());

        FrameCaptureInspector inspector = new FrameCaptureInspector(capture);
        inspector.layout(new Rect2f(0, 0, 1200, 700));
        verifyAttachment(inspector, 0, a, 12, 10, 10, 3e-3f);
        verifyAttachment(inspector, 1, b, 8, 10, 8, 2e-3f);
    }

    /** Wählt den Pass-Eintrag, klickt das Attachment und vergleicht jeden Pixel mit Gerät und Soll-Farbe. */
    private static void verifyAttachment(FrameCaptureInspector inspector, int pass, RenderTarget target, int cols,
                                         int rows, int cell, float tolerance) {
        int entry = 0;
        for (int p = 0; p < pass; p++) {
            entry += 1 + inspector.capture().passes().get(p).commands().size();
        }
        inspector.selectEntry(entry);
        inspector.layout(new Rect2f(0, 0, 1200, 700));
        assertEquals(1, inspector.attachmentButtons().size());
        FrameCapture.DecodedImage image = inspector.selectAttachment(0);
        assertEquals("color", image.name());
        assertEquals(target.width(), image.width());
        assertEquals(target.height(), image.height());
        float[] device = target.pixels();
        for (int i = 0; i < device.length; i++) {
            assertEquals(device[i], image.values()[i], 0f, "Wert " + i);
        }
        for (int i = 0; i < cols * rows; i++) {
            int px = i % cols * cell + cell / 2;
            int py = i / cols * cell + cell / 2;
            float[] want = colorOf(i);
            float[] got = image.pixel(px, py);
            for (int c = 0; c < 3; c++) {
                assertEquals(want[c], got[c], tolerance, "Draw " + i + " Kanal " + c);
            }
            assertEquals(1f, got[3], 0f);
        }
    }

    @Test
    void clickingRowsAndAttachmentsInTheViewerInspectsTheRightSnapshot() {
        CapturingRenderDevice device = new CapturingRenderDevice(new Gl33RenderDevice());
        RenderTarget a = device.createRenderTarget(120, 100, RenderTargetFormat.RGBA8);
        RenderTarget b = device.createRenderTarget(64, 80, RenderTargetFormat.RGBA16F);
        FrameCapture capture = captureFrame(device, a, b);
        FrameCaptureInspector inspector = new FrameCaptureInspector(capture);
        UiNodeProbe probe = new UiNodeProbe(inspector);
        inspector.layout(new Rect2f(0, 0, 1000, 520));
        assertEquals(2 + 200, inspector.entryCount());
        assertTrue(inspector.visibleRows().size() < inspector.entryCount(), "Liste ist virtualisiert");
        assertEquals("Pass 0: submit 0", inspector.visibleRows().get(0));

        // erste sichtbare Zeile (Pass 0) per Mausklick wählen, dann das Attachment
        List<TextButton> buttons = inspector.getChildren().stream().filter(TextButton.class::isInstance)
                .map(TextButton.class::cast).toList();
        press(probe, buttons.get(0));
        assertTrue(inspector.infoText().startsWith("Pass 0: submit 0 - 1 Attachments"), inspector.infoText());
        press(probe, inspector.attachmentButtons().get(0));
        assertEquals("color", inspector.selectedImage().name());
        assertEquals(AttachmentFormat.RGBA8_UNORM, inspector.selectedImage().format());
        assertEquals(colorOf(15)[1], inspector.probe(3 * 10 + 5, 1 * 10 + 5)[1], 3e-3f);

        // zum zweiten Pass scrollen: Mausrad im Listenbereich
        for (int i = 0; i < 50 && !inspector.visibleRows().contains("Pass 1: submit 1"); i++) {
            inspector.dispatchMouseScroll(50f, 50f, -1.0);
        }
        assertTrue(inspector.firstVisibleEntry() > 0);
        int index = inspector.visibleRows().indexOf("Pass 1: submit 1");
        List<TextButton> rows = inspector.getChildren().stream().filter(TextButton.class::isInstance)
                .map(TextButton.class::cast).toList();
        press(probe, rows.get(index));
        press(probe, inspector.attachmentButtons().get(0));
        assertEquals(AttachmentFormat.RGBA16F, inspector.selectedImage().format());
        assertEquals(64, inspector.selectedImage().width());
        assertEquals(colorOf(9)[2], inspector.probe(1 * 8 + 4, 1 * 8 + 4)[2], 2e-3f);
        assertTrue(inspector.infoText().contains("RGBA16F 64x80"), inspector.infoText());
    }

    @Test
    void snapshotsAfterIndividualDrawsShowTheIntermediateState() {
        // „GPU“: Leinwand 8x1 R8, jeder Draw malt Pixel i auf 255
        byte[] canvas = new byte[8];
        FrameCapture.AttachmentDesc desc = new FrameCapture.AttachmentDesc("mask", AttachmentFormat.R8_UNORM, 8, 1);
        FrameCaptureRecorder recorder = new FrameCaptureRecorder(1);
        recorder.beginFrame("intermediate");
        recorder.beginPass("paint", List.of(desc), d -> canvas.clone());
        for (int i = 0; i < 8; i++) {
            canvas[i] = (byte) 255;
            recorder.recordDraw("pixel " + i, 3, 1, List.of("mask"));
        }
        recorder.recordDispatch("blur", 4, 2, 1, List.of("mask"));
        recorder.endPass();
        FrameCapture capture = recorder.endFrame();
        assertEquals(8, capture.drawCount());
        assertEquals(1, capture.dispatchCount());

        FrameCaptureInspector inspector = new FrameCaptureInspector(capture);
        inspector.layout(new Rect2f(0, 0, 1000, 600));
        inspector.selectEntry(1 + 3);
        assertTrue(inspector.infoText().contains("nach Befehl 3"), inspector.infoText());
        FrameCapture.DecodedImage image = inspector.selectAttachment(0);
        for (int x = 0; x < 8; x++) {
            assertEquals(x <= 3 ? 1f : 0f, image.pixel(x, 0)[0], 0f, "Pixel " + x);
        }
        inspector.selectEntry(0);
        FrameCapture.DecodedImage end = inspector.selectAttachment(0);
        assertEquals(1f, end.pixel(7, 0)[0], 0f);
        assertEquals("  #8 Dispatch blur (8)", inspector.visibleRows().get(9));
    }

    @Test
    void recorderRejectsOutOfOrderCalls() {
        FrameCaptureRecorder recorder = new FrameCaptureRecorder(0);
        assertThrows(IllegalStateException.class, () -> recorder.recordDraw("x", 3, 1, List.of()));
        assertThrows(IllegalStateException.class, recorder::endFrame);
        recorder.beginFrame("f");
        assertThrows(IllegalStateException.class, recorder::endPass);
        recorder.beginPass("p", List.of(), d -> new byte[0]);
        assertThrows(IllegalStateException.class, recorder::endFrame);
        assertThrows(IllegalArgumentException.class, () -> new FrameCapture.Snapshot(
                new FrameCapture.AttachmentDesc("a", AttachmentFormat.RGBA8_UNORM, 2, 2), new byte[3]));
    }
}
