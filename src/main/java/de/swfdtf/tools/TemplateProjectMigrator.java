package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

/**
 * Automatischer Template-Upgrader ({@code #3051}, Gradle-Task {@code migrateTemplateProject}): hebt ein älteres
 * v1-Vorlageprojekt anhand von Migrationsregeln auf Manifest v2 und die aktuelle vJava-Syntax an und legt vorher
 * ein vollständiges Backup an.
 *
 * <p><b>v1-Format.</b> {@code template.vjava.json} mit {@code schema = kagayaki.template/v1} und den Feldern
 * {@code id}, {@code name}, {@code engine} (statt {@code engineMinVersion}), {@code genre}, {@code dsl} (statt
 * {@code modules}), {@code inputs} (statt {@code inputMaps}) und {@code budget} ({@code maxBytes}, {@code maxFiles}
 * sowie optional {@code textureBytes}/{@code audioBytes}, statt {@code assetBudgets}). Fehlen Teilbudgets, gelten sie
 * als gleich dem Gesamtbudget (keine Verschärfung). Das Manifest darf eigene {@code migrationRules} mitführen:
 * {@code [{"id","files","pattern","replacement"}]} mit Regex-Ersetzung auf {@code .vjava}-Dateien.</p>
 *
 * <p><b>Eingebaute Skriptregeln v1 → v2/v3.</b> {@code goto <label>} → {@code jump <label>} und
 * {@code choice:} → {@code menu:}. Danach folgen die Regeln des Manifests.</p>
 *
 * <p><b>Sicherheit.</b> Regeln stammen aus einer nicht vertrauenswürdigen Datei: Muster sind auf
 * {@link #MAX_PATTERN_LENGTH} Zeichen begrenzt, {@code files} muss auf {@code .vjava} enden, jede Ersetzung hat ein
 * Zeitbudget ({@link #RULE_TIMEOUT_MILLIS}; gegen katastrophales Backtracking), Dateien über
 * {@link #MAX_FILE_BYTES} und Symlinks werden nicht verändert. Alles wird im Speicher berechnet und das Manifest
 * validiert, bevor Backup und Schreibzugriffe stattfinden; ein Fehler lässt das Projekt unberührt.</p>
 */
public final class TemplateProjectMigrator {

    /** Schema-Kennung von Manifest v1. */
    public static final String V1_SCHEMA = "kagayaki.template/v1";
    /** Höchste Länge eines Regex-Musters aus dem Manifest. */
    public static final int MAX_PATTERN_LENGTH = 200;
    /** Größte Skriptdatei, die migriert wird. */
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    /** Zeitbudget je Regel und Datei in Millisekunden. */
    public static final long RULE_TIMEOUT_MILLIS = 2_000L;

    /**
     * Eine Skript-Migrationsregel.
     *
     * @param id          Regelname
     * @param fileGlob    Glob auf den relativen Pfad (muss auf {@code .vjava} enden)
     * @param pattern     Regex (Mehrzeilenmodus)
     * @param replacement Ersetzung (mit {@code $1}-Gruppen)
     */
    public record Rule(String id, String fileGlob, String pattern, String replacement) {

        /** Prüft Pflichtfelder und Sicherheitsgrenzen. */
        public Rule {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(fileGlob, "fileGlob");
            Objects.requireNonNull(pattern, "pattern");
            Objects.requireNonNull(replacement, "replacement");
            if (pattern.length() > MAX_PATTERN_LENGTH) {
                throw new IllegalArgumentException("Regel " + id + ": Muster länger als " + MAX_PATTERN_LENGTH);
            }
            if (!fileGlob.endsWith(".vjava")) {
                throw new IllegalArgumentException("Regel " + id + ": files muss auf .vjava enden");
            }
            if (fileGlob.contains("..")) {
                throw new IllegalArgumentException("Regel " + id + ": files darf kein '..' enthalten");
            }
        }
    }

    /**
     * Ergebnis einer Migration.
     *
     * @param migrated     {@code false}, wenn das Projekt bereits aktuell war
     * @param backupDir    Backup-Verzeichnis (leer bei {@code migrated == false})
     * @param changedFiles geänderte Dateien (relativ, sortiert)
     * @param appliedRules Treffer je Regel-ID
     */
    public record Report(boolean migrated, Path backupDir, List<String> changedFiles,
                         Map<String, Integer> appliedRules) {

        /** Kopiert Listen und Maps unveränderlich. */
        public Report {
            changedFiles = List.copyOf(changedFiles);
            appliedRules = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(appliedRules));
        }
    }

    /** Eingebaute Skriptregeln des Übergangs von v1 auf die aktuelle Syntax. */
    public static final List<Rule> BUILTIN_RULES = List.of(
            new Rule("goto-to-jump", "**/*.vjava", "^([ \\t]*)goto[ \\t]+([A-Za-z_][A-Za-z0-9_]*)[ \\t]*$",
                    "$1jump $2"),
            new Rule("choice-to-menu", "**/*.vjava", "^([ \\t]*)choice[ \\t]*:[ \\t]*$", "$1menu:"));

    private TemplateProjectMigrator() {
    }

    /**
     * Migriert ein v1-Vorlageprojekt.
     *
     * @param projectDir Projektwurzel mit {@code template.vjava.json}
     * @return Bericht; bei bereits aktuellem Manifest {@code migrated == false} ohne Änderung
     * @throws IOException              bei Dateifehlern
     * @throws IllegalArgumentException bei unbekanntem Schema, ungültigem v1-Manifest oder unsicheren Regeln
     */
    public static Report migrate(Path projectDir) throws IOException {
        Path root = Objects.requireNonNull(projectDir, "projectDir").toAbsolutePath().normalize();
        Path manifestFile = root.resolve(TemplateManifest.FILE_NAME);
        if (!Files.isRegularFile(manifestFile, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Kein " + TemplateManifest.FILE_NAME + " in " + root);
        }
        JsonObject v1;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(manifestFile, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Manifest ist kein JSON-Objekt");
            }
            v1 = parsed.getAsJsonObject();
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("Manifest ist kein gültiges JSON: " + ex.getMessage(), ex);
        }
        String schema = v1.has("schema") ? v1.get("schema").getAsString() : "";
        if (TemplateManifest.SCHEMA_ID.equals(schema)) {
            return new Report(false, null, List.of(), Map.of());
        }
        if (!V1_SCHEMA.equals(schema)) {
            throw new IllegalArgumentException("Unbekanntes Manifest-Schema: " + schema);
        }

        String v2Json = toV2(v1);
        TemplateManifestValidator.Result validation = TemplateManifestValidator.validate(v2Json);
        if (!validation.valid()) {
            throw new IllegalArgumentException("Migriertes Manifest ungültig: " + validation.diagnostics());
        }
        List<Rule> rules = new ArrayList<>(BUILTIN_RULES);
        rules.addAll(manifestRules(v1));

        Map<Path, String> rewritten = new TreeMap<>();
        Map<String, Integer> applied = new LinkedHashMap<>();
        collectRewrites(root, rules, rewritten, applied);

        Path backup = backup(root);
        for (Map.Entry<Path, String> e : rewritten.entrySet()) {
            writeAtomic(e.getKey(), e.getValue());
        }
        writeAtomic(manifestFile, validation.manifest().orElseThrow().toJson());
        List<String> changed = new ArrayList<>();
        rewritten.keySet().forEach(p -> changed.add(root.relativize(p).toString().replace('\\', '/')));
        changed.add(TemplateManifest.FILE_NAME);
        return new Report(true, backup, changed.stream().sorted().toList(), applied);
    }

    private static String toV2(JsonObject v1) {
        JsonObject v2 = new JsonObject();
        v2.addProperty("schema", TemplateManifest.SCHEMA_ID);
        copyOrDefault(v1, v2, "id", "id");
        copyOrDefault(v1, v2, "name", "name");
        copyOrDefault(v1, v2, "engine", "engineMinVersion");
        copyOrDefault(v1, v2, "genre", "genre");
        copyOrDefault(v1, v2, "dsl", "modules");
        copyOrDefault(v1, v2, "inputs", "inputMaps");
        if (v1.has("budget") && v1.get("budget").isJsonObject()) {
            JsonObject budget = v1.getAsJsonObject("budget");
            JsonObject out = new JsonObject();
            JsonElement total = budget.get("maxBytes");
            out.add("totalBytes", total);
            out.add("textureBytes", budget.has("textureBytes") ? budget.get("textureBytes") : total);
            out.add("audioBytes", budget.has("audioBytes") ? budget.get("audioBytes") : total);
            if (budget.has("maxFiles")) {
                out.add("maxFiles", budget.get("maxFiles"));
            }
            v2.add("assetBudgets", out);
        }
        if (v1.has("bot")) {
            v2.add("bot", v1.get("bot"));
        }
        return v2.toString();
    }

    private static void copyOrDefault(JsonObject from, JsonObject to, String oldKey, String newKey) {
        if (from.has(oldKey)) {
            to.add(newKey, from.get(oldKey));
        } else if (from.has(newKey)) {
            to.add(newKey, from.get(newKey));
        }
    }

    private static List<Rule> manifestRules(JsonObject v1) {
        List<Rule> out = new ArrayList<>();
        if (!v1.has("migrationRules")) {
            return out;
        }
        JsonElement array = v1.get("migrationRules");
        if (!array.isJsonArray()) {
            throw new IllegalArgumentException("migrationRules muss ein Array sein");
        }
        for (JsonElement el : (JsonArray) array) {
            if (!el.isJsonObject()) {
                throw new IllegalArgumentException("migrationRules enthält ein Nicht-Objekt");
            }
            JsonObject o = el.getAsJsonObject();
            for (String key : List.of("id", "files", "pattern", "replacement")) {
                if (!o.has(key) || !o.get(key).isJsonPrimitive()) {
                    throw new IllegalArgumentException("migrationRules: Feld '" + key + "' fehlt");
                }
            }
            Rule rule = new Rule(o.get("id").getAsString(), o.get("files").getAsString(),
                    o.get("pattern").getAsString(), o.get("replacement").getAsString());
            try {
                Pattern.compile(rule.pattern(), Pattern.MULTILINE);
            } catch (PatternSyntaxException ex) {
                throw new IllegalArgumentException("Regel " + rule.id() + ": ungültiges Muster", ex);
            }
            out.add(rule);
        }
        return out;
    }

    private static void collectRewrites(Path root, List<Rule> rules, Map<Path, String> rewritten,
                                        Map<String, Integer> applied) throws IOException {
        List<Path> scripts;
        try (Stream<Path> walk = Files.walk(root)) {
            scripts = walk.filter(p -> p.getFileName().toString().endsWith(".vjava"))
                    .filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).sorted().toList();
        }
        for (Path script : scripts) {
            if (Files.size(script) > MAX_FILE_BYTES) {
                throw new IllegalArgumentException("Skript zu groß: " + root.relativize(script));
            }
            String relative = root.relativize(script).toString().replace('\\', '/');
            String original = Files.readString(script, StandardCharsets.UTF_8);
            String text = original;
            for (Rule rule : rules) {
                if (!matches(rule.fileGlob(), relative)) {
                    continue;
                }
                Pattern pattern = Pattern.compile(rule.pattern(), Pattern.MULTILINE);
                Matcher matcher = pattern.matcher(new Deadline(text, System.nanoTime()
                        + RULE_TIMEOUT_MILLIS * 1_000_000L));
                StringBuilder out = new StringBuilder();
                int hits = 0;
                try {
                    while (matcher.find()) {
                        matcher.appendReplacement(out, rule.replacement());
                        hits++;
                    }
                    matcher.appendTail(out);
                } catch (IllegalStateException | IndexOutOfBoundsException ex) {
                    throw new IllegalArgumentException("Regel " + rule.id() + ": " + ex.getMessage(), ex);
                }
                if (hits > 0) {
                    text = out.toString();
                    applied.merge(rule.id(), hits, Integer::sum);
                }
            }
            if (!text.equals(original)) {
                rewritten.put(script, text);
            }
        }
    }

    private static boolean matches(String glob, String relative) {
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + glob);
        if (matcher.matches(Path.of(relative))) {
            return true;
        }
        return glob.startsWith("**/") && FileSystems.getDefault().getPathMatcher("glob:" + glob.substring(3))
                .matches(Path.of(relative));
    }

    private static Path backup(Path root) throws IOException {
        Path parent = root.getParent();
        String base = root.getFileName() + ".backup-v1";
        Path target = parent.resolve(base);
        for (int n = 2; Files.exists(target, LinkOption.NOFOLLOW_LINKS); n++) {
            target = parent.resolve(base + "-" + n);
        }
        Files.createDirectories(target);
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path source : walk.sorted().toList()) {
                Path dest = target.resolve(root.relativize(source).toString());
                if (Files.isSymbolicLink(source)) {
                    continue;
                }
                if (Files.isDirectory(source)) {
                    Files.createDirectories(dest);
                } else {
                    Files.copy(source, dest, StandardCopyOption.COPY_ATTRIBUTES);
                }
            }
        }
        return target;
    }

    private static void writeAtomic(Path file, String content) throws IOException {
        Path temp = file.resolveSibling(file.getFileName() + ".migrate.tmp");
        Files.writeString(temp, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** {@link CharSequence} mit Zeitlimit: bricht Regex-Auswertungen mit katastrophalem Backtracking ab. */
    private static final class Deadline implements CharSequence {
        private final CharSequence inner;
        private final long deadlineNanos;
        private int checks;

        private Deadline(CharSequence inner, long deadlineNanos) {
            this.inner = inner;
            this.deadlineNanos = deadlineNanos;
        }

        @Override
        public char charAt(int index) {
            if ((++checks & 0xFFFF) == 0 && System.nanoTime() > deadlineNanos) {
                throw new IllegalStateException("Zeitlimit der Regel überschritten");
            }
            return inner.charAt(index);
        }

        @Override
        public int length() {
            return inner.length();
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return new Deadline(inner.subSequence(start, end), deadlineNanos);
        }

        @Override
        public String toString() {
            return inner.toString();
        }
    }

    /**
     * Kommandozeile für Gradle ({@code migrateTemplateProject -PtemplateProject=<dir>}).
     *
     * @param args {@code <projektverzeichnis>}
     * @param out  Ausgabe
     * @return Exit-Code ({@code 0}, {@code 1} bei Aufruf-/Dateifehlern, {@code 2} bei ungültigem v1-Projekt)
     */
    public static int runCli(String[] args, PrintStream out) {
        if (args.length != 1) {
            out.println("Aufruf: migrateTemplateProject <projektverzeichnis>");
            return 1;
        }
        try {
            Report report = migrate(Path.of(args[0]));
            if (!report.migrated()) {
                out.println("Projekt ist bereits auf " + TemplateManifest.SCHEMA_ID + ": keine Änderung");
            } else {
                out.println("Migriert (Backup: " + report.backupDir() + "), geändert: " + report.changedFiles()
                        + ", Regeln: " + report.appliedRules());
            }
            return 0;
        } catch (IllegalArgumentException ex) {
            out.println("Migration abgelehnt: " + ex.getMessage());
            return 2;
        } catch (IOException ex) {
            out.println("Dateifehler: " + ex.getMessage());
            return 1;
        }
    }

    /**
     * Einstiegspunkt.
     *
     * @param args siehe {@link #runCli(String[], PrintStream)}
     */
    public static void main(String[] args) {
        System.exit(runCli(args, System.out));
    }
}
