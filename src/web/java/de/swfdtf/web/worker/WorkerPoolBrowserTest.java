package de.swfdtf.web.worker;

import com.microsoft.playwright.Page;
import de.swfdtf.tools.WebPreviewServer;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5517}: 100 Sprites mit vier Workern mindestens 2,5-mal schneller als ohne. */
class WorkerPoolBrowserTest {

    private static final int SIZE = 512;

    @Test
    void fourWorkersDecodeAtLeastTwoAndAHalfTimesFaster() throws IOException {
        Path dir = WebPages.workDir("worker-pool");
        TeaVmWebBuilder.build(WorkerPoolPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "Worker-Pool");
        for (String name : List.of("pool.worker.js", "decode.js")) {
            try (InputStream script = getClass().getResourceAsStream(name)) {
                Files.write(dir.resolve(name), script.readAllBytes());
            }
        }
        int expected = 0;
        for (int i = 0; i < 100; i++) {
            byte[] pixels = pixels(i);
            for (int p = 0; p < pixels.length; p++) {
                expected += (pixels[p] & 0xFF) * ((p & 3) + 1);
            }
            Files.write(dir.resolve("sprite" + i + ".png"), png(pixels));
        }
        String checksum = Integer.toString(expected);
        List<String> engines = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        try (WebPreviewServer server = WebPreviewServer.start(dir, 0)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate("http://127.0.0.1:" + server.port() + "/index.html");
                page.waitForFunction("() => document.body.dataset.result || document.body.dataset.error",
                        null, new Page.WaitForFunctionOptions().setTimeout(600_000));
                assertEquals(null, page.getAttribute("body", "data-error"), engine);
                String result = page.getAttribute("body", "data-result");
                // Konservativ: schnellster Lauf ohne Worker gegen den Median mit vier Workern.
                double main = times(result, "main")[0];
                double one = median(result, "one");
                double four = median(result, "four");
                System.out.println(String.format(Locale.ROOT,
                        "WEB #5517 %s: ohne Worker (schnellster) %.0f ms, 1 Worker %.0f ms, "
                                + "4 Worker %.0f ms, Faktor %.2f / %.2f, Wiederholungen %d; %s",
                        engine, main, one, four, main / four, one / four,
                        result.lines().filter(line -> line.startsWith("retries-"))
                                .mapToInt(line -> Integer.parseInt(line.substring(line.indexOf('=') + 1))).sum(),
                        result.lines().filter(line -> line.startsWith("mix=")).findFirst().orElse("mix fehlt")));
                // Alle fünfzehn Läufe liefern genau die erzeugten Pixel und keinen Fehler.
                assertEquals(List.of(checksum), result.lines().filter(line -> !line.startsWith("mix=")
                                && !line.startsWith("retries-"))
                        .map(line -> line.substring(line.indexOf(',') + 1)).distinct().toList(), engine + result);
                double mixError = Double.parseDouble(result.lines().filter(line -> line.startsWith("mix="))
                        .findFirst().orElseThrow().substring(4));
                assertTrue(mixError < 1e-3, engine + ": " + result);
                if (main / four < 2.5) {
                    failures.add(engine + " " + main / four);
                }
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
        assertTrue(failures.isEmpty(), "Faktor unter 2,5: " + failures);
    }

    private static double median(String result, String name) {
        double[] values = times(result, name);
        return values[values.length / 2];
    }

    // Aufsteigend sortierte Laufzeiten einer Variante.
    private static double[] times(String result, String name) {
        return result.lines().filter(line -> line.startsWith(name + "="))
                .mapToDouble(line -> Double.parseDouble(line.substring(name.length() + 1, line.indexOf(','))))
                .sorted().toArray();
    }

    // RGBA-Zeilen mit Verläufen und Rauschen, damit das Dekodieren Arbeit macht.
    private static byte[] pixels(int seed) {
        Random random = new Random(seed);
        byte[] pixels = new byte[SIZE * SIZE * 4];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int at = (y * SIZE + x) * 4;
                pixels[at] = (byte) (x + seed + random.nextInt(32));
                pixels[at + 1] = (byte) (y + random.nextInt(32));
                pixels[at + 2] = (byte) (x + y);
                pixels[at + 3] = (byte) 255;
            }
        }
        return pixels;
    }

    // PNG ohne java.awt: eine IDAT-Zeile je Bildzeile mit Filter 0.
    private static byte[] png(byte[] pixels) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflate = new DeflaterOutputStream(raw)) {
            for (int y = 0; y < SIZE; y++) {
                deflate.write(0);
                deflate.write(pixels, y * SIZE * 4, SIZE * 4);
            }
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 26, '\n'});
        ByteArrayOutputStream header = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(header);
        data.writeInt(SIZE);
        data.writeInt(SIZE);
        data.write(new byte[] {8, 6, 0, 0, 0});
        chunk(png, "IHDR", header.toByteArray());
        chunk(png, "IDAT", raw.toByteArray());
        chunk(png, "IEND", new byte[0]);
        return png.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream png, String type, byte[] body) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(body);
        DataOutputStream out = new DataOutputStream(png);
        out.writeInt(body.length);
        out.write(Arrays.copyOf(name, 4));
        out.write(body);
        out.writeInt((int) crc.getValue());
    }
}
