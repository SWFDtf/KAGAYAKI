package de.swfdtf.tools;

import de.swfdtf.state.ZstdBlockCodec;
import de.swfdtf.state.ZstdDictionaryTrainer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Trainierte Zstd-Wörterbücher je Asset-Klasse ({@code vjava.zdict}, {@code json.zdict}) für {@code .vpak} v3
 * ({@code #2828}).
 *
 * <p>{@link #pack(Map, Path)} trainiert vor dem Packen je Klasse ein Raw-Content-Wörterbuch in reinem Java
 * (kein {@code zstd-jni}): für {@code .vjava} aus den häufigsten Zeilen, für JSON mit
 * {@link ZstdDictionaryTrainer}. Das Wörterbuch wird Eintrag im Archiv; die Dateien der Klasse werden mit
 * {@link ZstdBlockCodec} dagegen komprimiert und ihre Literale Huffman-kodiert ({@code ZstdHuffmanLiterals}), die
 * Frames bleiben {@code zstd -d -D}-kompatibel. {@link VpakV3Archive#open(Path)} lädt die Wörterbücher selbst.
 * JSON-Dialoge und UI-Layouts teilen sich {@code json.zdict}.</p>
 */
public final class ZstdAssetDictionaries {

    /** Größe je Wörterbuch in Byte. */
    public static final int DICTIONARY_SIZE = 32 * 1024;

    private static final long MAX_DICTIONARY = 1 << 20;

    /** Asset-Klasse mit eigenem Wörterbuch. */
    public enum AssetClass {
        /** vJava-Skripte. */
        VJAVA(".vjava", "vjava.zdict", 3),
        /** Dialog-JSONs und UI-Layouts. */
        JSON(".json", "json.zdict", 4);

        private final String extension;
        private final String dictionaryName;
        private final int codecId;

        AssetClass(String extension, String dictionaryName, int codecId) {
            this.extension = extension;
            this.dictionaryName = dictionaryName;
            this.codecId = codecId;
        }

        /**
         * Liefert den Eintragsnamen.
         *
         * @return Name des Wörterbuch-Eintrags im Archiv
         */
        public String dictionaryName() {
            return dictionaryName;
        }

        /**
         * Liefert die Codec-Kennung.
         *
         * @return Codec-Kennung im Inhaltsverzeichnis
         */
        public int codecId() {
            return codecId;
        }
    }

    private ZstdAssetDictionaries() {
    }

    /**
     * Trainiert je vorkommender Asset-Klasse ein Wörterbuch.
     *
     * @param files Archivpfad → Inhalt
     * @return Wörterbuch je Klasse
     */
    public static Map<AssetClass, byte[]> train(Map<String, byte[]> files) {
        Map<String, Integer> lines = new LinkedHashMap<>();
        ZstdDictionaryTrainer json = new ZstdDictionaryTrainer(DICTIONARY_SIZE);
        Map<AssetClass, byte[]> dictionaries = new EnumMap<>(AssetClass.class);
        boolean hasJson = false;
        for (Map.Entry<String, byte[]> file : new TreeMap<>(files).entrySet()) {
            AssetClass type = classify(file.getKey());
            if (type == AssetClass.VJAVA) {
                // ISO-8859-1 bildet Bytes 1:1 ab, auch bei ungültigem UTF-8.
                for (String line : new String(file.getValue(), StandardCharsets.ISO_8859_1).split("(?<=\n)")) {
                    lines.merge(line, 1, Integer::sum);
                }
            } else if (type == AssetClass.JSON) {
                json.addSample(file.getValue());
                hasJson = true;
            }
        }
        if (!lines.isEmpty()) {
            dictionaries.put(AssetClass.VJAVA, lineDictionary(lines));
        }
        if (hasJson) {
            dictionaries.put(AssetClass.JSON, json.train());
        }
        return dictionaries;
    }

    /** vJava ist zeilenorientiert: häufigste Zeilen ans Ende (kleinste Abstände), seltenste fallen weg. */
    private static byte[] lineDictionary(Map<String, Integer> lines) {
        List<String> ordered = new ArrayList<>(lines.keySet());
        ordered.sort(Comparator.comparing(lines::get));
        byte[] all = String.join("", ordered).getBytes(StandardCharsets.ISO_8859_1);
        return Arrays.copyOfRange(all, Math.max(0, all.length - DICTIONARY_SIZE), all.length);
    }

    /**
     * Trainiert die Wörterbücher und packt alle Dateien in ein {@code .vpak} v3.
     *
     * @param files  Archivpfad → Inhalt
     * @param output Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public static void pack(Map<String, byte[]> files, Path output) throws IOException {
        Map<AssetClass, byte[]> dictionaries = train(files);
        ZstdFrameCodec plain = new ZstdFrameCodec();
        try (VpakV3Writer writer = new VpakV3Writer(output, plain, VpakV3Writer.DEFAULT_FRAME_SIZE)) {
            for (Map.Entry<AssetClass, byte[]> entry : dictionaries.entrySet()) {
                writer.addEntry(entry.getKey().dictionaryName(), entry.getValue());
            }
            for (Map.Entry<String, byte[]> file : new TreeMap<>(files).entrySet()) {
                AssetClass type = classify(file.getKey());
                VpakFrameCodec codec = type == null ? plain : codec(type, dictionaries.get(type));
                writer.addEntry(file.getKey(), new ByteArrayInputStream(file.getValue()), codec);
            }
        }
    }

    /** Registriert die Codecs der im Archiv liegenden Wörterbücher. */
    static void register(VpakV3Archive archive, Map<Integer, VpakFrameCodec> codecs) throws IOException {
        List<VpakV3Writer.EntryInfo> entries = archive.entries();
        for (AssetClass type : AssetClass.values()) {
            for (VpakV3Writer.EntryInfo info : entries) {
                if (info.path().equals(type.dictionaryName) && !codecs.containsKey(type.codecId)) {
                    if (info.uncompressedSize() > MAX_DICTIONARY) {
                        throw new IOException("Wörterbuch zu groß: " + info.path());
                    }
                    codecs.put(type.codecId, codec(type, archive.read(info.path())));
                }
            }
        }
    }

    private static AssetClass classify(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        for (AssetClass type : AssetClass.values()) {
            if (lower.endsWith(type.extension)) {
                return type;
            }
        }
        return null;
    }

    static byte[] compress(byte[] data, byte[] dictionary) {
        return ZstdHuffmanLiterals.pack(ZstdBlockCodec.compress(data, dictionary));
    }

    static byte[] decompress(byte[] frame, byte[] dictionary) {
        return ZstdBlockCodec.decompress(ZstdHuffmanLiterals.unpack(frame), dictionary);
    }

    static VpakFrameCodec codec(AssetClass type, byte[] dictionary) {
        return new VpakFrameCodec() {
            @Override
            public int id() {
                return type.codecId;
            }

            @Override
            public String name() {
                return "zstd+" + type.dictionaryName;
            }

            @Override
            public byte[] encodeFrame(byte[] src, int off, int len) {
                return compress(Arrays.copyOfRange(src, off, off + len), dictionary);
            }

            @Override
            public int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)
                    throws IOException {
                byte[] plain;
                try {
                    plain = decompress(Arrays.copyOfRange(frame, off, off + len), dictionary);
                } catch (IllegalArgumentException | IndexOutOfBoundsException ex) {
                    throw new IOException("Beschädigter Wörterbuch-Frame", ex);
                }
                if (plain.length != expected) {
                    throw new IOException("Frame-Länge passt nicht");
                }
                System.arraycopy(plain, 0, dst, dstOff, plain.length);
                return plain.length;
            }
        };
    }
}
