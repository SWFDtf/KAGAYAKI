package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5223}: verlustfreier, fehlertoleranter CST — {@code print(parse(src)) == src} für den
 * gesamten Testkorpus inklusive 500 absichtlich kaputter Dateien.
 */
class VJavaCstParserTest {

    /** Kernsprach-Programme aus den Tests der Welle 6 (Module, ADTs, Bytecode). */
    static final List<String> CORE_PROGRAMS = List.of("""
            module bench
            def fib(n: Int) -> Int:
                if n < 2:
                    return n
                return fib(n - 1) + fib(n - 2)
            def series(n: Int) -> Float:
                var acc = 0.0
                var i = 0
                while i < n:
                    let x = toFloat(i)
                    acc = acc + sqrt(x) * 0.5 - x / (x + 1.0)
                    i = i + 1
                return acc
            def collatz(start: Int) -> Int:
                var n = start
                var steps = 0
                while n != 1 && steps < 10000:
                    n = if n % 2 == 0 then n / 2 else 3 * n + 1
                    steps = steps + 1
                return steps
            def classify(x: Float, strict: Bool) -> Int:
                if x < 0.0 || (strict && x == 0.0):
                    return -1
                elif !(x > 100.0):
                    return toInt(x)
                else:
                    return 100
            def describe(n: Int) -> String = "n=" + str(n)
            """, """
            module game.math
            pub record Vec(x: Float, y: Float)
            pub def clamp(v: Float, lo: Float, hi: Float) -> Float:
                if v < lo:
                    return lo
                elif v > hi:
                    return hi
                return v
            def secret() = 42
            def helper(v: Vec) = Vec(clamp(v.x, 0.0, 1.0), clamp(v.y, 0.0, 1.0))
            export helper
            """, """
            define e = Character("Erzähler")

            record Point(x: Int, y: Int)
            struct Counter(value: Int)
            sealed enum Shape:
                Circle(center: Point, radius: Float)
                Segment(from: Point, to: Point)
            enum Option[T]:
                Some(value: T)
                None

            def make(r: Float) = Some(Circle(Point(1, 2), r))
            def area(s: Shape) -> Float = match s:
                Circle(_, r) => 3.0 * r * r
                Segment(Point(x1, _), Point(x2, _)) => toFloat(x2 - x1)
            def compose(f, g) = (x) => f(g(x))
            def bump(c: Counter, by: Int) -> Int:
                c.value = c.value + by
                return c.value
            async def walk(steps: Int):
                await frame()

            label start:
                e "Algebraische Datentypen laufen neben VN-Labels."
            """);

    static Path repoRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isDirectory(current.resolve("src/main/java/de/swfdtf"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Repository-Wurzel nicht gefunden");
    }

    /** Alle {@code .vjava}-Dateien des Repositorys (Demo, Test-Ressourcen) plus Kernsprach-Programme. */
    static List<String> corpus() throws IOException {
        Path root = repoRoot();
        List<String> out = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> files = walk.filter(p -> p.toString().endsWith(".vjava"))
                    .filter(p -> !root.relativize(p).toString().replace('\\', '/').matches("(.*/)?(build|\\.gradle|"
                            + "plugin|node_modules|netscript|\\.claude)/.*")) // netscript: eigene Netz-Befehle (#5049)
                    .sorted().toList();
            for (Path p : files) {
                out.add(Files.readString(p, StandardCharsets.UTF_8));
            }
        }
        out.addAll(CORE_PROGRAMS);
        return out;
    }

    private static final String[] JUNK = {
        "\"", "'", "(", ")", "[", "]", ":", "@->{", "}<<", "\t", "    ", "\n", "\r\n", "\r", "#", "//", "=>", "->",
        "else:", "elif", "if", "label", "def", "€", "\u0000", "𝔘", "\\", "$", "=", "!", "..", "::", "{", "}"
    };

    /** Erzeugt deterministisch eine absichtlich kaputte Variante. */
    static String breakSource(String src, Random rnd) {
        StringBuilder sb = new StringBuilder(src);
        int edits = 1 + rnd.nextInt(6);
        for (int e = 0; e < edits; e++) {
            int len = sb.length();
            int at = len == 0 ? 0 : rnd.nextInt(len + 1);
            switch (rnd.nextInt(6)) {
                case 0 -> sb.insert(at, JUNK[rnd.nextInt(JUNK.length)]);
                case 1 -> {
                    int end = Math.min(len, at + 1 + rnd.nextInt(40));
                    sb.delete(Math.min(at, len), end);
                }
                case 2 -> sb.setLength(Math.min(len, at));
                case 3 -> sb.insert(at, sb.substring(Math.max(0, at - 30), at));
                case 4 -> sb.insert(at, "\n" + " ".repeat(rnd.nextInt(9)));
                default -> {
                    if (at < len) {
                        sb.setCharAt(at, JUNK[rnd.nextInt(JUNK.length)].isEmpty() ? 'x'
                                : JUNK[rnd.nextInt(JUNK.length)].charAt(0));
                    }
                }
            }
        }
        return sb.toString();
    }

    private static void assertLossless(String src) {
        VJavaSyntaxTree tree = VJavaCstParser.parse(src);
        assertEquals(src, tree.print());
        assertEquals(src.length(), tree.green().width());
        StringBuilder fromTokens = new StringBuilder();
        for (SyntaxToken t : tree.root().tokens()) {
            fromTokens.append(t.text());
        }
        assertEquals(src, fromTokens.toString());
    }

    @Test
    void roundTripHoldsForWholeCorpusIncludingFiveHundredBrokenFiles() throws IOException {
        List<String> corpus = corpus();
        assertTrue(corpus.size() >= 30, "Korpus zu klein: " + corpus.size());
        for (String src : corpus) {
            assertLossless(src);
        }
        Random rnd = new Random(5223);
        int broken = 0;
        int withErrors = 0;
        for (int i = 0; i < 500; i++) {
            String original = corpus.get(i % corpus.size());
            String mutated = breakSource(original, rnd);
            if (mutated.equals(original)) {
                mutated = mutated + "\n    )(\"";
            }
            VJavaSyntaxTree tree = VJavaCstParser.parse(mutated);
            assertEquals(mutated, tree.print(), "Round-Trip verletzt für kaputte Datei #" + i);
            assertEquals(mutated.length(), tree.green().width());
            broken++;
            if (!tree.errors().isEmpty()) {
                withErrors++;
            }
        }
        assertEquals(500, broken);
        assertTrue(withErrors >= 350, "Zu wenige Fehlerknoten in kaputten Dateien: " + withErrors);
    }

    @Test
    void validCorpusParsesWithoutErrorNodesExceptIntentionallyMalformedFiles() throws IOException {
        int errorFiles = 0;
        for (String src : corpus()) {
            if (!VJavaCstParser.parse(src).errors().isEmpty()) {
                errorFiles++;
            }
        }
        assertTrue(errorFiles <= 1, "Gültige Korpusdateien mit Fehlerknoten: " + errorFiles);
    }

    @Test
    void halfFinishedCodeRemainsAnalyzableWithErrorNodes() {
        String src = """
                # Kopfkommentar
                label start:
                    e "Hallo
                    show bg (
                    if score >:
                        jump
                def broken(x: Int -> Int:
                    return x +
                label ende:  // Trailing-Kommentar
                    "Fertig"
                """;
        VJavaSyntaxTree tree = VJavaCstParser.parse(src);
        assertEquals(src, tree.print());
        List<VJavaSyntaxTree.SyntaxError> errors = tree.errors();
        assertTrue(errors.size() >= 4, errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.message().contains("\"Hallo")), errors.toString());

        List<VJavaCstNodes.Item> items = tree.sourceFile().items();
        List<String> labels = new ArrayList<>();
        for (VJavaCstNodes.Item item : items) {
            if (item instanceof VJavaCstNodes.LabelDecl label) {
                labels.add(label.name().text());
            }
        }
        assertEquals(List.of("start", "ende"), labels);
        VJavaCstNodes.LabelDecl start = (VJavaCstNodes.LabelDecl) items.get(0);
        assertNotNull(start.block());
        assertEquals(3, start.block().items().size(), "say, show und if bleiben eigene Anweisungen");
        VJavaCstNodes.FnDecl fn = (VJavaCstNodes.FnDecl) items.get(1);
        assertEquals("broken", fn.name().text());
        assertNotNull(fn.paramList());
        assertNotNull(fn.block());
        VJavaCstNodes.LabelDecl ende = (VJavaCstNodes.LabelDecl) items.get(2);
        assertTrue(ende.syntax().text().contains("// Trailing-Kommentar"));
    }

    @Test
    void triviaAndTypedFacadesExposeStructure() {
        String src = "module demo  # Modul\n\npub def add(a: Int, b: Int) -> Int = a + b * 2\n"
                + "let r = if add(1, 2) > 3 then \"gross\" else \"klein\"\n"
                + ":: Kode für VN: Hilfsblock @->{\n    int x = \"}<<\".length(); // }<<\n}<<\n";
        VJavaSyntaxTree tree = VJavaCstParser.parse(src);
        assertEquals(src, tree.print());
        assertEquals(List.of(), tree.errors());
        List<VJavaCstNodes.Item> items = tree.sourceFile().items();
        assertEquals(4, items.size());
        VJavaCstNodes.ModuleDecl module = (VJavaCstNodes.ModuleDecl) items.get(0);
        assertEquals("demo", module.path().text());
        assertTrue(module.syntax().tokens().stream().anyMatch(t -> t.kind() == VJavaSyntaxKind.COMMENT));

        VJavaCstNodes.FnDecl add = (VJavaCstNodes.FnDecl) items.get(1);
        assertNotNull(add.pubKw());
        assertEquals(2, add.paramList().params().size());
        assertEquals("Int", add.retType().typeRef().text().strip());
        VJavaCstNodes.BinExpr sum = (VJavaCstNodes.BinExpr) add.expr();
        assertEquals("+", sum.op().text());
        assertEquals("a", sum.lhs().text().strip());
        assertTrue(sum.rhs() instanceof VJavaCstNodes.BinExpr mul && mul.op().text().equals("*"));

        VJavaCstNodes.LetStmt let = (VJavaCstNodes.LetStmt) items.get(2);
        assertTrue(let.expr() instanceof VJavaCstNodes.IfExpr);
        VJavaCstNodes.JavaBlockStmt java = (VJavaCstNodes.JavaBlockStmt) items.get(3);
        assertNotNull(java.javaDescription());
        assertTrue(java.javaBlock().text().endsWith("}<<"));
        assertFalse(java.javaBlock().text().contains("\n}<<\n"));

        SyntaxToken plus = tree.root().tokenAt(src.indexOf('+'));
        assertEquals(VJavaSyntaxKind.PLUS, plus.kind());
        assertEquals(VJavaSyntaxKind.BIN_EXPR, plus.parent().kind());
        assertEquals(VJavaSyntaxKind.SOURCE_FILE, plus.parent().ancestors().get(
                plus.parent().ancestors().size() - 1).kind());
    }

    private static void assertRoundTripWithoutErrors(String src) {
        VJavaSyntaxTree tree = VJavaCstParser.parse(src);
        assertTrue(tree.errors().isEmpty(), () -> tree.errors().toString());
        assertEquals(src, VJavaCstParser.print(tree.root().green()));
    }

    /** Compound-Zuweisungen {@code +=}/{@code -=} werden als ASSIGN_STMT ohne Fehlerknoten geparst. */
    @Test
    void compoundAssignmentParses() {
        assertRoundTripWithoutErrors("label a:\n    $ x += 1\n    $ y -= 2\n    $ z *= 3\n");
    }

    /** {@code repeat n:} samt Block sowie {@code local $x = n} sind fehlerfrei. */
    @Test
    void repeatAndLocalParse() {
        assertRoundTripWithoutErrors("label a:\n    local $x = 2\n    repeat 3:\n        $ x += 1\n");
    }

    /** {@code menu "Titel":} mit {@code disabled}-Qualifizierer ist fehlerfrei. */
    @Test
    void menuTitleAndDisabledParse() {
        assertRoundTripWithoutErrors("label a:\n    menu \"Titel\":\n        \"A\" if n > 1 disabled:\n"
                + "            pass\n        \"B\" disabled:\n            pass\n");
    }

    /** Hex-Farbliterale als Argument, aber {@code #}-Kommentare bleiben Kommentare. */
    @Test
    void hexColorArgumentParses() {
        assertRoundTripWithoutErrors("label a:\n    scene bg with multiple(fade(0.35, #0d0e15), dissolve(0.55))\n"
                + "    hide x with fade(0.7, #12091c)\n    # kommentar abc\n");
    }

    /** {@code on_event "name" call label} und {@code spawn_cutscene label} sind fehlerfrei. */
    @Test
    void onEventAndSpawnCutsceneParse() {
        assertRoundTripWithoutErrors("label a:\n    on_event \"evt\" call handler\n    spawn_cutscene szene\n");
    }
}
