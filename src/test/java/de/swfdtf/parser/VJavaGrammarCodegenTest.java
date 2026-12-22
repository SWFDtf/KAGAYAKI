package de.swfdtf.parser;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5226}: {@code vjava.ungram} ist die einzige Quelle der Wahrheit — ein Codegen-Lauf
 * erzeugt alle Artefakte, und der Build schlägt fehl, sobald generierter Code nicht mit dem Repository übereinstimmt.
 */
class VJavaGrammarCodegenTest {

    private static String grammar() throws IOException {
        return Files.readString(VJavaCstParserTest.repoRoot().resolve(VJavaGrammarCodegen.GRAMMAR_PATH),
                StandardCharsets.UTF_8);
    }

    @Test
    void generatedArtifactsInRepositoryMatchFreshCodegenRun() throws IOException {
        List<String> mismatches = VJavaGrammarCodegen.verify(VJavaCstParserTest.repoRoot());
        assertEquals(List.of(), mismatches,
                "Generierte Artefakte veraltet — ./gradlew generateVJavaGrammar ausführen und Ergebnis committen");
    }

    @Test
    void codegenRunProducesAllFourArtifactsFromTheGrammar() throws IOException {
        Map<String, String> out = VJavaGrammarCodegen.generate(grammar());
        assertEquals(List.of(VJavaGrammarCodegen.SYNTAX_KIND_PATH, VJavaGrammarCodegen.CST_NODES_PATH,
                VJavaGrammarCodegen.TEXTMATE_PATH, VJavaGrammarCodegen.TREE_SITTER_PATH),
                new ArrayList<>(out.keySet()));
        assertEquals(out, VJavaGrammarCodegen.generate(grammar()), "Codegen muss deterministisch sein");

        VJavaGrammarCodegen.Grammar g = VJavaGrammarCodegen.parseGrammar(grammar());
        String kinds = out.get(VJavaGrammarCodegen.SYNTAX_KIND_PATH);
        String nodes = out.get(VJavaGrammarCodegen.CST_NODES_PATH);
        String treeSitter = out.get(VJavaGrammarCodegen.TREE_SITTER_PATH);
        for (String kind : g.nodeKinds()) {
            assertTrue(kinds.contains("    " + kind + "(Category.NODE"), kind);
            assertTrue(treeSitter.contains(kind.toLowerCase(Locale.ROOT) + ": $ =>") || kind.equals("ERROR"), kind);
        }
        for (String category : g.categories().keySet()) {
            assertTrue(nodes.contains("public sealed interface " + category + " extends AstNode"), category);
            assertTrue(treeSitter.contains("_" + category.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT)
                    + ": $ => choice("), category);
        }
        assertTrue(nodes.contains("public static final class LabelDecl implements Item"));
        assertTrue(treeSitter.contains("field('lhs', $._expr)"));
        assertTrue(treeSitter.contains("block: $ => seq($._indent, repeat($._item), $._dedent)"));

        JsonObject tm = JsonParser.parseString(out.get(VJavaGrammarCodegen.TEXTMATE_PATH)).getAsJsonObject();
        assertEquals("source.vjava", tm.get("scopeName").getAsString());
        String keywordRegex = tm.getAsJsonObject("repository").getAsJsonObject("keyword").get("match").getAsString();
        for (String kw : g.keywords()) {
            if (!kw.equals("true") && !kw.equals("false")) {
                assertTrue(keywordRegex.contains("|" + kw + "|") || keywordRegex.contains("(" + kw + "|")
                        || keywordRegex.contains("|" + kw + ")"), kw);
            }
        }
    }

    @Test
    void runtimeKindsAreExactlyTheGeneratedOnes() throws IOException {
        VJavaGrammarCodegen.Grammar g = VJavaGrammarCodegen.parseGrammar(grammar());
        List<String> runtimeNodes = new ArrayList<>();
        List<String> runtimeTokens = new ArrayList<>();
        for (VJavaSyntaxKind k : VJavaSyntaxKind.values()) {
            (k.isToken() ? runtimeTokens : runtimeNodes).add(k.name());
        }
        assertEquals(g.nodeKinds(), runtimeNodes);
        assertEquals(g.tokenKinds(), runtimeTokens);
        for (String kw : g.keywords()) {
            assertEquals(kw, VJavaSyntaxKind.keyword(kw).text());
        }
    }

    @Test
    void verifyFailsWhenGrammarOrGeneratedCodeDrifts(@TempDir Path tmp) throws IOException {
        Path repo = VJavaCstParserTest.repoRoot();
        for (String rel : List.of(VJavaGrammarCodegen.GRAMMAR_PATH, VJavaGrammarCodegen.SYNTAX_KIND_PATH,
                VJavaGrammarCodegen.CST_NODES_PATH, VJavaGrammarCodegen.TEXTMATE_PATH,
                VJavaGrammarCodegen.TREE_SITTER_PATH)) {
            Path target = tmp.resolve(rel);
            Files.createDirectories(target.getParent());
            Files.copy(repo.resolve(rel), target);
        }
        assertEquals(List.of(), VJavaGrammarCodegen.verify(tmp));

        Path grammarFile = tmp.resolve(VJavaGrammarCodegen.GRAMMAR_PATH);
        Files.writeString(grammarFile, Files.readString(grammarFile) + "\nPassStmt =\n  'pass'\n");
        List<String> drift = VJavaGrammarCodegen.verify(tmp);
        assertTrue(drift.contains(VJavaGrammarCodegen.SYNTAX_KIND_PATH + " (veraltet)"), drift.toString());
        assertTrue(drift.contains(VJavaGrammarCodegen.TREE_SITTER_PATH + " (veraltet)"), drift.toString());

        assertFalse(VJavaGrammarCodegen.write(tmp).isEmpty());
        assertEquals(List.of(), VJavaGrammarCodegen.verify(tmp));
        assertTrue(Files.readString(tmp.resolve(VJavaGrammarCodegen.SYNTAX_KIND_PATH)).contains("PASS_KW"));

        Files.writeString(tmp.resolve(VJavaGrammarCodegen.CST_NODES_PATH), "// von Hand geändert\n");
        assertEquals(List.of(VJavaGrammarCodegen.CST_NODES_PATH + " (veraltet)"), VJavaGrammarCodegen.verify(tmp));
    }

    @Test
    void invalidGrammarIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> VJavaGrammarCodegen.parseGrammar("SourceFile = Item*\nBlock = Item*\n"));
        assertThrows(IllegalArgumentException.class,
                () -> VJavaGrammarCodegen.parseGrammar("SourceFile = 'x' '§'\nBlock = SourceFile\n"));
    }
}
