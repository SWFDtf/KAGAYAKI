package de.swfdtf.web.harness;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Führt eine Prüfung nacheinander in Chromium, Firefox und WebKit aus (Playwright, {@code #5435}). */
public final class BrowserHarness {

    private BrowserHarness() {
    }

    /**
     * Startet je Engine einen Headless-Browser mit frischer Seite. Seitenfehler ({@code pageerror}) lassen den
     * Aufruf scheitern.
     *
     * @param check Prüfung; Argumente sind Engine-Name und Seite
     * @throws AssertionError wenn eine Engine einen Seitenfehler meldet
     */
    public static void forEachEngine(BiConsumer<String, Page> check) {
        try (Playwright playwright = Playwright.create()) {
            run("chromium", playwright.chromium(), check);
            run("firefox", playwright.firefox(), check);
            run("webkit", playwright.webkit(), check);
        }
    }

    private static void run(String engine, BrowserType type, BiConsumer<String, Page> check) {
        try (Browser browser = type.launch()) {
            Page page = browser.newPage();
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            page.onConsoleMessage(message -> {
                System.out.println("[" + engine + "] " + message.type() + ": " + message.text());
            });
            check.accept(engine, page);
            if (!errors.isEmpty()) {
                throw new AssertionError(engine + ": Seitenfehler " + errors);
            }
        }
    }
}
