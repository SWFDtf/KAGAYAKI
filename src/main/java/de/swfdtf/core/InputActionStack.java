package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Hierarchische Action-Set- und Layer-Stack-Engine ({@code #2422}).
 *
 * <p>Auflösung pro Frame ({@link #resolve(ControlReader)}), deterministisch und unabhängig von Hash-Reihenfolgen:</p>
 * <ol>
 *   <li>Sets werden nach Priorität absteigend sortiert, bei Gleichstand gewinnt das später gepushte Set.</li>
 *   <li>Direkt über jedem Set liegen seine aktiven {@link InputActionLayer} (Priorität absteigend, bei Gleichstand
 *       der später aktivierte zuerst).</li>
 *   <li>Die Kontexte werden von oben nach unten durchlaufen. Die erste Definition einer Aktion besitzt sie
 *       (Überschattung); tiefere Definitionen derselben Aktion werden ignoriert, alle anderen Aktionen werden
 *       weitergereicht.</li>
 *   <li>Löst eine Aktion eines verbrauchenden Kontexts aus, sind ihre betätigten Steuerelemente für alle tieferen
 *       Kontexte verbraucht (Consume-Semantik), z. B. Bestätigen im UI vs. Springen im Gameplay.</li>
 *   <li>Ein blockierendes Set beendet die Auflösung nach sich selbst.</li>
 * </ol>
 *
 * <p>Steuer-IDs sind Zeichenketten der Form {@code key:<glfw>}, {@code mouse:<glfw>}, {@code pad:<glfw>},
 * {@code axis:<glfw>}, {@code axis+:<glfw>} bzw. {@code axis-:<glfw>} (nur positive/negative Halbachse) oder
 * beliebige virtuelle IDs, die ein eigener {@link ControlReader} beantwortet.</p>
 */
public final class InputActionStack {

    /** Standard-Schwelle, ab der ein Steuerwert eine Aktion auslöst. */
    public static final float DEFAULT_ACTIVATION_THRESHOLD = 0.25f;

    /**
     * Liefert den aktuellen Wert eines Steuerelements ({@code 0} = unbetätigt, digital {@code 1}, analog
     * {@code -1..1}).
     */
    @FunctionalInterface
    public interface ControlReader {

        /**
         * Wert eines Steuerelements.
         *
         * @param controlId Steuer-ID
         * @return aktueller Wert
         */
        float value(String controlId);

        /**
         * Reader über einer festen Zuordnung (fehlende IDs = 0).
         *
         * @param values Steuer-ID → Wert
         * @return Reader
         */
        static ControlReader of(Map<String, Float> values) {
            Map<String, Float> copy = Map.copyOf(values);
            return id -> copy.getOrDefault(id, 0.0f);
        }

        /**
         * Reader über dem {@link InputManager} (Tastatur, Maus, aktives Gamepad).
         *
         * @param input Input-Manager
         * @return Reader
         */
        static ControlReader of(InputManager input) {
            Objects.requireNonNull(input, "input");
            return id -> readInputManager(input, id);
        }
    }

    /**
     * Aufgelöster Zustand einer Aktion in einem Frame.
     *
     * @param action       Aktionsname
     * @param owner        Name des besitzenden Kontexts
     * @param value        stärkster nicht verbrauchter Steuerwert (vorzeichenbehaftet)
     * @param active       ob die Aktivierungsschwelle überschritten ist
     * @param justPressed  ob die Aktion in diesem Frame aktiv wurde
     * @param justReleased ob die Aktion in diesem Frame inaktiv wurde
     */
    public record ResolvedAction(String action, String owner, float value, boolean active, boolean justPressed,
                                 boolean justReleased) {
    }

    /**
     * Ergebnis einer Auflösung.
     *
     * @param actions        Aktionen in Auflösungsreihenfolge
     * @param contextOrder   durchlaufene Kontexte von oben nach unten
     * @param consumedControls in diesem Frame verbrauchte Steuer-IDs
     */
    public record Resolution(Map<String, ResolvedAction> actions, List<String> contextOrder,
                             Set<String> consumedControls) {

        /**
         * Kopiert die Bestandteile unveränderlich.
         *
         * @param actions          Aktionen
         * @param contextOrder     Kontexte
         * @param consumedControls verbrauchte Steuer-IDs
         */
        public Resolution {
            actions = Collections.unmodifiableMap(new LinkedHashMap<>(actions));
            contextOrder = List.copyOf(contextOrder);
            consumedControls = Set.copyOf(consumedControls);
        }

        /**
         * Ob die Aktion aktiv ist.
         *
         * @param action Aktionsname
         * @return {@code true}, wenn aktiv
         */
        public boolean isActive(String action) {
            ResolvedAction r = actions.get(action);
            return r != null && r.active();
        }

        /**
         * Ob die Aktion in diesem Frame aktiv wurde.
         *
         * @param action Aktionsname
         * @return {@code true}, wenn gerade gedrückt
         */
        public boolean justPressed(String action) {
            ResolvedAction r = actions.get(action);
            return r != null && r.justPressed();
        }

        /**
         * Wert der Aktion (0, wenn nicht definiert).
         *
         * @param action Aktionsname
         * @return Wert
         */
        public float value(String action) {
            ResolvedAction r = actions.get(action);
            return r == null ? 0.0f : r.value();
        }

        /**
         * Besitzender Kontext der Aktion oder {@code null}, wenn keine Ebene sie definiert bzw. sie blockiert ist.
         *
         * @param action Aktionsname
         * @return Kontextname oder {@code null}
         */
        public String owner(String action) {
            ResolvedAction r = actions.get(action);
            return r == null ? null : r.owner();
        }
    }

    private final float activationThreshold;
    private final List<InputActionSet> sets = new ArrayList<>();
    private final List<InputActionLayer> layers = new ArrayList<>();
    private final Set<String> previouslyActive = new HashSet<>();
    private final Set<String> awaitingRelease = new HashSet<>();
    private final Map<String, String> categories = new LinkedHashMap<>();
    private final Set<String> lockedCategories = new HashSet<>();

    /** Erzeugt einen leeren Stack mit {@link #DEFAULT_ACTIVATION_THRESHOLD}. */
    public InputActionStack() {
        this(DEFAULT_ACTIVATION_THRESHOLD);
    }

    /**
     * Erzeugt einen leeren Stack.
     *
     * @param activationThreshold Schwelle in {@code (0, 1]}
     */
    public InputActionStack(float activationThreshold) {
        if (!(activationThreshold > 0.0f && activationThreshold <= 1.0f)) {
            throw new IllegalArgumentException("activationThreshold muss in (0, 1] liegen: " + activationThreshold);
        }
        this.activationThreshold = activationThreshold;
    }

    /**
     * Steuer-ID einer GLFW-Taste.
     *
     * @param glfwKey GLFW-Tastencode
     * @return Steuer-ID
     */
    public static String key(int glfwKey) {
        return "key:" + glfwKey;
    }

    /**
     * Steuer-ID einer GLFW-Maustaste.
     *
     * @param glfwButton GLFW-Maustaste
     * @return Steuer-ID
     */
    public static String mouseButton(int glfwButton) {
        return "mouse:" + glfwButton;
    }

    /**
     * Steuer-ID einer Gamepad-Taste des aktiven Gamepads.
     *
     * @param glfwButton GLFW-Gamepad-Taste
     * @return Steuer-ID
     */
    public static String gamepadButton(int glfwButton) {
        return "pad:" + glfwButton;
    }

    /**
     * Steuer-ID einer vollen Gamepad-Achse ({@code -1..1}).
     *
     * @param glfwAxis GLFW-Gamepad-Achse
     * @return Steuer-ID
     */
    public static String gamepadAxis(int glfwAxis) {
        return "axis:" + glfwAxis;
    }

    /**
     * Pusht ein Set (Namen müssen im Stack eindeutig sein).
     *
     * @param set Set
     * @throws IllegalStateException wenn ein Set gleichen Namens bereits liegt
     */
    public void pushSet(InputActionSet set) {
        Objects.requireNonNull(set, "set");
        if (findSet(set.name()) != null) {
            throw new IllegalStateException("Set bereits im Stack: " + set.name());
        }
        sets.add(set);
    }

    /**
     * Entfernt das zuletzt gepushte Set.
     *
     * @return entferntes Set
     * @throws IllegalStateException wenn der Stack leer ist
     */
    public InputActionSet popSet() {
        if (sets.isEmpty()) {
            throw new IllegalStateException("Stack ist leer");
        }
        return sets.remove(sets.size() - 1);
    }

    /**
     * Entfernt ein Set per Namen.
     *
     * @param name Set-Name
     * @return {@code true}, wenn entfernt
     */
    public boolean removeSet(String name) {
        return sets.removeIf(s -> s.name().equals(name));
    }

    /**
     * Aktiviert einen Layer (ein bereits aktiver Layer gleichen Namens wird ersetzt und rückt nach oben).
     *
     * @param layer Layer
     */
    public void enableLayer(InputActionLayer layer) {
        Objects.requireNonNull(layer, "layer");
        layers.removeIf(l -> l.name().equals(layer.name()));
        layers.add(layer);
    }

    /**
     * Deaktiviert einen Layer.
     *
     * @param name Layer-Name
     * @return {@code true}, wenn er aktiv war
     */
    public boolean disableLayer(String name) {
        return layers.removeIf(l -> l.name().equals(name));
    }

    /**
     * Ob ein Layer aktiv ist.
     *
     * @param name Layer-Name
     * @return {@code true}, wenn aktiv
     */
    public boolean isLayerEnabled(String name) {
        return layers.stream().anyMatch(l -> l.name().equals(name));
    }

    /**
     * Wirksame Kontexte von oben nach unten (Layer ohne liegendes Eltern-Set entfallen; nach einem blockierenden
     * Set wird abgeschnitten).
     *
     * @return Kontexte in Auflösungsreihenfolge
     */
    public List<InputActionContext> effectiveContexts() {
        List<InputActionSet> orderedSets = new ArrayList<>(sets.size());
        for (int i = sets.size() - 1; i >= 0; i--) {
            orderedSets.add(sets.get(i));
        }
        orderedSets.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        List<InputActionContext> out = new ArrayList<>();
        for (InputActionSet set : orderedSets) {
            List<InputActionLayer> own = new ArrayList<>();
            for (int i = layers.size() - 1; i >= 0; i--) {
                if (layers.get(i).parentSet().equals(set.name())) {
                    own.add(layers.get(i));
                }
            }
            own.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
            out.addAll(own);
            out.add(set);
            if (set.blocking()) {
                break;
            }
        }
        return out;
    }

    /**
     * Löst alle Aktionen für den aktuellen Frame auf und aktualisiert die Flanken-Erkennung.
     *
     * @param reader Steuerwerte dieses Frames
     * @return Auflösung
     */
    public Resolution resolve(ControlReader reader) {
        Objects.requireNonNull(reader, "reader");
        Map<String, ResolvedAction> result = new LinkedHashMap<>();
        Set<String> consumed = new HashSet<>();
        List<String> order = new ArrayList<>();
        awaitingRelease.removeIf(control -> Math.abs(reader.value(control)) < activationThreshold);
        consumed.addAll(awaitingRelease);
        for (InputActionContext ctx : effectiveContexts()) {
            order.add(ctx.name());
            List<String> consumedHere = new ArrayList<>();
            for (Map.Entry<String, List<String>> e : ctx.bindings().entrySet()) {
                String action = e.getKey();
                if (result.containsKey(action)) {
                    continue;
                }
                if (lockedCategories.contains(categories.get(action))) {
                    result.put(action, new ResolvedAction(action, ctx.name(), 0.0f, false, false,
                            previouslyActive.contains(action)));
                    continue;
                }
                float best = 0.0f;
                List<String> pressed = new ArrayList<>();
                for (String control : e.getValue()) {
                    if (consumed.contains(control)) {
                        continue;
                    }
                    float v = reader.value(control);
                    if (Math.abs(v) >= activationThreshold) {
                        pressed.add(control);
                    }
                    if (Math.abs(v) > Math.abs(best)) {
                        best = v;
                    }
                }
                boolean active = !pressed.isEmpty();
                boolean was = previouslyActive.contains(action);
                result.put(action, new ResolvedAction(action, ctx.name(), best, active, active && !was,
                        !active && was));
                if (active && ctx.consumesInput()) {
                    consumedHere.addAll(pressed);
                }
            }
            consumed.addAll(consumedHere);
        }
        for (String action : previouslyActive) {
            if (!result.containsKey(action)) {
                result.put(action, new ResolvedAction(action, null, 0.0f, false, false, true));
            }
        }
        previouslyActive.clear();
        for (ResolvedAction r : result.values()) {
            if (r.active()) {
                previouslyActive.add(r.action());
            }
        }
        return new Resolution(result, order, consumed);
    }

    /**
     * Ordnet eine Aktion einer sperrbaren Gruppe zu, z. B. {@code "movement"} ({@code #2490}).
     *
     * @param action   Aktion
     * @param category Gruppe
     */
    public void assignCategory(String action, String category) {
        categories.put(Objects.requireNonNull(action, "action"), Objects.requireNonNull(category, "category"));
    }

    /**
     * Sperrt eine Gruppe, etwa während einer Zwischensequenz; andere Aktionen bleiben aktiv.
     *
     * @param category Gruppe
     */
    public void lock(String category) {
        lockedCategories.add(Objects.requireNonNull(category, "category"));
    }

    /**
     * Hebt die Sperre einer Gruppe auf.
     *
     * @param category Gruppe
     */
    public void unlock(String category) {
        lockedCategories.remove(category);
    }

    /**
     * Gibt an, ob eine Gruppe gesperrt ist.
     *
     * @param category Gruppe
     * @return {@code true}, wenn gesperrt
     */
    public boolean isLocked(String category) {
        return lockedCategories.contains(category);
    }

    /**
     * Schließt ein Set (etwa ein Menü): seine Steuerelemente zählen erst wieder, nachdem sie losgelassen wurden,
     * damit der Druck nicht ins Spiel durchschlägt ({@code #2480}).
     *
     * @param name   Name des Sets
     * @param reader Eingabewerte beim Schließen; nur jetzt Gehaltenes wird gesperrt
     * @return {@code true}, wenn das Set im Stack war
     */
    public boolean closeSet(String name, ControlReader reader) {
        InputActionSet closed = findSet(name);
        if (closed == null) {
            return false;
        }
        sets.remove(closed);
        closed.bindings().values().forEach(controls -> controls.stream()
                .filter(control -> Math.abs(reader.value(control)) >= activationThreshold)
                .forEach(awaitingRelease::add));
        return true;
    }

    /**
     * Anzahl gepushter Sets.
     *
     * @return Anzahl
     */
    public int setCount() {
        return sets.size();
    }

    float activationThreshold() {
        return activationThreshold;
    }

    private InputActionSet findSet(String name) {
        for (InputActionSet s : sets) {
            if (s.name().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private static float readInputManager(InputManager input, String id) {
        int colon = id.indexOf(':');
        if (colon < 0) {
            return 0.0f;
        }
        int code;
        try {
            code = Integer.parseInt(id.substring(colon + 1));
        } catch (NumberFormatException ex) {
            return 0.0f;
        }
        return switch (id.substring(0, colon)) {
            case "key" -> input.isKeyDown(code) ? 1.0f : 0.0f;
            case "mouse" -> input.isMouseButtonDown(code) ? 1.0f : 0.0f;
            case "pad" -> input.isGamepadButtonDown(code) ? 1.0f : 0.0f;
            case "axis" -> input.getGamepadAxis(code);
            case "axis+" -> Math.max(0.0f, input.getGamepadAxis(code));
            case "axis-" -> Math.max(0.0f, -input.getGamepadAxis(code));
            default -> 0.0f;
        };
    }
}
