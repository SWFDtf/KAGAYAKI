package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3240: {@code verifyDocSnippets} schlägt bei veralteten Signaturen fehl, akzeptiert aktuelle Beispiele
 * und respektiert die Fragment-Markierung.
 */
class DocSnippetVerifierTest {

    @Test
    void staleSignatureInJavaSnippetFailsTheGate(@TempDir Path docs) throws IOException {
        write(docs, "api.md", """
                # API

                ```java
                import de.swfdtf.core.EngineMode;

                static final EngineMode MODE = EngineMode.GIBT_ES_NICHT;
                ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(1, result.checked());
        assertEquals(1, result.failures().size());
        assertTrue(result.failures().get(0).message().contains("GIBT_ES_NICHT"), result.failures().get(0).message());
    }

    @Test
    void currentJavaSnippetPasses(@TempDir Path docs) throws IOException {
        write(docs, "ok.md", """
                ```java
                import de.swfdtf.core.EngineMode;

                static final EngineMode MODE = EngineMode.STANDALONE_GAME;
                ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(1, result.checked());
        assertTrue(result.failures().isEmpty(), () -> result.failures().toString());
    }

    @Test
    void brokenVjavaSnippetFailsTheGate(@TempDir Path docs) throws IOException {
        write(docs, "script.md", """
                ```vjava
                    kaputt ohne Kontext
                ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(1, result.failures().size());
        assertTrue(result.failures().get(0).message().contains("vJava-Lint-Fehler"));
    }

    @Test
    void markedFragmentIsSkippedAndCounted(@TempDir Path docs) throws IOException {
        write(docs, "fragment.md", """
                <!-- verify: skip Fragment (#3240) -->
                ```java
                Token t = nichtDefiniert();
                ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(0, result.checked());
        assertEquals(1, result.skipped());
        assertTrue(result.failures().isEmpty());
    }

    @Test
    void snippetsInSubfoldersAreChecked(@TempDir Path docs) throws IOException {
        write(Files.createDirectories(docs.resolve("reference/statements")), "script.md", """
                ```vjava
                    kaputt ohne Kontext
                ```
                """);

        assertEquals(1, DocSnippetVerifier.verifyAll(docs).failures().size());
    }

    @Test
    void indentedSnippetsInsideListsAreDedentedBeforeChecking(@TempDir Path docs) throws IOException {
        write(docs, "list.md", """
                - Beispiel:

                    ```vjava
                    label start:
                        "Hallo"
                        return
                    ```

                    ```java
                    import de.swfdtf.core.EngineMode;

                    static final EngineMode MODE = EngineMode.STANDALONE_GAME;
                    ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(2, result.checked());
        assertTrue(result.failures().isEmpty(), () -> result.failures().toString());
    }

    @Test
    void staleMethodCallSignatureInJavaSnippetFails(@TempDir Path docs) throws IOException {
        write(docs, "method.md", """
                ```java
                import de.swfdtf.core.EngineVersion;

                static String v() {
                    return EngineVersion.formatBanner(123, 456);
                }
                ```
                """);

        DocSnippetVerifier.Result result = DocSnippetVerifier.verifyAll(docs);

        assertEquals(1, result.checked());
        assertEquals(1, result.failures().size());
    }

    private static void write(Path dir, String name, String content) throws IOException {
        Files.writeString(dir.resolve(name), content, StandardCharsets.UTF_8);
    }
}
