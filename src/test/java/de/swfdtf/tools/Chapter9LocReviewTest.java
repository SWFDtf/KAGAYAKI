package de.swfdtf.tools;

import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2699}, {@code #2718}, {@code #2747}, {@code #2749}, {@code #2751}, {@code #2755}, {@code #2776},
 * {@code #2798}. */
class Chapter9LocReviewTest {

    @TempDir
    Path dir;

    private LocReviewWorkspace open() throws IOException {
        Files.writeString(dir.resolve("script.vjava"), "define e = Character(\"Eva\")\n\nlabel start:\n"
                + "    e \"Du hast die alte Karte gefunden.\"\n"
                + "    e \"Du hast die alte Truhe gefunden.\"\n"
                + "    e \"Noch offen.\"\n"
                + "    e \"{n, plural, one {# Apfel} other {# Äpfel}} hier.\"\n");
        Files.createDirectories(dir.resolve("tl/english"));
        Files.writeString(dir.resolve("tl/english/a.vjava"), "translate english strings:\n"
                + "    old \"Du hast die alte Karte gefunden.\"\n    new \"You found the old map.\"\n");
        LocReviewWorkspace screen = new LocReviewWorkspace(dir, new ScreenManager());
        screen.open("english");
        screen.layout(1920, 1080);
        return screen;
    }

    @Test
    void opensAtTheFirstUntranslatedLineAndJumpsDeterministically() throws IOException {
        LocReviewWorkspace screen = open();

        assertEquals(1, screen.selected());
        screen.triggerKeyBindings(org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, org.lwjgl.glfw.GLFW.GLFW_MOD_ALT);
        assertEquals(2, screen.selected());
        screen.triggerKeyBindings(org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_MOD_ALT);
        assertEquals(1, screen.selected());
    }

    @Test
    void suggestionIsTakenOverAsDraftAndThePreviewFollowsEveryEdit() throws IOException {
        LocReviewWorkspace screen = open();

        long start = System.nanoTime();
        screen.apply(0);
        assertTrue(System.nanoTime() - start < 100_000_000L);
        assertEquals("You found the old map.", screen.previewText());
        assertEquals(LocalizationWorkspace.Status.DRAFT, screen.workspace().rows().get(1).status());

        long fastest = Long.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            long before = System.nanoTime();
            screen.type("You found the old chest number " + i);
            fastest = Math.min(fastest, System.nanoTime() - before);
        }
        assertTrue(fastest < 16_000_000L, "Vorschau in " + fastest / 1000 + " µs");
        screen.type("You found the old chest.");
        assertEquals("You found the old chest.", screen.previewText());
        assertEquals(1, screen.workspace().save());
        assertTrue(Files.readString(dir.resolve("tl/english/studio.vjava")).contains("# draft"));
        assertEquals("You found the old chest.",
                LocalizationWorkspace.open(dir, "english").rows().get(1).target());
    }

    @Test
    void longTextWarnsAboutTheThreeLineBoxAndAWidow() throws IOException {
        LocReviewWorkspace screen = open();

        screen.type("word ".repeat(40).strip() + " and a much longer paragraph ".repeat(6));
        assertTrue(screen.metricsText().contains("Passt nicht in 3 Zeilen"), screen.metricsText());
        screen.type("M".repeat(20) + " " + "M".repeat(25) + " Ende");
        assertTrue(screen.metricsText().contains("Einzelnes Wort"), screen.metricsText());
    }

    @Test
    void controlCharactersShowAsBadgesAndPluralSamplesChangeThePreview() throws IOException {
        LocReviewWorkspace screen = open();

        screen.type("a\u2066b\u2069c\u00ADd\u00A0e");
        button(screen, "Zeichen").click();
        assertTrue(List.of("‹LRI›", "‹PDI›", "‹SHY›", "‹NBSP›").stream().allMatch(screen.badgeText()::contains),
                screen.badgeText());

        screen.select(3);
        assertEquals("1 Apfel hier.", screen.previewText());
        button(screen, "count").click();
        assertEquals("2 Äpfel hier.", screen.previewText());
    }

    private static de.swfdtf.ui.TextButton button(LocReviewWorkspace screen, String prefix) {
        return screen.getRoot().getChildren().stream()
                .filter(node -> node instanceof de.swfdtf.ui.TextButton b && b.getText().startsWith(prefix))
                .map(node -> (de.swfdtf.ui.TextButton) node).findFirst().orElseThrow();
    }

    @Test
    void wordOrCommaChangesMarkOnlyThatToken() {
        String before = "Der Turm steht seit tausend Jahren über dem Tal und niemand weiß mehr wer ihn "
                + "einst errichtet hat oder warum die Fenster alle nach Norden zeigen während die Tür nach "
                + "Süden zum Fluss hin offen liegt.";
        String after = before.replace("Turm steht", "Turm, steht").replace("Fluss", "Strom");

        List<TokenDiff.Part> changed = TokenDiff.diff(before, after).stream()
                .filter(part -> part.kind() != TokenDiff.Kind.SAME).toList();

        assertEquals(List.of(new TokenDiff.Part(TokenDiff.Kind.ADDED, ","),
                new TokenDiff.Part(TokenDiff.Kind.REMOVED, "Fluss"),
                new TokenDiff.Part(TokenDiff.Kind.ADDED, "Strom")), changed);
        assertTrue(TokenDiff.markup(changed).contains("{color=#4caf50},{/color}"));
    }
}
