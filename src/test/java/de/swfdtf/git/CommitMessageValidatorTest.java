package de.swfdtf.git;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1395}: Conventional-Commits-Kopfzeile und Bereichsvorschläge. */
class CommitMessageValidatorTest {

    @Test
    void commitValidator1395AcceptsConventionalHeaderAndExplainsRejection() {
        assertEquals(Optional.empty(), CommitMessageValidator.validate("feat(story): neue Szene\n\n- Details"));
        Optional<String> missing = CommitMessageValidator.validate("neue Szene");
        assertTrue(missing.isPresent());
        assertTrue(missing.get().contains("typ(bereich): kurzbeschreibung"));
        assertTrue(CommitMessageValidator.validate("xyz(story): a").orElseThrow().contains("Unbekannter Typ"));
        assertFalse(CommitMessageValidator.validate("fix(story): " + "x".repeat(80)).isEmpty());
    }

    @Test
    void commitValidator1395SuggestsScopesFromChangedDirectories() {
        assertEquals(List.of("git", "story"), CommitMessageValidator.suggestScopes(
                List.of("demo/project/story/intro.vjava", "src/main/java/de/swfdtf/git/X.java", "README.md")));
    }
}
