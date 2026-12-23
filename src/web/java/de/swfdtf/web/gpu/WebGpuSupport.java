package de.swfdtf.web.gpu;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Startet die Engines mit WebGPU-Adapter: Chromium (braucht headless {@code --enable-unsafe-webgpu}) und WebKit.
 * Firefox liefert headless keinen Adapter.
 */
final class WebGpuSupport {

    private WebGpuSupport() {
    }

    static void forEachWebGpuEngine(BiConsumer<String, Page> check) {
        try (Playwright playwright = Playwright.create()) {
            run("chromium", playwright.chromium(), new BrowserType.LaunchOptions()
                    .setArgs(List.of("--enable-unsafe-webgpu", "--enable-gpu", "--use-angle=metal")), check);
            run("webkit", playwright.webkit(), new BrowserType.LaunchOptions(), check);
        }
    }

    private static void run(String engine, BrowserType type, BrowserType.LaunchOptions options,
                            BiConsumer<String, Page> check) {
        try (Browser browser = type.launch(options)) {
            Page page = browser.newPage();
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            page.onConsoleMessage(m -> System.out.println("[" + engine + "] " + m.type() + ": " + m.text()));
            check.accept(engine, page);
            if (!errors.isEmpty()) {
                throw new AssertionError(engine + ": Seitenfehler " + errors);
            }
        }
    }
}
