package de.swfdtf.platform;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #5439} im echten Browser: Chromium lädt über die Fetch-API per {@code Range}-Request nur Header,
 * Inhaltsverzeichnis und die Titelbildschirm-Einträge eines 800-MB-{@code .vpak} (Format wie
 * {@link RangeVpakSource}). Der Browser entpackt per {@code DecompressionStream}; die Prüfsummen müssen mit den
 * Originaldaten übereinstimmen. Die Java-Klasse selbst läuft hier nicht im Browser (kein TeaVM-Lauf).
 */
class RangeVpakBrowserTest {

    private static final long LIMIT = 20L * 1024 * 1024;

    private static final String LOAD_TITLE = """
            async (paths) => {
              const range = async (start, length) => {
                const r = await fetch('/game.vpak', { headers: { Range: `bytes=${start}-${start + length - 1}` } });
                if (r.status !== 206) { throw new Error('HTTP ' + r.status); }
                return { buf: await r.arrayBuffer(), total: Number(r.headers.get('Content-Range').split('/')[1]) };
              };
              const head = await range(0, 20);
              const hv = new DataView(head.buf);
              const count = hv.getInt32(8);
              const tocOffset = Number(hv.getBigInt64(12));
              const toc = await range(tocOffset, head.total - tocOffset);
              const tv = new DataView(toc.buf);
              const entries = {};
              let pos = 0;
              for (let i = 0; i < count; i++) {
                const len = tv.getInt32(pos); pos += 4;
                const name = new TextDecoder().decode(new Uint8Array(toc.buf, pos, len)); pos += len;
                entries[name] = { offset: Number(tv.getBigInt64(pos)), size: Number(tv.getBigInt64(pos + 8)),
                                  packed: Number(tv.getBigInt64(pos + 16)) };
                pos += 32;
              }
              const result = {};
              for (const path of paths) {
                const e = entries[path];
                const packed = await range(e.offset, e.packed);
                const stream = new Blob([packed.buf]).stream().pipeThrough(new DecompressionStream('deflate'));
                const data = await new Response(stream).arrayBuffer();
                const digest = await crypto.subtle.digest('SHA-256', data);
                result[path] = [data.byteLength,
                  Array.from(new Uint8Array(digest)).map(b => b.toString(16).padStart(2, '0')).join('')];
              }
              return { total: head.total, entries: Object.keys(entries).length, result };
            }""";

    @TempDir
    Path tmp;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"chromium", "firefox", "webkit"})
    void browserFetchRangeLoadsTitleScreenWithLessThanTwentyMegabytes(String engine)
            throws IOException, NoSuchAlgorithmException {
        RangeVpakFixture.Archive archive = RangeVpakFixture.create(tmp.resolve("game.vpak"));
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(archive.file());
             Playwright playwright = Playwright.create();
             Browser browser = launch(playwright, engine)) {
            Page page = browser.newPage();
            page.navigate(server.origin() + "/index.html");
            List<String> titlePaths = List.of(RangeVpakFixture.TITLE_SCRIPT, RangeVpakFixture.TITLE_BACKGROUND,
                    RangeVpakFixture.TITLE_LOGO);

            @SuppressWarnings("unchecked")
            Map<String, Object> out = (Map<String, Object>) page.evaluate(LOAD_TITLE, titlePaths);

            assertEquals(java.nio.file.Files.size(archive.file()), ((Number) out.get("total")).longValue());
            assertEquals(4, ((Number) out.get("entries")).intValue());
            @SuppressWarnings("unchecked")
            Map<String, List<Object>> result = (Map<String, List<Object>>) out.get("result");
            for (String path : titlePaths) {
                byte[] original = archive.contents().get(path);
                assertEquals(original.length, ((Number) result.get(path).get(0)).intValue(), path);
                assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(original)),
                        result.get(path).get(1), path);
            }
            assertTrue(server.sentBytes() < LIMIT, "Browser lud " + server.sentBytes() + " Bytes");
            System.out.println("#5439 " + engine + "-Fetch: " + server.sentBytes() + " Bytes ("
                    + String.format(java.util.Locale.ROOT, "%.2f", server.sentBytes() / 1048576.0) + " MiB) in "
                    + server.requests() + " Requests von " + RangeVpakFixture.ARCHIVE_SIZE / 1048576 + " MiB");
        }
    }

    private static Browser launch(Playwright playwright, String engine) {
        BrowserType type = switch (engine) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> playwright.chromium();
        };
        return type.launch(new BrowserType.LaunchOptions().setHeadless(true));
    }
}
