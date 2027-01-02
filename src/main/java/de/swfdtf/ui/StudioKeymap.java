package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;

/**
 * Tastenbelegung der Studio-Aktionen mit Mehrfach-Chords ({@code #1290}), z. B. {@code Ctrl+K Ctrl+C}.
 * Kollisionen (gleiche Folge oder Präfix) werden gemeldet; {@code keybindings.json} ist die Persistenz.
 */
public final class StudioKeymap {

    /**
     * Ein Anschlag.
     *
     * @param key  GLFW-Taste
     * @param mods GLFW-Modifikatoren (Ctrl, Shift, Alt, Super)
     */
    public record Stroke(int key, int mods) {
    }

    /**
     * Kollision zweier Belegungen.
     *
     * @param action Aktion
     * @param other  kollidierende Aktion
     * @param chord  Folge der kollidierenden Aktion
     */
    public record Conflict(String action, String other, String chord) {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MOD_MASK = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT
            | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER;
    private static final Map<String, Integer> NAMED = named();

    private final Map<String, List<Stroke>> bindings = new LinkedHashMap<>();
    private final List<Stroke> pending = new ArrayList<>();

    /** Erzeugt eine leere Belegung. */
    public StudioKeymap() {
    }

    private static Map<String, Integer> named() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (char c = 'A'; c <= 'Z'; c++) {
            map.put(String.valueOf(c), GLFW.GLFW_KEY_A + c - 'A');
        }
        for (char c = '0'; c <= '9'; c++) {
            map.put(String.valueOf(c), GLFW.GLFW_KEY_0 + c - '0');
        }
        for (int i = 1; i <= 12; i++) {
            map.put("F" + i, GLFW.GLFW_KEY_F1 + i - 1);
        }
        map.put("Tab", GLFW.GLFW_KEY_TAB);
        map.put("Enter", GLFW.GLFW_KEY_ENTER);
        map.put("Space", GLFW.GLFW_KEY_SPACE);
        map.put("Escape", GLFW.GLFW_KEY_ESCAPE);
        map.put("Comma", GLFW.GLFW_KEY_COMMA);
        map.put("Period", GLFW.GLFW_KEY_PERIOD);
        map.put("Slash", GLFW.GLFW_KEY_SLASH);
        return map;
    }

    /**
     * Erzeugt die Vorgabebelegung der Studio-Aktionen.
     *
     * @return Keymap
     */
    public static StudioKeymap studioDefaults() {
        StudioKeymap map = new StudioKeymap();
        map.bind("file.save", "Ctrl+S");
        map.bind("palette.open", "Ctrl+Shift+P");
        map.bind("help.shortcuts", "F1");
        map.bind("edit.undo", "Ctrl+Z");
        map.bind("edit.redo", "Ctrl+Y");
        map.bind("edit.comment", "Ctrl+K Ctrl+C");
        map.bind("edit.uncomment", "Ctrl+K Ctrl+U");
        map.bind("view.zen", "F11");
        map.bind("view.quickSwitch", "Ctrl+Tab");
        map.bind("debug.stepOver", "F10");
        return map;
    }

    /**
     * Zerlegt eine Folge wie {@code "Ctrl+K Ctrl+C"}.
     *
     * @param chord Text
     * @return Anschläge
     */
    public static List<Stroke> parse(String chord) {
        List<Stroke> strokes = new ArrayList<>();
        for (String part : chord.strip().split("\\s+")) {
            int mods = 0;
            Integer key = null;
            for (String token : part.split("\\+")) {
                switch (token.toLowerCase(Locale.ROOT)) {
                    case "ctrl" -> mods |= GLFW.GLFW_MOD_CONTROL;
                    case "shift" -> mods |= GLFW.GLFW_MOD_SHIFT;
                    case "alt" -> mods |= GLFW.GLFW_MOD_ALT;
                    case "cmd", "super" -> mods |= GLFW.GLFW_MOD_SUPER;
                    default -> key = NAMED.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase(token))
                            .map(Map.Entry::getValue).findFirst().orElse(null);
                }
            }
            if (key == null) {
                throw new IllegalArgumentException("unbekannter Anschlag: " + part);
            }
            strokes.add(new Stroke(key, mods));
        }
        return List.copyOf(strokes);
    }

    /**
     * Beschriftet eine Folge so, wie die Tasten auf dem Layout des Nutzers heißen ({@code #2704}).
     *
     * @param chord    Folge wie {@code "Ctrl+Z"}
     * @param locale   Sprache der Oberfläche
     * @param keyName  Tastenname zum GLFW-Code, sonst {@code null}; im Spiel {@code glfwGetKeyName}
     * @return Beschriftung, z. B. {@code "Strg+Y"} unter deutschem Layout
     */
    public static String displayChord(String chord, Locale locale, IntFunction<String> keyName) {
        boolean german = "de".equals(locale.getLanguage());
        List<String> parts = new ArrayList<>();
        for (Stroke stroke : parse(chord)) {
            String name = format(List.of(stroke));
            String local = name.substring(name.lastIndexOf('+') + 1);
            String layout = keyName.apply(stroke.key);
            if (layout != null && !layout.isBlank()) {
                local = layout.toUpperCase(locale);
            }
            String modifiers = name.substring(0, name.lastIndexOf('+') + 1);
            if (german) {
                modifiers = modifiers.replace("Ctrl+", "Strg+").replace("Shift+", "Umschalt+");
            }
            parts.add(modifiers + local);
        }
        return String.join(" ", parts);
    }

    private static String format(List<Stroke> strokes) {
        List<String> parts = new ArrayList<>();
        for (Stroke stroke : strokes) {
            StringBuilder text = new StringBuilder();
            if ((stroke.mods & GLFW.GLFW_MOD_CONTROL) != 0) {
                text.append("Ctrl+");
            }
            if ((stroke.mods & GLFW.GLFW_MOD_SUPER) != 0) {
                text.append("Cmd+");
            }
            if ((stroke.mods & GLFW.GLFW_MOD_ALT) != 0) {
                text.append("Alt+");
            }
            if ((stroke.mods & GLFW.GLFW_MOD_SHIFT) != 0) {
                text.append("Shift+");
            }
            NAMED.entrySet().stream().filter(e -> e.getValue() == stroke.key).findFirst()
                    .ifPresent(e -> text.append(e.getKey()));
            parts.add(text.toString());
        }
        return String.join(" ", parts);
    }

    /**
     * Belegt eine Aktion neu. Die Belegung gilt auch bei Kollision; die Warnung steht im Ergebnis.
     *
     * @param action Aktion
     * @param chord  Folge
     * @return Kollisionen dieser Belegung
     */
    public List<Conflict> bind(String action, String chord) {
        bindings.put(action, parse(chord));
        pending.clear();
        return conflicts().stream().filter(c -> c.action.equals(action) || c.other.equals(action)).toList();
    }

    /**
     * Liefert alle Kollisionen.
     *
     * @return Paare mit gleicher Folge oder Präfixbeziehung
     */
    public List<Conflict> conflicts() {
        List<Conflict> result = new ArrayList<>();
        List<String> actions = List.copyOf(bindings.keySet());
        for (int i = 0; i < actions.size(); i++) {
            for (int j = i + 1; j < actions.size(); j++) {
                List<Stroke> a = bindings.get(actions.get(i));
                List<Stroke> b = bindings.get(actions.get(j));
                int common = Math.min(a.size(), b.size());
                if (a.subList(0, common).equals(b.subList(0, common))) {
                    result.add(new Conflict(actions.get(i), actions.get(j), format(b)));
                }
            }
        }
        return result;
    }

    /**
     * Liefert die Folge einer Aktion.
     *
     * @param action Aktion
     * @return Text oder leer
     */
    public Optional<String> chordOf(String action) {
        return Optional.ofNullable(bindings.get(action)).map(StudioKeymap::format);
    }

    /**
     * Verarbeitet einen Tastendruck.
     *
     * @param key  GLFW-Taste
     * @param mods GLFW-Modifikatoren
     * @return ausgelöste Aktion; leer bei Teilfolge oder unbelegter Taste
     */
    public Optional<String> press(int key, int mods) {
        if (key >= GLFW.GLFW_KEY_LEFT_SHIFT && key <= GLFW.GLFW_KEY_RIGHT_SUPER) {
            return Optional.empty();
        }
        pending.add(new Stroke(key, mods & MOD_MASK));
        for (Map.Entry<String, List<Stroke>> entry : bindings.entrySet()) {
            if (entry.getValue().equals(pending)) {
                pending.clear();
                return Optional.of(entry.getKey());
            }
        }
        boolean prefix = bindings.values().stream().anyMatch(s -> s.size() > pending.size()
                && s.subList(0, pending.size()).equals(pending));
        if (!prefix) {
            boolean restart = pending.size() > 1;
            pending.clear();
            if (restart) {
                return press(key, mods);
            }
        }
        return Optional.empty();
    }

    /**
     * Prüft, ob eine Teilfolge aussteht.
     *
     * @return {@code true} nach dem ersten Anschlag eines Chords
     */
    public boolean isChordPending() {
        return !pending.isEmpty();
    }

    /**
     * Exportiert die Belegung.
     *
     * @param file Zieldatei {@code keybindings.json}
     * @throws IOException bei Schreibfehlern
     */
    public void export(Path file) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        bindings.forEach((action, strokes) -> out.put(action, format(strokes)));
        Files.writeString(file, GSON.toJson(out), StandardCharsets.UTF_8);
    }

    /**
     * Lädt eine exportierte Belegung über die vorhandene.
     *
     * @param file Quelldatei
     * @throws IOException bei Lesefehlern
     */
    public void load(Path file) throws IOException {
        Map<String, String> in = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                new TypeToken<LinkedHashMap<String, String>>() { }.getType());
        in.forEach(this::bind);
    }
}
