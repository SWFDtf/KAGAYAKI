package de.swfdtf.tools;

import de.swfdtf.core.SaveCorruptionException;
import de.swfdtf.state.KStateV2Codec;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.GZIPOutputStream;

/**
 * Deterministischer Savegame-Fuzzing-Corpus gegen korrupte Binär- ({@code KST2}) und GZIP-JSON-Stände
 * ({@code .ksav}) ({@code #3263}).
 *
 * <p>Erzeugt Bit-Flips, abgeschnittene Streams, extreme Zahlenwerte, zu tiefe Verschachtelung, defekte
 * GZIP-Header, ungültiges JSON und Zufallsmutationen und verifiziert, dass {@link SaveLoader} jeden Fall
 * sauber mit {@link SaveCorruptionException} ablehnt.</p>
 */
public final class SavegameFuzzCorpus {

    /** Format eines Testfalls. */
    public enum Format {
        /** GZIP-komprimiertes JSON ({@code .ksav}). */
        KSAV,
        /** Binäres {@code KST2}-Containerformat. */
        KSTATE_V2
    }

    /**
     * Einzelner Fuzz-Testfall.
     *
     * @param name    eindeutige Fallbeschreibung
     * @param format  Zielformat
     * @param payload korrupte Eingabebytes
     */
    public record Case(String name, Format format, byte[] payload) {
        /** Kopiert Nutzlast defensiv. */
        public Case {
            payload = payload != null ? payload.clone() : new byte[0];
        }

        /**
         * Liefert eine defensive Kopie der Nutzlast.
         *
         * @return Byte-Kopie
         */
        @Override
        public byte[] payload() {
            return payload.clone();
        }
    }

    /**
     * Ergebnis eines Corpus-Laufs.
     *
     * @param totalCases      Gesamtanzahl geprüfter Fälle
     * @param rejectedCleanly sauber mit {@link SaveCorruptionException} abgelehnt
     * @param accepted        fälschlich akzeptierte Fälle
     * @param failures        Fehlerbeschreibungen (falscher Typ oder unerwartete Akzeptanz)
     */
    public record Report(int totalCases, int rejectedCleanly, int accepted, List<String> failures) {
        /** Kopiert Fehlerliste unveränderlich. */
        public Report {
            failures = failures != null ? List.copyOf(failures) : List.of();
        }

        /**
         * Liefert {@code true}, wenn alle korrupten Fälle sauber mit {@link SaveCorruptionException} abgelehnt wurden.
         *
         * @return {@code true} ohne Fehlschläge
         */
        public boolean passed() {
            return failures.isEmpty() && accepted == 0 && rejectedCleanly == totalCases;
        }
    }

    private SavegameFuzzCorpus() {
    }

    /**
     * Baut einen deterministischen Corpus aus korrupten {@code KST2}- und {@code .ksav}-Spielständen.
     *
     * @param seed Startwert für deterministische Zufallsmutationen
     * @return Liste korrupter Testfälle
     */
    public static List<Case> buildCorpus(long seed) {
        List<Case> cases = new ArrayList<>();
        Random rng = new Random(seed);

        Map<String, Object> sampleState = new LinkedHashMap<>();
        sampleState.put("gold", 42);
        sampleState.put("hero", "Lena");
        sampleState.put("hp", 99.5);
        sampleState.put("flag", true);
        byte[] validKst2 = new KStateV2Codec().encode(sampleState);

        String validJson = "{\"formatVersion\":1,\"metadata\":{\"slotId\":\"slot_1\",\"customName\":\"Test\","
                + "\"playtimeSeconds\":12.5,\"thumbnailWidth\":0,\"thumbnailHeight\":0,\"thumbnailPng\":\"\"},"
                + "\"variables\":{\"gold\":42,\"name\":\"Lena\"},\"historyEntries\":[]}";
        byte[] validKsav = gzip(validJson);

        // 1. Leere und minimale Payloads
        cases.add(new Case("kst2-empty", Format.KSTATE_V2, new byte[0]));
        cases.add(new Case("ksav-empty", Format.KSAV, new byte[0]));
        cases.add(new Case("kst2-single-byte", Format.KSTATE_V2, new byte[] {0x4B}));
        cases.add(new Case("ksav-single-byte", Format.KSAV, new byte[] {0x1F}));
        cases.add(new Case("ksav-bad-magic", Format.KSAV, validJson.getBytes(StandardCharsets.UTF_8)));

        // 2. Abgeschnittene Streams
        for (int len : new int[] {1, 4, 8, 16, 32, 60, 63, validKst2.length / 2, validKst2.length - 1}) {
            if (len > 0 && len < validKst2.length) {
                cases.add(new Case("kst2-trunc-" + len, Format.KSTATE_V2, Arrays.copyOf(validKst2, len)));
            }
        }
        for (int len : new int[] {2, 5, 10, validKsav.length / 2, validKsav.length - 4, validKsav.length - 1}) {
            if (len > 0 && len < validKsav.length) {
                cases.add(new Case("ksav-trunc-" + len, Format.KSAV, Arrays.copyOf(validKsav, len)));
            }
        }

        // 3. Bit-Flips im KST2-Header und in der Payload
        for (int offset = 0; offset < validKst2.length; offset += 4) {
            byte[] flipped = validKst2.clone();
            flipped[offset] ^= 0x01;
            cases.add(new Case("kst2-bitflip-" + offset, Format.KSTATE_V2, flipped));
        }

        // 4. Bit-Flips in GZIP-.ksav (prüfsummengeschützte Bytes: Magic/CM/FLG sowie Payload + Trailer)
        for (int offset : new int[] {0, 1, 2, 3}) {
            if (offset < validKsav.length) {
                byte[] flipped = validKsav.clone();
                flipped[offset] ^= (byte) (offset == 3 ? 0x02 : 0x20);
                cases.add(new Case("ksav-bitflip-hdr-" + offset, Format.KSAV, flipped));
            }
        }
        int gzStep = Math.max(1, (validKsav.length - 10) / 20);
        for (int offset = 10; offset < validKsav.length; offset += gzStep) {
            byte[] flipped = validKsav.clone();
            flipped[offset] ^= 0x20;
            cases.add(new Case("ksav-bitflip-" + offset, Format.KSAV, flipped));
        }

        // 5. Extreme Zahlenwerte und defektes JSON
        String[] badJsons = {
            "{",
            "null",
            "[]",
            "\"text\"",
            "123",
            "{} trailing",
            "{\"formatVersion\":2}",
            "{\"formatVersion\":-1}",
            "{\"formatVersion\":\"1\"}",
            "{\"formatVersion\":1.5}",
            "{\"variables\":{}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":1e309}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":-1e309}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":NaN}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":Infinity}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":-Infinity}}",
            "{\"formatVersion\":1,\"variables\":{\"x\":9999999999999999999999999999999999999}}",
            "{\"formatVersion\":1,\"metadata\":{\"playtimeSeconds\":-10.0}}",
            "{\"formatVersion\":1,\"metadata\":{\"thumbnailWidth\":-1,\"thumbnailHeight\":10}}",
            "{\"formatVersion\":1,\"metadata\":{\"thumbnailWidth\":10,\"thumbnailHeight\":-5}}",
            "{\"formatVersion\":1,\"metadata\":{\"thumbnailPng\":\"!!!not-base64!!!\"}}",
            "{\"formatVersion\":1,\"scriptPosition\":{\"statementIndex\":-3}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"unknown_type\"}}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"long\",\"value\":\"not_a_long\"}}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"instant\",\"value\":\"bad-date\"}}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"uuid\",\"value\":\"bad-uuid\"}}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"byte[]\",\"base64\":\"***\"}}}",
            "{\"formatVersion\":1,\"variables\":{\"a\":{\"__ktype\":\"rect2f\",\"x\":1,\"y\":2,\"width\":3}}}",
            "{\"formatVersion\":1,\"variables\":[]}",
            "{\"formatVersion\":1,\"historyEntries\":\"bad\"}",
            "{\"formatVersion\":1,\"activeMods\":42}",
            "{\"formatVersion\":1,\"journal\":123}",
            "{\"formatVersion\":1,\"variables\":{\"deep\":" + "[".repeat(128) + "0" + "]".repeat(128) + "}}"
        };
        for (int i = 0; i < badJsons.length; i++) {
            cases.add(new Case("ksav-bad-json-" + i, Format.KSAV, gzip(badJsons[i])));
        }

        // 6. Seed-basierte Zufallsmutationen
        for (int i = 0; i < 40; i++) {
            byte[] mutKst2 = validKst2.clone();
            int flips = 1 + rng.nextInt(4);
            for (int f = 0; f < flips; f++) {
                int idx = rng.nextInt(mutKst2.length);
                mutKst2[idx] ^= (byte) (1 << rng.nextInt(8));
            }
            cases.add(new Case("kst2-rand-" + i, Format.KSTATE_V2, mutKst2));

            byte[] mutKsav = validKsav.clone();
            for (int f = 0; f < flips; f++) {
                int idx = 10 + rng.nextInt(Math.max(1, mutKsav.length - 10));
                mutKsav[idx] ^= (byte) (1 << rng.nextInt(8));
            }
            cases.add(new Case("ksav-rand-" + i, Format.KSAV, mutKsav));
        }

        return List.copyOf(cases);
    }

    /**
     * Führt alle Testfälle des Corpus gegen {@link SaveLoader} aus.
     *
     * @param corpus zu prüfende Testfälle
     * @return Prüfbericht
     */
    public static Report run(List<Case> corpus) {
        int rejected = 0;
        int accepted = 0;
        List<String> failures = new ArrayList<>();
        for (Case testCase : corpus) {
            try {
                if (testCase.format() == Format.KSTATE_V2) {
                    SaveLoader.loadBinaryKStateV2(testCase.payload());
                } else {
                    SaveLoader.loadKsav(testCase.payload());
                }
                accepted++;
                failures.add(testCase.name() + ": korrupter Spielstand wurde fälschlich akzeptiert");
            } catch (SaveCorruptionException expected) {
                rejected++;
            } catch (Throwable unexpected) {
                failures.add(testCase.name() + ": erwartete SaveCorruptionException, erhielt "
                        + unexpected.getClass().getName() + ": " + unexpected.getMessage());
            }
        }
        return new Report(corpus.size(), rejected, accepted, failures);
    }

    private static byte[] gzip(String text) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(baos)) {
            gz.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return baos.toByteArray();
    }
}
