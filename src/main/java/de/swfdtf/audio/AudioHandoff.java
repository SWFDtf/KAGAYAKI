package de.swfdtf.audio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wiedergabezustand aller Audiokanäle inklusive Position für die Geräteübergabe ({@code #5603}).
 */
public final class AudioHandoff {

    private AudioHandoff() {
    }

    /**
     * Serialisiert alle Kanäle.
     *
     * @param engine Quell-Engine
     * @return Bytes
     * @throws IOException bei Schreibfehlern
     */
    public static byte[] capture(AudioEngine engine) throws IOException {
        Map<String, AudioChannel.ChannelSnapshot> channels = engine.snapshotAllChannels();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(channels.size());
        for (Map.Entry<String, AudioChannel.ChannelSnapshot> entry : channels.entrySet()) {
            AudioChannel.ChannelSnapshot s = entry.getValue();
            out.writeUTF(entry.getKey());
            out.writeBoolean(s.assetPath() != null);
            out.writeUTF(s.assetPath() != null ? s.assetPath() : "");
            out.writeBoolean(s.loop());
            out.writeFloat(s.targetVolume());
            out.writeBoolean(s.playing());
            out.writeDouble(s.playbackSeconds());
        }
        return bytes.toByteArray();
    }

    /**
     * Stellt die Kanäle in der Ziel-Engine wieder her.
     *
     * @param engine Ziel-Engine
     * @param state  Ergebnis von {@link #capture(AudioEngine)}
     * @throws IOException bei beschädigten Daten
     */
    public static void apply(AudioEngine engine, byte[] state) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(state));
        Map<String, AudioChannel.ChannelSnapshot> channels = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            String name = in.readUTF();
            boolean hasAsset = in.readBoolean();
            String asset = in.readUTF();
            channels.put(name, new AudioChannel.ChannelSnapshot(hasAsset ? asset : null, in.readBoolean(),
                    in.readFloat(), in.readBoolean(), in.readDouble()));
        }
        engine.restoreAllChannels(channels);
    }
}
