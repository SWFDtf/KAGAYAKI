package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des deterministischen Importer-Vertrags {@link AssetImporter} / {@link ImportContext} ({@code #5624}).
 */
class AssetImporterDeterminismTest {

    private static final AssetGuid GUID = new AssetGuid(UUID.fromString("0190f3a2-7c1d-7abc-8def-0123456789ab"));

    @TempDir
    Path tmp;

    /** Erzeugt ein deterministisches, pseudozufälliges P6-Testbild (37×23, ungerade Kanten für Mip-Klemmung). */
    static byte[] samplePpm() {
        int w = 37;
        int h = 23;
        byte[] header = ("P6\n# KAGAYAKI test\n" + w + " " + h + "\n255\n").getBytes(StandardCharsets.US_ASCII);
        byte[] out = new byte[header.length + w * h * 3];
        System.arraycopy(header, 0, out, 0, header.length);
        long state = 0x9E3779B97F4A7C15L;
        for (int i = header.length; i < out.length; i++) {
            state ^= state << 13;
            state ^= state >>> 7;
            state ^= state << 17;
            out[i] = (byte) state;
        }
        return out;
    }

    static ImportSettings settingsInOrder(boolean reversed) {
        Map<String, String> map = new LinkedHashMap<>();
        if (reversed) {
            map.put("mipmaps", "true");
            map.put("flipY", "true");
        } else {
            map.put("flipY", "true");
            map.put("mipmaps", "true");
        }
        return ImportSettings.of(map);
    }

    /**
     * Separater Prozess als „anderer Rechner“: andere Locale, Zeitzone, Kodierung und CPU-Anzahl; gibt den
     * Fingerabdruck und den Artefakt-Hash des Imports aus.
     *
     * @param args {@code [0]} Pfad der Quelldatei
     * @throws IOException bei Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        byte[] source = Files.readAllBytes(Path.of(args[0]));
        ImportResult result = AssetImporter.execute(new PpmTextureImporter(), GUID, source, settingsInOrder(true));
        System.out.println(result.fingerprint().toHex() + " "
                + ContentHash.of(result.artifact(PpmTextureImporter.ARTIFACT)).toHex());
    }

    /**
     * Akzeptanz {@code #5624}: Zwei Importläufe desselben Assets auf verschiedenen „Rechnern“ erzeugen
     * bitidentische Artefakte. Simuliert durch einen zweiten JVM-Prozess mit abweichender Locale
     * ({@code tr-TR}), Zeitzone, Standardkodierung und CPU-Anzahl sowie einen In-Process-Lauf auf einem anderen
     * Thread mit umgekehrter Einstellungsreihenfolge.
     */
    @Test
    void twoImportRunsOnDifferentMachinesProduceBitIdenticalArtifacts() throws Exception {
        byte[] source = samplePpm();
        ImportResult local = AssetImporter.execute(new PpmTextureImporter(), GUID, source, settingsInOrder(false));

        ImportResult[] other = new ImportResult[1];
        Locale previousLocale = Locale.getDefault();
        TimeZone previousZone = TimeZone.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));
            Thread thread = new Thread(() -> other[0] = AssetImporter.execute(
                    new PpmTextureImporter(), GUID, source.clone(), settingsInOrder(true)));
            thread.start();
            thread.join();
        } finally {
            Locale.setDefault(previousLocale);
            TimeZone.setDefault(previousZone);
        }
        assertArrayEquals(local.artifact(PpmTextureImporter.ARTIFACT), other[0].artifact(PpmTextureImporter.ARTIFACT));
        assertEquals(local.fingerprint(), other[0].fingerprint());

        Path sourceFile = tmp.resolve("park.ppm");
        Files.write(sourceFile, source);
        String java = ProcessHandle.current().info().command().orElse("java");
        List<String> command = new ArrayList<>(List.of(java,
                "-Duser.language=tr", "-Duser.country=TR", "-Duser.timezone=America/St_Johns",
                "-Dfile.encoding=ISO-8859-1", "-XX:ActiveProcessorCount=1",
                "-cp", System.getProperty("java.class.path"),
                AssetImporterDeterminismTest.class.getName(), sourceFile.toString()));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "Zweiter Prozess hängt");
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        assertEquals(0, process.exitValue(), output);
        String[] lastLine = output.lines().reduce((a, b) -> b).orElse("").split(" ");
        assertEquals(local.fingerprint().toHex(), lastLine[0], output);
        assertEquals(ContentHash.of(local.artifact(PpmTextureImporter.ARTIFACT)).toHex(), lastLine[1], output);
    }

    @Test
    void producesCorrectIntegerMipChain() {
        byte[] ppm = "P3 2 2 255  0 0 0  255 255 255  10 20 30  41 51 61".getBytes(StandardCharsets.US_ASCII);
        ImportResult result = AssetImporter.execute(new PpmTextureImporter(), GUID, ppm, ImportSettings.EMPTY);
        byte[] tex = result.artifact(PpmTextureImporter.ARTIFACT);
        assertEquals(16 + 2 * 2 * 4 + 4, tex.length);
        assertEquals('K', tex[0]);
        assertEquals(2, tex[8]);
        int mip = 16 + 16;
        assertEquals((0 + 255 + 10 + 41 + 2) / 4, tex[mip] & 0xFF);
        assertEquals((0 + 255 + 20 + 51 + 2) / 4, tex[mip + 1] & 0xFF);
        assertEquals(255, tex[mip + 3] & 0xFF);

        ImportResult noMips = AssetImporter.execute(new PpmTextureImporter(), GUID, ppm,
                ImportSettings.EMPTY.with("mipmaps", "false"));
        assertEquals(16 + 16, noMips.artifact(PpmTextureImporter.ARTIFACT).length);
        assertNotEquals(result.settingsHash(), noMips.settingsHash());
        assertNotEquals(result.fingerprint(), noMips.fingerprint());
        assertThrows(IllegalArgumentException.class, () -> AssetImporter.execute(new PpmTextureImporter(), GUID,
                "GIF89a".getBytes(StandardCharsets.US_ASCII), ImportSettings.EMPTY));
    }

    @Test
    void contextIsTheOnlyOutputChannelAndIsSealedAfterRun() {
        ImportContext[] leaked = new ImportContext[1];
        AssetImporter sneaky = new AssetImporter() {
            @Override
            public String id() {
                return "test.sneaky";
            }

            @Override
            public int version() {
                return 3;
            }

            @Override
            public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
                source[0] = 'X';
                context.writeArtifact("b.bin", new byte[] {2});
                context.writeArtifact("a.bin", new byte[] {1});
                assertThrows(IllegalArgumentException.class, () -> context.writeArtifact("a.bin", new byte[0]));
                assertThrows(IllegalArgumentException.class, () -> context.writeArtifact("../evil", new byte[0]));
                assertThrows(IllegalArgumentException.class, () -> context.writeArtifact("Upper.bin", new byte[0]));
                leaked[0] = context;
            }
        };
        byte[] source = {'S'};
        ImportResult result = AssetImporter.execute(sneaky, GUID, source, ImportSettings.EMPTY);
        assertEquals('S', source[0], "Importer darf die Quellbytes des Aufrufers nicht verändern");
        assertEquals(List.of("a.bin", "b.bin"), new ArrayList<>(result.artifacts().keySet()));
        assertTrue(leaked[0].isSealed());
        assertThrows(IllegalStateException.class, () -> leaked[0].writeArtifact("late.bin", new byte[0]));
        assertEquals(ContentHash.of(new byte[] {'S'}), result.sourceHash());
        ImportRecord record = result.toRecord("x.bin");
        assertEquals(3, record.importerVersion());
        assertEquals(record, ImportRecord.decode(record.encode()));
    }
}
