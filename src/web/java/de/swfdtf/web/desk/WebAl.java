package de.swfdtf.web.desk;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int16Array;
import org.teavm.jso.typedarrays.Int8Array;

/**
 * Die von der Engine benutzte OpenAL-Teilmenge über Web Audio. Der Browser gibt Ton erst nach der ersten
 * Berührung oder Taste frei; bis dahin steht die Uhr des {@code AudioContext}.
 */
public final class WebAl {

    @JSFunctor
    private interface Done extends JSObject {
        void done(JSObject result);
    }

    private WebAl() {
    }

    /**
     * Öffnet den {@code AudioContext}.
     *
     * @return ob der Browser Web Audio hat
     */
    @JSBody(script = "if (!window.AudioContext) { return false; }"
            + "var audioContext = new AudioContext(); var master = audioContext.createGain();"
            + "master.connect(audioContext.destination);"
            + "window.kal = {context: audioContext, master: master, buffers: {}, sources: {}, next: 1};"
            + "['pointerdown', 'keydown', 'touchend'].forEach(function (name) {"
            + "window.addEventListener(name, function () { audioContext.resume(); }, true); });"
            + "return true;")
    public static native boolean open();

    /** @return neue Puffernummer */
    @JSBody(script = "return window.kal.next++;")
    public static native int genBuffer();

    /** @return neue Quellennummer */
    @JSBody(script = "var number = window.kal.next++;"
            + "window.kal.sources[number] = {buffer: 0, gain: 1, pitch: 1, loop: false, pan: 0, offset: 0,"
            + "node: null, level: null, panner: null}; return number;")
    public static native int genSource();

    /** @param buffer Puffernummer */
    @JSBody(params = "buffer", script = "delete window.kal.buffers[buffer];")
    public static native void deleteBuffer(int buffer);

    /** @param source Quellennummer */
    public static void deleteSource(int source) {
        stop(source);
        forget(source);
    }

    @JSBody(params = "source", script = "delete window.kal.sources[source];")
    private static native void forget(int source);

    /**
     * Füllt einen Puffer mit 16-Bit-Samples.
     *
     * @param buffer   Puffernummer
     * @param channels 1 oder 2
     * @param data     verschachtelte Samples
     * @param rate     Abtastrate
     */
    @JSBody(params = {"buffer", "channels", "data", "rate"}, script = "var frames = data.length / channels;"
            + "if (frames < 1) { return; }"
            + "var audio = window.kal.context.createBuffer(channels, frames, rate);"
            + "for (var channel = 0; channel < channels; channel++) {"
            + "var target = audio.getChannelData(channel);"
            + "for (var index = 0; index < frames; index++) {"
            + "target[index] = data[index * channels + channel] / 32768; } }"
            + "window.kal.buffers[buffer] = audio;")
    public static native void bufferData(int buffer, int channels, Int16Array data, int rate);

    /**
     * Setzt eine Eigenschaft der Quelle (OpenAL-Konstanten).
     *
     * @param source    Quellennummer
     * @param parameter {@code AL_*}
     * @param value     Wert; für {@code AL_POSITION} die seitliche Lage
     */
    @JSBody(params = {"source", "parameter", "value"}, script = "var entry = window.kal.sources[source];"
            + "if (!entry) { return; }"
            + "if (parameter === 0x1009) { entry.buffer = value; }"
            + "else if (parameter === 0x1007) { entry.loop = value !== 0; }"
            + "else if (parameter === 0x1024) { entry.offset = value; }"
            + "else if (parameter === 0x100A) { entry.gain = value;"
            + "if (entry.level) { entry.level.gain.value = value; } }"
            + "else if (parameter === 0x1003) { entry.pitch = value;"
            + "if (entry.node) { entry.node.playbackRate.value = value; } }"
            + "else if (parameter === 0x1004) { entry.pan = Math.max(-1, Math.min(1, value));"
            + "if (entry.panner) { entry.panner.pan.value = entry.pan; } }")
    public static native void set(int source, int parameter, float value);

    /** @param source Quellennummer */
    @JSBody(params = "source", script = "var entry = window.kal.sources[source];"
            + "if (!entry || !window.kal.buffers[entry.buffer]) { return; }"
            + "var audioContext = window.kal.context;"
            + "entry.node = audioContext.createBufferSource(); entry.node.buffer = window.kal.buffers[entry.buffer];"
            + "entry.node.loop = entry.loop; entry.node.playbackRate.value = entry.pitch;"
            + "entry.level = audioContext.createGain(); entry.level.gain.value = entry.gain;"
            + "entry.node.connect(entry.level); var last = entry.level;"
            + "if (entry.pan !== 0) { entry.panner = audioContext.createStereoPanner();"
            + "entry.panner.pan.value = entry.pan; last.connect(entry.panner); last = entry.panner; }"
            + "last.connect(window.kal.master); entry.node.start(0, entry.offset);")
    public static native void play(int source);

    /** @param source Quellennummer */
    @JSBody(params = "source", script = "var entry = window.kal.sources[source];"
            + "if (entry && entry.node) { entry.node.stop(); entry.node.disconnect(); entry.level.disconnect();"
            + "entry.node = null; entry.level = null; entry.panner = null; }")
    public static native void stop(int source);

    /** @param value Lautstärke des Hörers */
    @JSBody(params = "value", script = "window.kal.master.gain.value = value;")
    public static native void masterGain(float value);

    /**
     * Dekodiert eine Tondatei.
     *
     * @param data Dateiinhalt
     * @return Objekt für {@link #channels}, {@link #rate}, {@link #samples} oder {@code null}
     */
    @Async
    public static native JSObject decode(Int8Array data);

    private static void decode(Int8Array data, AsyncCallback<JSObject> callback) {
        decodeData(data, callback::complete);
    }

    @JSBody(params = {"data", "done"}, script = "new OfflineAudioContext(2, 1, 48000)"
            + ".decodeAudioData(data.slice().buffer).then(function (audio) {"
            + "var channels = Math.min(2, audio.numberOfChannels);"
            + "var samples = new Int16Array(audio.length * channels);"
            + "for (var channel = 0; channel < channels; channel++) {"
            + "var source = audio.getChannelData(channel);"
            + "for (var index = 0; index < audio.length; index++) {"
            + "samples[index * channels + channel] = Math.max(-1, Math.min(1, source[index])) * 32767; } }"
            + "done({channels: channels, rate: audio.sampleRate, samples: samples}); },"
            + "function () { done(null); });")
    private static native void decodeData(Int8Array data, Done done);

    /** Siehe {@link #decode}. */
    @JSBody(params = "audio", script = "return audio.channels;")
    public static native int channels(JSObject audio);

    /** Siehe {@link #decode}. */
    @JSBody(params = "audio", script = "return audio.rate;")
    public static native int rate(JSObject audio);

    /** Siehe {@link #decode}. */
    @JSBody(params = "audio", script = "return audio.samples;")
    public static native Int16Array samples(JSObject audio);
}
