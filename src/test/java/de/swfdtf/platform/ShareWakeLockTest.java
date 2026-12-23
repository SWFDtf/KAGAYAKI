package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die reine Java-Seite der Teilen-Anbindung ({@code #5578}) und der Wake-Lock-Anbindung ({@code #5579}).
 *
 * <p>Belegt werden PNG-Prüfung, Übergabe des Anhangs an ein Teilen-Menü sowie Anforderung und Freigabe des
 * Wake-Locks beim Start und Pausieren des Auto-Modus. Das native Share-Sheet unter Android und
 * {@code navigator.wakeLock} im Browser sind damit nicht belegt.
 */
class ShareWakeLockTest {

    private static final byte[] PNG_HEADER = {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    @Test
    void shareRequestPassesPngAttachmentToShareSheet() {
        ScreenshotShareRequest request = ScreenshotShareRequest.of("screen.png", PNG_HEADER);
        List<ScreenshotShareRequest> presented = new ArrayList<>();

        request.shareVia(presented::add);

        assertEquals(1, presented.size());
        assertEquals("screen.png", presented.get(0).fileName());
        assertEquals("image/png", ScreenshotShareRequest.MIME_TYPE);
        assertArrayEquals(PNG_HEADER, presented.get(0).png());
    }

    @Test
    void shareRequestRejectsNonPngAndUnsafeNames() {
        byte[] notPng = "JPEG-DATA".getBytes(StandardCharsets.US_ASCII);
        assertThrows(IllegalArgumentException.class, () -> ScreenshotShareRequest.of("screen.png", notPng));
        assertThrows(IllegalArgumentException.class, () -> ScreenshotShareRequest.of("screen.jpg", PNG_HEADER));
        assertThrows(IllegalArgumentException.class, () -> ScreenshotShareRequest.of("../screen.png", PNG_HEADER));
        assertThrows(IllegalArgumentException.class, () -> ScreenshotShareRequest.of("a\\b.png", PNG_HEADER));
    }

    @Test
    void shareRequestCopiesPayloadSoCallerCannotChangeIt() {
        byte[] source = PNG_HEADER.clone();
        ScreenshotShareRequest request = ScreenshotShareRequest.of("screen.png", source);
        source[0] = 0;
        request.png()[1] = 0;

        assertEquals((byte) 0x89, request.png()[0]);
        assertEquals((byte) 'P', request.png()[1]);
    }

    @Test
    void wakeLockIsRequestedOnAutoStartAndReleasedOnPause() {
        AtomicInteger requests = new AtomicInteger();
        AtomicInteger releases = new AtomicInteger();
        AutoModeWakeLock lock = new AutoModeWakeLock(() -> {
            requests.incrementAndGet();
            return releases::incrementAndGet;
        });

        lock.autoModeStarted();
        lock.autoModeStarted();
        assertEquals(1, requests.get());
        assertTrue(lock.isHeld());

        lock.paused();
        lock.paused();
        assertEquals(1, releases.get());
        assertFalse(lock.isHeld());

        lock.autoModeStarted();
        assertEquals(2, requests.get());
        assertTrue(lock.isHeld());
    }

    @Test
    void wakeLockPauseWithoutStartDoesNothing() {
        AtomicInteger releases = new AtomicInteger();
        AutoModeWakeLock lock = new AutoModeWakeLock(() -> releases::incrementAndGet);

        lock.paused();

        assertEquals(0, releases.get());
        assertFalse(lock.isHeld());
    }
}
