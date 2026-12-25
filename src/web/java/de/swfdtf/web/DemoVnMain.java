package de.swfdtf.web;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.platform.FrameRateRequester;
import de.swfdtf.platform.IndexedDbSaveStore;
import de.swfdtf.platform.LowMemoryResponder;
import de.swfdtf.platform.SceneFrameRatePolicy;
import de.swfdtf.web.audio.WebAudioMixer;
import de.swfdtf.web.render.CanvasSurface;
import de.swfdtf.web.stage3d.WebStage3D;
import de.swfdtf.web.storage.BrowserGameMessages;
import de.swfdtf.web.storage.BrowserIndexedDbBackend;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.ajax.XMLHttpRequest;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.dom.html.HTMLInputElement;
import org.teavm.jso.typedarrays.Uint8Array;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Browser-Start der demo-vn: lädt die Skripte, führt sie mit der Engine-{@link ScriptRuntime} aus und zeigt Dialog,
 * Eingabe und Auswahlmenü als DOM-Elemente ({@code #5435}). Dahinter liegt eine WebGL-2-Fläche in Gerätepixeln
 * ({@code #5436}, {@code #5464}; bisher nur ein Farbverlauf je Szene, keine Bilder). Ton läuft über den
 * {@link WebAudioMixer}, der Schnellspeicherstand liegt in IndexedDB; in verborgenen Tabs stehen Ton, Zeitgeber und
 * Auto-Modus ({@code #5580}).
 */
public final class DemoVnMain {

    private static final int TICK_MILLIS = 50;
    // Wie PreferencesState.autoForwardDelaySeconds.
    private static final double AUTO_SECONDS = 2.5;
    private static final String SLOT = "quick";

    private static ScriptRuntime runtime;
    private static WebRollback history;
    private static WebStage3D stage3d;
    private static String shown = "";
    private static CanvasSurface stage;
    private static String background;
    private static boolean auto;
    private static double autoElapsed;
    private static final LowMemoryResponder MEMORY = new LowMemoryResponder();
    // Übergang nach einem Szenenwechsel: so lange gilt die Szene als Animation.
    private static final double TRANSITION_SECONDS = 0.6;
    private static final FrameRateRequester<Float> ANDROID_RATE = new FrameRateRequester<>(HostBridge::setFrameRate);
    private static final FrameRateRequester<SceneFrameRatePolicy.FrameRateRange> IOS_RATE = new FrameRateRequester<>(
            range -> HostBridge.setFrameRateRange(range.minimum(), range.maximum(), range.preferred()));
    private static float[] supportedHz;
    private static int maxHz;
    private static double transition;
    private static boolean suspended;
    private static JSObject audio;

    private DemoVnMain() {
    }

    /**
     * Startet das Spiel.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        EngineAPI engine = new EngineAPI(EngineConfig.defaults());
        history = new WebRollback(ProjectScanner.scan(Path.of("/game"), loadScripts()), engine);
        runtime = history.runtime();
        connectStage();
        connectAudio();
        buildToolbar();
        connectHost();
        stage3d = WebStage3D.connect(runtime, engine, DemoVnMain::step);
        runtime.start();
        render();
        Window.setInterval(() -> {
            if (stage3d == null || !stage3d.driving()) {
                step(TICK_MILLIS / 1000.0);
            }
        }, TICK_MILLIS);
    }

    // Vom Zeitgeber, bei stehender 3D-Bühne von deren Bildschleife.
    private static void step(double seconds) {
        if (suspended || PageVisibility.hidden() || paused()) {
            return;
        }
        transition = Math.max(0, transition - seconds);
        requestFrameRate();
        runtime.update(seconds);
        autoForward(seconds);
        render();
    }

    private static void rollback() {
        if (history.back()) {
            shown = "";
            render();
        }
    }

    // App-Hülle (#5441, #5474, #5477, #5478); im normalen Browser bleiben die Rückrufe ungenutzt.
    private static void connectHost() {
        HostBridge.listen(active -> {
            suspended = !active;
            if (audio != null) {
                suspendAudio(audio, suspended);
            }
            if (active && stage != null) {
                stage.redraw();
            }
        }, level -> {
            try {
                reclaim(LowMemoryResponder.fromAndroidTrimLevel(level));
            } catch (IllegalArgumentException ex) {
                warn(ex.getMessage());
            }
        }, () -> reclaim(LowMemoryResponder.fromIosMemoryWarning()));
        new Thread(() -> {
            String rates = HostBridge.call("refreshRates", null);
            String max = HostBridge.call("maxRefreshRate", null);
            if (rates != null) {
                String[] parts = rates.split(",");
                float[] hz = new float[parts.length];
                for (int i = 0; i < parts.length; i++) {
                    hz[i] = Float.parseFloat(parts[i]);
                }
                supportedHz = hz;
            } else if (max != null) {
                maxHz = Integer.parseInt(max);
            }
        }).start();
    }

    private static void reclaim(LowMemoryResponder.Level level) {
        LowMemoryResponder.Report report = MEMORY.respond(level);
        Window.current().getDocument().getBody().setAttribute("data-trim",
                report.level() + " " + report.residentBefore() + " " + report.residentAfter());
    }

    private static void requestFrameRate() {
        boolean moving = transition > 0 || stage3d != null && stage3d.driving();
        SceneFrameRatePolicy.Scene scene = moving ? SceneFrameRatePolicy.Scene.ANIMATION
                : SceneFrameRatePolicy.Scene.DIALOGUE;
        if (supportedHz != null) {
            ANDROID_RATE.request(SceneFrameRatePolicy.androidRateHz(scene, supportedHz));
        } else if (maxHz > 0) {
            IOS_RATE.request(SceneFrameRatePolicy.iosRange(scene, maxHz));
        }
    }

    private static void connectStage() {
        try {
            stage = new CanvasSurface("stage", DemoVnMain::paintStage);
        } catch (RuntimeException ex) {
            warn("Keine Bühne: " + ex.getMessage());
        }
    }

    private static void connectAudio() {
        try {
            WebAudioMixer mixer = new WebAudioMixer();
            mixer.load("mixer.worklet.js");
            for (String name : fetch("game/audio.txt").split("\n")) {
                if (!name.isBlank()) {
                    try {
                        mixer.load(name.trim(), fetchBytes("game/" + name.trim()));
                    } catch (IOException ex) {
                        warn(ex.getMessage());
                    }
                }
            }
            mixer.setReloader(name -> fetchBytes("game/" + name));
            MEMORY.register(mixer);
            runtime.setAudioBridge(mixer);
            audio = mixer.audioContext();
            expose(mixer.audioContext(), mixer.outputNode());
            PageVisibility.bind(mixer.audioContext(), hidden -> {
            });
        } catch (IOException | RuntimeException ex) {
            warn("Kein Ton: " + ex.getMessage());
        }
    }

    private static void buildToolbar() {
        HTMLDocument document = Window.current().getDocument();
        HTMLElement bar = document.createElement("nav");
        bar.setAttribute("aria-label", "Spielmenü");
        bar.setAttribute("style", "position:fixed;display:flex;gap:8px;flex-wrap:wrap;"
                + "justify-content:flex-end;max-width:calc(100% - 24px);"
                + "top:max(12px,env(safe-area-inset-top),var(--kg-top,0px));"
                + "right:max(12px,env(safe-area-inset-right),var(--kg-right,0px))");
        document.getBody().appendChild(bar);
        text(document, bar, "button", "Speichern").addEventListener("click", event -> save());
        text(document, bar, "button", "Laden").addEventListener("click", event -> load());
        HTMLElement undo = text(document, bar, "button", "↶");
        undo.setAttribute("aria-label", "Schritt zurück");
        undo.addEventListener("click", event -> rollback());
        onPageUp(DemoVnMain::rollback);
        if (HostBridge.has("exportSaves")) {
            text(document, bar, "button", "Exportieren")
                    .addEventListener("click", event -> HostBridge.exportSaves());
        }
        HTMLElement toggle = text(document, bar, "button", "Auto");
        toggle.setAttribute("aria-pressed", "false");
        toggle.addEventListener("click", event -> {
            auto = !auto;
            autoElapsed = 0;
            toggle.setAttribute("aria-pressed", String.valueOf(auto));
        });
    }

    private static void autoForward(double seconds) {
        if (!auto || runtime.getStatus() != ScriptRuntime.Status.WAITING_DIALOGUE) {
            autoElapsed = 0;
            return;
        }
        autoElapsed += seconds;
        if (autoElapsed >= AUTO_SECONDS) {
            autoElapsed = 0;
            runtime.advance();
        }
    }

    // IndexedDB blockiert den TeaVM-Thread und darf deshalb nicht direkt aus dem DOM-Ereignis kommen.
    private static void save() {
        String data = WebSaveCodec.encode(runtime);
        new Thread(() -> {
            BrowserGameMessages messages = new BrowserGameMessages();
            HostBridge.save(SLOT, data);
            try {
                IndexedDbSaveStore.Result result = store(messages).save(SLOT, data.getBytes(StandardCharsets.UTF_8));
                if (result == IndexedDbSaveStore.Result.SAVED) {
                    messages.accept("Gespeichert");
                }
                Window.current().getDocument().getBody().setAttribute("data-saved", result.name());
            } catch (IOException ex) {
                messages.accept("Speichern fehlgeschlagen: " + ex.getMessage());
            }
        }).start();
    }

    private static void load() {
        new Thread(() -> {
            BrowserGameMessages messages = new BrowserGameMessages();
            try {
                // Die Kopie der Hülle übersteht eine Neuinstallation aus dem Backup (#5471).
                String mirrored = HostBridge.call("load", SLOT);
                byte[] data = mirrored != null ? mirrored.getBytes(StandardCharsets.UTF_8)
                        : store(messages).load(SLOT).orElse(null);
                if (data == null) {
                    messages.accept("Kein Spielstand vorhanden");
                    return;
                }
                WebSaveCodec.decode(new String(data, StandardCharsets.UTF_8), runtime);
                history.restart();
                shown = "";
                render();
                Window.current().getDocument().getBody().setAttribute("data-loaded", "true");
            } catch (IOException | RuntimeException ex) {
                messages.accept("Laden fehlgeschlagen: " + ex.getMessage());
            }
        }).start();
    }

    private static IndexedDbSaveStore store(BrowserGameMessages messages) throws IOException {
        return new IndexedDbSaveStore(new BrowserIndexedDbBackend("kagayaki-demo-vn"), messages);
    }

    // 16:9-Bühne mit Farbverlauf je Hintergrund, mittig in der Fläche.
    private static void paintStage(RenderCommandBuffer commands, int width, int height) {
        int boxWidth = Math.min(width, height * 16 / 9);
        int boxHeight = Math.min(height, width * 9 / 16);
        int hash = background == null ? 0 : background.hashCode();
        float r = 0.08f + (hash & 0x3F) / 255.0f;
        float g = 0.08f + (hash >> 6 & 0x3F) / 255.0f;
        float b = 0.12f + (hash >> 12 & 0x3F) / 255.0f;
        commands.clear(0, 0, 0, 1);
        commands.viewport((width - boxWidth) / 2, (height - boxHeight) / 2, boxWidth, boxHeight);
        commands.blend(RenderBlendMode.REPLACE);
        commands.drawTriangles(
                -1, -1, 0.02f, 0.02f, 0.04f, 1, 1, -1, 0.02f, 0.02f, 0.04f, 1, 1, 1, r, g, b, 1,
                -1, -1, 0.02f, 0.02f, 0.04f, 1, 1, 1, r, g, b, 1, -1, 1, r, g, b, 1);
    }

    private static void updateStage() {
        SceneController.StageSnapshot snapshot = runtime.toSavedPosition().stageSnapshot();
        String tag = snapshot == null ? null : snapshot.backgroundTag();
        if (stage != null && !java.util.Objects.equals(tag, background)) {
            background = tag;
            transition = TRANSITION_SECONDS;
            requestFrameRate();
            stage.redraw();
        }
    }

    private static void render() {
        HTMLDocument document = Window.current().getDocument();
        ScriptRuntime.Status status = runtime.getStatus();
        ScriptRuntime.DialoguePrompt say = runtime.getActiveDialogue();
        ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
        ScriptRuntime.InputPrompt input = runtime.getActiveInput();
        String key = status + "|" + say + "|" + menu + "|" + input;
        if (key.equals(shown)) {
            return;
        }
        shown = key;
        updateStage();
        document.getBody().setAttribute("data-status", status.name());
        HTMLElement app = document.getElementById("app");
        app.clear();
        if (status == ScriptRuntime.Status.WAITING_MENU && menu != null) {
            text(document, app, "p", plain(menu.caption()));
            for (ScriptRuntime.ChoiceOption option : menu.options()) {
                if (!option.visible()) {
                    continue;
                }
                HTMLElement button = text(document, app, "button", plain(option.text()));
                button.setAttribute("data-choice", String.valueOf(option.index()));
                if (!option.enabled()) {
                    button.setAttribute("disabled", "disabled");
                }
                button.addEventListener("click", event -> {
                    runtime.choose(option.index());
                    render();
                });
            }
        } else if (status == ScriptRuntime.Status.WAITING_INPUT && input != null) {
            text(document, app, "p", plain(input.prompt()));
            HTMLInputElement field = (HTMLInputElement) document.createElement("input");
            field.setValue(input.defaultValue() == null ? "" : input.defaultValue());
            field.setAttribute("aria-label", plain(input.prompt()));
            app.appendChild(field);
            text(document, app, "button", "Weiter").addEventListener("click", event -> {
                runtime.submitInput(field.getValue());
                render();
            });
        } else if (status == ScriptRuntime.Status.WAITING_DIALOGUE && say != null) {
            if (say.speakerName() != null) {
                text(document, app, "div", say.speakerName()).setClassName("who");
            }
            text(document, app, "p", plain(say.interpolatedText()));
            text(document, app, "button", "Weiter").addEventListener("click", event -> {
                runtime.advance();
                render();
            });
        }
    }

    /** Entfernt Text-Tags wie {@code {b}}; {@code {{ }} bleibt als Klammer. */
    private static String plain(String tagged) {
        if (tagged == null) {
            return "";
        }
        return WebStage3D.hints(tagged).replace("{{", "\u0001").replaceAll("\\{[^{}]*\\}", "")
                .replace('\u0001', '{').replace("}}", "}");
    }

    private static HTMLElement text(HTMLDocument document, HTMLElement parent, String tag, String content) {
        HTMLElement element = document.createElement(tag);
        element.setTextContent(content == null ? "" : content);
        parent.appendChild(element);
        return element;
    }

    private static String fetch(String url) {
        // Web-App: index.html lädt die Textdateien vorab (pwa.js), weil Chromium synchrone Anfragen nicht über den
        // Service Worker leitet; ohne Vorladen (Hüllen) bleibt es beim synchronen Abruf.
        String preloaded = preloaded(url);
        if (preloaded != null) {
            return preloaded;
        }
        XMLHttpRequest request = new XMLHttpRequest();
        request.open("GET", url, false);
        request.send();
        if (request.getStatus() != 200) {
            throw new IllegalStateException(url + " -> HTTP " + request.getStatus());
        }
        return request.getResponseText();
    }

    @JSFunctor
    private interface Bytes extends JSObject {
        void accept(Uint8Array data, String error);
    }

    private record Response(Uint8Array data, String error) {
    }

    private static byte[] fetchBytes(String url) throws IOException {
        Response response = request(url);
        if (response.data() == null) {
            throw new IOException(url + ": " + response.error());
        }
        byte[] out = new byte[response.data().getLength()];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) response.data().get(i);
        }
        return out;
    }

    @Async
    private static native Response request(String url);

    private static void request(String url, AsyncCallback<Response> callback) {
        get(url, (data, error) -> callback.complete(new Response(data, error)));
    }

    @JSBody(params = {"url", "done"}, script = """
            fetch(url).then(r => r.ok ? r.arrayBuffer() : Promise.reject(new Error('HTTP ' + r.status)))
              .then(b => done(new Uint8Array(b), null), e => done(null, String(e)));""")
    private static native void get(String url, Bytes done);

    @JSBody(params = {"context", "suspend"}, script = "if (suspend) { context.suspend(); } else { context.resume(); }")
    private static native void suspendAudio(JSObject context, boolean suspend);

    // Für die Abnahme von #5580: Zustand und Ausgang des Mixers.
    @JSBody(params = {"context", "node"}, script = "window.kagayakiAudio = { context: context, node: node };")
    private static native void expose(JSObject context, JSObject node);

    @JSFunctor
    private interface Press extends JSObject {
        void pressed();
    }

    @JSBody(params = "press", script = """
            document.addEventListener('keydown', e => {
              if (e.code === 'PageUp') { e.preventDefault(); press(); }
            });""")
    private static native void onPageUp(Press press);

    // Verlauf oder Menü offen (input.js): Skriptzeit und Auto-Modus stehen.
    @JSBody(script = "return document.body.dataset.paused === 'true';")
    private static native boolean paused();

    @JSBody(params = "message", script = "console.warn(message);")
    private static native void warn(String message);

    @JSBody(params = "url", script = """
            const p = window.kagayakiPreload;
            return p && p[url] !== undefined ? p[url] : null;""")
    private static native String preloaded(String url);

    private static ResourceProvider loadScripts() {
        Map<String, byte[]> files = new HashMap<>();
        for (String name : fetch("game/files.txt").split("\n")) {
            if (!name.isBlank()) {
                files.put(name.trim(), fetch("game/" + name.trim()).getBytes(StandardCharsets.UTF_8));
            }
        }
        return new ResourceProvider() {
            @Override
            public boolean contains(String path) {
                return files.containsKey(path);
            }

            @Override
            public byte[] readBytes(String path) throws IOException {
                byte[] data = files.get(path);
                if (data == null) {
                    throw new IOException("Fehlt: " + path);
                }
                return data;
            }

            @Override
            public List<String> listPaths() {
                return List.copyOf(files.keySet());
            }

            @Override
            public String getSourceDescription() {
                return "web";
            }
        };
    }
}
