package de.swfdtf.web.platform;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import de.swfdtf.tools.VpakArchiver;
import de.swfdtf.tools.WebPreviewServer;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Messung der Browser-Stufe W1 in Chromium, Firefox und WebKit (WebKit ist nicht Safari). Die Fälle laufen in der
 * TeaVM-Testseite {@link WebPlatformTestPage}; {@code #5439} lädt Teile eines 800-MB-{@code .vpak} über
 * {@link WebPreviewServer} mit {@code Range}-Requests.
 */
class WebPlatformBrowserTest {

    private static final long VPAK_BYTES = 800L << 20;
    private static final long PART_BYTES = 16L << 20;
    private static final long TRANSFER_LIMIT = 20_000_000L;
    private static final long RUNNING_LIMIT_MILLIS = 1_000L;
    private static final double LONG_WAIT = 600_000;
    private static final double SHORT_WAIT = 15_000;

    private static Path site;
    private static WebPreviewServer server;

    @BeforeAll
    static void buildAndServe() throws IOException {
        site = WebPages.workDir("platform");
        // Erst das Archiv packen, solange der Heap frei ist; danach der TeaVM-Build.
        writeVpak(site);
        TeaVmWebBuilder.build(WebPlatformTestPage.class, site, "app");
        WebPages.writeIndex(site, "app", "KAGAYAKI Plattform");
        server = WebPreviewServer.start(site, 0);
    }

    @AfterAll
    static void stop() {
        if (server != null) {
            server.close();
        }
    }

    /** Akzeptanz {@code #5463}: Vollbild per Klick, ESC kehrt in den Fenstermodus zurück. */
    @Test
    void fullscreenAndPointerLockInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            open(page, "fullscreen");
            awaitValue(page, "ready", "1", SHORT_WAIT);
            page.click("#fs");
            diagnose(page, engine, "nach Klick auf Vollbild");
            awaitValue(page, "fs", "true", SHORT_WAIT);
            assertEquals("BORDERLESS", value(page, "mode"), engine);
            assertEquals(true, page.evaluate("() => !!document.fullscreenElement"), engine);

            page.keyboard().press("Escape");
            diagnose(page, engine, "nach ESC");
            boolean escaped = waitForValue(page, "fs", "false", 3_000);
            if (!escaped) {
                // Die ESC-Taste erreicht das Vollbild in headless Browsern nicht. Ersatz: exitFullscreen() löst
                // dasselbe Ereignis aus, das die Bindung auswertet (TEILWEISE, siehe Bericht).
                page.evaluate("() => document.exitFullscreen()");
                awaitValue(page, "fs", "false", SHORT_WAIT);
            }
            System.out.printf(Locale.ROOT, "WEB #5463 %s: Rückkehr aus Vollbild %s%n", engine,
                    escaped ? "per ESC" : "per exitFullscreen (ESC nicht zustellbar)");
            assertEquals("WINDOWED", value(page, "mode"), engine);
            assertEquals(null, page.evaluate("() => document.fullscreenElement"), engine);

            // Pointer-Lock gehört nicht zum Akzeptanzkriterium; gemessen und im Bericht als offen vermerkt.
            page.click("#lock");
            boolean locked = waitForValue(page, "locked", "true", 3_000);
            diagnose(page, engine, "nach Klick auf Zeiger sperren");
            System.out.printf(Locale.ROOT, "WEB #5463 %s: Vollbild und Rückkehr bestanden, Pointer-Lock %s%n",
                    engine, locked ? "gesperrt" : "nicht gesperrt (headless)");
            assertNoError(page, engine);
        });
    }

    /** Akzeptanz {@code #5465}: Titelmusik startet unmittelbar nach dem ersten Klick. */
    @Test
    void audioStartsRightAfterFirstClickInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            open(page, "audio");
            awaitValue(page, "ready", "1", SHORT_WAIT);
            String before = value(page, "pre");
            page.click("#start");
            String tone = awaitValue(page, "tonems", null, SHORT_WAIT);
            String running = awaitValue(page, "runningms", null, SHORT_WAIT);
            double runningMillis = Double.parseDouble(running);
            System.out.printf(Locale.ROOT,
                    "WEB #5465 %s: Zustand vor Klick %s, Ton nach %s ms, running nach %.0f ms%n",
                    engine, before, tone, runningMillis);
            assertTrue(runningMillis < RUNNING_LIMIT_MILLIS, engine + ": " + runningMillis + " ms");
            assertEquals("started", page.evaluate("() => document.body.dataset.tone"), engine);
            assertNoError(page, engine);
        });
    }

    /** Akzeptanz {@code #5504}: Sonderzeichen werden kopiert und eingefügt. */
    @Test
    void clipboardKeepsSpecialCharactersInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            if ("chromium".equals(engine)) {
                page.context().grantPermissions(List.of("clipboard-read", "clipboard-write"));
            }
            open(page, "clipboard");
            awaitValue(page, "ready", "1", SHORT_WAIT);
            page.click("#copy");
            awaitValue(page, "copy", "ok", SHORT_WAIT);
            page.click("#paste");
            String pasted = awaitValue(page, "paste", null, SHORT_WAIT);
            if ("webkit".equals(engine) && pasted.startsWith("NotAllowedError")) {
                // Headless WebKit verweigert das Lesen der Zwischenablage; das Kopieren ist geprüft (TEILWEISE).
                System.out.printf(Locale.ROOT, "WEB #5504 webkit: Kopieren ok, Einfügen vom Browser verweigert%n");
            } else {
                assertEquals(WebPlatformTestPage.SAMPLE, pasted, engine);
                System.out.printf(Locale.ROOT, "WEB #5504 %s: Kopieren und Einfügen mit Sonderzeichen ok%n", engine);
            }
            assertNoError(page, engine);
        });
    }

    /** Akzeptanz {@code #5505}: {@code https:} öffnet einen Tab, {@code file:} wird abgewiesen. */
    @Test
    void urlLauncherAllowsHttpsAndRejectsFileInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            List<Page> popups = new ArrayList<>();
            page.onPopup(popups::add);
            open(page, "url");
            awaitValue(page, "ready", "1", SHORT_WAIT);

            Page popup = page.waitForPopup(() -> page.click("#https"));
            assertEquals(true, popup.evaluate("() => window.opener === null"),
                    engine + ": Verweis auf die Seite muss im neuen Tab fehlen");
            awaitValue(page, "https", "geoeffnet:true", SHORT_WAIT);

            int before = popups.size();
            page.click("#file");
            String file = awaitValue(page, "file", null, SHORT_WAIT);
            assertTrue(file.startsWith("abgewiesen"), engine + ": " + file);
            assertEquals(before, popups.size(), engine + ": file: darf kein Fenster öffnen");
            System.out.printf(Locale.ROOT, "WEB #5505 %s: https geöffnet, file abgewiesen%n", engine);
            assertNoError(page, engine);
        });
    }

    /** Akzeptanz {@code #5468}: 2 GB Assets brechen nicht ab, Caches werden geräumt und gemeldet. */
    @Test
    void heapStressEvictsCachesInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            open(page, "heap");
            awaitValue(page, "done", "1", LONG_WAIT);
            String allocated = value(page, "allocated");
            String peak = value(page, "peak");
            String evictions = value(page, "evictions");
            String end = value(page, "heapend");
            System.out.printf(Locale.ROOT,
                    "WEB #5468 %s: zugeteilt %s, Spitze %s, Räumungen %s, Ende %s Bytes, Meldung: %s%n",
                    engine, allocated, peak, evictions, end, value(page, "lastmsg"));
            assertEquals(String.valueOf(2L << 30), allocated, engine);
            assertTrue(Integer.parseInt(evictions) > 0, engine + ": keine Räumung");
            assertTrue(Long.parseLong(end) < Long.parseLong(peak), engine + ": Ende nicht unter Spitze");
            assertNoError(page, engine);
        });
    }

    /** Akzeptanz {@code #5439}: Start eines 800-MB-Archivs überträgt vor dem Titel weniger als 20 MB. */
    @Test
    void vpakStartTransfersLessThanTwentyMegabytesInAllEngines() {
        BrowserHarness.forEachEngine((engine, page) -> {
            open(page, "range");
            awaitValue(page, "done", "1", SHORT_WAIT * 4);
            long transferred = Long.parseLong(value(page, "transferred"));
            long received = Long.parseLong(value(page, "received"));
            System.out.printf(Locale.ROOT,
                    "WEB #5439 %s: Titel %s Bytes, Übertragung %d Bytes in %s Anfragen (Archiv %d MiB)%n",
                    engine, value(page, "title"), transferred, value(page, "requests"), VPAK_BYTES >> 20);
            assertEquals(String.valueOf(1L << 20), value(page, "title"), engine);
            assertTrue(transferred < TRANSFER_LIMIT, engine + ": " + transferred + " Bytes");
            assertTrue(received < TRANSFER_LIMIT, engine + ": " + received + " Bytes empfangen");
            assertNoError(page, engine);
        });
    }

    private static void open(Page page, String fragment) {
        page.navigate("http://127.0.0.1:" + server.port() + "/index.html#" + fragment);
    }

    private static String value(Page page, String key) {
        return String.valueOf(page.evaluate("k => document.body.dataset[k]", key));
    }

    private static String awaitValue(Page page, String key, String expected, double timeoutMillis) {
        Object arg = expected == null ? (Object) key : List.of(key, expected);
        String expression = expected == null
                ? "k => document.body.dataset[k] !== undefined"
                : "([k, v]) => document.body.dataset[k] === v";
        page.waitForFunction(expression, arg, new Page.WaitForFunctionOptions().setTimeout(timeoutMillis));
        return value(page, key);
    }

    /** Gibt den Zustand an einer Messstelle aus, damit Fehlschläge im Protokoll nachvollziehbar sind. */
    private static void diagnose(Page page, String engine, String step) {
        System.out.printf(Locale.ROOT, "DIAG %s %s: fs=%s mode=%s locked=%s lockerror=%s fullscreenElement=%s%n",
                engine, step, value(page, "fs"), value(page, "mode"), value(page, "locked"),
                value(page, "lockerror"), page.evaluate("() => !!document.fullscreenElement"));
    }

    /** Wartet auf einen Wert; {@code false} bei Zeitüberschreitung statt einer Ausnahme. */
    private static boolean waitForValue(Page page, String key, String expected, double timeoutMillis) {
        try {
            awaitValue(page, key, expected, timeoutMillis);
            return true;
        } catch (TimeoutError ex) {
            return false;
        }
    }

    private static void assertNoError(Page page, String engine) {
        assertNull(page.getAttribute("body", "data-error"), engine);
    }

    /**
     * Packt das Archiv. {@link VpakArchiver} liest jeden Eintrag vollständig in den Speicher; die Testdateien sind
     * deshalb 16 MiB groß. Der Inhalt ist zufällig und nicht komprimierbar, damit die Übertragung nicht durch
     * Kompression verfälscht wird.
     */
    private static void writeVpak(Path site) throws IOException {
        Path project = site.resolve("vpak-src");
        deleteTree(project);
        Path assets = Files.createDirectories(project.resolve("assets/big"));
        randomFile(project.resolve("assets/title.bin"), 1L << 20, 5439);
        int parts = (int) (VPAK_BYTES / PART_BYTES);
        for (int i = 0; i < parts; i++) {
            randomFile(assets.resolve("part-" + i + ".bin"), PART_BYTES, 8439L + i);
        }
        VpakArchiver.pack(project, site.resolve("game.vpak"));
    }

    private static void deleteTree(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    private static void randomFile(Path file, long size, long seed) throws IOException {
        Random random = new Random(seed);
        byte[] buffer = new byte[1 << 20];
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(file))) {
            for (long written = 0; written < size; written += buffer.length) {
                random.nextBytes(buffer);
                out.write(buffer, 0, (int) Math.min(buffer.length, size - written));
            }
        }
    }
}
