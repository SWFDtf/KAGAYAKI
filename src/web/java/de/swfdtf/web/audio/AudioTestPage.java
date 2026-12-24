package de.swfdtf.web.audio;

import de.swfdtf.audio.AudioBusMatrix;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Testseite zu {@code #5437}: Messungen am {@link WebAudioMixer}, gestartet durch einen echten Klick. */
public final class AudioTestPage {

    private static final int RATE = 48_000;

    private static final StringBuilder OUT = new StringBuilder();

    private AudioTestPage() {
    }

    /**
     * Wartet auf den Klick auf {@code #start}.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        onClick(() -> {
            WebAudioMixer mixer = new WebAudioMixer();
            mixer.resume();
            new Thread(() -> {
                try {
                    measure(mixer);
                } catch (IOException | InterruptedException | RuntimeException ex) {
                    line("error", ex.toString());
                }
                publish(OUT.toString());
            }).start();
        });
    }

    private static void measure(WebAudioMixer mixer) throws IOException, InterruptedException {
        mixer.load("mixer.worklet.js");
        JSObject context = mixer.audioContext();
        String error = attach(context, mixer.outputNode());
        if (error != null) {
            throw new IOException(error);
        }
        mixer.registerSamples("a", RATE, sine(440, RATE * 2), null);
        mixer.registerSamples("b", RATE, sine(660, RATE * 2), sine(660, RATE * 2));
        mixer.registerSamples("short", RATE, sine(440, RATE * 3 / 10), null);
        mixer.load("wav", wav(sine(440, RATE)));
        Thread.sleep(300);
        line("state", state(context));
        line("sampleRate", String.valueOf(number(context, "sampleRate")));
        line("baseLatencyMs", String.valueOf(number(context, "baseLatency") * 1000));
        line("outputLatencyMs", String.valueOf(number(context, "outputLatency") * 1000));

        latency(mixer, context);
        crossfade(mixer);
        stream(mixer);
        queueAndVoice(mixer);
        busesAndVolume(mixer);
        trimAndReload(mixer);
    }

    // Räumen des Audio-Caches (#5478): während einer Überblendung und vor play/queue geräumter Dateien.
    private static void trimAndReload(WebAudioMixer mixer) throws IOException, InterruptedException {
        mixer.setReloader(path -> wav(sine(440, RATE)));
        mixer.stop("all", 0);
        // Den Tiefpass der Bus-Messung zurücknehmen.
        mixer.buses().setBusSettings("music", new AudioBusMatrix.BusSettings(0, 20_000));
        mixer.syncBuses(0);
        mixer.registerSamples("old", RATE, sine(440, RATE * 2), null);
        mixer.registerSamples("new", RATE, sine(440, RATE * 2), null);
        mixer.play("music", "old", true, 0, 1);
        Thread.sleep(300);
        mixer.play("music", "new", true, 1.0, 1);
        Thread.sleep(200);
        line("trimFreed", String.valueOf(mixer.trim(1.0)));
        // Erst nach der Überblendung messen: gleich hohe Töne löschen sich darin je nach Phase teilweise aus.
        Thread.sleep(1200);
        record();
        Thread.sleep(300);
        report("trimFade");
        mixer.stop("all", 0);
        // "wav" ist jetzt geräumt, "fresh" vorhanden: beide müssen nacheinander starten.
        mixer.registerSamples("fresh", RATE, sine(440, RATE / 5), null);
        int[] starts = {0};
        mixer.onStarted((id, seconds) -> starts[0]++);
        mixer.play("sound", "wav", false, 0, 1);
        mixer.queue("sound", List.of("fresh"));
        Thread.sleep(2500);
        line("reloadStarts", String.valueOf(starts[0]));
    }

    private static void latency(WebAudioMixer mixer, JSObject context) throws InterruptedException {
        double[] started = {-1};
        int[] tag = {0};
        mixer.onStarted((id, seconds) -> {
            if (id == tag[0]) {
                started[0] = seconds;
            }
        });
        double device = number(context, "baseLatency") + number(context, "outputLatency");
        List<Double> values = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            started[0] = -1;
            // Versatz, damit die Auslösungen nicht im Raster der Render-Quanten liegen.
            Thread.sleep(40 + i % 7);
            double sent = number(context, "currentTime");
            mixer.play("sound", "short", false, 0, 1);
            tag[0] = mixer.lastTag();
            Thread.sleep(60);
            if (started[0] >= 0) {
                values.add((started[0] - sent + device) * 1000);
            }
            mixer.stop("sound", 0);
        }
        Collections.sort(values);
        line("latencyCount", String.valueOf(values.size()));
        line("latencyMedianMs", String.valueOf(values.get(values.size() / 2)));
        line("latencyMaxMs", String.valueOf(values.get(values.size() - 1)));
    }

    private static void crossfade(WebAudioMixer mixer) throws InterruptedException {
        mixer.play("music", "a", true, 0, 1);
        Thread.sleep(400);
        record();
        Thread.sleep(300);
        mixer.play("music", "b", true, 1.0, 1);
        Thread.sleep(200);
        // Der Hauptthread blockiert mitten in der Überblendung; der Worklet-Mixer darf das nicht merken.
        busy(300);
        Thread.sleep(900);
        report("crossfade");
    }

    private static void stream(WebAudioMixer mixer) throws InterruptedException {
        mixer.stop("all", 0);
        mixer.openStream("music", 44_100, 0, 1);
        int chunk = 4_410;
        int sent = 0;
        for (; sent < 5; sent++) {
            mixer.append("music", sine(440, 44_100, sent * chunk, chunk), null);
        }
        Thread.sleep(150);
        record();
        for (; sent < 20; sent++) {
            mixer.append("music", sine(440, 44_100, sent * chunk, chunk), null);
            Thread.sleep(90);
        }
        report("stream");
        line("underruns", String.valueOf(underruns(mixer.outputNode())));
        mixer.endStream("music");
        mixer.stop("all", 0);
    }

    private static void queueAndVoice(WebAudioMixer mixer) throws InterruptedException {
        mixer.play("sound", "short", false, 0, 1);
        mixer.queue("sound", List.of("short", "short"));
        Thread.sleep(100);
        record();
        Thread.sleep(600);
        report("queue");
        mixer.stop("all", 0);
        mixer.voice("short");
        line("voiceActive", String.valueOf(mixer.getActiveVoiceAssetPath()));
        Thread.sleep(700);
        line("voiceAfter", String.valueOf(mixer.getActiveVoiceAssetPath()));
    }

    private static void busesAndVolume(WebAudioMixer mixer) throws InterruptedException {
        mixer.play("music", "wav", true, 0, 1);
        level(mixer, "rmsOpen");
        mixer.buses().setBusSettings("music", new AudioBusMatrix.BusSettings(-6.0206, 20_000));
        mixer.syncBuses(0.05);
        level(mixer, "rmsBusMinus6");
        mixer.setVolume("master", 0.5);
        level(mixer, "rmsMasterHalf");
        mixer.buses().setBusSettings("music", new AudioBusMatrix.BusSettings(0, 100));
        mixer.setVolume("master", 1);
        level(mixer, "rmsLowpass");
        mixer.stop("all", 0.2);
        level(mixer, "rmsStopped");
    }

    private static void level(WebAudioMixer mixer, String key) throws InterruptedException {
        Thread.sleep(400);
        record();
        Thread.sleep(200);
        report(key);
    }

    private static void report(String prefix) {
        for (String entry : stopRecording().split(";")) {
            int split = entry.indexOf(':');
            line(prefix + "." + entry.substring(0, split), entry.substring(split + 1));
        }
    }

    private static void line(String key, String value) {
        OUT.append(key).append('=').append(value).append('\n');
    }

    private static float[] sine(double hz, int frames) {
        return sine(hz, RATE, 0, frames);
    }

    private static float[] sine(double hz, int rate, int offset, int frames) {
        float[] samples = new float[frames];
        for (int i = 0; i < frames; i++) {
            samples[i] = (float) (0.5 * Math.sin(2 * Math.PI * hz * (offset + i) / rate));
        }
        return samples;
    }

    // Mono-16-Bit-WAV, damit auch der Weg über decodeAudioData gemessen wird.
    private static byte[] wav(float[] samples) {
        byte[] out = new byte[44 + samples.length * 2];
        ascii(out, 0, "RIFF");
        little(out, 4, out.length - 8, 4);
        ascii(out, 8, "WAVEfmt ");
        little(out, 16, 16, 4);
        little(out, 20, 1, 2);
        little(out, 22, 1, 2);
        little(out, 24, RATE, 4);
        little(out, 28, RATE * 2, 4);
        little(out, 32, 2, 2);
        little(out, 34, 16, 2);
        ascii(out, 36, "data");
        little(out, 40, samples.length * 2, 4);
        for (int i = 0; i < samples.length; i++) {
            little(out, 44 + i * 2, Math.round(samples[i] * 32_767), 2);
        }
        return out;
    }

    private static void ascii(byte[] out, int at, String text) {
        for (int i = 0; i < text.length(); i++) {
            out[at + i] = (byte) text.charAt(i);
        }
    }

    private static void little(byte[] out, int at, int value, int bytes) {
        for (int i = 0; i < bytes; i++) {
            out[at + i] = (byte) (value >> (8 * i));
        }
    }

    @JSFunctor
    private interface Click extends JSObject {
        void click();
    }

    @JSFunctor
    private interface Text extends JSObject {
        void accept(String text);
    }

    @Async
    private static native String attach(JSObject context, JSObject node);

    private static void attach(JSObject context, JSObject node, AsyncCallback<String> callback) {
        attachRecorder(context, node, callback::complete);
    }

    @Async
    private static native String stopRecording();

    private static void stopRecording(AsyncCallback<String> callback) {
        stopRecorder(callback::complete);
    }

    @Async
    private static native Integer underrunCount(JSObject node);

    private static void underrunCount(JSObject node, AsyncCallback<Integer> callback) {
        queryUnderruns(node, value -> callback.complete(Integer.parseInt(value)));
    }

    private static int underruns(JSObject node) {
        return underrunCount(node);
    }

    @JSBody(params = "listener", script = "document.getElementById('start').onclick = () => listener();")
    private static native void onClick(Click listener);

    // Ausgang stumm schalten: gemessen wird vor dem Stummschalter, die Lautsprecher bleiben still.
    @JSBody(params = {"context", "node", "done"}, script = """
            context.audioWorklet.addModule('recorder.worklet.js').then(() => {
              const recorder = new AudioWorkletNode(context, 'kagayaki-recorder', { outputChannelCount: [2] });
              const mute = context.createGain();
              mute.gain.value = 0;
              node.disconnect();
              node.connect(recorder);
              recorder.connect(mute);
              mute.connect(context.destination);
              window.recorder = recorder;
              done(null);
            }, e => done(String(e)));""")
    private static native void attachRecorder(JSObject context, JSObject node, Text done);

    @JSBody(script = "window.recorder.port.postMessage('start');")
    private static native void record();

    @JSBody(params = "done", script = """
            window.recorder.port.onmessage = e => done(e.data);
            window.recorder.port.postMessage('stop');""")
    private static native void stopRecorder(Text done);

    @JSBody(params = {"node", "done"}, script = """
            node.port.addEventListener('message', e => {
              if (e.data.type === 'stats') { done(String(e.data.underruns)); }
            }, { once: false });
            node.port.postMessage({ type: 'stats' });""")
    private static native void queryUnderruns(JSObject node, Text done);

    @JSBody(params = "millis", script = "const end = performance.now() + millis; while (performance.now() < end) { }")
    private static native void busy(int millis);

    @JSBody(params = "context", script = "return context.state;")
    private static native String state(JSObject context);

    @JSBody(params = {"object", "name"}, script = "return object[name] || 0;")
    private static native double number(JSObject object, String name);

    @JSBody(params = "text", script = """
            const result = document.getElementById('result');
            result.textContent = text;
            result.dataset.done = '1';""")
    private static native void publish(String text);
}
