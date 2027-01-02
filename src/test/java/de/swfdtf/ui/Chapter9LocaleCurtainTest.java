package de.swfdtf.ui;

import de.swfdtf.state.LocalizationManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2801}: Beide Sprachen zeigen denselben Spielzustand, der Vorhang teilt das Bild. */
class Chapter9LocaleCurtainTest {

    @Test
    void theRightSideFollowsTheSameStateInTheTargetLanguage() {
        LocalizationManager localization = new LocalizationManager("en");
        localization.registerTranslation("de", "Good morning.", "Guten Morgen.");
        localization.registerTranslation("de", "Good night.", "Gute Nacht.");
        TextWidget line = new TextWidget("Good morning.");
        Fixed canvas = new Fixed();
        canvas.addChildAt(line, 100, 800, 900, 60);
        Screen game = new Screen("game");
        game.setRoot(canvas);
        game.layout(1920, 1080);
        LocaleSplitCurtain curtain = new LocaleSplitCurtain(() -> List.of(game),
                text -> localization.translateDialogueTo("de", null, text));

        assertEquals("Guten Morgen.", curtain.translated().get(0).getText());
        assertEquals(line.getBounds(), curtain.translated().get(0).getBounds());

        line.setText("Good night.");
        assertEquals("Gute Nacht.", curtain.translated().get(0).getText());

        curtain.getRoot().onMouseDown(960, 10, 0);
        curtain.getRoot().onMouseMoved(300, 10, true);
        curtain.getRoot().onMouseUp(300, 10, 0);
        curtain.getRoot().onMouseMoved(1500, 10, true);
        assertEquals(300.0f, curtain.curtain());
    }
}
