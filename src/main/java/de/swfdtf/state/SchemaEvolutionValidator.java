package de.swfdtf.state;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Build-Prüfung der Schema-Evolution von {@link SaveRecord}-Typen gegen historische Snapshots ({@code #2250}).
 *
 * <p>Gradle-Task {@code verifySaveSchema} ruft {@link #main(String[])} auf; Exit-Code {@code 1} bei Verstößen bricht
 * den Build ab. Gefunden werden {@code @SaveRecord}-Records über ihre Klassendateien (die Annotation hat
 * {@code CLASS}-Retention, daher Konstantenpool-Suche nach {@code Lde/swfdtf/state/SaveRecord;}); die Felder liefern
 * die Record-Komponenten ({@code Optional<…>} = optional, sonst Pflichtfeld). Snapshots
 * ({@code <FQCN>[.<Suffix>].schema}) nennen Record, {@link Compatibility} und Felder; jeder Snapshot eines Records
 * wird geprüft.</p>
 *
 * <p>Regeln: (1) Ein im Snapshot vorhandenes Pflichtfeld darf nur mit {@link DeprecatedField}-Fallback entfernt
 * werden (in jedem Modus — ältere Leser bzw. Spielstände verlören es sonst still); (2) ein neues Pflichtfeld
 * bricht {@link Compatibility#BACKWARD} und {@link Compatibility#FULL} (alte Spielstände haben es nicht);
 * (3) Typänderungen sind immer unzulässig; (4) ein {@code @DeprecatedField} für ein noch vorhandenes Feld ist
 * widersprüchlich.</p>
 */
public final class SchemaEvolutionValidator {

    /** Kompatibilitätsmodus eines Snapshots. */
    public enum Compatibility {
        /** Neuer Code liest alte Spielstände. */
        BACKWARD,
        /** Alter Code liest neue Spielstände. */
        FORWARD,
        /** Beides. */
        FULL
    }

    /**
     * Feld eines Schemas.
     *
     * @param name     Name
     * @param type     generischer Java-Typ
     * @param required Pflichtfeld
     */
    public record FieldSpec(String name, String type, boolean required) {
    }

    /**
     * Schema-Snapshot.
     *
     * @param recordName    voll qualifizierter Record-Name
     * @param compatibility Modus
     * @param fields        Felder in Deklarationsreihenfolge
     */
    public record Snapshot(String recordName, Compatibility compatibility, List<FieldSpec> fields) {

        /** Kopiert die Felder. */
        public Snapshot {
            fields = List.copyOf(fields);
        }

        /**
         * Parst die Textform ({@code record}, {@code compatibility}, {@code field <name> <typ> required|optional}).
         *
         * @param text Text
         * @return Snapshot
         * @throws IllegalArgumentException bei Syntaxfehlern
         */
        public static Snapshot parse(String text) {
            String record = null;
            Compatibility mode = Compatibility.FULL;
            List<FieldSpec> fields = new ArrayList<>();
            for (String raw : text.split("\\R")) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\\s+");
                switch (p[0]) {
                    case "record" -> record = p[1];
                    case "compatibility" -> mode = Compatibility.valueOf(p[1].toUpperCase(Locale.ROOT));
                    case "field" -> {
                        if (p.length != 4 || !("required".equals(p[3]) || "optional".equals(p[3]))) {
                            throw new IllegalArgumentException("Ungültige Feldzeile: " + line);
                        }
                        fields.add(new FieldSpec(p[1], p[2], "required".equals(p[3])));
                    }
                    default -> throw new IllegalArgumentException("Unbekannte Snapshot-Zeile: " + line);
                }
            }
            if (record == null) {
                throw new IllegalArgumentException("Snapshot ohne record-Zeile");
            }
            return new Snapshot(record, mode, fields);
        }

        /**
         * Liefert die Textform.
         *
         * @return Text
         */
        public String format() {
            StringBuilder s = new StringBuilder("# KAGAYAKI Save-Schema-Snapshot (#2250)\n");
            s.append("record ").append(recordName).append('\n');
            s.append("compatibility ").append(compatibility).append('\n');
            for (FieldSpec f : fields) {
                s.append("field ").append(f.name()).append(' ').append(f.type()).append(' ')
                        .append(f.required() ? "required" : "optional").append('\n');
            }
            return s.toString();
        }
    }

    /** Zur Laufzeit gebildet, damit der Deskriptor nicht im eigenen Konstantenpool landet. */
    private static final String SAVE_RECORD_DESCRIPTOR = "L" + SaveRecord.class.getName().replace('.', '/') + ";";

    private SchemaEvolutionValidator() {
    }

    /**
     * Erzeugt den aktuellen Snapshot eines Records.
     *
     * @param recordType    Record-Klasse
     * @param compatibility Modus
     * @return Snapshot
     */
    public static Snapshot snapshotOf(Class<?> recordType, Compatibility compatibility) {
        if (!recordType.isRecord()) {
            throw new IllegalArgumentException("Kein Record: " + recordType.getName());
        }
        List<FieldSpec> fields = new ArrayList<>();
        for (RecordComponent c : recordType.getRecordComponents()) {
            String type = c.getGenericType().getTypeName().replace(" ", "");
            fields.add(new FieldSpec(c.getName(), type, c.getType() != Optional.class));
        }
        return new Snapshot(recordType.getName(), compatibility, fields);
    }

    /**
     * Prüft einen Record gegen einen historischen Snapshot.
     *
     * @param historic   Snapshot
     * @param recordType aktueller Record
     * @return Verstöße (leer = kompatibel)
     */
    public static List<String> validate(Snapshot historic, Class<?> recordType) {
        Snapshot current = snapshotOf(recordType, historic.compatibility());
        Map<String, FieldSpec> now = new LinkedHashMap<>();
        current.fields().forEach(f -> now.put(f.name(), f));
        Map<String, FieldSpec> before = new HashMap<>();
        historic.fields().forEach(f -> before.put(f.name(), f));
        Set<String> deprecated = new HashSet<>();
        for (DeprecatedField d : recordType.getAnnotationsByType(DeprecatedField.class)) {
            deprecated.add(d.name());
        }
        String where = recordType.getName() + " [" + historic.compatibility() + "]: ";
        List<String> violations = new ArrayList<>();
        for (FieldSpec old : historic.fields()) {
            FieldSpec f = now.get(old.name());
            if (f == null) {
                if (old.required() && !deprecated.contains(old.name())) {
                    violations.add(where + "Pflichtfeld '" + old.name() + "' entfernt ohne @DeprecatedField-Fallback");
                }
            } else if (!f.type().equals(old.type())) {
                violations.add(where + "Typ von '" + old.name() + "' geändert: " + old.type() + " -> " + f.type());
            }
        }
        boolean backward = historic.compatibility() != Compatibility.FORWARD;
        for (FieldSpec f : current.fields()) {
            if (deprecated.contains(f.name())) {
                violations.add(where + "@DeprecatedField '" + f.name() + "' ist noch als Komponente vorhanden");
            }
            if (backward && f.required() && !before.containsKey(f.name())) {
                violations.add(where + "neues Pflichtfeld '" + f.name()
                        + "' bricht BACKWARD (als Optional<…> anlegen)");
            }
        }
        return violations;
    }

    /**
     * Findet alle {@code @SaveRecord}-Klassen eines Klassenverzeichnisses.
     *
     * @param classesDir Klassenverzeichnis
     * @return voll qualifizierte Klassennamen (sortiert)
     * @throws IOException bei E/A-Fehlern
     */
    public static List<String> discover(Path classesDir) throws IOException {
        if (!Files.isDirectory(classesDir)) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        try (Stream<Path> files = Files.walk(classesDir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".class")).sorted().toList()) {
                if (constantPoolContains(Files.readAllBytes(f), SAVE_RECORD_DESCRIPTOR)) {
                    String rel = classesDir.relativize(f).toString().replace('\\', '/');
                    out.add(rel.substring(0, rel.length() - ".class".length()).replace('/', '.'));
                }
            }
        }
        return out;
    }

    /**
     * Führt die Prüfung aus. Argumente: {@code --snapshots <dir>}, beliebig viele {@code --classes <dir>} (Suche
     * nach {@code @SaveRecord}) und/oder {@code --record <FQCN>}, optional {@code --update} (Snapshots
     * {@code <FQCN>.schema} neu schreiben statt prüfen).
     *
     * @param args Argumente
     * @param out  Ausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} kompatibel, {@code 1} Verstöße, {@code 2} Aufruf-/Ladefehler
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Path snapshots = null;
        boolean update = false;
        List<String> records = new ArrayList<>();
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--snapshots" -> snapshots = Path.of(args[++i]);
                    case "--classes" -> records.addAll(discover(Path.of(args[++i])));
                    case "--record" -> records.add(args[++i]);
                    case "--update" -> update = true;
                    default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                }
            }
            if (snapshots == null) {
                throw new IllegalArgumentException("--snapshots fehlt");
            }
            Map<String, List<Snapshot>> byRecord = loadSnapshots(snapshots);
            List<String> violations = new ArrayList<>();
            for (String name : records.stream().distinct().toList()) {
                Class<?> type = Class.forName(name, false, SchemaEvolutionValidator.class.getClassLoader());
                List<Snapshot> history = byRecord.getOrDefault(name, List.of());
                if (update) {
                    Compatibility mode = history.isEmpty() ? Compatibility.FULL : history.get(0).compatibility();
                    Files.createDirectories(snapshots);
                    Files.writeString(snapshots.resolve(name + ".schema"), snapshotOf(type, mode).format(),
                            StandardCharsets.UTF_8);
                    out.println("Snapshot geschrieben: " + name);
                } else if (history.isEmpty()) {
                    out.println("WARNUNG: kein Schema-Snapshot für " + name + " (mit --update anlegen)");
                } else {
                    for (Snapshot s : history) {
                        violations.addAll(validate(s, type));
                    }
                }
            }
            violations.forEach(v -> err.println("SCHEMA-VERSTOSS: " + v));
            out.println("verifySaveSchema: " + records.size() + " @SaveRecord-Typ(en), " + violations.size()
                    + " Verstoß/Verstöße");
            return violations.isEmpty() ? 0 : 1;
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            err.println("verifySaveSchema: " + e);
            return 2;
        }
    }

    /**
     * Einstieg für den Gradle-Task {@code verifySaveSchema}; beendet die JVM bei Verstößen mit Exit-Code {@code 1}.
     *
     * @param args siehe {@link #run(String[], PrintStream, PrintStream)}
     */
    public static void main(String[] args) {
        int code = run(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static Map<String, List<Snapshot>> loadSnapshots(Path dir) throws IOException {
        Map<String, List<Snapshot>> map = new HashMap<>();
        if (!Files.isDirectory(dir)) {
            return map;
        }
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".schema")).sorted().toList()) {
                Snapshot s = Snapshot.parse(Files.readString(f, StandardCharsets.UTF_8));
                map.computeIfAbsent(s.recordName(), k -> new ArrayList<>()).add(s);
            }
        }
        return map;
    }

    private static boolean constantPoolContains(byte[] classFile, String utf8) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classFile));
        if (in.readInt() != 0xCAFEBABE) {
            return false;
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> {
                    if (utf8.equals(in.readUTF())) {
                        return true;
                    }
                }
                case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4);
                case 5, 6 -> {
                    in.skipNBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> in.skipNBytes(2);
                case 15 -> in.skipNBytes(3);
                default -> throw new IOException("Unbekanntes Konstantenpool-Tag " + tag);
            }
        }
        return false;
    }
}
