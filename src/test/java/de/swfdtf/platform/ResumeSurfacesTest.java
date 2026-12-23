package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die reine Java-Seite der Fortsetzen-Oberflächen ({@code #5574}–{@code #5577}).
 *
 * <p>Belegt werden Sprungliste, Handoff-Payload, Widget-Modell und Kurzbefehl-Aktion. Sprungliste im
 * Windows-Taskleistenmenü, Handoff an {@code NSUserActivity}, Android-Widget im Emulator und Siri-Kurzbefehl
 * sind damit nicht belegt.
 */
class ResumeSurfacesTest {

    private static ResumePoint save(String chapter, int line, long epochSecond) {
        return new ResumePoint(chapter, line, "Titel " + chapter, Instant.ofEpochSecond(epochSecond));
    }

    @Test
    void jumpListShowsThreeNewestSavesNewestFirst() {
        List<ResumePoint> saves = List.of(
                save("ch01", 1, 100),
                save("ch04", 40, 400),
                save("ch02", 2, 200),
                save("ch05", 50, 500),
                save("ch03", 3, 300));

        List<WindowsJumpList.Entry> entries = WindowsJumpList.recentEntries(saves);

        assertEquals(3, entries.size());
        assertEquals("Titel ch05", entries.get(0).title());
        assertEquals("Titel ch04", entries.get(1).title());
        assertEquals("Titel ch03", entries.get(2).title());
        assertEquals(URI.create("kagayaki://resume/ch05?line=50"), entries.get(0).link());
    }

    @Test
    void handoffActivityCarriesChapterIdAndLineIndex() {
        HandoffActivity activity = HandoffActivity.of(save("ch07", 412, 900));

        assertEquals("de.swfdtf.kagayaki.reading", HandoffActivity.ACTIVITY_TYPE);
        assertEquals("ch07", activity.userInfo().get(HandoffActivity.KEY_CHAPTER_ID));
        assertEquals(412, activity.userInfo().get(HandoffActivity.KEY_LINE_INDEX));
    }

    @Test
    void widgetTapTargetOpensLastSaveAndEmptyStateHasNoTarget() {
        ResumeWidgetModel model = ResumeWidgetModel.of(Optional.of(save("ch02", 7, 50)));
        assertEquals("ch02: Titel ch02", model.title());
        assertEquals(Optional.of(URI.create("kagayaki://resume/ch02?line=7")), model.tapTarget());

        ResumeWidgetModel empty = ResumeWidgetModel.of(Optional.empty());
        assertEquals(ResumeWidgetModel.EMPTY_TITLE, empty.title());
        assertTrue(empty.tapTarget().isEmpty());
    }

    @Test
    void appIntentLaunchesNewestSaveAndReportsEmptyState() {
        List<URI> opened = new ArrayList<>();
        ResumeAppIntent intent = new ResumeAppIntent(opened::add);

        assertFalse(intent.perform(List.of()));
        assertTrue(opened.isEmpty());

        assertTrue(intent.perform(List.of(save("ch01", 1, 10), save("ch06", 60, 600))));
        assertEquals(List.of(URI.create("kagayaki://resume/ch06?line=60")), opened);
    }

    @Test
    void deepLinkRoundTripsAndRejectsForeignOrMalformedLinks() {
        URI link = ResumeDeepLink.encode(save("ch09", 3, 1));
        assertEquals(Optional.of(new ResumeDeepLink.Target("ch09", 3)), ResumeDeepLink.decode(link));

        assertTrue(ResumeDeepLink.decode(URI.create("https://example.org/resume/ch09?line=3")).isEmpty());
        assertTrue(ResumeDeepLink.decode(URI.create("kagayaki://other/ch09?line=3")).isEmpty());
        assertTrue(ResumeDeepLink.decode(URI.create("kagayaki://resume/ch09?line=-1")).isEmpty());
        assertTrue(ResumeDeepLink.decode(URI.create("kagayaki://resume/ch09?line=abc")).isEmpty());
        assertTrue(ResumeDeepLink.decode(URI.create("kagayaki://resume/ch09")).isEmpty());
    }

    @Test
    void resumePointRejectsInvalidChapterIdAndNegativeLine() {
        assertThrows(IllegalArgumentException.class, () -> save("../etc", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> save("", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> save("ch01", -1, 1));
    }
}
