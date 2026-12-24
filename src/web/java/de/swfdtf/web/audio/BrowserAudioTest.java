package de.swfdtf.web.audio;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.web.site.WebTestSite;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5437} in Chromium, Firefox und WebKit: Ein Aufnahme-Worklet hinter dem Mixer misst, ob der
 * BGM-Crossfade lückenlos ist; die Latenz ist Befehl bis erstes gerendertes Sample plus {@code baseLatency} und
 * {@code outputLatency} des Browsers.
 */
class BrowserAudioTest {

    // Analyse in 10-ms-Fenstern: kleinster Effektivwert, größter Sample-Sprung, Lücken im Frame-Zähler, Stille.
    private static final String RECORDER = """
            class Recorder extends AudioWorkletProcessor {
              constructor() {
                super();
                this.on = false;
                this.port.onmessage = e => {
                  if (e.data === 'start') { this.reset(); this.on = true; } else { this.on = false; this.send(); }
                };
              }
              reset() {
                this.min = Infinity; this.max = 0; this.sum = 0; this.windows = 0; this.acc = 0; this.n = 0;
                this.delta = 0; this.last = null; this.frame = null; this.gaps = 0; this.run = 0; this.silence = 0;
              }
              send() {
                this.port.postMessage('minRms:' + this.min + ';maxRms:' + this.max + ';meanRms:'
                  + (this.sum / this.windows) + ';maxDelta:' + this.delta + ';gaps:' + this.gaps + ';silence:'
                  + this.silence + ';windows:' + this.windows);
              }
              process(inputs, outputs) {
                const x = inputs[0][0];
                if (inputs[0].length) {
                  for (let c = 0; c < outputs[0].length; c++) { outputs[0][c].set(inputs[0][c] || x); }
                }
                if (!this.on) { return true; }
                if (this.frame !== null && currentFrame !== this.frame + 128) { this.gaps++; }
                this.frame = currentFrame;
                for (let i = 0; i < 128; i++) {
                  const v = x ? x[i] : 0;
                  if (this.last !== null) { this.delta = Math.max(this.delta, Math.abs(v - this.last)); }
                  this.last = v;
                  this.run = Math.abs(v) < 1e-4 ? this.run + 1 : 0;
                  this.silence = Math.max(this.silence, this.run);
                  this.acc += v * v;
                  if (++this.n === 480) {
                    const rms = Math.sqrt(this.acc / 480);
                    this.min = Math.min(this.min, rms); this.max = Math.max(this.max, rms); this.sum += rms;
                    this.windows++; this.acc = 0; this.n = 0;
                  }
                }
                return true;
              }
            }
            registerProcessor('kagayaki-recorder', Recorder);
            """;

    private static final double SINE_RMS = 0.5 / Math.sqrt(2);

    private static WebTestSite site;

    @BeforeAll
    static void build() throws IOException {
        Path worklet = Path.of("src/web/resources/de/swfdtf/web/audio/mixer.worklet.js");
        site = WebTestSite.start(AudioTestPage.class, "<button id=\"start\">Zum Starten klicken</button>",
                Map.of("mixer.worklet.js", Files.readAllBytes(worklet),
                        "recorder.worklet.js", RECORDER.getBytes(StandardCharsets.UTF_8)));
    }

    @AfterAll
    static void stop() {
        if (site != null) {
            site.close();
        }
    }

    @ParameterizedTest
    @EnumSource(WebTestSite.Engine.class)
    void crossfadeIsGaplessAndLatencyStaysBelow50Ms(WebTestSite.Engine engine) {
        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions().setHeadless(true);
        if (engine == WebTestSite.Engine.FIREFOX) {
            options.setFirefoxUserPrefs(Map.of("media.volume_scale", "0.0"));
        }
        Map<String, String> values = new LinkedHashMap<>();
        try (Playwright playwright = Playwright.create();
             Browser browser = engine.type(playwright).launch(options)) {
            Page page = browser.newPage();
            page.onConsoleMessage(m -> System.out.println(engine + " console: " + m.text()));
            page.navigate(site.url("audio"));
            page.waitForFunction("() => document.getElementById('start').onclick !== null");
            page.click("#start");
            page.waitForSelector("#result[data-done]", new Page.WaitForSelectorOptions().setTimeout(60_000));
            page.locator("#result").textContent().lines().forEach(line -> {
                int split = line.indexOf('=');
                values.put(line.substring(0, split), line.substring(split + 1));
            });
        }
        System.out.println("#5437 " + engine + " " + values);
        assertEquals(null, values.get("error"), values.toString());
        assertEquals("running", values.get("state"));
        assertAll(
                () -> assertEquals(30, number(values, "latencyCount")),
                () -> assertTrue(number(values, "latencyMaxMs") < 50, "Latenz " + values.get("latencyMaxMs")),
                () -> assertTrue(number(values, "crossfade.minRms") > 0.8 * SINE_RMS, "Loch im Crossfade"),
                () -> assertTrue(number(values, "crossfade.maxDelta") < 0.08, "Knackser"),
                () -> assertEquals(0, number(values, "crossfade.gaps")),
                () -> assertTrue(number(values, "crossfade.silence") < 4, "Stille"),
                () -> assertTrue(number(values, "crossfade.windows") > 150),
                () -> assertTrue(number(values, "stream.minRms") > 0.95 * SINE_RMS, "Loch im Stream"),
                () -> assertTrue(number(values, "stream.maxDelta") < 0.04),
                () -> assertEquals(0, number(values, "underruns")),
                () -> assertTrue(number(values, "queue.minRms") > 0.95 * SINE_RMS, "Loch in der Warteschlange"),
                () -> assertTrue(number(values, "queue.silence") < 4),
                () -> assertEquals("short", values.get("voiceActive")),
                () -> assertEquals("null", values.get("voiceAfter")),
                () -> assertEquals(SINE_RMS, number(values, "rmsOpen.meanRms"), 0.01),
                () -> assertEquals(SINE_RMS / 2, number(values, "rmsBusMinus6.meanRms"), 0.01),
                () -> assertEquals(SINE_RMS / 4, number(values, "rmsMasterHalf.meanRms"), 0.01),
                () -> assertTrue(number(values, "rmsLowpass.meanRms") < 0.1 * SINE_RMS, "Tiefpass"),
                () -> assertTrue(number(values, "rmsStopped.maxRms") < 1e-3, "Stopp"),
                () -> assertTrue(number(values, "trimFreed") > 0, "nichts geräumt"),
                () -> assertTrue(number(values, "trimFade.minRms") > 0.95 * SINE_RMS, "Ton nach Räumen weg"),
                () -> assertEquals(2, number(values, "reloadStarts"), "play und queue nach Räumen"));
    }

    private static double number(Map<String, String> values, String key) {
        return Double.parseDouble(values.get(key));
    }
}
