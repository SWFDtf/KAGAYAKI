package de.swfdtf.ui;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Meldet Tastenkürzel, die auf gleichzeitig aktiven Screen-Ebenen mehrdeutig belegt sind ({@code #1950}).
 *
 * <p>Geprüft wird mit derselben Regel wie {@link Screen#triggerKeyBindings}: zusätzliche Modifikatoren werden
 * toleriert, {@code Ctrl+S} passt also auch auf {@code Ctrl+Shift+S}.
 * Screens unterhalb eines modalen Screens sind nicht aktiv.</p>
 */
public final class ShortcutCollisionAuditor {

    /**
     * Belegung einer Ebene.
     *
     * @param key  GLFW-Taste
     * @param mods geforderte Modifikatoren
     */
    public record Binding(int key, int mods) {
    }

    /**
     * Aktive Ebene.
     *
     * @param name     Name
     * @param bindings Belegungen
     */
    public record Layer(String name, List<Binding> bindings) {
    }

    /**
     * Kollision.
     *
     * @param chord       Anschlag, der beide Belegungen auslösen würde, z. B. {@code Ctrl+S}
     * @param firstLayer  obere Ebene (gewinnt)
     * @param secondLayer verdeckte Ebene
     */
    public record Conflict(String chord, String firstLayer, String secondLayer) {

        @Override
        public String toString() {
            return chord + ": " + firstLayer + " <-> " + secondLayer;
        }
    }

    private ShortcutCollisionAuditor() {
    }

    /**
     * Prüft die eingabefähigen Screens und optional weitere gleichzeitig aktive Ebenen (Studio-Panels).
     *
     * @param manager Screen-Stapel
     * @param extra   zusätzliche Ebenen, z. B. eine Studio-Tastenbelegung
     * @return Kollisionen, oberste Ebene zuerst
     */
    public static List<Conflict> audit(ScreenManager manager, List<Layer> extra) {
        List<Layer> layers = new ArrayList<>();
        for (Screen screen : manager.getInputEligibleScreensTopDown()) {
            layers.add(new Layer(screen.getName(), screen.getKeyBindings().stream()
                    .map(b -> new Binding(b.glfwKey(), b.requiredModsMask())).toList()));
        }
        layers.addAll(extra);
        return audit(layers);
    }

    /**
     * Prüft gleichzeitig aktive Ebenen paarweise.
     *
     * @param layers Ebenen, oberste zuerst
     * @return Kollisionen
     */
    public static List<Conflict> audit(List<Layer> layers) {
        List<Conflict> conflicts = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            for (int j = i + 1; j < layers.size(); j++) {
                for (Binding a : layers.get(i).bindings()) {
                    for (Binding b : layers.get(j).bindings()) {
                        if (a.key() == b.key() && subset(a.mods(), b.mods())) {
                            Conflict c = new Conflict(chord(a.key(), a.mods() | b.mods()),
                                    layers.get(i).name(), layers.get(j).name());
                            if (!conflicts.contains(c)) {
                                conflicts.add(c);
                            }
                        }
                    }
                }
            }
        }
        return conflicts;
    }

    private static boolean subset(int a, int b) {
        return (a & b) == a || (a & b) == b;
    }

    private static String chord(int key, int mods) {
        StringBuilder text = new StringBuilder();
        if ((mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            text.append("Ctrl+");
        }
        if ((mods & GLFW.GLFW_MOD_ALT) != 0) {
            text.append("Alt+");
        }
        if ((mods & GLFW.GLFW_MOD_SHIFT) != 0) {
            text.append("Shift+");
        }
        if ((mods & GLFW.GLFW_MOD_SUPER) != 0) {
            text.append("Super+");
        }
        boolean printable = key > GLFW.GLFW_KEY_SPACE && key <= GLFW.GLFW_KEY_GRAVE_ACCENT;
        return text.append(printable ? String.valueOf((char) key) : String.format(Locale.ROOT, "Key%d", key))
                .toString();
    }
}
