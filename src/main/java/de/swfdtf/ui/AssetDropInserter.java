package de.swfdtf.ui;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Wandelt ein aus dem Asset-Browser gezogenes Bild, eine Audiodatei oder einen Font in einen passenden
 * {@code .vjava}-Befehl um und fügt ihn an der Ablageposition im Editor ein ({@code #1361}). Eine Anweisung wird dabei
 * nie zerteilt: Der Befehl landet immer in einer eigenen Zeile mit der Einrückung der Umgebung.
 */
public final class AssetDropInserter {

    private static final String INDENT = "    ";

    private AssetDropInserter() {
    }

    /**
     * Erzeugt den Befehl zu einem Asset-Pfad.
     *
     * @param assetPath projektrelativer Pfad mit {@code /}
     * @return Befehl oder leer bei unbekanntem Dateityp
     */
    public static Optional<String> command(String assetPath) {
        Objects.requireNonNull(assetPath, "assetPath");
        String path = assetPath.replace('\\', '/');
        String lower = path.toLowerCase(Locale.ROOT);
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot <= slash + 1) {
            return Optional.empty();
        }
        String stem = path.substring(slash + 1, dot);
        String extension = lower.substring(dot + 1);
        return switch (extension) {
            case "ogg", "wav" -> Optional.of(audioCommand(lower, path, stem));
            case "png", "jpg", "jpeg", "webp" -> Optional.of(imageCommand(lower, stem));
            case "ttf", "otf" -> Optional.of("define gui.text_font = \"" + path + "\"");
            default -> Optional.empty();
        };
    }

    private static String audioCommand(String lower, String path, String stem) {
        // Kurzname nur, wenn die Laufzeit ihn ohne Leerzeichen/Punkt auflösen kann.
        String name = stem.matches("[A-Za-z0-9_\\-]+") ? stem : "\"" + path + "\"";
        if (lower.contains("/bgm/") || lower.contains("/music/")) {
            return "play music " + name + " fadein 1.0";
        }
        if (lower.contains("/ambient/")) {
            return "play ambient " + name + " fadein 1.0";
        }
        if (lower.contains("/voice/")) {
            return "play voice " + name;
        }
        return "play sound " + name;
    }

    private static String imageCommand(String lower, String stem) {
        String words = stem.replace('_', ' ').replace('-', ' ').trim();
        boolean background = lower.contains("/bg/") || lower.contains("/backgrounds/")
                || lower.contains("/scenes/") || words.startsWith("bg ");
        return (background ? "scene " : "show ") + words;
    }

    /**
     * Fügt den Befehl zum Asset an der Position unter dem Zeiger ein.
     *
     * @param editor    Ziel-Editor
     * @param lx        x-Koordinate des Ablegens
     * @param ly        y-Koordinate des Ablegens
     * @param assetPath projektrelativer Pfad
     * @return eingefügter Befehl oder leer, wenn nichts eingefügt wurde
     */
    public static Optional<String> drop(RichCodeTextArea editor, float lx, float ly, String assetPath) {
        Optional<String> command = command(assetPath);
        command.ifPresent(value -> {
            if (value.startsWith("define ")) {
                // "define" ist nur auf oberster Ebene gültig und kommt deshalb an den Dateianfang.
                editor.setSelection(0, 0);
                editor.insert(value + "\n");
            } else {
                insertAt(editor, editor.offsetAtPoint(lx, ly), value);
            }
        });
        return command;
    }

    private static void insertAt(RichCodeTextArea editor, int offset, String command) {
        String text = editor.getText();
        int lineStart = offset == 0 ? 0 : text.lastIndexOf('\n', offset - 1) + 1;
        int lineEnd = text.indexOf('\n', lineStart);
        if (lineEnd < 0) {
            lineEnd = text.length();
        }
        String line = text.substring(lineStart, lineEnd);
        String own = line.substring(0, line.length() - line.stripLeading().length());
        if (line.isBlank()) {
            String indent = indentAfter(text, lineStart);
            editor.setSelection(lineStart, lineEnd);
            editor.insert(indent + command);
        } else if (text.substring(lineStart, offset).isBlank() && !line.stripTrailing().endsWith(":")) {
            editor.setSelection(lineStart, lineStart);
            editor.insert(own + command + "\n");
        } else {
            String indent = line.stripTrailing().endsWith(":") ? own + INDENT : own;
            editor.setSelection(lineEnd, lineEnd);
            editor.insert("\n" + indent + command);
        }
    }

    /** Einrückung, die nach der letzten nichtleeren Zeile vor {@code before} gilt. */
    private static String indentAfter(String text, int before) {
        String[] previous = text.substring(0, before).split("\n");
        for (int i = previous.length - 1; i >= 0; i--) {
            String line = previous[i];
            if (!line.isBlank()) {
                String own = line.substring(0, line.length() - line.stripLeading().length());
                return line.stripTrailing().endsWith(":") ? own + INDENT : own;
            }
        }
        return "";
    }
}
