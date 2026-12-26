package de.swfdtf.ui;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Ordnet Schlüsselwörter einer lokalen Spracherkennung ({@code #1976}) ausdrücklich freigegebenen Aktionen zu.
 * Unbekannte Wörter tun nichts; während ein Textfeld den Fokus hat, wird nichts ausgelöst. Eine Erkennung selbst
 * bringt die Engine nicht mit: sie liefert die Wörter an {@link #route(String)}.
 */
public final class VoiceCommandUiRouter {

    private final ScreenManager screens;
    private final Map<String, BooleanSupplier> commands = new HashMap<>();

    /**
     * Erzeugt den Router.
     *
     * @param screens Screen-Stapel
     */
    public VoiceCommandUiRouter(ScreenManager screens) {
        this.screens = Objects.requireNonNull(screens, "screens");
    }

    /**
     * Gibt ein Schlüsselwort für genau einen Knopf frei. Er wird nur gedrückt, wenn sein Screen Eingaben annimmt und
     * der Knopf sichtbar und freigeschaltet ist.
     *
     * @param keyword    Schlüsselwort
     * @param screenName Screen des Knopfs
     * @param widgetId   ID des Knopfs
     * @return dieser Router
     */
    public VoiceCommandUiRouter bind(String keyword, String screenName, String widgetId) {
        commands.put(normalize(keyword), () -> press(screenName, widgetId));
        return this;
    }

    /**
     * Gibt ein Schlüsselwort für eine Aktion frei.
     *
     * @param keyword Schlüsselwort
     * @param action  Aktion; {@code false}, wenn sie gerade nicht zulässig ist
     * @return dieser Router
     */
    public VoiceCommandUiRouter bind(String keyword, BooleanSupplier action) {
        commands.put(normalize(keyword), Objects.requireNonNull(action, "action"));
        return this;
    }

    /**
     * Verarbeitet ein erkanntes Wort.
     *
     * @param token erkanntes Wort
     * @return ob eine Aktion ausgelöst wurde
     */
    public boolean route(String token) {
        if (token == null || typing()) {
            return false;
        }
        BooleanSupplier command = commands.get(normalize(token));
        return command != null && command.getAsBoolean();
    }

    private boolean typing() {
        UiNode focused = screens.getFocusedNode();
        return focused != null && focused.isVisible() && (focused instanceof TextInput
                || focused instanceof RichCodeTextArea || focused instanceof OnScreenVirtualKeyboard);
    }

    private boolean press(String screenName, String widgetId) {
        List<Screen> eligible = screens.getInputEligibleScreensTopDown();
        for (Screen screen : eligible) {
            if (screen.getName().equals(screenName) && find(screen.getRoot(), widgetId) instanceof TextButton button
                    && button.isEnabled()) {
                button.click();
                return true;
            }
        }
        return false;
    }

    private static UiNode find(UiNode node, String id) {
        if (node == null || !node.isVisible()) {
            return null;
        }
        if (id.equals(node.getId())) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = find(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static String normalize(String keyword) {
        return keyword.strip().toLowerCase(Locale.ROOT);
    }
}
