package de.swfdtf.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * D4-Symmetrie-Ableitung und Adjazenz-Validierung für WFC-Kacheln ({@code #4444}).
 *
 * <p>{@link #deriveD4} erzeugt aus Basiskacheln mit Sockel-Tags alle rotierten und gespiegelten Varianten
 * (doppelte Sockel-Muster werden zusammengefasst, das Gesamtgewicht der Basiskachel bleibt erhalten).
 * {@link #validate} prüft vor der Laufzeit, ob jede Kachel in einem unendlichen Gitter platzierbar ist:
 * zunächst direkt (jeder Sockel braucht eine passende Gegenkachel, sonst {@value #CODE_DEAD_SOCKET}), dann über
 * einen Arc-Consistency-Fixpunkt (Kacheln, deren Nachbarn sich gegenseitig wegbrechen: {@value #CODE_RULE_CYCLE}).
 * Bleibt keine Kachel übrig, meldet der Validator {@value #CODE_UNSATISFIABLE}.</p>
 */
public final class WfcSocketRules {

    /** Ungültige Kachel- oder Dateidefinition. */
    public static final String CODE_INVALID = "KAG-WFC-001";
    /** Tote Sockel-Konfiguration: ein Sockel hat keine passende Gegenkachel. */
    public static final String CODE_DEAD_SOCKET = "KAG-WFC-004";
    /** Kachel fällt über einen nicht erfüllbaren Regelzyklus weg. */
    public static final String CODE_RULE_CYCLE = "KAG-WFC-005";
    /** Kein Tile des Satzes ist platzierbar. */
    public static final String CODE_UNSATISFIABLE = "KAG-WFC-006";

    /**
     * Diagnosemeldung des Validators.
     *
     * @param code    Diagnosecode {@code KAG-WFC-nnn}
     * @param tile    betroffene Kachel (oder Dateiname bzw. leer)
     * @param message Beschreibung
     */
    public record Diagnostic(String code, String tile, String message) {

        @Override
        public String toString() {
            return code + " [" + tile + "]: " + message;
        }
    }

    private WfcSocketRules() {
    }

    /**
     * Prüft, ob zwei Sockel-Tags aneinander passen.
     *
     * @param a Sockel der einen Kachel
     * @param b Sockel der gegenüberliegenden Kachel
     * @return {@code true} bei Übereinstimmung
     */
    public static boolean matches(String a, String b) {
        boolean ca = chiral(a);
        boolean cb = chiral(b);
        if (ca != cb) {
            return false;
        }
        if (!ca) {
            return a.equals(b);
        }
        return base(a).equals(base(b)) && a.charAt(a.length() - 1) != b.charAt(b.length() - 1);
    }

    /**
     * Leitet alle D4-Varianten ab.
     *
     * @param tiles Basiskacheln
     * @return abgeleitete Kacheln; Identität = Basisname, sonst {@code <name>#r<90|180|270>} bzw.
     *         {@code #m<0|90|180|270>} für gespiegelte
     */
    public static List<WfcTile> deriveD4(List<WfcTile> tiles) {
        List<WfcTile> out = new ArrayList<>();
        for (WfcTile t : tiles) {
            int rotations = t.symmetry() == WfcTile.Symmetry.NONE ? 1 : 4;
            int mirrors = t.symmetry() == WfcTile.Symmetry.D4 ? 2 : 1;
            List<WfcTile> variants = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (int m = 0; m < mirrors; m++) {
                String[] s = {t.north(), t.east(), t.south(), t.west()};
                if (m == 1) {
                    s = new String[] {flip(s[0]), flip(s[3]), flip(s[2]), flip(s[1])};
                }
                for (int r = 0; r < rotations; r++) {
                    if (seen.add(String.join("|", s))) {
                        String name = m == 0 && r == 0 ? t.name() : t.name() + "#" + (m == 1 ? "m" : "r") + (r * 90);
                        variants.add(new WfcTile(name, s[0], s[1], s[2], s[3], t.weight(), t.symmetry()));
                    }
                    s = new String[] {s[3], s[0], s[1], s[2]};
                }
            }
            for (WfcTile v : variants) {
                out.add(new WfcTile(v.name(), v.north(), v.east(), v.south(), v.west(),
                        t.weight() / variants.size(), t.symmetry()));
            }
        }
        return out;
    }

    /**
     * Baut aus bereits abgeleiteten Kacheln einen 2D-{@link WfcTileSet}.
     *
     * @param derived Kacheln (z. B. aus {@link #deriveD4})
     * @return Tile-Satz in Reihenfolge der Liste
     */
    public static WfcTileSet buildTileSet(List<WfcTile> derived) {
        double[] weights = derived.stream().mapToDouble(WfcTile::weight).toArray();
        WfcTileSet set = new WfcTileSet(2, weights);
        for (int a = 0; a < derived.size(); a++) {
            for (int b = 0; b < derived.size(); b++) {
                if (matches(derived.get(a).east(), derived.get(b).west())) {
                    set.allow(0, a, b);
                }
                if (matches(derived.get(a).south(), derived.get(b).north())) {
                    set.allow(2, a, b);
                }
            }
        }
        return set;
    }

    /**
     * Validiert Basiskacheln (nach D4-Ableitung).
     *
     * @param base Basiskacheln
     * @return Diagnosen; leer, wenn der Satz in Ordnung ist
     */
    public static List<Diagnostic> validate(List<WfcTile> base) {
        List<Diagnostic> out = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (WfcTile t : base) {
            if (t.name() == null || t.name().isBlank() || !names.add(t.name())) {
                out.add(new Diagnostic(CODE_INVALID, String.valueOf(t.name()), "Name fehlt oder doppelt"));
            }
            if (!(t.weight() > 0.0) || blank(t.north()) || blank(t.east()) || blank(t.south()) || blank(t.west())) {
                out.add(new Diagnostic(CODE_INVALID, String.valueOf(t.name()), "Gewicht <= 0 oder leerer Sockel"));
            }
        }
        if (!out.isEmpty()) {
            return out;
        }
        List<WfcTile> tiles = deriveD4(base);
        int n = tiles.size();
        boolean[] alive = new boolean[n];
        java.util.Arrays.fill(alive, true);
        String[] sockets = new String[4];
        boolean changed = true;
        boolean first = true;
        while (changed) {
            changed = false;
            boolean[] dying = new boolean[n];
            for (int a = 0; a < n; a++) {
                if (!alive[a]) {
                    continue;
                }
                WfcTile ta = tiles.get(a);
                sockets[0] = ta.north();
                sockets[1] = ta.east();
                sockets[2] = ta.south();
                sockets[3] = ta.west();
                for (int side = 0; side < 4; side++) {
                    boolean found = false;
                    for (int b = 0; b < n && !found; b++) {
                        if (alive[b]) {
                            WfcTile tb = tiles.get(b);
                            found = switch (side) {
                                case 0 -> matches(ta.north(), tb.south());
                                case 1 -> matches(ta.east(), tb.west());
                                case 2 -> matches(ta.south(), tb.north());
                                default -> matches(ta.west(), tb.east());
                            };
                        }
                    }
                    if (!found) {
                        dying[a] = true;
                        changed = true;
                        String[] sideName = {"Nord", "Ost", "Süd", "West"};
                        String msg = first
                                ? "Sockel '" + sockets[side] + "' (" + sideName[side]
                                + ") hat keine passende Gegenkachel"
                                : "Kachel fällt über Regelzyklus weg: Sockel '" + sockets[side] + "' ("
                                + sideName[side] + ") verliert alle Partner";
                        out.add(new Diagnostic(first ? CODE_DEAD_SOCKET : CODE_RULE_CYCLE, ta.name(), msg));
                        break;
                    }
                }
            }
            for (int a = 0; a < n; a++) {
                alive[a] &= !dying[a];
            }
            first = false;
        }
        boolean any = false;
        for (boolean b : alive) {
            any |= b;
        }
        if (!any) {
            out.add(new Diagnostic(CODE_UNSATISFIABLE, "*", "keine Kachel ist platzierbar"));
        }
        return out;
    }

    /**
     * Lädt Basiskacheln aus einer {@code .wfc.json}-Datei:
     * {@code {"tiles":[{"name":"a","n":"x","e":"x","s":"x","w":"x","weight":1,"symmetry":"D4"}]}}.
     *
     * @param file Datei
     * @return Kacheln
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException bei ungültigem Inhalt
     */
    public static List<WfcTile> loadJson(Path file) throws IOException {
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("tiles");
            List<WfcTile> tiles = new ArrayList<>();
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                tiles.add(new WfcTile(o.get("name").getAsString(), o.get("n").getAsString(),
                        o.get("e").getAsString(), o.get("s").getAsString(), o.get("w").getAsString(),
                        o.has("weight") ? o.get("weight").getAsDouble() : 1.0,
                        o.has("symmetry") ? WfcTile.Symmetry.valueOf(o.get("symmetry").getAsString())
                                : WfcTile.Symmetry.NONE));
            }
            return tiles;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("ungültige WFC-Datei " + file + ": " + e.getMessage(), e);
        }
    }

    /**
     * Validiert alle {@code *.wfc.json}-Dateien unter einem Verzeichnis (Build-Schritt).
     *
     * @param root Wurzelverzeichnis (darf fehlen)
     * @return Diagnosen aller Dateien
     * @throws IOException bei Lesefehlern des Verzeichnisbaums
     */
    public static List<Diagnostic> validateTree(Path root) throws IOException {
        List<Diagnostic> out = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return out;
        }
        List<Path> files;
        try (var stream = Files.walk(root)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".wfc.json")).sorted().toList();
        }
        for (Path f : files) {
            try {
                for (Diagnostic d : validate(loadJson(f))) {
                    out.add(new Diagnostic(d.code(), f.getFileName() + ":" + d.tile(), d.message()));
                }
            } catch (IllegalArgumentException e) {
                out.add(new Diagnostic(CODE_INVALID, f.getFileName().toString(), e.getMessage()));
            }
        }
        return out;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static boolean chiral(String s) {
        char c = s.charAt(s.length() - 1);
        return s.length() > 1 && (c == '+' || c == '-');
    }

    private static String base(String s) {
        return s.substring(0, s.length() - 1);
    }

    private static String flip(String s) {
        if (!chiral(s)) {
            return s;
        }
        return base(s) + (s.charAt(s.length() - 1) == '+' ? '-' : '+');
    }
}
