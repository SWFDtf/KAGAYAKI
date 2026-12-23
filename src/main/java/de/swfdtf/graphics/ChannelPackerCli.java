package de.swfdtf.graphics;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kommandozeilen-Werkzeug, das Graustufen-Maps verlustfrei in eine RGBA-Datei packt ({@code #1597}).
 *
 * <p>Belegung: Rot = Roughness, Grün = Metallic, Blau = AO, Alpha = Height. Fehlt ein Eingabekanal, wird er mit dem
 * konfigurierbaren Default-Wert gefüllt (Standard {@code 255}). Die Eingaben werden per Kanal übernommen, ohne
 * Umrechnung, daher ist das Ergebnis verlustfrei.
 *
 * <p>Aufruf: {@code --out ziel.png [--roughness r.png] [--metallic m.png] [--ao a.png] [--height h.png]
 * [--default-roughness 0..255] [--default-metallic 0..255] [--default-ao 0..255] [--default-height 0..255]}.
 * Exit-Code {@code 0} bei Erfolg, {@code 1} bei Ein-/Ausgabefehlern, {@code 2} bei Aufruffehlern.
 */
public final class ChannelPackerCli {

    /** Exit-Code bei Erfolg. */
    public static final int EXIT_OK = 0;
    /** Exit-Code bei Ein-/Ausgabefehlern. */
    public static final int EXIT_IO = 1;
    /** Exit-Code bei fehlerhaftem Aufruf. */
    public static final int EXIT_USAGE = 2;

    private static final List<String> CHANNELS = List.of("roughness", "metallic", "ao", "height");

    private ChannelPackerCli() {
    }

    /**
     * Einstiegspunkt der Kommandozeile.
     *
     * @param args Kommandozeilen-Argumente
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Führt das Werkzeug aus und liefert den Exit-Code.
     *
     * @param args Kommandozeilen-Argumente
     * @param out Ausgabe für Hinweise
     * @param err Ausgabe für Fehler
     * @return Exit-Code {@link #EXIT_OK}, {@link #EXIT_IO} oder {@link #EXIT_USAGE}
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Path target = null;
        Map<String, Path> inputs = new HashMap<>();
        Map<String, Integer> defaults = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String option = args[i];
            if (i + 1 >= args.length) {
                err.println("Fehlender Wert für " + option);
                return EXIT_USAGE;
            }
            String value = args[i + 1];
            if ("--out".equals(option)) {
                target = Path.of(value);
            } else if (option.startsWith("--default-") && CHANNELS.contains(option.substring(10))) {
                int parsed;
                try {
                    parsed = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    err.println("Default-Wert ist keine Zahl: " + value);
                    return EXIT_USAGE;
                }
                if (parsed < 0 || parsed > 255) {
                    err.println("Default-Wert außerhalb 0..255: " + parsed);
                    return EXIT_USAGE;
                }
                defaults.put(option.substring(10), parsed);
            } else if (option.startsWith("--") && CHANNELS.contains(option.substring(2))) {
                inputs.put(option.substring(2), Path.of(value));
            } else {
                err.println("Unbekannte Option: " + option);
                return EXIT_USAGE;
            }
        }
        if (target == null || inputs.isEmpty()) {
            err.println("Aufruf: --out ziel.png [--roughness r.png] [--metallic m.png] [--ao a.png] [--height h.png]");
            return EXIT_USAGE;
        }
        try {
            return pack(target, inputs, defaults, out, err);
        } catch (IOException e) {
            err.println("Ein-/Ausgabefehler: " + e.getMessage());
            return EXIT_IO;
        }
    }

    private static int pack(Path target, Map<String, Path> inputs, Map<String, Integer> defaults,
                            PrintStream out, PrintStream err) throws IOException {
        RasterImageFile.Raster first = null;
        Map<String, RasterImageFile.Raster> loaded = new HashMap<>();
        for (String name : CHANNELS) {
            Path file = inputs.get(name);
            if (file == null) {
                continue;
            }
            RasterImageFile.Raster raster = RasterImageFile.read(file);
            if (first == null) {
                first = raster;
            } else if (raster.width() != first.width() || raster.height() != first.height()) {
                err.println("Eingaben haben unterschiedliche Größen: " + file);
                return EXIT_USAGE;
            }
            loaded.put(name, raster);
        }
        int width = first.width();
        int height = first.height();
        int[] packed = new int[width * height];
        int[] channelValues = new int[4];
        for (int i = 0; i < packed.length; i++) {
            for (int c = 0; c < CHANNELS.size(); c++) {
                String name = CHANNELS.get(c);
                RasterImageFile.Raster raster = loaded.get(name);
                channelValues[c] = raster == null
                        ? defaults.getOrDefault(name, 255)
                        : (raster.argb()[i] >> 16) & 0xFF;
            }
            packed[i] = (channelValues[3] << 24) | (channelValues[0] << 16) | (channelValues[1] << 8)
                    | channelValues[2];
        }
        for (String name : CHANNELS) {
            if (!loaded.containsKey(name)) {
                out.println("Kanal fehlt, Default verwendet: " + name);
            }
        }
        RasterImageFile.writePng(target, width, height, packed);
        return EXIT_OK;
    }
}
