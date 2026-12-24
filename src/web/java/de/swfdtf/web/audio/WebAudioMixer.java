package de.swfdtf.web.audio;

import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.platform.LowMemoryResponder;
import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.typedarrays.Float32Array;
import org.teavm.jso.typedarrays.Uint8Array;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Browser-Ersatz für die OpenAL-{@code AudioEngine} ({@code #5437}): Ein {@code AudioWorklet}
 * ({@code mixer.worklet.js}) mischt Kanäle mit Gleichleistungs-Crossfade, Warteschlange und Streaming. Skripte
 * sprechen ihn über dieselbe {@link ScriptRuntime.AudioBridge} an wie den Desktop-Mixer; Busse, Gains, Tiefpässe
 * und Snapshots werden mit {@link AudioBusMatrix} beschrieben.
 *
 * <p>Die dekodierten Puffer sind als Audio-Cache räumbar ({@code #5478}); mit {@link #setReloader(Reloader)} werden
 * geräumte Dateien beim nächsten Abspielen neu geladen.</p>
 *
 * <p>Ablauf: Konstruktor und {@link #resume()} innerhalb einer Nutzergeste aufrufen, danach
 * {@link #load(String)} aus einem TeaVM-Thread.</p>
 */
public final class WebAudioMixer implements ScriptRuntime.AudioBridge, LowMemoryResponder.ReclaimableCache {

    /** Liefert den Inhalt einer geräumten Audiodatei erneut. */
    public interface Reloader {
        /**
         * Liest die Datei.
         *
         * @param path Asset-Pfad
         * @return Dateiinhalt
         * @throws IOException wenn die Datei nicht gelesen werden kann
         */
        byte[] read(String path) throws IOException;
    }

    private static final String MUSIC = "music";
    private static final String SOUND = "sound";
    private static final String VOICE = "voice";

    private final JSObject context;
    private final double sampleRate;
    private final AudioBusMatrix buses;
    private final Set<String> assets = new HashSet<>();
    private final Map<String, Long> sizes = new HashMap<>();
    private final Set<String> evicted = new HashSet<>();
    // Je Kanal: zuletzt gestartete oder eingereihte Dateien (werden nicht geräumt) und zuletzt vergebene Kennung.
    private final Map<String, Set<String>> inUse = new HashMap<>();
    private final Map<String, Integer> latest = new HashMap<>();
    private Reloader reloader;
    private final Map<String, Double> channelVolumes = new HashMap<>();
    private BiConsumer<Integer, Double> startListener = (tag, seconds) -> {
    };
    private JSObject node;
    private String activeVoice;
    private int activeVoiceTag;
    private int nextTag;

    /** Erzeugt den {@code AudioContext} mit Latenzhinweis {@code interactive}. */
    public WebAudioMixer() {
        this.context = createContext();
        this.sampleRate = number(context, "sampleRate");
        this.buses = new AudioBusMatrix((float) sampleRate);
        for (String bus : List.of(MUSIC, SOUND, VOICE, "ambient")) {
            buses.addBus(bus, AudioBusMatrix.MASTER);
        }
    }

    /** Setzt den Kontext fort (Autoplay-Richtlinie: aus einer Nutzergeste aufrufen). */
    public void resume() {
        resume(context);
    }

    /**
     * Lädt das Worklet-Modul und verbindet den Mixer mit dem Ausgang.
     *
     * @param workletUrl Adresse von {@code mixer.worklet.js}
     * @throws IOException wenn das Modul nicht geladen werden kann
     */
    public void load(String workletUrl) throws IOException {
        String error = await(done -> addModule(context, workletUrl, done));
        if (error != null) {
            throw new IOException("AudioWorklet: " + error);
        }
        node = createNode(context, this::receive);
        syncBuses(0);
    }

    /**
     * Registriert dekodierte Samples unter einem Asset-Pfad (Gegenstück zu {@code registerInMemoryAudio}).
     *
     * @param path  Asset-Pfad
     * @param rate  Abtastrate der Samples
     * @param left  linker (oder Mono-)Kanal
     * @param right rechter Kanal oder {@code null}
     */
    public void registerSamples(String path, int rate, float[] left, float[] right) {
        long bytes = 4L * (left.length + (right == null ? 0 : right.length));
        postBuffer(node, path, rate, channelData(left, right));
        registered(path, bytes);
    }

    /**
     * Dekodiert eine Audiodatei mit dem Browser ({@code decodeAudioData}) und registriert sie.
     *
     * @param path    Asset-Pfad
     * @param encoded Dateiinhalt (WAV, Ogg, MP3 – je nach Browser)
     * @throws IOException wenn der Browser die Datei nicht dekodieren kann
     */
    public void load(String path, byte[] encoded) throws IOException {
        Uint8Array bytes = new Uint8Array(encoded.length);
        for (int i = 0; i < encoded.length; i++) {
            bytes.set(i, (short) (encoded[i] & 0xFF));
        }
        String error = await(done -> decode(context, node, path, bytes, done));
        if (error != null) {
            throw new IOException("Audio nicht dekodierbar: " + path + " (" + error + ")");
        }
        registered(path, (long) number(node, "bytes:" + path));
    }

    /**
     * Setzt die Quelle für geräumte Dateien.
     *
     * @param source Quelle
     */
    public void setReloader(Reloader source) {
        this.reloader = Objects.requireNonNull(source, "source");
    }

    @Override
    public LowMemoryResponder.Category category() {
        return LowMemoryResponder.Category.AUDIO;
    }

    @Override
    public long residentBytes() {
        long total = 0;
        for (long bytes : sizes.values()) {
            total += bytes;
        }
        return total;
    }

    @Override
    public long trim(double fraction) {
        if (reloader == null) {
            return 0;
        }
        Set<String> busy = new HashSet<>();
        inUse.values().forEach(busy::addAll);
        double target = residentBytes() * fraction;
        long freed = 0;
        for (String path : List.copyOf(sizes.keySet())) {
            if (freed >= target) {
                break;
            }
            if (!busy.contains(path)) {
                freed += sizes.remove(path);
                assets.remove(path);
                evicted.add(path);
                postUnload(node, path);
            }
        }
        return freed;
    }

    private void registered(String path, long bytes) {
        assets.add(path);
        evicted.remove(path);
        sizes.put(path, bytes);
    }

    private void reload(List<String> paths, Runnable then) {
        new Thread(() -> {
            for (String path : paths) {
                try {
                    if (evicted.contains(path)) {
                        load(path, reloader.read(path));
                    }
                } catch (IOException ex) {
                    warn(ex.getMessage());
                }
            }
            then.run();
        }).start();
    }

    @Override
    public void play(String ch, String path, boolean loop, double fadeIn, double vol) {
        play(ch, path, loop, fadeIn, vol, 0.0);
    }

    @Override
    public void play(String ch, String path, boolean loop, double fadeIn, double vol, double loopStartSeconds) {
        start(channel(ch, SOUND), path, loop, fadeIn, vol, loopStartSeconds);
    }

    @Override
    public void queue(String ch, List<String> paths) {
        if (paths == null) {
            return;
        }
        String channel = channel(ch, MUSIC);
        ensureBus(channel);
        List<String> known = paths.stream().filter(p -> assets.contains(p) || evicted.contains(p)).toList();
        inUse.computeIfAbsent(channel, key -> new HashSet<>()).addAll(known);
        Runnable post = () -> {
            JSArray<JSObject> entries = new JSArray<>();
            for (String path : known) {
                if (assets.contains(path)) {
                    entries.push(queueEntry(path, ++nextTag));
                }
            }
            postQueue(node, channel, entries);
        };
        if (known.stream().anyMatch(evicted::contains)) {
            reload(known, post);
        } else {
            post.run();
        }
    }

    @Override
    public void stop(String ch, double fadeOut) {
        String channel = channel(ch, "all");
        if ("all".equalsIgnoreCase(channel) || VOICE.equals(channel)) {
            activeVoice = null;
        }
        if ("all".equalsIgnoreCase(channel)) {
            latest.clear();
        } else {
            latest.remove(channel);
        }
        postStop(node, "all".equalsIgnoreCase(channel) ? "all" : channel, frames(fadeOut));
    }

    @Override
    public void voice(String path) {
        int tag = start(VOICE, path, false, 0.0, 1.0, 0.0);
        if (tag > 0) {
            activeVoice = path;
            activeVoiceTag = tag;
        }
    }

    @Override
    public String getActiveVoiceAssetPath() {
        return activeVoice;
    }

    /**
     * Beginnt eine Streaming-Wiedergabe; Blöcke folgen mit {@link #append(String, float[], float[])}.
     *
     * @param ch     Kanal
     * @param rate   Abtastrate der Blöcke
     * @param fadeIn Überblendzeit in Sekunden
     * @param vol    Lautstärke in {@code [0, 1]}
     */
    public void openStream(String ch, int rate, double fadeIn, double vol) {
        String channel = channel(ch, MUSIC);
        ensureBus(channel);
        postStream(node, channel, rate, frames(fadeIn), vol, ++nextTag);
    }

    /**
     * Hängt einen dekodierten Block an den laufenden Stream an.
     *
     * @param ch    Kanal
     * @param left  linker (oder Mono-)Kanal
     * @param right rechter Kanal oder {@code null}
     */
    public void append(String ch, float[] left, float[] right) {
        postChunk(node, channel(ch, MUSIC), channelData(left, right));
    }

    /**
     * Beendet den Stream; die restlichen Blöcke werden noch gespielt.
     *
     * @param ch Kanal
     */
    public void endStream(String ch) {
        postEndStream(node, channel(ch, MUSIC));
    }

    /**
     * Die Bus-Matrix. Änderungen ({@code addBus}, {@code setBusSettings}, {@code applySnapshot} mit Zeit 0) werden
     * erst mit {@link #syncBuses(double)} im Worklet wirksam.
     *
     * @return Bus-Matrix
     */
    public AudioBusMatrix buses() {
        return buses;
    }

    /**
     * Überträgt alle Busse an das Worklet und blendet dorthin über (Gain linear in dB, Cutoff logarithmisch).
     *
     * @param fadeSeconds Überblendzeit in Sekunden
     */
    public void syncBuses(double fadeSeconds) {
        for (String bus : buses.busNames()) {
            double volume = channelVolumes.getOrDefault(bus, 1.0);
            double db = volume <= 0.0 ? AudioBusMatrix.MIN_GAIN_DB
                    : buses.currentGainDb(bus) + 20.0 * Math.log10(volume);
            postBus(node, bus, buses.parentOf(bus), db, buses.currentCutoffHz(bus), frames(fadeSeconds));
        }
    }

    /**
     * Setzt die Nutzerlautstärke eines Kanals bzw. von {@code master} (wie die Einstellungen am Desktop).
     *
     * @param ch     Kanal oder {@code master}
     * @param volume Lautstärke in {@code [0, 1]}
     */
    public void setVolume(String ch, double volume) {
        Objects.requireNonNull(ch, "ch");
        ensureBus(ch);
        channelVolumes.put(ch, Math.max(0.0, Math.min(1.0, volume)));
        // Kurze Rampe gegen Zipper-Geräusche.
        syncBuses(0.01);
    }

    /**
     * Meldet für jede Stimme die Kontextzeit ihres ersten Samples (Latenzmessung).
     *
     * @param listener erhält Stimmen-Kennung und Kontextzeit in Sekunden
     */
    public void onStarted(BiConsumer<Integer, Double> listener) {
        this.startListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Kennung der zuletzt gestarteten Stimme.
     *
     * @return Kennung
     */
    public int lastTag() {
        return nextTag;
    }

    /**
     * Der {@code AudioContext}.
     *
     * @return JavaScript-Objekt
     */
    public JSObject audioContext() {
        return context;
    }

    /**
     * Der Worklet-Knoten (für Analyser oder eigene Ausgangsketten).
     *
     * @return JavaScript-Objekt
     */
    public JSObject outputNode() {
        return node;
    }

    private int start(String channel, String path, boolean loop, double fadeIn, double vol, double loopStart) {
        if (path == null || !assets.contains(path) && !evicted.contains(path)) {
            warn("Audio nicht geladen: " + path);
            return 0;
        }
        ensureBus(channel);
        if (VOICE.equals(channel)) {
            activeVoice = null;
        }
        int tag = ++nextTag;
        latest.put(channel, tag);
        inUse.put(channel, new HashSet<>(List.of(path)));
        Runnable post = () -> postPlay(node, channel, path, loop, frames(fadeIn), Math.max(0.0, Math.min(1.0, vol)),
                loopStart, tag);
        if (evicted.contains(path)) {
            // Ein inzwischen ersetzter oder gestoppter Kanal wird nicht nachträglich gestartet.
            reload(List.of(path), () -> {
                if (Integer.valueOf(tag).equals(latest.get(channel)) && assets.contains(path)) {
                    post.run();
                }
            });
        } else {
            post.run();
        }
        return tag;
    }

    private void ensureBus(String channel) {
        if (!buses.busNames().contains(channel)) {
            buses.addBus(channel, AudioBusMatrix.MASTER);
            postBus(node, channel, AudioBusMatrix.MASTER, 0.0, AudioBusMatrix.OPEN_CUTOFF_HZ, 0);
        }
    }

    private void receive(String type, int tag, double frame) {
        if ("started".equals(type)) {
            startListener.accept(tag, frame / sampleRate);
        } else if (tag == activeVoiceTag) {
            activeVoice = null;
        }
    }

    private int frames(double seconds) {
        return (int) Math.round(Math.max(0.0, seconds) * sampleRate);
    }

    private static String channel(String ch, String fallback) {
        return ch == null || ch.isBlank() ? fallback : ch.trim();
    }

    private static JSArray<Float32Array> channelData(float[] left, float[] right) {
        JSArray<Float32Array> data = new JSArray<>();
        data.push(toArray(left));
        if (right != null) {
            data.push(toArray(right));
        }
        return data;
    }

    private static Float32Array toArray(float[] samples) {
        Float32Array array = new Float32Array(samples.length);
        for (int i = 0; i < samples.length; i++) {
            array.set(i, samples[i]);
        }
        return array;
    }

    @JSFunctor
    private interface Done extends JSObject {
        void done(String error);
    }

    @JSFunctor
    private interface Listener extends JSObject {
        void event(String type, int tag, double frame);
    }

    private interface Request {
        void start(Done done);
    }

    @Async
    private static native String await(Request request);

    private static void await(Request request, AsyncCallback<String> callback) {
        request.start(callback::complete);
    }

    @JSBody(script = "return new AudioContext({ latencyHint: 'interactive' });")
    private static native JSObject createContext();

    @JSBody(params = "context", script = "context.resume();")
    private static native void resume(JSObject context);

    @JSBody(params = {"object", "name"}, script = "return object[name] || 0;")
    private static native double number(JSObject object, String name);

    @JSBody(params = "message", script = "console.warn(message);")
    private static native void warn(String message);

    @JSBody(params = {"context", "url", "done"}, script = """
            context.audioWorklet.addModule(url).then(() => done(null), e => done(String(e)));""")
    private static native void addModule(JSObject context, String url, Done done);

    @JSBody(params = {"context", "listener"}, script = """
            const node = new AudioWorkletNode(context, 'kagayaki-mixer',
              { numberOfInputs: 0, outputChannelCount: [2] });
            node.port.onmessage = e => {
              if (e.data.type !== 'stats') { listener(e.data.type, e.data.tag, e.data.frame || 0); }
            };
            node.connect(context.destination);
            return node;""")
    private static native JSObject createNode(JSObject context, Listener listener);

    @JSBody(params = {"node", "id", "rate", "data"}, script = """
            node.port.postMessage({ type: 'buffer', id: id, rate: rate, data: data }, data.map(a => a.buffer));""")
    private static native void postBuffer(JSObject node, String id, int rate, JSArray<Float32Array> data);

    @JSBody(params = {"context", "node", "id", "bytes", "done"}, script = """
            context.decodeAudioData(bytes.buffer, audio => {
              const data = [];
              for (let c = 0; c < Math.min(2, audio.numberOfChannels); c++) {
                data.push(audio.getChannelData(c).slice());
              }
              node['bytes:' + id] = data.reduce((sum, a) => sum + a.byteLength, 0);
              node.port.postMessage({ type: 'buffer', id: id, rate: audio.sampleRate, data: data },
                data.map(a => a.buffer));
              done(null);
            }, e => done(String(e)));""")
    private static native void decode(JSObject context, JSObject node, String id, Uint8Array bytes, Done done);

    @JSBody(params = {"node", "id"}, script = "node.port.postMessage({ type: 'unload', id: id });")
    private static native void postUnload(JSObject node, String id);

    @JSBody(params = {"node", "channel", "id", "loop", "fade", "volume", "loopStart", "tag"}, script = """
            node.port.postMessage({ type: 'play', channel: channel, id: id, loop: loop, fade: fade, volume: volume,
              loopStart: loopStart, tag: tag });""")
    private static native void postPlay(JSObject node, String channel, String id, boolean loop, int fade,
            double volume, double loopStart, int tag);

    @JSBody(params = {"node", "channel", "rate", "fade", "volume", "tag"}, script = """
            node.port.postMessage({ type: 'play', channel: channel, stream: true, rate: rate, fade: fade,
              volume: volume, loop: false, loopStart: 0, tag: tag });""")
    private static native void postStream(JSObject node, String channel, int rate, int fade, double volume, int tag);

    @JSBody(params = {"node", "channel", "data"}, script = """
            node.port.postMessage({ type: 'chunk', channel: channel, data: data }, data.map(a => a.buffer));""")
    private static native void postChunk(JSObject node, String channel, JSArray<Float32Array> data);

    @JSBody(params = {"node", "channel"}, script = "node.port.postMessage({ type: 'endStream', channel: channel });")
    private static native void postEndStream(JSObject node, String channel);

    @JSBody(params = {"id", "tag"}, script = "return { id: id, tag: tag };")
    private static native JSObject queueEntry(String id, int tag);

    @JSBody(params = {"node", "channel", "ids"}, script = """
            node.port.postMessage({ type: 'queue', channel: channel, ids: ids });""")
    private static native void postQueue(JSObject node, String channel, JSArray<JSObject> ids);

    @JSBody(params = {"node", "channel", "fade"}, script = """
            node.port.postMessage({ type: 'stop', channel: channel, fade: fade });""")
    private static native void postStop(JSObject node, String channel, int fade);

    @JSBody(params = {"node", "name", "parent", "db", "cutoff", "ramp"}, script = """
            node.port.postMessage({ type: 'bus', name: name, parent: parent, db: db, cutoff: cutoff, ramp: ramp });""")
    private static native void postBus(JSObject node, String name, String parent, double db, double cutoff, int ramp);
}
