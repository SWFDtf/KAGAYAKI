package de.swfdtf.web.stream;

import com.microsoft.playwright.Page;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5520}: bei 10 Mbit/s keine Ladeunterbrechung über 1 s beim Kapitelwechsel. */
class ChapterStreamBrowserTest {

    private static final long TEN_MBIT = 10_000_000 / 8;

    @Test
    void chapterChangesStayBelowOneSecondAtTenMegabit() throws IOException {
        Path dir = WebPages.workDir("chapter-stream");
        TeaVmWebBuilder.build(ChapterStreamPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "Kapitel-Streaming");
        byte[] asset = new byte[ChapterStreamPage.FILE_BYTES];
        new Random(1).nextBytes(asset);
        List<String> engines = new ArrayList<>();
        try (AssetTestServer server = new AssetTestServer(dir,
                path -> path.startsWith("chapters/") ? asset : null, TEN_MBIT)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                server.requests().clear();
                page.navigate(server.url("index.html"));
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(180_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                String result = page.getAttribute("body", "data-result");
                System.out.println("WEB #5520 " + engine + ": " + result.replace('\n', ' '));
                double chapterBytes = (double) ChapterStreamPage.FILES * ChapterStreamPage.FILE_BYTES;
                for (int c = 1; c < ChapterStreamPage.CHAPTERS; c++) {
                    assertTrue(value(result, "wait" + c) <= 1000, engine + ": " + result);
                    assertTrue(value(result, "resident" + c) <= 2 * chapterBytes, engine + ": " + result);
                }
                // Gegenprobe: ohne Prefetch dauert es, die Drosselung wirkt also.
                assertTrue(value(result, "jump") > 3000, engine + ": " + result);
                // Vor dem ersten Wechsel wurden nur die Kapitel 0 und 1 angefragt.
                List<String> assets = server.requests().stream().filter(p -> p.startsWith("chapters/")).toList();
                assertTrue(assets.subList(0, 2 * ChapterStreamPage.FILES).stream()
                        .allMatch(p -> p.startsWith("chapters/0/") || p.startsWith("chapters/1/")), assets.toString());
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    private static double value(String result, String key) {
        return result.lines().filter(line -> line.startsWith(key + "=")).findFirst()
                .map(line -> Double.parseDouble(line.substring(key.length() + 1))).orElseThrow();
    }
}
