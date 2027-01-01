package de.swfdtf.audio;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gebündelte Klangdateien mit Index im Kopf ({@code .vsbank}), speichergemappt gelesen und mit
 * begrenztem LRU-Speicher dekodiert ({@code #2087}).
 */
public final class SoundBank {

    private static final int MAGIC = 0x5653424B;

    private record Entry(int offset, int length) {
    }

    private final MappedByteBuffer data;
    private final Map<String, Entry> index = new HashMap<>();
    private final LinkedHashMap<String, AudioDecoder.DecodedAudio> cache = new LinkedHashMap<>(64, 0.75f, true);
    private final long budgetBytes;
    private long cachedBytes;

    private SoundBank(MappedByteBuffer data, long budgetBytes) throws IOException {
        this.data = data;
        this.budgetBytes = budgetBytes;
        if (data.remaining() < 8 || data.getInt() != MAGIC) {
            throw new IOException("Not a .vsbank file");
        }
        int count = data.getInt();
        for (int i = 0; i < count; i++) {
            byte[] name = new byte[data.getShort() & 0xFFFF];
            data.get(name);
            index.put(new String(name, StandardCharsets.UTF_8), new Entry(data.getInt(), data.getInt()));
        }
    }

    /**
     * Schreibt eine Bank.
     *
     * @param target Datei
     * @param assets Name je WAV- oder OGG-Inhalt
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path target, Map<String, byte[]> assets) throws IOException {
        int header = 8;
        for (String name : assets.keySet()) {
            header += 10 + name.getBytes(StandardCharsets.UTF_8).length;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(assets.size());
            int offset = header;
            for (Map.Entry<String, byte[]> asset : assets.entrySet()) {
                byte[] name = asset.getKey().getBytes(StandardCharsets.UTF_8);
                out.writeShort(name.length);
                out.write(name);
                out.writeInt(offset);
                out.writeInt(asset.getValue().length);
                offset += asset.getValue().length;
            }
            for (byte[] asset : assets.values()) {
                out.write(asset);
            }
        }
        Files.write(target, bytes.toByteArray());
    }

    /**
     * Öffnet eine Bank.
     *
     * @param file        Datei
     * @param budgetBytes Obergrenze für dekodierte Samples im Speicher
     * @return Bank
     * @throws IOException bei Lesefehlern oder falschem Format
     */
    public static SoundBank open(Path file, long budgetBytes) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            return new SoundBank(channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size()), budgetBytes);
        }
    }

    /**
     * Liefert einen dekodierten Klang.
     *
     * @param name Name in der Bank
     * @return Klang
     * @throws IOException bei unbekanntem Namen oder defekten Daten
     */
    public synchronized AudioDecoder.DecodedAudio get(String name) throws IOException {
        AudioDecoder.DecodedAudio audio = cache.get(name);
        if (audio != null) {
            return audio;
        }
        Entry entry = index.get(name);
        if (entry == null) {
            throw new IOException("Unknown sound: " + name);
        }
        byte[] raw = new byte[entry.length()];
        data.get(entry.offset(), raw);
        boolean ogg = raw.length > 4 && raw[0] == 'O' && raw[1] == 'g' && raw[2] == 'g' && raw[3] == 'S';
        audio = ogg ? AudioDecoder.decodeOgg(raw) : AudioDecoder.decodeWav(raw);
        cache.put(name, audio);
        cachedBytes += size(audio);
        Iterator<AudioDecoder.DecodedAudio> oldest = cache.values().iterator();
        while (cachedBytes > budgetBytes && oldest.hasNext()) {
            cachedBytes -= size(oldest.next());
            oldest.remove();
        }
        return audio;
    }

    /**
     * Lädt vorausschauend die Klänge aller Szenen, die von der aktuellen aus direkt erreichbar sind,
     * solange sie ins Budget passen.
     *
     * @param scene      aktuelle Szene
     * @param successors Folgeszenen je Szene
     * @param sounds     Klänge je Szene
     * @throws IOException bei unbekannten Namen
     */
    public synchronized void prefetch(String scene, Map<String, List<String>> successors,
                                      Map<String, ? extends Collection<String>> sounds) throws IOException {
        long planned = 0;
        for (String next : successors.getOrDefault(scene, List.of())) {
            for (String name : sounds.containsKey(next) ? sounds.get(next) : List.<String>of()) {
                planned += size(get(name));
                if (planned >= budgetBytes) {
                    return;
                }
            }
        }
    }

    /**
     * Belegter Speicher für dekodierte Samples.
     *
     * @return Bytes
     */
    public synchronized long cachedBytes() {
        return cachedBytes;
    }

    private static long size(AudioDecoder.DecodedAudio audio) {
        return 4L * audio.monoOrInterleavedFloat().length + 2L * audio.pcm16().length;
    }
}
