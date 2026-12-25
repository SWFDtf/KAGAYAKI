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

    /**
     * Schaltet den Tonausgang einer Seite stumm, damit Tests nicht aus den Lautsprechern spielen. Der Signalweg
     * davor bleibt messbar.
     *
     * @param page Seite, noch vor der Navigation
     */
    public static void mute(Page page) {
        page.addInitScript("const connect = AudioNode.prototype.connect;"
                + "AudioNode.prototype.connect = function (target, ...rest) {"
                + "  if (!(target instanceof AudioDestinationNode)) { return connect.call(this, target, ...rest); }"
                + "  const gain = this.context.createGain(); gain.gain.value = 0; connect.call(gain, target);"
                + "  connect.call(this, gain); return target; };");
    }

    /**
     * Wählt im Startmenü eines Spiels „Neues Spiel“.
     *
     * @param page Seite mit geladenem Spiel
     */
    public static void newGame(Page page) {
        page.click("[data-overlay=start] button:has-text('Neues Spiel')");
    }

    private static void run(String engine, BrowserType type, BiConsumer<String, Page> check) {
        try (Browser browser = type.launch()) {
            Page page = browser.newPage();
            mute(page);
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
