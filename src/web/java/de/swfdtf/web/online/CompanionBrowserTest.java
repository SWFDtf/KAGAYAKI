package de.swfdtf.web.online;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.core.LocalWebSocketServer;
import de.swfdtf.ui.UiEvent;
import de.swfdtf.ui.WasmRemoteUiCompanion;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Abnahme von {@code #2015}: Touch im Browser erzeugt dasselbe {@link UiEvent} in unter 25 ms. */
@DisabledIfEnvironmentVariable(named = "CI", matches = "true")
class CompanionBrowserTest {

    private static final int TAPS = 30;

    @Test
    void touchReachesGameWithinBudget() throws Exception {
        Path dir = WebPages.workDir("companion");
        TeaVmWebBuilder.build(CompanionClientMain.class, dir, "companion");
        WebPages.writeIndex(dir, "companion", "Companion");
        List<UiEvent> events = new CopyOnWriteArrayList<>();
        List<Long> arrived = new CopyOnWriteArrayList<>();
        ScheduledExecutorService game = Executors.newSingleThreadScheduledExecutor();
        try (WasmRemoteUiCompanion companion = new WasmRemoteUiCompanion(InetAddress.getLoopbackAddress(), 0,
                path -> resource(dir, path)); Playwright playwright = Playwright.create()) {
            companion.publish(new WasmRemoteUiCompanion.Snapshot(List.of("Apfel"),
                    List.of(new WasmRemoteUiCompanion.Location("wald", "Wald", true)), List.of("Spiegel: Hallo.")));
            // Spielschleife mit 60 Hz wie die Engine.
            game.scheduleAtFixedRate(() -> companion.pump(event -> {
                arrived.add(System.currentTimeMillis());
                events.add(event);
            }), 0, 16_666, TimeUnit.MICROSECONDS);
            for (BrowserType type : List.of(playwright.chromium(), playwright.firefox(), playwright.webkit())) {
                events.clear();
                arrived.clear();
                measure(type, "http://127.0.0.1:" + companion.port() + "/#" + companion.token(), events, arrived);
            }
        } finally {
            game.shutdownNow();
        }
    }

    private static void measure(BrowserType type, String url, List<UiEvent> events, List<Long> arrived) {
        String engine = type.name();
        try (Browser browser = type.launch();
             BrowserContext context = browser.newContext(new Browser.NewContextOptions().setHasTouch(true)
                     .setViewportSize(390, 844))) {
            Page page = context.newPage();
            List<String> errors = new CopyOnWriteArrayList<>();
            page.onPageError(errors::add);
            page.navigate(url);
            page.waitForSelector("[data-action='use_item']");
            assertTrue(page.textContent("#app").contains("Spiegel: Hallo."), engine);
            assertTrue(page.textContent("#app").contains("Wald (besucht)"), engine);
            for (int i = 0; i < TAPS; i++) {
                page.tap(i % 2 == 0 ? "[data-action='use_item']" : "[data-action='travel']");
                page.waitForFunction("n => window.kagayakiLatency.length > n", i);
            }
            assertEquals(TAPS, events.size(), engine);
            assertEquals(new UiEvent("use_item", "Apfel"), events.get(0), engine);
            assertEquals(new UiEvent("travel", "wald"), events.get(1), engine);
            // Einfache Strecke Touch bis UiEvent im Spiel (gemeinsame Systemuhr), dazu Hin- und Rückweg.
            List<?> sent = (List<?>) page.evaluate("window.kagayakiSent");
            double[] oneWay = new double[TAPS];
            for (int i = 0; i < TAPS; i++) {
                oneWay[i] = arrived.get(i) - ((Number) sent.get(i)).longValue();
            }
            System.out.println("[" + engine + "] #2015 Einzelwerte " + Arrays.toString(oneWay));
            Arrays.sort(oneWay);
            double[] back = ((List<?>) page.evaluate("window.kagayakiLatency")).stream()
                    .mapToDouble(n -> ((Number) n).doubleValue()).sorted().toArray();
            System.out.println("[" + engine + "] #2015 Touch->UiEvent Median " + oneWay[TAPS / 2] + " ms, Max "
                    + oneWay[TAPS - 1] + " ms; mit Bestätigung Median " + back[TAPS / 2] + " ms, Max "
                    + back[TAPS - 1] + " ms (" + TAPS + " Taps)");
            assertTrue(oneWay[TAPS - 1] < 25, engine + ": " + oneWay[TAPS - 1]);
            assertTrue(errors.isEmpty(), engine + ": " + errors);
        }
    }

    private static LocalWebSocketServer.Resource resource(Path dir, String path) {
        String name = path.equals("/") ? "index.html" : path.substring(1);
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".js") ? "text/javascript; charset=utf-8"
                : name.equals("companion.wasm") ? "application/wasm" : null;
        if (type == null || name.contains("/") || !Files.isRegularFile(dir.resolve(name))) {
            return null;
        }
        try {
            return new LocalWebSocketServer.Resource(type, Files.readAllBytes(dir.resolve(name)));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
