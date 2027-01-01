package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Git-Merge-Treiber für {@code tl/*.vjava} ({@code #2682}): führt je Übersetzungseintrag zusammen statt je Zeile.
 * Einrichtung: {@code merge.vjavaloc.driver = java -cp kagayaki.jar de.swfdtf.tools.VJavaLocMergeDriver %O %A %B}
 * und in {@code .gitattributes} {@code tl/**}{@code /*.vjava merge=vjavaloc}.
 */
public final class VJavaLocMergeDriver {

    private static final String TAIL = "T";

    private VJavaLocMergeDriver() {
    }

    /**
     * Einstieg für den Git-Merge-Treiber.
     *
     * @param args Basis, eigene Datei (wird überschrieben), fremde Datei
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("Aufruf: VJavaLocMergeDriver <basis> <eigene> <fremde>");
            System.exit(2);
        }
        System.exit(merge(Path.of(args[0]), Path.of(args[1]), Path.of(args[2])));
    }

    static int merge(Path base, Path ours, Path theirs) throws IOException {
        Map<String, String> o = entries(Files.readString(base, StandardCharsets.UTF_8));
        Map<String, String> a = entries(Files.readString(ours, StandardCharsets.UTF_8));
        Map<String, String> b = entries(Files.readString(theirs, StandardCharsets.UTF_8));
        Set<String> keys = new LinkedHashSet<>(a.keySet());
        keys.addAll(b.keySet());
        if (keys.remove(TAIL)) {
            keys.add(TAIL);
        }
        StringBuilder out = new StringBuilder();
        String openStrings = null;
        int conflicts = 0;
        for (String key : keys) {
            String was = o.get(key);
            String mine = a.get(key);
            String other = b.get(key);
            String chosen;
            if (Objects.equals(mine, other) || Objects.equals(other, was)) {
                chosen = mine;
            } else if (Objects.equals(mine, was)) {
                chosen = other;
            } else {
                conflicts++;
                chosen = "<<<<<<< eigene\n" + Objects.toString(mine, "") + "=======\n" + Objects.toString(other, "")
                        + ">>>>>>> fremde\n";
            }
            if (chosen == null) {
                continue;
            }
            String header = key.startsWith("S\t") ? key.substring(2, key.indexOf('\t', 2)) : null;
            if (header != null && !header.equals(openStrings)) {
                out.append(header).append('\n');
            }
            openStrings = header;
            out.append(chosen);
        }
        Files.writeString(ours, out.toString(), StandardCharsets.UTF_8);
        return conflicts == 0 ? 0 : 1;
    }

    /**
     * Zerlegt die Datei in Einträge: {@code S\t<Kopf>\t<old-Zeile>} je Paar eines {@code strings}-Blocks, sonst
     * {@code B\t<Kopf>} je Block. Kommentare und Leerzeilen gehen mit dem folgenden Eintrag.
     */
    private static Map<String, String> entries(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        String header = null;
        StringBuilder pending = new StringBuilder();
        List<String> lines = new ArrayList<>(text.lines().toList());
        lines.add("translate end:");
        String key = null;
        for (String line : lines) {
            String trimmed = line.strip();
            if (line.startsWith("translate ")) {
                if (key != null) {
                    out.put(key, pending.toString());
                    pending.setLength(0);
                    key = null;
                }
                header = trimmed;
                if (!trimmed.endsWith(" strings:")) {
                    key = "B\t" + header;
                    pending.append(line).append('\n');
                }
            } else if (header != null && header.endsWith(" strings:")) {
                pending.append(line).append('\n');
                if (trimmed.startsWith("old ")) {
                    key = "S\t" + header + "\t" + trimmed;
                } else if (trimmed.startsWith("new ") && key != null) {
                    // Doppelte old-Texte bleiben getrennte Einträge.
                    String unique = key;
                    for (int n = 2; out.containsKey(unique); n++) {
                        unique = key + "\t" + n;
                    }
                    out.put(unique, pending.toString());
                    pending.setLength(0);
                    key = null;
                }
            } else {
                pending.append(line).append('\n');
            }
        }
        // Kommentare hinter dem letzten Eintrag; die angehängte Endmarke zählt nicht.
        String tail = pending.substring(0, Math.max(0, pending.lastIndexOf("translate end:")));
        if (!tail.isBlank()) {
            out.put(TAIL, tail);
        }
        return out;
    }
}
