package de.swfdtf.tools;

import de.swfdtf.core.KagayakiException;
import de.swfdtf.parser.ConditionEvaluator;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaLexer;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Coverage-gestütztes Fuzzing-Harness für {@link VJavaLexer}, {@link VJavaParser} und {@link ConditionEvaluator}
 * ({@code #3223}).
 *
 * <p>Arbeitet wie ein LibFuzzer-Lauf in reinem Java (ohne Jazzer): Mutatoren (Bit-Flips, Einfügen/Löschen,
 * Wörterbuch-Token, Zeilen-Duplikate, Splicing mit anderen Korpus-Einträgen) erzeugen Eingaben; jede Ausführung
 * liefert über eine {@link FeatureSink} Abdeckungsmerkmale; Eingaben mit neuen Merkmalen wandern in den Korpus.
 * Als Abdeckungssignal dienen statt Bytecode-Kanten <em>Verhaltensmerkmale</em> des Zielcodes (Token-Typ-Bigramme
 * und Längenklassen, AST-Knotenarten und deren Bigramme, Ergebnistypen sowie normalisierte Fehlerpfade — je
 * Fehlermeldungs-Schablone ein eigener Zweig). Erwartete, dokumentierte Ausnahmen gelten als behandelt; jede andere
 * Ausnahme, jeder {@link Error} (z. B. {@link StackOverflowError}, {@link OutOfMemoryError}) und jede Überschreitung
 * des Zeitlimits je Eingabe ist ein {@link Finding}, dessen Eingabe per Delta-Debugging minimiert wird. Der Korpus
 * wird am Ende auf eine minimale merkmalserhaltende Teilmenge reduziert.</p>
 */
public final class DslFuzzer {

    /** Höchstlänge einer generierten Eingabe in Zeichen. */
    public static final int MAX_INPUT_LENGTH = 4096;

    private static final Pattern RECORD_NAME = Pattern.compile("\\b([A-Z][A-Za-z0-9]+)\\[");

    private static final Set<String> AST_NODES = astNodeNames();

    private static final List<String> DICTIONARY = List.of(
            "label ", "jump ", "call ", "return", "menu:", "if ", "elif ", "else:", "while ", "define ", "default ",
            "show ", "hide ", "scene ", "with ", "at ", "play ", "stop ", "queue ", "pause ", "$ ", "image ",
            "transform ", "screen ", "match ", "case ", "local ", "parallel:", "nvl ", "@->{", "}<<", "\n    ",
            "\n", ":", "\"", "'", "(", ")", "[", "]", "{", "}", "==", "!=", "<=", ">=", "&&", "||", "!", "+", "-",
            "*", "/", "%", "?", ",", ".", "true", "false", "null", "1e309", "-0", "0x7fffffff", "Math.max(1, 2)",
            "persistent.", "#", "//", "/*", "*/", "\t", "\\u0041", "Character(\"A\", color=\"#fff\")");

    private DslFuzzer() {
    }

    /** Empfängt Abdeckungsmerkmale einer Ausführung. */
    @FunctionalInterface
    public interface FeatureSink {

        /**
         * Meldet ein Merkmal.
         *
         * @param feature Merkmal (beliebiger stabiler Text)
         */
        void hit(String feature);
    }

    /** Ein Fuzzing-Ziel. */
    public interface FuzzTarget {

        /**
         * Name des Ziels.
         *
         * @return Name
         */
        String name();

        /**
         * Führt das Ziel mit einer Eingabe aus.
         *
         * @param input Eingabe
         * @param sink  Abdeckungsmerkmale
         * @throws Exception wenn das Ziel eine Ausnahme wirft
         */
        void execute(String input, FeatureSink sink) throws Exception;

        /**
         * Gibt an, ob eine Ausnahme dokumentiert und damit behandelt ist.
         *
         * @param failure aufgetretene Ausnahme
         * @return {@code true}, wenn erwartet
         */
        boolean expected(Throwable failure);

        /**
         * Start-Korpus.
         *
         * @return Saat-Eingaben
         */
        List<String> seeds();
    }

    /** Art eines Fundes. */
    public enum FindingKind {
        /** Unbehandelte Ausnahme oder {@link Error}. */
        CRASH,
        /** Zeitlimit je Eingabe überschritten. */
        TIMEOUT,
        /** {@link OutOfMemoryError}. */
        OOM
    }

    /**
     * Ein Fund.
     *
     * @param target         Zielname
     * @param kind           Art
     * @param signature      Ausnahmeklasse und oberster Stack-Frame
     * @param minimizedInput minimierte Eingabe
     */
    public record Finding(String target, FindingKind kind, String signature, String minimizedInput) {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param target          Zielname
     * @param executions      Anzahl Ausführungen
     * @param features        Anzahl unterschiedlicher Merkmale
     * @param corpusSize      Korpusgröße vor der Minimierung
     * @param minimizedCorpus merkmalserhaltend minimierter Korpus
     * @param findings        Funde (leer = sauber)
     */
    public record Report(String target, long executions, int features, int corpusSize,
                         List<String> minimizedCorpus, List<Finding> findings) {

        /**
         * Kopiert die Listen unveränderlich.
         *
         * @param target          Zielname
         * @param executions      Ausführungen
         * @param features        Merkmale
         * @param corpusSize      Korpusgröße
         * @param minimizedCorpus minimierter Korpus
         * @param findings        Funde
         */
        public Report {
            minimizedCorpus = List.copyOf(minimizedCorpus);
            findings = List.copyOf(findings);
        }
    }

    /**
     * Laufparameter.
     *
     * @param seed           Zufallssaat (Läufe sind bei gleicher Saat und Ausführungszahl reproduzierbar)
     * @param budget         Zeitbudget je Ziel
     * @param maxExecutions  Höchstzahl Ausführungen je Ziel
     * @param inputTimeout   Zeitlimit je Eingabe
     */
    public record Options(long seed, Duration budget, long maxExecutions, Duration inputTimeout) {

        /**
         * Validiert die Parameter.
         *
         * @param seed          Saat
         * @param budget        Zeitbudget
         * @param maxExecutions Höchstzahl Ausführungen
         * @param inputTimeout  Zeitlimit je Eingabe
         */
        public Options {
            Objects.requireNonNull(budget, "budget");
            Objects.requireNonNull(inputTimeout, "inputTimeout");
            if (maxExecutions <= 0) {
                throw new IllegalArgumentException("maxExecutions muss positiv sein");
            }
        }
    }

    /**
     * Standardziele: Lexer, Parser (inklusive Makro-Vorverarbeitung) und Bedingungs-Auswerter.
     *
     * @return Ziele
     */
    public static List<FuzzTarget> defaultTargets() {
        return List.of(lexerTarget(), parserTarget(), conditionTarget());
    }

    /**
     * Fuzzt ein Ziel.
     *
     * @param target  Ziel
     * @param options Laufparameter
     * @return Bericht
     */
    public static Report fuzz(FuzzTarget target, Options options) {
        Random random = new Random(options.seed());
        Set<String> features = new HashSet<>();
        List<String> corpus = new ArrayList<>();
        Map<String, Set<String>> featuresByInput = new LinkedHashMap<>();
        Map<String, Finding> findings = new LinkedHashMap<>();
        FuzzExecutor executor = new FuzzExecutor(options.inputTimeout());
        long executions = 0;
        long deadline = System.nanoTime() + options.budget().toNanos();
        try {
            List<String> pending = new ArrayList<>(target.seeds());
            while (executions < options.maxExecutions() && (System.nanoTime() < deadline || executions == 0)) {
                String input;
                if (!pending.isEmpty()) {
                    input = pending.remove(0);
                } else {
                    String parent = corpus.isEmpty() ? "" : corpus.get(random.nextInt(corpus.size()));
                    input = mutate(parent, corpus, random);
                }
                executions++;
                Outcome outcome = executor.run(target, input);
                if (outcome.finding() != null) {
                    String key = outcome.finding().kind() + ":" + outcome.finding().signature();
                    if (!findings.containsKey(key)) {
                        String minimized = minimize(target, executor, input, outcome.finding());
                        findings.put(key, new Finding(target.name(), outcome.finding().kind(),
                                outcome.finding().signature(), minimized));
                    }
                    continue;
                }
                boolean fresh = false;
                for (String feature : outcome.features()) {
                    fresh |= features.add(feature);
                }
                if (fresh && !featuresByInput.containsKey(input)) {
                    corpus.add(input);
                    featuresByInput.put(input, outcome.features());
                }
            }
        } finally {
            executor.close();
        }
        return new Report(target.name(), executions, features.size(), corpus.size(),
                minimizeCorpus(featuresByInput), new ArrayList<>(findings.values()));
    }

    /**
     * Reduziert einen Korpus auf eine merkmalserhaltende Teilmenge (wie {@code -merge=1} bei LibFuzzer: kürzeste
     * Eingaben zuerst, eine Eingabe bleibt nur, wenn sie ein noch nicht abgedecktes Merkmal beiträgt).
     *
     * @param featuresByInput Eingabe → Merkmale
     * @return minimierter Korpus
     */
    public static List<String> minimizeCorpus(Map<String, Set<String>> featuresByInput) {
        List<String> candidates = new ArrayList<>(featuresByInput.keySet());
        candidates.sort((a, b) -> a.length() != b.length() ? Integer.compare(a.length(), b.length()) : a.compareTo(b));
        Set<String> covered = new HashSet<>();
        List<String> result = new ArrayList<>();
        for (String candidate : candidates) {
            boolean contributes = false;
            for (String feature : featuresByInput.get(candidate)) {
                contributes |= covered.add(feature);
            }
            if (contributes) {
                result.add(candidate);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Kommandozeilen-Einstieg für CI ({@code ./gradlew fuzzDsl -PfuzzSeconds=600}): fuzzt alle Standardziele und
     * beendet sich mit Exit-Code 1, wenn es Funde gibt.
     *
     * @param args {@code [Gesamtsekunden] [Saat]}
     */
    public static void main(String[] args) {
        long totalSeconds = args.length > 0 ? Long.parseLong(args[0]) : 600;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 3223L;
        List<FuzzTarget> targets = defaultTargets();
        Duration perTarget = Duration.ofSeconds(Math.max(1, totalSeconds / targets.size()));
        int findingCount = 0;
        for (FuzzTarget target : targets) {
            Report report = fuzz(target, new Options(seed, perTarget, Long.MAX_VALUE, Duration.ofSeconds(5)));
            System.out.printf(Locale.ROOT, "%s: %d Ausführungen, %d Merkmale, Korpus %d -> %d, %d Funde%n",
                    report.target(), report.executions(), report.features(), report.corpusSize(),
                    report.minimizedCorpus().size(), report.findings().size());
            for (Finding finding : report.findings()) {
                System.out.println("  " + finding.kind() + " " + finding.signature() + " <- "
                        + finding.minimizedInput().replace("\n", "\\n"));
            }
            findingCount += report.findings().size();
        }
        if (findingCount > 0) {
            System.exit(1);
        }
    }

    private static Set<String> astNodeNames() {
        Set<String> names = new HashSet<>();
        for (Class<?> type : VJavaAst.class.getDeclaredClasses()) {
            names.add(type.getSimpleName());
        }
        names.add(VJavaAst.class.getSimpleName());
        return Set.copyOf(names);
    }

    // ---- Ziele ----

    private static FuzzTarget lexerTarget() {
        return new BaseTarget("VJavaLexer") {
            @Override
            public void execute(String input, FeatureSink sink) {
                List<VJavaLexer.Token> tokens = VJavaLexer.tokenize(input, "fuzz.vjava");
                VJavaLexer.TokenType previous = null;
                for (VJavaLexer.Token token : tokens) {
                    sink.hit("t:" + previous + ">" + token.type());
                    sink.hit("len:" + token.type() + ":" + Integer.numberOfTrailingZeros(
                            Integer.highestOneBit(Math.max(1, token.text() == null ? 0 : token.text().length()))));
                    previous = token.type();
                }
            }
        };
    }

    private static FuzzTarget parserTarget() {
        return new BaseTarget("VJavaParser") {
            @Override
            public void execute(String input, FeatureSink sink) {
                Object ast = VJavaParser.parse(Path.of("fuzz.vjava"), input);
                Matcher matcher = RECORD_NAME.matcher(String.valueOf(ast));
                String previous = "^";
                int nodes = 0;
                while (matcher.find() && nodes < 4096) {
                    String node = matcher.group(1);
                    if (!AST_NODES.contains(node)) {
                        continue;
                    }
                    sink.hit("n:" + node);
                    sink.hit("e:" + previous + ">" + node);
                    previous = node;
                    nodes++;
                }
            }
        };
    }

    private static FuzzTarget conditionTarget() {
        return new BaseTarget("ConditionEvaluator") {
            @Override
            public void execute(String input, FeatureSink sink) {
                Object result = ConditionEvaluator.evaluate(input, null, null);
                sink.hit("r:" + (result == null ? "null" : result.getClass().getName()));
                sink.hit("b:" + ConditionEvaluator.isTruthy(result));
            }

            @Override
            public boolean expected(Throwable failure) {
                return failure instanceof ArithmeticException
                        || failure instanceof IllegalArgumentException
                        || failure instanceof IllegalStateException
                        || failure instanceof SecurityException
                        || failure instanceof KagayakiException;
            }

            @Override
            public List<String> seeds() {
                return List.of("1 + 2 * 3", "true && !false", "\"a\" + 'b' == \"ab\"", "Math.max(3, 4) >= 4",
                        "(1 < 2) ? 10 : 20", "10 % 3 != 1", "\"abc\".length() > 2", "-(-5) / 2.0", "1 || x");
            }
        };
    }

    private abstract static class BaseTarget implements FuzzTarget {

        private final String name;

        BaseTarget(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean expected(Throwable failure) {
            return failure instanceof KagayakiException || failure instanceof IllegalArgumentException;
        }

        @Override
        public List<String> seeds() {
            return List.of(
                    "label start:\n    \"Hallo Welt\"\n    jump ende\nlabel ende:\n    return\n",
                    "define e = Character(\"Eileen\", color=\"#c8ffc8\")\ndefault punkte = 0\n"
                            + "label start:\n    e \"Hi\"\n    $ punkte = punkte + 1\n",
                    "label start:\n    menu:\n        \"Ja\":\n            jump a\n        \"Nein\":\n"
                            + "            jump b\n",
                    "label start:\n    if punkte > 2:\n        \"viel\"\n    elif punkte == 1:\n        \"eins\"\n"
                            + "    else:\n        \"wenig\"\n",
                    "image bg wald = \"bg/wald.png\"\nlabel start:\n    scene bg wald with fade\n    pause 1.0\n",
                    "@->{\nint x = 1;\n}<<\nlabel start:\n    \"x\"\n");
        }
    }

    // ---- Ausführung mit Zeitlimit ----

    private record Outcome(Set<String> features, Finding finding) {
    }

    private static final class FuzzExecutor implements AutoCloseable {

        private final Duration timeout;
        private ExecutorService service;

        FuzzExecutor(Duration timeout) {
            this.timeout = timeout;
            this.service = newService();
        }

        private static ExecutorService newService() {
            return Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "dsl-fuzzer");
                thread.setDaemon(true);
                return thread;
            });
        }

        Outcome run(FuzzTarget target, String input) {
            Set<String> features = new HashSet<>();
            Future<Throwable> future = service.submit(() -> {
                try {
                    target.execute(input, features::add);
                    return null;
                } catch (Throwable t) {
                    return t;
                }
            });
            Throwable failure;
            try {
                failure = future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                future.cancel(true);
                service.shutdownNow();
                service = newService();
                return new Outcome(Set.of(), new Finding(target.name(), FindingKind.TIMEOUT,
                        "Timeout > " + timeout.toMillis() + " ms", input));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Fuzzer unterbrochen", e);
            } catch (ExecutionException e) {
                failure = e.getCause();
            }
            if (failure == null) {
                return new Outcome(features, null);
            }
            if (failure instanceof OutOfMemoryError) {
                return new Outcome(Set.of(), new Finding(target.name(), FindingKind.OOM, signature(failure), input));
            }
            if (failure instanceof Error || !target.expected(failure)) {
                return new Outcome(Set.of(), new Finding(target.name(), FindingKind.CRASH, signature(failure), input));
            }
            features.add("x:" + failure.getClass().getSimpleName() + "@" + throwSite(failure));
            return new Outcome(features, null);
        }

        @Override
        public void close() {
            service.shutdownNow();
        }
    }

    private static String signature(Throwable failure) {
        StackTraceElement[] trace = failure.getStackTrace();
        String frame = trace.length == 0 ? "?" : trace[0].getClassName() + "." + trace[0].getMethodName();
        return failure.getClass().getName() + " @ " + frame;
    }

    /** Erste Stelle im Engine-Code, an der die Ausnahme entstand (Klasse:Zeile) — ein echtes Zweig-Merkmal. */
    private static String throwSite(Throwable failure) {
        for (StackTraceElement frame : failure.getStackTrace()) {
            if (frame.getClassName().startsWith("de.swfdtf.")) {
                return frame.getClassName() + ":" + frame.getLineNumber();
            }
        }
        return "?";
    }

    private static String minimize(FuzzTarget target, FuzzExecutor executor, String input, Finding original) {
        if (original.kind() == FindingKind.TIMEOUT) {
            return input;
        }
        String current = input;
        int chunk = Math.max(1, current.length() / 2);
        int attempts = 0;
        while (chunk >= 1 && attempts < 2000) {
            boolean reduced = false;
            for (int start = 0; start + chunk <= current.length() && attempts < 2000; start += chunk) {
                String candidate = current.substring(0, start) + current.substring(start + chunk);
                attempts++;
                Outcome outcome = executor.run(target, candidate);
                if (outcome.finding() != null && outcome.finding().signature().equals(original.signature())) {
                    current = candidate;
                    reduced = true;
                    break;
                }
            }
            if (!reduced) {
                chunk /= 2;
            }
        }
        return current;
    }

    // ---- Mutatoren ----

    static String mutate(String parent, List<String> corpus, Random random) {
        StringBuilder sb = new StringBuilder(parent);
        int rounds = 1 + random.nextInt(4);
        for (int r = 0; r < rounds; r++) {
            int pos = sb.isEmpty() ? 0 : random.nextInt(sb.length() + 1);
            switch (random.nextInt(8)) {
                case 0 -> {
                    if (!sb.isEmpty() && pos < sb.length()) {
                        sb.setCharAt(pos, (char) (sb.charAt(pos) ^ (1 << random.nextInt(7))));
                    }
                }
                case 1 -> sb.insert(pos, (char) (random.nextBoolean() ? 32 + random.nextInt(95)
                        : random.nextInt(0x3000)));
                case 2 -> {
                    if (!sb.isEmpty() && pos < sb.length()) {
                        sb.delete(pos, Math.min(sb.length(), pos + 1 + random.nextInt(8)));
                    }
                }
                case 3, 4 -> sb.insert(pos, DICTIONARY.get(random.nextInt(DICTIONARY.size())));
                case 5 -> {
                    if (!sb.isEmpty()) {
                        int from = random.nextInt(sb.length());
                        int to = Math.min(sb.length(), from + 1 + random.nextInt(32));
                        sb.insert(pos, sb.substring(from, to));
                    }
                }
                case 6 -> {
                    if (!corpus.isEmpty()) {
                        String other = corpus.get(random.nextInt(corpus.size()));
                        int cut = other.isEmpty() ? 0 : random.nextInt(other.length() + 1);
                        sb.setLength(Math.min(pos, sb.length()));
                        sb.append(other, cut, other.length());
                    }
                }
                default -> {
                    String[] lines = sb.toString().split("\n", -1);
                    if (lines.length > 1) {
                        int a = random.nextInt(lines.length);
                        int b = random.nextInt(lines.length);
                        String tmp = lines[a];
                        lines[a] = lines[b];
                        lines[b] = tmp;
                        sb.setLength(0);
                        sb.append(String.join("\n", lines));
                    }
                }
            }
        }
        if (sb.length() > MAX_INPUT_LENGTH) {
            sb.setLength(MAX_INPUT_LENGTH);
        }
        // Einzelne Surrogate bleiben bewusst erhalten: der Lexer muss auch ungültiges UTF-16 verkraften.
        return sb.toString();
    }
}
