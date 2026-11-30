package de.swfdtf.tools;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Mutation-Testing-Gate mit paketweisen Qualitäts-Budgets („Mutation-Testing-Light“, {@code #3227}).
 *
 * <p>Erzeugt Mutanten auf Quelltextebene (PIT-Standardoperatoren: Bedingungsgrenzen, negierte Bedingungen,
 * Arithmetik/Bit-Operatoren, logische Verknüpfungen, boolesche Rückgabewerte), kompiliert jeden Mutanten mit dem
 * JDK-Compiler gegen die Produktionsklassen und lässt die zugeordneten Tests in einem eigenen
 * „Minion“-JVM-Prozess (Child-First-Klassenlader, Zeitlimit je Mutant, Neustart nach Timeout) laufen. Nicht
 * kompilierbare Mutanten zählen nicht (wie bei PIT). Ein Mutant gilt als getötet, wenn mindestens ein Test
 * fehlschlägt oder das Zeitlimit überschritten wird. Inkrementell: Ergebnisse werden pro Zielklasse unter dem
 * SHA-256 von Quelltext und Testquellen zwischengespeichert, und {@link #selectChanged(List, List)} beschränkt
 * den Lauf auf geänderte Dateien. Das Gate ({@link GateResult#exitCode()}) blockiert, sobald ein Paket seine
 * Kill-Ratio unterschreitet.</p>
 */
public final class MutationTestingGate {

    /** Versionskennung der Operatoren (Teil des Cache-Schlüssels). */
    public static final String OPERATOR_VERSION = "kagayaki-mutation-1";

    private static final Map<String, List<String>> BINARY_REPLACEMENTS = binaryReplacements();

    private final Path mainClasses;
    private final String testRuntimeClasspath;
    private final String minionMainClass;
    private final Duration timeoutPerMutant;
    private final Path workDir;
    private final Path cacheFile;

    /**
     * Mutationsoperator.
     */
    public enum Operator {
        /** {@code <} ↔ {@code <=}, {@code >} ↔ {@code >=}. */
        CONDITIONALS_BOUNDARY,
        /** {@code ==} ↔ {@code !=}, {@code <} → {@code >=} usw. */
        NEGATE_CONDITIONALS,
        /** {@code +} ↔ {@code -}, {@code *} ↔ {@code /}, {@code %}, Bit- und Schiebeoperatoren. */
        MATH,
        /** {@code &&} ↔ {@code ||}. */
        LOGICAL,
        /** {@code return true;} ↔ {@code return false;}. */
        BOOLEAN_RETURN
    }

    /**
     * Ein Mutant.
     *
     * @param id          stabile Kennung
     * @param operator    Operator
     * @param line        Zeilennummer (1-basiert)
     * @param offset      Zeichenposition im Quelltext
     * @param original    ersetzter Text
     * @param replacement Ersatztext
     */
    public record Mutant(String id, Operator operator, int line, int offset, String original, String replacement) {

        /**
         * Wendet den Mutanten auf einen Quelltext an.
         *
         * @param source Originalquelltext
         * @return mutierter Quelltext
         */
        public String apply(String source) {
            return source.substring(0, offset) + replacement + source.substring(offset + original.length());
        }
    }

    /** Status eines Mutanten. */
    public enum Status {
        /** Mindestens ein Test schlug fehl. */
        KILLED,
        /** Zeitlimit überschritten (zählt als getötet). */
        TIMED_OUT,
        /** Alle Tests bestanden. */
        SURVIVED,
        /** Mutant kompiliert nicht (zählt nicht). */
        NON_VIABLE
    }

    /**
     * Ziel: eine Quelldatei mit den Testklassen, die sie prüfen.
     *
     * @param packageName Paket des Ziels (z. B. {@code de.swfdtf.core})
     * @param sourceFile  Quelldatei
     * @param testClasses voll qualifizierte Testklassen
     */
    public record Target(String packageName, Path sourceFile, List<String> testClasses) {

        /**
         * Kopiert die Liste.
         *
         * @param packageName Paket
         * @param sourceFile  Quelldatei
         * @param testClasses Testklassen
         */
        public Target {
            Objects.requireNonNull(packageName, "packageName");
            Objects.requireNonNull(sourceFile, "sourceFile");
            testClasses = List.copyOf(testClasses);
        }
    }

    /**
     * Ergebnis einer Zielklasse.
     *
     * @param target   Ziel
     * @param statuses Status je Mutanten-ID
     * @param mutants  erzeugte Mutanten
     * @param cached   ob das Ergebnis aus dem Cache stammt
     */
    public record TargetResult(Target target, Map<String, Status> statuses, List<Mutant> mutants, boolean cached) {

        /**
         * Kopiert die Sammlungen.
         *
         * @param target   Ziel
         * @param statuses Status
         * @param mutants  Mutanten
         * @param cached   Cache-Treffer
         */
        public TargetResult {
            statuses = Collections.unmodifiableMap(new LinkedHashMap<>(statuses));
            mutants = List.copyOf(mutants);
        }

        /**
         * Anzahl Mutanten eines Status.
         *
         * @param status Status
         * @return Anzahl
         */
        public long count(Status status) {
            return statuses.values().stream().filter(s -> s == status).count();
        }
    }

    /**
     * Gate-Ergebnis über alle Pakete.
     *
     * @param killRatios     Kill-Ratio je Paket ({@code (KILLED + TIMED_OUT) / lebensfähige Mutanten})
     * @param budgets        geforderte Mindest-Ratio je Paket
     * @param targets        Einzelergebnisse
     */
    public record GateResult(Map<String, Double> killRatios, Map<String, Double> budgets,
                             List<TargetResult> targets) {

        /**
         * Kopiert die Sammlungen.
         *
         * @param killRatios Kill-Ratios
         * @param budgets    Budgets
         * @param targets    Ergebnisse
         */
        public GateResult {
            killRatios = Collections.unmodifiableMap(new TreeMap<>(killRatios));
            budgets = Collections.unmodifiableMap(new TreeMap<>(budgets));
            targets = List.copyOf(targets);
        }

        /**
         * Pakete, die ihr Budget verfehlen (nicht geprüfte Pakete eines inkrementellen Laufs zählen nicht).
         *
         * @return Paketnamen
         */
        public List<String> failingPackages() {
            List<String> failing = new ArrayList<>();
            for (Map.Entry<String, Double> budget : budgets.entrySet()) {
                Double ratio = killRatios.get(budget.getKey());
                if (ratio != null && ratio < budget.getValue()) {
                    failing.add(budget.getKey());
                }
            }
            return failing;
        }

        /**
         * Exit-Code des Gates.
         *
         * @return 0 wenn alle Budgets erfüllt, sonst 1
         */
        public int exitCode() {
            return failingPackages().isEmpty() ? 0 : 1;
        }

        /**
         * Lesbarer Bericht inklusive überlebender Mutanten.
         *
         * @return Bericht
         */
        public String describe() {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Double> e : killRatios.entrySet()) {
                sb.append(String.format(Locale.ROOT, "%s: %.1f %% getötet (Budget %.1f %%)%n", e.getKey(),
                        100 * e.getValue(), 100 * budgets.getOrDefault(e.getKey(), 0.0)));
            }
            for (TargetResult t : targets) {
                for (Mutant m : t.mutants()) {
                    if (t.statuses().get(m.id()) == Status.SURVIVED) {
                        sb.append("  überlebt: ").append(t.target().sourceFile().getFileName()).append(':')
                                .append(m.line()).append(' ').append(m.operator()).append(' ')
                                .append(m.original().trim()).append(" -> ").append(m.replacement().trim())
                                .append('\n');
                    }
                }
            }
            sb.append("Exit-Code ").append(exitCode());
            return sb.toString();
        }
    }

    /**
     * Erzeugt ein Gate.
     *
     * @param mainClasses          Produktionsklassen (Klassenpfad für Mutanten-Kompilierung)
     * @param testRuntimeClasspath Klassenpfad des Minion-Prozesses (Produktion, Tests, JUnit)
     * @param minionMainClass      Hauptklasse des Minions (führt Tests je Mutant aus)
     * @param timeoutPerMutant     Zeitlimit je Mutant
     * @param workDir              Arbeitsverzeichnis für Mutanten-Klassen
     * @param cacheFile            Ergebnis-Cache (inkrementelle Läufe) oder {@code null}
     */
    public MutationTestingGate(Path mainClasses, String testRuntimeClasspath, String minionMainClass,
                               Duration timeoutPerMutant, Path workDir, Path cacheFile) {
        this.mainClasses = Objects.requireNonNull(mainClasses, "mainClasses");
        this.testRuntimeClasspath = Objects.requireNonNull(testRuntimeClasspath, "testRuntimeClasspath");
        this.minionMainClass = Objects.requireNonNull(minionMainClass, "minionMainClass");
        this.timeoutPerMutant = Objects.requireNonNull(timeoutPerMutant, "timeoutPerMutant");
        this.workDir = Objects.requireNonNull(workDir, "workDir");
        this.cacheFile = cacheFile;
    }

    /**
     * Erzeugt alle Mutanten eines Quelltexts (Kommentare, Zeichenketten, Importe und Annotationen ausgenommen;
     * Vergleichs- und Arithmetikoperatoren nur mit Leerzeichen auf beiden Seiten, damit Generics unberührt
     * bleiben).
     *
     * @param source Quelltext
     * @return Mutanten in Quelltextreihenfolge
     */
    public static List<Mutant> generateMutants(String source) {
        String code = maskCommentsAndLiterals(source);
        List<Mutant> mutants = new ArrayList<>();
        int line = 1;
        boolean lineSkipped = false;
        int lineStart = 0;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '\n') {
                line++;
                lineStart = i + 1;
                continue;
            }
            if (i == lineStart) {
                String trimmed = code.substring(i, Math.min(code.length(), i + 200)).stripLeading();
                lineSkipped = trimmed.startsWith("import ") || trimmed.startsWith("package ")
                        || trimmed.startsWith("@");
            }
            if (lineSkipped) {
                continue;
            }
            if (c == ' ') {
                for (Map.Entry<String, List<String>> e : BINARY_REPLACEMENTS.entrySet()) {
                    String op = " " + e.getKey() + " ";
                    if (code.startsWith(op, i)) {
                        for (String repl : e.getValue()) {
                            Operator operator = classify(e.getKey(), repl);
                            mutants.add(new Mutant("", operator, line, i, op, " " + repl + " "));
                        }
                        break;
                    }
                }
            }
            if (code.startsWith("return true;", i) || code.startsWith("return false;", i)) {
                boolean isTrue = code.startsWith("return true;", i);
                mutants.add(new Mutant("", Operator.BOOLEAN_RETURN, line, i,
                        isTrue ? "return true;" : "return false;", isTrue ? "return false;" : "return true;"));
            }
        }
        List<Mutant> numbered = new ArrayList<>();
        for (int i = 0; i < mutants.size(); i++) {
            Mutant m = mutants.get(i);
            numbered.add(new Mutant(String.format(Locale.ROOT, "m%04d", i), m.operator(), m.line(), m.offset(),
                    m.original(), m.replacement()));
        }
        return numbered;
    }

    /**
     * Inkrementelle Auswahl: nur Ziele, deren Quelldatei oder Testklassen in der Liste geänderter Dateien
     * (z. B. {@code git diff --name-only}) vorkommen.
     *
     * @param targets      alle Ziele
     * @param changedFiles geänderte Pfade (relativ, mit {@code /})
     * @return betroffene Ziele
     */
    public static List<Target> selectChanged(List<Target> targets, List<String> changedFiles) {
        List<Target> result = new ArrayList<>();
        for (Target t : targets) {
            String source = t.sourceFile().toString().replace('\\', '/');
            boolean changed = changedFiles.stream().anyMatch(f -> source.endsWith(f) || f.endsWith(source)
                    || t.testClasses().stream().anyMatch(tc -> f.endsWith(tc.replace('.', '/') + ".java")));
            if (changed) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * Führt das Gate aus.
     *
     * @param targets          Ziele
     * @param budgets          Mindest-Kill-Ratio je Paket
     * @param maxMutantsPerTarget Höchstzahl Mutanten je Ziel (gleichmäßig verteilte Stichprobe)
     * @return Gate-Ergebnis
     * @throws IOException wenn Dateien nicht gelesen oder Prozesse nicht gestartet werden können
     */
    public GateResult run(List<Target> targets, Map<String, Double> budgets, int maxMutantsPerTarget)
            throws IOException {
        Properties cache = loadCache();
        List<TargetResult> results = new ArrayList<>();
        Map<String, long[]> perPackage = new TreeMap<>();
        for (Target target : targets) {
            TargetResult result = runTarget(target, maxMutantsPerTarget, cache);
            results.add(result);
            long[] counts = perPackage.computeIfAbsent(target.packageName(), k -> new long[2]);
            counts[0] += result.count(Status.KILLED) + result.count(Status.TIMED_OUT);
            counts[1] += result.count(Status.KILLED) + result.count(Status.TIMED_OUT) + result.count(Status.SURVIVED);
        }
        storeCache(cache);
        Map<String, Double> ratios = new TreeMap<>();
        for (Map.Entry<String, long[]> e : perPackage.entrySet()) {
            ratios.put(e.getKey(), e.getValue()[1] == 0 ? 0.0 : (double) e.getValue()[0] / e.getValue()[1]);
        }
        return new GateResult(ratios, budgets, results);
    }

    private TargetResult runTarget(Target target, int maxMutants, Properties cache) throws IOException {
        String source = Files.readString(target.sourceFile(), StandardCharsets.UTF_8);
        List<Mutant> all = generateMutants(source);
        List<Mutant> mutants = sample(all, maxMutants);
        String key = cacheKey(target, source, maxMutants);
        String cached = cache.getProperty(key);
        if (cached != null) {
            Map<String, Status> statuses = new LinkedHashMap<>();
            for (String part : cached.split(",")) {
                String[] kv = part.split("=");
                if (kv.length == 2) {
                    statuses.put(kv[0], Status.valueOf(kv[1]));
                }
            }
            return new TargetResult(target, statuses, mutants, true);
        }
        String simpleName = target.sourceFile().getFileName().toString().replace(".java", "");
        Path targetDir = workDir.resolve(simpleName);
        Map<String, Status> statuses = new LinkedHashMap<>();
        List<String> viable = new ArrayList<>();
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IOException("JDK-Compiler nicht verfügbar");
        }
        for (Mutant mutant : mutants) {
            Path srcDir = targetDir.resolve(mutant.id() + "-src");
            Path outDir = targetDir.resolve(mutant.id());
            Files.createDirectories(srcDir);
            Files.createDirectories(outDir);
            Path file = srcDir.resolve(target.sourceFile().getFileName());
            Files.writeString(file, mutant.apply(source), StandardCharsets.UTF_8);
            StringWriter errors = new StringWriter();
            boolean ok = compiler.getTask(errors, null, null, List.of("-cp", mainClasses.toString(), "-d",
                    outDir.toString(), "-proc:none", "-nowarn", "-encoding", "UTF-8", "-Xlint:none"),
                    null, compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)
                            .getJavaFileObjects(file.toFile())).call();
            if (ok) {
                viable.add(mutant.id());
            } else {
                statuses.put(mutant.id(), Status.NON_VIABLE);
            }
        }
        Map<String, Status> executed = executeInMinion(targetDir, target.testClasses(), viable);
        for (Mutant mutant : mutants) {
            if (!statuses.containsKey(mutant.id())) {
                statuses.put(mutant.id(), executed.getOrDefault(mutant.id(), Status.KILLED));
            }
        }
        StringBuilder value = new StringBuilder();
        for (Map.Entry<String, Status> e : statuses.entrySet()) {
            value.append(value.isEmpty() ? "" : ",").append(e.getKey()).append('=').append(e.getValue());
        }
        cache.setProperty(key, value.toString());
        return new TargetResult(target, statuses, mutants, false);
    }

    /**
     * Startet Minion-Prozesse, bis alle Mutanten bewertet sind; der erste Lauf prüft unmutiert ({@code baseline}),
     * dass die Tests grün sind.
     */
    private Map<String, Status> executeInMinion(Path targetDir, List<String> testClasses, List<String> mutantIds)
            throws IOException {
        Map<String, Status> result = new LinkedHashMap<>();
        List<String> pending = new ArrayList<>();
        pending.add("baseline");
        pending.addAll(mutantIds);
        int restarts = 0;
        while (!pending.isEmpty()) {
            List<String> command = new ArrayList<>(List.of(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-Xmx512m", "-cp", testRuntimeClasspath, minionMainClass, targetDir.toString(),
                    Long.toString(timeoutPerMutant.toMillis()), String.join(",", testClasses)));
            command.addAll(pending);
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            List<String> output = new ArrayList<>();
            String started = null;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(),
                    StandardCharsets.UTF_8))) {
                String lineText;
                while ((lineText = reader.readLine()) != null) {
                    output.add(lineText);
                    if (lineText.startsWith("START ")) {
                        started = lineText.substring(6).trim();
                    } else if (lineText.startsWith("RESULT ")) {
                        String[] parts = lineText.split(" ");
                        String id = parts[1];
                        Status status = Status.valueOf(parts[2]);
                        if (id.equals("baseline")) {
                            if (status != Status.SURVIVED) {
                                process.destroyForcibly();
                                throw new IOException("Tests " + testClasses + " sind ohne Mutation nicht grün:\n"
                                        + String.join("\n", output));
                            }
                        } else {
                            result.put(id, status);
                        }
                        pending.remove(id);
                        started = null;
                    }
                }
            }
            try {
                if (!process.waitFor(1, TimeUnit.MINUTES)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
                throw new IOException("Mutationslauf unterbrochen", e);
            }
            if (started != null && !started.equals("baseline")) {
                // Der Mutant hat den Minion-Prozess abstürzen lassen (z. B. System.exit, Absturz): entdeckt.
                result.put(started, Status.KILLED);
                pending.remove(started);
            }
            if (!pending.isEmpty() && ++restarts > mutantIds.size() + 2) {
                throw new IOException("Minion bricht wiederholt ab:\n" + String.join("\n", output));
            }
            pending.remove("baseline");
        }
        return result;
    }

    private static List<Mutant> sample(List<Mutant> all, int max) {
        if (all.size() <= max) {
            return all;
        }
        List<Mutant> result = new ArrayList<>();
        for (int i = 0; i < max; i++) {
            result.add(all.get((int) ((long) i * all.size() / max)));
        }
        return result;
    }

    private String cacheKey(Target target, String source, int maxMutants) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        digest.update((OPERATOR_VERSION + "|" + maxMutants + "|" + target.testClasses()).getBytes(
                StandardCharsets.UTF_8));
        digest.update(source.getBytes(StandardCharsets.UTF_8));
        for (Path testSource : testSources(target)) {
            digest.update(Files.readAllBytes(testSource));
        }
        return target.sourceFile().getFileName() + "." + HexFormat.of().formatHex(digest.digest(), 0, 12);
    }

    private static List<Path> testSources(Target target) throws IOException {
        Path root = target.sourceFile().toAbsolutePath();
        while (root != null && !Files.isDirectory(root.resolve("src/test/java"))) {
            root = root.getParent();
        }
        List<Path> result = new ArrayList<>();
        if (root == null) {
            return result;
        }
        for (String testClass : target.testClasses()) {
            Path file = root.resolve("src/test/java").resolve(testClass.replace('.', '/') + ".java");
            if (Files.isRegularFile(file)) {
                result.add(file);
            }
        }
        return result;
    }

    private Properties loadCache() throws IOException {
        Properties properties = new Properties();
        if (cacheFile != null && Files.isRegularFile(cacheFile)) {
            try (var reader = Files.newBufferedReader(cacheFile, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    private void storeCache(Properties cache) throws IOException {
        if (cacheFile == null) {
            return;
        }
        Path parent = cacheFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (var writer = Files.newBufferedWriter(cacheFile, StandardCharsets.UTF_8)) {
            cache.store(writer, "KAGAYAKI Mutation-Gate-Cache");
        }
    }

    /**
     * Ermittelt Testklassen, die eine Zielklasse per einfachem Namen referenzieren.
     *
     * @param testRoot   Wurzel der Testquellen
     * @param simpleName einfacher Klassenname
     * @return voll qualifizierte Testklassen (sortiert)
     * @throws IOException bei Lesefehlern
     */
    public static List<String> testsReferencing(Path testRoot, String simpleName) throws IOException {
        List<String> result = new ArrayList<>();
        Pattern word = Pattern.compile("\\b" + simpleName + "\\b");
        try (Stream<Path> walk = Files.walk(testRoot)) {
            for (Path file : walk.filter(p -> p.toString().endsWith("Test.java")).sorted().toList()) {
                if (word.matcher(Files.readString(file, StandardCharsets.UTF_8)).find()) {
                    String rel = testRoot.relativize(file).toString().replace('\\', '/');
                    result.add(rel.substring(0, rel.length() - 5).replace('/', '.'));
                }
            }
        }
        return result;
    }

    private static Operator classify(String original, String replacement) {
        if (original.equals("&&") || original.equals("||")) {
            return Operator.LOGICAL;
        }
        if (Set.of("<", "<=", ">", ">=").contains(original) && Set.of("<", "<=", ">", ">=").contains(replacement)
                && original.charAt(0) == replacement.charAt(0)) {
            return Operator.CONDITIONALS_BOUNDARY;
        }
        if (Set.of("==", "!=", "<", "<=", ">", ">=").contains(original)) {
            return Operator.NEGATE_CONDITIONALS;
        }
        return Operator.MATH;
    }

    private static Map<String, List<String>> binaryReplacements() {
        // Längere Operatoren zuerst, damit z. B. ">>>" nicht als ">>" erkannt wird.
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put(">>>", List.of("<<"));
        map.put("<<", List.of(">>"));
        map.put(">>", List.of("<<"));
        map.put("<=", List.of("<", ">"));
        map.put(">=", List.of(">", "<"));
        map.put("==", List.of("!="));
        map.put("!=", List.of("=="));
        map.put("&&", List.of("||"));
        map.put("||", List.of("&&"));
        map.put("<", List.of("<=", ">="));
        map.put(">", List.of(">=", "<="));
        map.put("+", List.of("-"));
        map.put("-", List.of("+"));
        map.put("*", List.of("/"));
        map.put("/", List.of("*"));
        map.put("%", List.of("*"));
        map.put("&", List.of("|"));
        map.put("|", List.of("&"));
        map.put("^", List.of("&"));
        return Collections.unmodifiableMap(map);
    }

    /** Ersetzt Kommentare, Zeichenketten- und Zeichenliterale durch Leerzeichen (Zeilenumbrüche bleiben). */
    static String maskCommentsAndLiterals(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int n = source.length();
        int i = 0;
        while (i < n) {
            char c = source.charAt(i);
            char next = i + 1 < n ? source.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && source.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && next == '*') {
                int end = source.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                for (; i < end; i++) {
                    out.append(source.charAt(i) == '\n' ? '\n' : ' ');
                }
            } else if (c == '"' && source.startsWith("\"\"\"", i)) {
                int end = source.indexOf("\"\"\"", i + 3);
                end = end < 0 ? n : end + 3;
                for (; i < end; i++) {
                    out.append(source.charAt(i) == '\n' ? '\n' : ' ');
                }
            } else if (c == '"' || c == '\'') {
                out.append(' ');
                i++;
                while (i < n && source.charAt(i) != c && source.charAt(i) != '\n') {
                    if (source.charAt(i) == '\\' && i + 1 < n) {
                        out.append(' ');
                        i++;
                    }
                    out.append(' ');
                    i++;
                }
                if (i < n && source.charAt(i) == c) {
                    out.append(' ');
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
