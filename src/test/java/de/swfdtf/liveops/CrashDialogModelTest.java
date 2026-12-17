package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5833}: Ohne Klick auf „Senden“ wird kein Bericht übertragen (Netzwerk-Mock-Test).
 */
class CrashDialogModelTest {

    private static CrashReport report() {
        return new CrashReport(7L, CrashReport.Kind.UNCAUGHT_EXCEPTION, "", 5000L, "1.0.0", "21", "Mac OS X",
                "aarch64", "main", "java.lang.IllegalStateException: x", "stack", List.of("ch02.vjava:118 main"),
                List.of("INFO Start"));
    }

    private static ConsentGatedTransport gateWithConsent(List<byte[]> network, AtomicInteger calls) {
        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.CRASH_REPORTS, 1000L);
        return new ConsentGatedTransport(consent, request -> {
            calls.incrementAndGet();
            network.add(request.body());
            return new byte[] {1};
        });
    }

    @Test
    void discardTransmitsNothing() throws IOException {
        List<byte[]> network = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        CrashDialogModel dialog = new CrashDialogModel(report());
        dialog.setComment("Absturz beim Kampf");

        Optional<byte[]> response = dialog.choose(CrashDialogModel.Choice.DISCARD, gateWithConsent(network, calls));

        assertTrue(response.isEmpty());
        assertEquals(0, calls.get(), "kein Netzwerkaufruf ohne „Senden“");
        assertTrue(network.isEmpty());
    }

    @Test
    void noSendWithoutChoiceEvenWhenPreviewed() throws IOException {
        List<byte[]> network = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        CrashDialogModel dialog = new CrashDialogModel(report());
        dialog.setComment("Kommentar");
        Properties preview = new Properties();
        preview.load(new StringReader(dialog.previewText()));
        assertEquals("ch02.vjava:118 main", preview.getProperty("scriptStack.0"), "Skriptzeile in der Vorschau");
        assertEquals("Kommentar", preview.getProperty("userComment"), "Kommentar in der Vorschau");
        assertEquals(0, calls.get(), "Vorschau allein überträgt nichts");
        assertTrue(network.isEmpty());
    }

    @Test
    void sendTransmitsExactlyThePreviewedBytesOnce() throws IOException {
        List<byte[]> network = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        CrashDialogModel dialog = new CrashDialogModel(report());
        dialog.setComment("Kommentar");
        byte[] previewed = dialog.payload();

        Optional<byte[]> response = dialog.choose(CrashDialogModel.Choice.SEND, gateWithConsent(network, calls));

        assertTrue(response.isPresent());
        assertEquals(1, calls.get());
        assertArrayEquals(previewed, network.get(0));
        assertEquals(dialog.previewText(), new String(network.get(0), StandardCharsets.UTF_8));
    }

    @Test
    void sendWithoutConsentTransmitsNothing() throws IOException {
        List<byte[]> network = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        ConsentGatedTransport gate = new ConsentGatedTransport(new ConsentManager(1), request -> {
            calls.incrementAndGet();
            network.add(request.body());
            return new byte[0];
        });
        CrashDialogModel dialog = new CrashDialogModel(report());

        assertTrue(dialog.choose(CrashDialogModel.Choice.SEND, gate).isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void decisionIsTakenOnlyOnce() throws IOException {
        List<byte[]> network = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        CrashDialogModel dialog = new CrashDialogModel(report());
        ConsentGatedTransport gate = gateWithConsent(network, calls);
        dialog.choose(CrashDialogModel.Choice.DISCARD, gate);
        assertThrows(IllegalStateException.class, () -> dialog.choose(CrashDialogModel.Choice.SEND, gate));
        assertFalse(calls.get() > 0);
    }

    @Test
    void commentIsCleanedAndLimited() {
        CrashDialogModel dialog = new CrashDialogModel(report());
        dialog.setComment("a\u0007b" + "x".repeat(2000));
        assertEquals(CrashDialogModel.MAX_COMMENT_CHARS, dialog.comment().length());
        assertFalse(dialog.comment().contains("\u0007"));
    }
}
