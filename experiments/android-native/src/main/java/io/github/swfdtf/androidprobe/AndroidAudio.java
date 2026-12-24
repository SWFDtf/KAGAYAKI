package io.github.swfdtf.androidprobe;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;

import de.swfdtf.parser.ScriptRuntime;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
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
        private boolean loop;
        private float volume = 1f;
        private float gain = 1f;
        private float gainPerSecond;
    }

    private final File project;
    private final Map<String, Channel> channels = new HashMap<>();
    private boolean paused;
    private boolean background;
    private boolean menu;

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
                channel.player.setVolume(channel.volume * channel.gain, channel.volume * channel.gain);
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
     * @param hidden App ist im Hintergrund
     */
    public synchronized void setBackground(boolean hidden) {
        background = hidden;
        apply();
    }

    /**
     * @param open Pausenmenue ist offen
     */
    public synchronized void setMenu(boolean open) {
        menu = open;
        apply();
    }

    /** Ton laeuft nur, wenn weder Hintergrund noch Menue ihn anhalten. */
    private void apply() {
        if (paused == (background || menu)) {
            return;
        }
        paused = background || menu;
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
            player.setVolume(channel.volume * channel.gain, channel.volume * channel.gain);
            if (!paused) {
                player.start();
            }
            channel.player = player;
            Log.i(TAG, "AUDIO " + name + " " + path + (channel.loop ? " loop" : ""));
        } catch (IOException | IllegalStateException e) {
            Log.w(TAG, "Ton fehlt: " + path, e);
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
