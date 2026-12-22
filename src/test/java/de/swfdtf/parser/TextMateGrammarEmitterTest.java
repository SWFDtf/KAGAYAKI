package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5298}: Der {@link TextMateGrammarEmitter} erzeugt {@code vjava.tmLanguage.json} inklusive
 * Einbettung von Java und GLSL; Snapshot-Tests der Tokenisierung stimmen für 100 Beispieldateien
 * ({@code src/test/resources/de/swfdtf/parser/textmate/samples/*.vjava.sample}; bewusst nicht {@code .vjava}, damit
 * sie nicht zum Parser-Korpus von {@code VJavaCstParserTest} gehören). Snapshots neu schreiben mit
 * {@code -Dkagayaki.updateSnapshots=true}.
 */
class TextMateGrammarEmitterTest {

    private static final Path SAMPLES = Path.of("src/test/resources/de/swfdtf/parser/textmate/samples");
    private static final Path SNAPSHOTS = Path.of("src/test/resources/de/swfdtf/parser/textmate/snapshots");
    private static final Path UNGRAM = Path.of("src/main/resources/de/swfdtf/parser/vjava.ungram");

    private static String emitted() throws IOException {
        return TextMateGrammarEmitter.emit(Files.readString(UNGRAM, StandardCharsets.UTF_8));
    }

    private static List<Path> samples() throws IOException {
        try (Stream<Path> s = Files.list(SAMPLES)) {
            return s.filter(p -> p.toString().endsWith(".vjava.sample")).sorted().toList();
        }
    }

    @Test
    void emittedGrammarEqualsRepositoryArtifactAndEmbedsJavaAndGlsl() throws IOException {
        String json = emitted();
        assertEquals(Files.readString(Path.of(VJavaGrammarCodegen.TEXTMATE_PATH), StandardCharsets.UTF_8), json);
        assertTrue(json.contains("\"include\": \"source.java\""));
        assertTrue(json.contains("\"include\": \"source.glsl\""));
        assertTrue(json.contains("meta.interpolation.vjava"));
        assertTrue(json.contains("meta.tag.markup.vjava"));
    }

    @Test
    void hundredSampleFilesMatchTheirTokenizationSnapshots() throws IOException {
        TextMateTestTokenizer tokenizer = new TextMateTestTokenizer(emitted());
        List<Path> samples = samples();
        assertEquals(100, samples.size(), "Es werden genau 100 Beispieldateien erwartet");
        boolean update = Boolean.getBoolean("kagayaki.updateSnapshots");
        Files.createDirectories(SNAPSHOTS);
        List<String> mismatches = new ArrayList<>();
        for (Path sample : samples) {
            String actual = TextMateTestTokenizer.render(
                    tokenizer.tokenize(Files.readString(sample, StandardCharsets.UTF_8)));
            Path snap = SNAPSHOTS.resolve(sample.getFileName().toString().replace(".vjava.sample", ".vjava.tokens"));
            if (update || !Files.exists(snap)) {
                Files.writeString(snap, actual, StandardCharsets.UTF_8);
            }
            if (!actual.equals(Files.readString(snap, StandardCharsets.UTF_8))) {
                mismatches.add(sample.getFileName().toString());
            }
        }
        assertTrue(mismatches.isEmpty(), "Snapshot-Abweichungen: " + mismatches);
    }

    @Test
    void nestedInterpolationMarkupJavaAndGlslGetEmbeddedScopes() throws IOException {
        TextMateTestTokenizer tokenizer = new TextMateTestTokenizer(emitted());
        String src = "e \"Hi [fmt(\"x [y]\")] {color=#f00}rot{/color} [[a]]\"\n"
                + ":: Kode @->{\nString v = /*glsl*/ \"\"\"\n#version 330 core\n\"\"\";\n"
                + "String f = \"#version 330 core\";\n}<<\nlabel x:\n";
        List<TextMateTestTokenizer.Token> tokens = tokenizer.tokenize(src);
        assertScope(tokens, "y", "meta.interpolation.vjava", 2);
        assertScope(tokens, "fmt", "meta.interpolation.vjava", 1);
        assertScope(tokens, "color", "entity.name.tag.vjava", 1);
        assertScope(tokens, "#f00", "string.unquoted.argument.vjava", 1);
        assertScope(tokens, "[[", "constant.character.escape.vjava", 1);
        assertScope(tokens, "#version 330 core", "source.glsl", 1);
        assertScope(tokens, "String v = ", "meta.embedded.block.java.vjava", 1);
        assertScope(tokens, "label", "keyword.control.vjava", 1);
        assertTrue(tokens.stream().filter(t -> t.text().equals("label"))
                .noneMatch(t -> t.scopes().contains("meta.embedded.block.java.vjava")));
    }

    private static void assertScope(List<TextMateTestTokenizer.Token> tokens, String text, String scope, int times) {
        List<TextMateTestTokenizer.Token> hits = tokens.stream().filter(t -> t.text().contains(text)).toList();
        assertTrue(!hits.isEmpty(), "Token nicht gefunden: " + text);
        TextMateTestTokenizer.Token first = hits.get(0);
        long count = first.scopes().stream().filter(scope::equals).count();
        assertTrue(count >= 1, text + " ohne Szene " + scope + ": " + first.scopes());
        if (times == 2) {
            // y steht in zwei verschachtelten Interpolationen.
            assertEquals(2, first.scopes().stream().filter(scope::equals).count(), first.scopes().toString());
        }
    }

    @Test
    void tokenizationAgreesWithTheCstTokenizerOnSamplesAndCorpus() throws IOException {
        TextMateTestTokenizer tokenizer = new TextMateTestTokenizer(emitted());
        List<String> sources = new ArrayList<>();
        for (Path p : samples()) {
            sources.add(Files.readString(p, StandardCharsets.UTF_8));
        }
        sources.addAll(VJavaCstParserTest.corpus());
        List<String> problems = new ArrayList<>();
        for (int fileIndex = 0; fileIndex < sources.size(); fileIndex++) {
            String src = sources.get(fileIndex);
            if (hasStringInsideInterpolation(src)) {
                continue; // der CST-Lexer kennt keine Strings in Interpolationen (genau dafür gibt es ModalLexer)
            }
            List<List<String>> scopesAt = scopesPerOffset(src, tokenizer.tokenize(src));
            int offset = 0;
            for (GreenToken t : VJavaCstParser.tokenize(src)) {
                int end = offset + t.width();
                VJavaSyntaxKind kind = t.kind();
                String expected = null;
                String forbidden = null;
                if (kind == VJavaSyntaxKind.COMMENT) {
                    expected = "comment.line.vjava";
                } else if (kind == VJavaSyntaxKind.STRING) {
                    expected = "string.quoted";
                } else if (kind == VJavaSyntaxKind.JAVA_BLOCK) {
                    expected = "meta.embedded.block.java.vjava";
                } else if (kind == VJavaSyntaxKind.INT_NUMBER || kind == VJavaSyntaxKind.FLOAT_NUMBER) {
                    expected = "constant.numeric";
                } else if (kind.isKeyword()) {
                    expected = "keyword.control.vjava|constant.language.vjava";
                } else if (kind == VJavaSyntaxKind.ERROR_TOKEN) {
                    expected = null; // absichtlich kaputte Korpusdateien: kein Vergleich
                } else if (kind == VJavaSyntaxKind.IDENT || kind.isTrivia() || kind.isToken()) {
                    forbidden = "comment.|string.|meta.embedded";
                }
                for (int i = offset; i < end; i++) {
                    if (src.charAt(i) == '\n' || src.charAt(i) == '\r') {
                        continue;
                    }
                    String all = String.join(" ", scopesAt.get(i));
                    boolean ok = expected == null || java.util.Arrays.stream(expected.split("\\|"))
                            .anyMatch(e -> all.contains(e));
                    if (forbidden != null && kind != VJavaSyntaxKind.WHITESPACE) {
                        ok = java.util.Arrays.stream(forbidden.split("\\|")).noneMatch(all::contains);
                    }
                    if (kind == VJavaSyntaxKind.JAVA_BLOCK && i != offset) {
                        ok = true; // innerhalb des Blocks entscheidet source.java, hier leer
                    }
                    if (!ok && problems.size() < 20) {
                        problems.add("Quelle #" + fileIndex + " Offset " + i + " " + kind + " '" + t.text()
                                + "' Szenen: " + all);
                    }
                    if (!ok) {
                        break;
                    }
                }
                offset = end;
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private static boolean hasStringInsideInterpolation(String src) {
        return ModalLexer.lex(src).tokens().stream()
                .anyMatch(t -> t.kind() == ModalLexer.Kind.STRING_OPEN && t.mode() == ModalLexer.Mode.INTERPOLATION);
    }

    private static List<List<String>> scopesPerOffset(String src, List<TextMateTestTokenizer.Token> tokens) {
        List<Integer> lineStarts = new ArrayList<>();
        lineStarts.add(0);
        for (int i = 0; i < src.length(); i++) {
            if (src.charAt(i) == '\n') {
                lineStarts.add(i + 1);
            }
        }
        List<List<String>> out = new ArrayList<>();
        for (int i = 0; i < src.length(); i++) {
            out.add(List.of());
        }
        for (TextMateTestTokenizer.Token t : tokens) {
            int base = lineStarts.get(t.line() - 1);
            for (int i = t.start(); i < t.end(); i++) {
                out.set(base + i, t.scopes());
            }
        }
        return out;
    }
}
