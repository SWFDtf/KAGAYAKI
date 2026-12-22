package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * WASM-Größenprofiler ({@code #5546}): ordnet die Funktionsgrößen der Code-Sektion über die Name-Sektion
 * ({@code paket.Klasse::methode}) Klassen und Paketen zu und zeigt die größten Beiträge als Treemap.
 *
 * <p>Zugeordnet wird nur Code; Daten, Typen und Namen stehen als Sektionen im Bericht.</p>
 */
public final class WasmSizeProfiler {

    /** Sammelname für Funktionen ohne Java-Klasse (TeaVM-Hilfsfunktionen). */
    public static final String RUNTIME = "(Laufzeit)";

    private static final String[] SECTION_NAMES = {"custom", "type", "import", "function", "table", "memory",
        "global", "export", "start", "element", "code", "data", "datacount", "tag"};

    /**
     * Beitrag einer Klasse oder eines Pakets.
     *
     * @param name  Name
     * @param bytes Codebytes
     * @param share Anteil an allen Codebytes in Prozent
     */
    public record Entry(String name, long bytes, double share) {
    }

    /**
     * Ergebnis.
     *
     * @param totalBytes Größe des Moduls
     * @param codeBytes  Summe aller Funktionsrümpfe
     * @param classes    Klassen, größte zuerst
     * @param packages   Pakete, größte zuerst
     * @param sections   Bytes je Sektion
     */
    public record Report(long totalBytes, long codeBytes, List<Entry> classes, List<Entry> packages,
                         Map<String, Long> sections) {

        /**
         * Die größten Klassen.
         *
         * @param count Anzahl
         * @return höchstens {@code count} Einträge ohne {@link WasmSizeProfiler#RUNTIME}
         */
        public List<Entry> largestClasses(int count) {
            return classes.stream().filter(e -> !e.name().equals(RUNTIME)).limit(count).toList();
        }

        /**
         * Selbstständige HTML-Seite mit Treemap der Pakete samt Klassen und den zehn größten Klassen.
         *
         * @return HTML
         */
        public String toHtml() {
            StringBuilder html = new StringBuilder("<!DOCTYPE html><html lang=\"de\"><head><meta charset=\"utf-8\">"
                    + "<title>WASM-Größe</title><style>"
                    + "body{font:15px/1.4 -apple-system,BlinkMacSystemFont,sans-serif;margin:24px;background:#fff;"
                    + "color:#1d1d1f}@media(prefers-color-scheme:dark){body{background:#000;color:#f5f5f7}}"
                    + "svg{width:100%;max-width:1200px;height:auto}rect{stroke:#fff;stroke-width:1}"
                    + "svg text{font-size:11px;fill:#fff}td,th{padding:4px 12px 4px 0;text-align:left}"
                    + "td+td{font-variant-numeric:tabular-nums;text-align:right}</style></head><body>");
            html.append(String.format(Locale.ROOT, "<h1>WASM-Größe</h1><p>%,d Bytes, davon %,d Bytes Code</p>",
                    totalBytes, codeBytes));
            html.append("<svg viewBox=\"0 0 1200 700\" role=\"img\" aria-label=\"Treemap nach Paket und Klasse\">");
            layout(packages, 0, 0, 1200, 700, (pack, box) -> {
                List<Entry> members = classes.stream().filter(c -> packageOf(c.name()).equals(pack.name())).toList();
                String color = "hsl(" + Math.floorMod(pack.name().hashCode(), 360) + " 55% 38%)";
                layout(members, box[0], box[1], box[2], box[3], (type, cell) -> {
                    html.append(String.format(Locale.ROOT, "<g><title>%s: %,d Bytes (%.2f %%)</title>"
                                    + "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"%s\"/>",
                            escape(type.name()), type.bytes(), type.share(), cell[0], cell[1], cell[2], cell[3],
                            color));
                    String label = type.name().substring(type.name().lastIndexOf('.') + 1);
                    if (cell[2] > label.length() * 7 && cell[3] > 16) {
                        html.append(String.format(Locale.ROOT, "<text x=\"%.1f\" y=\"%.1f\">%s</text>",
                                cell[0] + 3, cell[1] + 13, escape(label)));
                    }
                    html.append("</g>");
                });
            });
            html.append("</svg><h2>Zehn größte Klassen</h2><table id=\"top\"><tr><th>Klasse</th><th>Bytes</th>"
                    + "<th>Anteil Code</th></tr>");
            for (Entry entry : largestClasses(10)) {
                html.append(String.format(Locale.ROOT, "<tr class=\"row\"><td>%s</td><td>%,d</td><td>%.2f %%</td></tr>",
                        escape(entry.name()), entry.bytes(), entry.share()));
            }
            return html.append("</table></body></html>\n").toString();
        }
    }

    private interface Cell {
        void accept(Entry entry, double[] box);
    }

    private static final class Reader {
        private final byte[] data;
        private int at;

        private Reader(byte[] data) {
            this.data = data;
        }

        private int u32() {
            int result = 0;
            int shift = 0;
            int next;
            do {
                next = data[at++] & 0xFF;
                result |= (next & 0x7F) << shift;
                shift += 7;
            } while (next >= 128);
            return result;
        }

        private String name() {
            int length = u32();
            String text = new String(data, at, length, StandardCharsets.UTF_8);
            at += length;
            return text;
        }
    }

    private WasmSizeProfiler() {
    }

    /**
     * Zerlegt ein Modul.
     *
     * @param wasm Modul
     * @return Bericht
     * @throws IllegalArgumentException wenn es kein WASM-Modul ist oder die Funktionsnamen fehlen
     */
    public static Report analyze(byte[] wasm) {
        if (wasm.length < 8 || wasm[0] != 0 || wasm[1] != 'a' || wasm[2] != 's' || wasm[3] != 'm') {
            throw new IllegalArgumentException("Kein WASM-Modul");
        }
        Reader in = new Reader(wasm);
        in.at = 8;
        int imported = 0;
        int[] sizes = new int[0];
        Map<Integer, String> names = new HashMap<>();
        Map<String, Long> sections = new LinkedHashMap<>();
        while (in.at < wasm.length) {
            int start = in.at;
            int id = wasm[in.at++] & 0xFF;
            int length = in.u32();
            int end = in.at + length;
            String section = id < SECTION_NAMES.length ? SECTION_NAMES[id] : "sektion " + id;
            if (id == 0) {
                section = in.name();
                if (section.equals("name")) {
                    readNames(in, end, names);
                }
            } else if (id == 2) {
                imported = countFunctionImports(in);
            } else if (id == 10) {
                sizes = new int[in.u32()];
                for (int i = 0; i < sizes.length; i++) {
                    sizes[i] = in.u32();
                    in.at += sizes[i];
                }
            }
            in.at = end;
            sections.merge(section, (long) (end - start), Long::sum);
        }
        if (names.isEmpty()) {
            throw new IllegalArgumentException("Modul ohne Funktionsnamen (Name-Sektion fehlt)");
        }
        Map<String, Long> classes = new HashMap<>();
        long code = 0;
        for (int i = 0; i < sizes.length; i++) {
            classes.merge(classOf(names.get(imported + i)), (long) sizes[i], Long::sum);
            code += sizes[i];
        }
        Map<String, Long> packages = new HashMap<>();
        classes.forEach((name, bytes) -> packages.merge(packageOf(name), bytes, Long::sum));
        return new Report(wasm.length, code, sorted(classes, code), sorted(packages, code), sections);
    }

    private static void readNames(Reader in, int end, Map<Integer, String> names) {
        while (in.at < end) {
            int id = in.data[in.at++] & 0xFF;
            int next = in.u32();
            next += in.at;
            if (id == 1) {
                for (int i = in.u32(); i > 0; i--) {
                    int index = in.u32();
                    names.put(index, in.name());
                }
            }
            in.at = next;
        }
    }

    private static int countFunctionImports(Reader in) {
        int functions = 0;
        for (int i = in.u32(); i > 0; i--) {
            in.name();
            in.name();
            int kind = in.data[in.at++] & 0xFF;
            if (kind == 0) {
                in.u32();
                functions++;
            } else if (kind == 3) {
                skipValueType(in);
                in.at++;
            } else if (kind == 1) {
                skipValueType(in);
                skipLimits(in);
            } else if (kind == 2) {
                skipLimits(in);
            } else {
                in.at++;
                in.u32();
            }
        }
        return functions;
    }

    /** Werttypen {@code ref null ht} (0x63) und {@code ref ht} (0x64) tragen einen Heaptyp. */
    private static void skipValueType(Reader in) {
        int type = in.data[in.at++] & 0xFF;
        if (type == 0x63 || type == 0x64) {
            in.u32();
        }
    }

    private static void skipLimits(Reader in) {
        int flags = in.data[in.at++] & 0xFF;
        in.u32();
        if ((flags & 1) != 0) {
            in.u32();
        }
    }

    private static String classOf(String function) {
        if (function == null) {
            return RUNTIME;
        }
        int end = function.indexOf("::");
        if (end < 0) {
            end = function.indexOf('@');
        }
        String name = end < 0 ? function : function.substring(0, end);
        return name.indexOf('.') < 0 ? RUNTIME : name;
    }

    private static String packageOf(String name) {
        int generic = name.indexOf('<');
        int dot = name.lastIndexOf('.', generic < 0 ? name.length() : generic);
        return dot < 0 ? name : name.substring(0, dot);
    }

    private static List<Entry> sorted(Map<String, Long> values, long total) {
        List<Entry> entries = new ArrayList<>();
        values.forEach((name, bytes) -> entries.add(new Entry(name, bytes, total == 0 ? 0 : 100.0 * bytes / total)));
        entries.sort(Comparator.comparingLong(Entry::bytes).reversed().thenComparing(Entry::name));
        return entries;
    }

    /** Teilt die Fläche rekursiv hälftig nach Gewicht, jeweils entlang der längeren Seite. */
    private static void layout(List<Entry> entries, double x, double y, double width, double height, Cell cell) {
        if (entries.isEmpty()) {
            return;
        }
        if (entries.size() == 1) {
            cell.accept(entries.get(0), new double[] {x, y, width, height});
            return;
        }
        long total = entries.stream().mapToLong(Entry::bytes).sum();
        long first = entries.get(0).bytes();
        int split = 1;
        while (split < entries.size() - 1 && first + entries.get(split).bytes() / 2 < total / 2) {
            first += entries.get(split++).bytes();
        }
        double part = total == 0 ? 0.5 : (double) first / total;
        List<Entry> head = entries.subList(0, split);
        List<Entry> tail = entries.subList(split, entries.size());
        if (width >= height) {
            layout(head, x, y, width * part, height, cell);
            layout(tail, x + width * part, y, width * (1 - part), height, cell);
        } else {
            layout(head, x, y, width, height * part, cell);
            layout(tail, x, y + height * part, width, height * (1 - part), cell);
        }
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Kommandozeile: {@code <modul.wasm> <bericht.html>}.
     *
     * @param args Modul und Zieldatei
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        Report report = analyze(Files.readAllBytes(Path.of(args[0])));
        Files.writeString(Path.of(args[1]), report.toHtml(), StandardCharsets.UTF_8);
        String top = Arrays.toString(report.largestClasses(10).stream()
                .map(e -> String.format(Locale.ROOT, "%n  %s %d B %.2f %%", e.name(), e.bytes(), e.share()))
                .toArray());
        System.out.println("Zehn größte Klassen: " + top);
    }
}
