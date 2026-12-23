package de.swfdtf.web.xr;

import com.microsoft.playwright.Page;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #6065}: Die exportierte Szene rendert zwei getrennte Augenansichten. Der „Emulator“ ist eine eigene
 * Minimal-Nachbildung von {@code navigator.xr} (kein Immersive Web Emulator, kein Headset).
 */
class WebXrBrowserTest {

    private static final String EMULATOR = """
            const perspective = () => {
              const f = 1 / Math.tan(Math.PI / 4), near = 0.1, far = 100;
              return new Float32Array([f / (8 / 9), 0, 0, 0, 0, f, 0, 0,
                0, 0, (far + near) / (near - far), -1, 0, 0, 2 * far * near / (near - far), 0]);
            };
            // view.transform.inverse.matrix: Kamera um +-32 mm verschoben.
            const view = (eye, x) => ({ eye, projectionMatrix: perspective(), transform: { inverse: { matrix:
              new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, -x, 0, 0, 1]) } } });
            window.XRWebGLLayer = class {
              constructor(session, gl) { this.gl = gl; this.framebuffer = null; }
              getViewport(v) {
                const half = this.gl.canvas.width / 2;
                return { x: v.eye === 'left' ? 0 : half, y: 0, width: half, height: this.gl.canvas.height };
              }
            };
            Object.defineProperty(navigator, 'xr', { configurable: true, value: {
              isSessionSupported: async mode => mode === 'immersive-vr',
              requestSession: async () => {
                const session = {
                  renderState: {},
                  updateRenderState(state) { Object.assign(this.renderState, state); },
                  requestReferenceSpace: async () => ({}),
                  requestAnimationFrame(callback) {
                    requestAnimationFrame(time => callback(time,
                      { getViewerPose: () => ({ views: [view('left', -0.032), view('right', 0.032)] }) }));
                  }
                };
                return session;
              } } });
            """;

    // Schwerpunkt der Würfelpixel je Augenhälfte.
    private static final String CENTERS = """
            () => {
              const canvas = document.querySelector('canvas');
              const gl = canvas.getContext('webgl2');
              const pixels = new Uint8Array(canvas.width * canvas.height * 4);
              gl.readPixels(0, 0, canvas.width, canvas.height, gl.RGBA, gl.UNSIGNED_BYTE, pixels);
              const half = canvas.width / 2;
              return [0, half].map(from => {
                let sum = 0, n = 0;
                for (let y = 0; y < canvas.height; y++) {
                  for (let x = 0; x < half; x++) {
                    if (pixels[(y * canvas.width + from + x) * 4 + 2] > 40) { sum += x; n++; }
                  }
                }
                return [n, n ? sum / n : 0];
              });
            }
            """;

    @Test
    void sceneStartsInStereoWithTheEmulatedSession() throws IOException {
        Path dir = WebPages.workDir("webxr");
        WebXrExport.export(dir);
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.addInitScript(EMULATOR);
                page.navigate(server.url("index.html"));
                page.click("button:not([disabled])", new Page.ClickOptions().setTimeout(20_000));
                page.waitForFunction("() => document.body.dataset.views === '2'");
                @SuppressWarnings("unchecked")
                List<List<Number>> eyes = (List<List<Number>>) page.evaluate(CENTERS);
                System.out.println("[#6065 " + engine + "] (Pixel, Schwerpunkt-x) links/rechts " + eyes);
                assertTrue(eyes.get(0).get(0).intValue() > 500 && eyes.get(1).get(0).intValue() > 500, engine);
                // Parallaxe: das linke Auge sieht den Würfel weiter rechts.
                assertTrue(eyes.get(0).get(1).doubleValue() - eyes.get(1).get(1).doubleValue() > 3, engine);
            });
        }
    }
}
