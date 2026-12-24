package io.github.swfdtf.androidprobe;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;

import de.swfdtf.parser.ScriptRuntime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Ton der Engine ueber {@link MediaPlayer}, ein Spieler je Kanal. Aufrufe kommen aus GL- und UI-Thread.
 * Warteschlangen und Blenden laufen ueber {@link #update(double)}, ohne Rueckrufe.
 */
public final class AndroidAudio implements ScriptRuntime.AudioBridge {

    private static final String TAG = "Probe";

    /** Ein belegter Kanal. */
    private static final class Channel {
        private final Deque<String> queue = new ArrayDeque<>();
        private MediaPlayer player;
        private String path = "";
        private boolean loop;
        private float volume = 1f;
        private float gain = 1f;
        private float gainPerSecond;
    }

    private final File project;
    private final Map<String, Channel> channels = new HashMap<>();
    private boolean paused;
    private boolean background;
    private boolean voiceResumed;
    private final Map<String, Float> mix = new HashMap<>();

    /**
     * @param project Projektverzeichnis mit den Tondateien
     */
    public AndroidAudio(File project) {
        this.project = project;
    }

    @Override
    public synchronized void play(String ch, String path, boolean loop, double fadeIn, double vol) {
        Channel channel = channels.computeIfAbsent(ch, key -> new Channel());
        channel.queue.clear();
        channel.loop = loop;
        channel.volume = (float) Math.max(0.0, Math.min(1.0, vol));
        channel.gain = fadeIn > 0 ? 0f : 1f;
        channel.gainPerSecond = fadeIn > 0 ? (float) (1.0 / fadeIn) : 0f;
        start(ch, channel, path);
    }

    @Override
    public synchronized void queue(String ch, List<String> paths) {
        channels.computeIfAbsent(ch, key -> new Channel()).queue.addAll(paths);
    }

    @Override
    public synchronized void stop(String ch, double fadeOut) {
        Channel channel = channels.get(ch);
        if (channel == null) {
            return;
        }
        channel.queue.clear();
        if (fadeOut > 0 && channel.player != null) {
            channel.gainPerSecond = (float) (-1.0 / fadeOut);
        } else {
            release(channel);
        }
    }

    @Override
    public synchronized void voice(String path) {
        play("voice", path, false, 0, 1);
    }

    @Override
    public synchronized String getActiveVoiceAssetPath() {
        Channel voice = channels.get("voice");
        return voice == null || voice.player == null ? null : voice.path;
    }

    @Override
    public synchronized double getActiveVoicePlaybackSeconds() {
        Channel voice = channels.get("voice");
        return voice == null || voice.player == null ? 0 : voice.player.getCurrentPosition() / 1000.0;
    }

    @Override
    public synchronized void resumeVoiceAt(String path, double offsetSeconds) {
        voice(path);
        Channel voice = channels.get("voice");
        if (voice.player != null) {
            voice.player.seekTo((int) (offsetSeconds * 1000));
        }
        voiceResumed = true;
    }

    /**
     * Haelt alle Kanaele ausser der Stimme fest (die merkt sich der Spielstand selbst). Ausblendende gelten als
     * gestoppt. Im Menue sind die Spieler pausiert, zaehlen also trotzdem.
     *
     * @return Daten fuer {@link #restore(byte[])}
     * @throws IOException bei Schreibfehlern
     */
    public synchronized byte[] save() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            for (Map.Entry<String, Channel> entry : channels.entrySet()) {
                Channel channel = entry.getValue();
                boolean sounding = channel.player != null && channel.gainPerSecond >= 0
                        && (paused || channel.player.isPlaying());
                if ("voice".equals(entry.getKey()) || !sounding && channel.queue.isEmpty()) {
                    continue;
                }
                out.writeBoolean(true);
                out.writeUTF(entry.getKey());
                out.writeUTF(sounding ? channel.path : "");
                out.writeBoolean(channel.loop);
                out.writeFloat(channel.volume);
                out.writeInt(sounding ? channel.player.getCurrentPosition() : 0);
                out.writeInt(channel.queue.size());
                for (String path : channel.queue) {
                    out.writeUTF(path);
                }
            }
            out.writeBoolean(false);
        }
        return bytes.toByteArray();
    }

    /**
     * Ersetzt alle laufenden Kanaele durch den gespeicherten Stand.
     *
     * @param data aus {@link #save()}
     * @throws IOException bei unlesbaren Daten
     */
    public synchronized void restore(byte[] data) throws IOException {
        Iterator<Map.Entry<String, Channel>> old = channels.entrySet().iterator();
        while (old.hasNext()) {
            Map.Entry<String, Channel> entry = old.next();
            if (!"voice".equals(entry.getKey()) || !voiceResumed) {
                release(entry.getValue());
                old.remove();
            }
        }
        voiceResumed = false;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            while (in.readBoolean()) {
                String name = in.readUTF();
                String path = in.readUTF();
                Channel channel = channels.computeIfAbsent(name, key -> new Channel());
                channel.loop = in.readBoolean();
                channel.volume = in.readFloat();
                int position = in.readInt();
                for (int i = in.readInt(); i > 0; i--) {
                    channel.queue.add(in.readUTF());
                }
                if (!path.isEmpty()) {
                    start(name, channel, path);
                    if (channel.player != null) {
                        channel.player.seekTo(position);
                    }
                }
            }
        }
    }

    /**
     * Blenden fortschreiben und das naechste Stueck einer Warteschlange starten.
     *
     * @param dt Sekunden
     */
    public synchronized void update(double dt) {
        if (paused) {
            return;
        }
        for (Map.Entry<String, Channel> entry : channels.entrySet()) {
            Channel channel = entry.getValue();
            if (channel.player != null && channel.gainPerSecond != 0f) {
                channel.gain = Math.max(0f, Math.min(1f, channel.gain + channel.gainPerSecond * (float) dt));
                apply(entry.getKey(), channel);
                if (channel.gain == 0f) {
                    release(channel);
                } else if (channel.gain == 1f) {
                    channel.gainPerSecond = 0f;
                }
            }
            if ((channel.player == null || !channel.player.isPlaying()) && !channel.queue.isEmpty()) {
                channel.loop = false;
                channel.gain = 1f;
                channel.gainPerSecond = 0f;
                start(entry.getKey(), channel, channel.queue.poll());
            }
        }
    }

    /**
     * Lautstaerke aus den Einstellungen; wirkt sofort auf laufende Kanaele.
     *
     * @param ch     Kanalname
     * @param factor 0..1 (bereits mit der Gesamtlautstaerke verrechnet)
     */
    public synchronized void setMix(String ch, float factor) {
        Float old = mix.put(ch, factor);
        if (old != null && old != factor) {
            Log.i(TAG, "MIX " + ch + " " + factor);
        }
        Channel channel = channels.get(ch);
        if (channel != null && channel.player != null && (old == null || old != factor)) {
            apply(ch, channel);
        }
    }

    private void apply(String name, Channel channel) {
        float volume = channel.volume * channel.gain * mix.getOrDefault(name, 1f);
        channel.player.setVolume(volume, volume);
    }

    /**
     * @param hidden App ist im Hintergrund
     */
    public synchronized void setBackground(boolean hidden) {
        background = hidden;
        apply();
    }

    /** Im Hintergrund steht der Ton. */
    private void apply() {
        if (paused == background) {
            return;
        }
        paused = background;
        if (!paused) {
            for (Channel channel : channels.values()) {
                if (channel.player != null) {
                    channel.player.start();
                }
            }
            return;
        }
        for (Channel channel : channels.values()) {
            if (channel.player != null && channel.player.isPlaying()) {
                channel.player.pause();
            } else if (channel.player != null) {
                // Zu Ende gespielt: nicht wieder anstossen.
                release(channel);
            }
        }
    }

    /** Alles beenden und freigeben. */
    public synchronized void stopAll() {
        for (Channel channel : channels.values()) {
            release(channel);
        }
        channels.clear();
    }

    private void start(String name, Channel channel, String path) {
        release(channel);
        MediaPlayer player = new MediaPlayer();
        try {
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build());
            player.setDataSource(new File(project, path).getPath());
            player.setLooping(channel.loop);
            player.prepare();
            channel.player = player;
            apply(name, channel);
            if (!paused) {
                player.start();
            }
            channel.path = path;
            Log.i(TAG, "AUDIO " + name + " " + path + (channel.loop ? " loop" : ""));
        } catch (IOException | IllegalStateException e) {
            Log.w(TAG, "Ton fehlt: " + path, e);
            channel.player = null;
            player.release();
        }
    }

    private static void release(Channel channel) {
        if (channel.player != null) {
            channel.player.release();
            channel.player = null;
        }
    }
}
