package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Vim- und Emacs-Emulation für {@link RichCodeTextArea} ({@code #1362}). Vim: Normal, Insert, Visual und
 * Ex-Befehlszeile ({@code :s}, {@code :%s}, {@code :w}); Bewegungen {@code h j k l w b e 0 $ gg G}, Operatoren
 * {@code d c y} mit Bewegung, Zeilenverdopplung und Textobjekten {@code i"}/{@code iw}, {@code x p u i a A I o O}.
 * Emacs: {@code C-f/b/n/p/a/e/d/k/y}, {@code M-f/b}, {@code C-/} (Rückgängig).
 */
public final class EditorKeymap implements RichCodeTextArea.KeyInterceptor {

    /** Belegung. */
    public enum Style {
        /** Standard. */
        DEFAULT,
        /** Vim. */
        VIM,
        /** Emacs. */
        EMACS
    }

    /** Vim-Modus. */
    public enum Mode {
        /** Befehle. */
        NORMAL,
        /** Texteingabe. */
        INSERT,
        /** Auswahl. */
        VISUAL,
        /** Ex-Befehlszeile. */
        EX
    }

    private final RichCodeTextArea editor;
    private final Style style;
    private final Deque<Integer> changes = new ArrayDeque<>();
    private final StringBuilder command = new StringBuilder();
    private Mode mode;
    private String pending = "";
    private String register = "";
    private boolean swallowChar;
    private Runnable writeAction = () -> { };

    private EditorKeymap(RichCodeTextArea editor, Style style) {
        this.editor = editor;
        this.style = style;
        this.mode = style == Style.VIM ? Mode.NORMAL : Mode.INSERT;
    }

    /**
     * Schaltet die Belegung eines Editors um.
     *
     * @param editor Editor
     * @param style  Belegung
     * @return aktive Belegung
     */
    public static EditorKeymap install(RichCodeTextArea editor, Style style) {
        EditorKeymap keymap = new EditorKeymap(Objects.requireNonNull(editor), Objects.requireNonNull(style));
        editor.setKeyInterceptor(style == Style.DEFAULT ? null : keymap);
        return keymap;
    }

    /**
     * Liest die je Nutzerprofil gewählte Belegung.
     *
     * @param file    JSON-Datei
     * @param profile Profilname
     * @return Belegung, {@link Style#DEFAULT} ohne Eintrag
     * @throws IOException bei Lesefehlern
     */
    public static Style loadStyle(Path file, String profile) throws IOException {
        return readStyles(file).getOrDefault(profile, Style.DEFAULT);
    }

    /**
     * Speichert die Belegung eines Nutzerprofils.
     *
     * @param file    JSON-Datei
     * @param profile Profilname
     * @param style   Belegung
     * @throws IOException bei Schreibfehlern
     */
    public static void saveStyle(Path file, String profile, Style style) throws IOException {
        Map<String, Style> styles = readStyles(file);
        styles.put(profile, style);
        Files.writeString(file, new Gson().toJson(styles), StandardCharsets.UTF_8);
    }

    private static Map<String, Style> readStyles(Path file) throws IOException {
        if (!Files.exists(file)) {
            return new TreeMap<>();
        }
        Map<String, Style> styles = new Gson().fromJson(Files.readString(file, StandardCharsets.UTF_8),
                new TypeToken<TreeMap<String, Style>>() { }.getType());
        return styles == null ? new TreeMap<>() : styles;
    }

    /**
     * Liefert den Modus.
     *
     * @return Modus (bei Emacs immer {@link Mode#INSERT})
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Liefert die angefangene Ex-Befehlszeile.
     *
     * @return Text ohne Doppelpunkt
     */
    public String commandLine() {
        return command.toString();
    }

    /**
     * Setzt die Aktion für {@code :w}.
     *
     * @param action Speichern
     */
    public void onWrite(Runnable action) {
        writeAction = Objects.requireNonNull(action, "action");
    }

    @Override
    public boolean keyPressed(int key, int mods) {
        swallowChar = false;
        if (style == Style.EMACS) {
            return emacsKey(key, mods);
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (mode == Mode.VISUAL) {
                editor.setSelection(editor.caret(), editor.caret());
            }
            mode = Mode.NORMAL;
            pending = "";
            command.setLength(0);
            return true;
        }
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (mode == Mode.EX) {
            if (enter) {
                execute(command.toString());
                command.setLength(0);
                mode = Mode.NORMAL;
            } else if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (command.length() == 0) {
                    mode = Mode.NORMAL;
                } else {
                    command.setLength(command.length() - 1);
                }
            }
            return true;
        }
        return mode != Mode.INSERT && (enter || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE);
    }

    @Override
    public boolean charTyped(char ch) {
        if (style == Style.EMACS) {
            boolean swallow = swallowChar;
            swallowChar = false;
            return swallow;
        }
        switch (mode) {
            case INSERT -> {
                return false;
            }
            case EX -> command.append(ch);
            case NORMAL -> normal(ch);
            case VISUAL -> visual(ch);
        }
        return true;
    }

    private void normal(char ch) {
        String keys = pending + ch;
        pending = "";
        String text = editor.getText();
        int caret = editor.caret();
        if (keys.length() == 1 && "dcyg".indexOf(ch) >= 0) {
            pending = keys;
            return;
        }
        if (keys.length() > 1 && "dcy".indexOf(keys.charAt(0)) >= 0) {
            if (keys.length() == 2 && keys.charAt(1) == 'i') {
                pending = keys;
                return;
            }
            operator(keys.charAt(0), keys.substring(1));
            return;
        }
        int target = motion(keys, text, caret);
        if (target >= 0) {
            editor.setSelection(target, target);
            return;
        }
        switch (ch) {
            case 'i' -> insertMode(caret);
            case 'a' -> insertMode(Math.min(lineEnd(text, caret), caret + 1));
            case 'I' -> insertMode(firstNonBlank(text, caret));
            case 'A' -> insertMode(lineEnd(text, caret));
            case 'o' -> openLine(lineEnd(text, caret), "\n" + indent(text, caret), 0);
            case 'O' -> openLine(lineStart(text, caret), indent(text, caret) + "\n", 1);
            case 'x' -> {
                if (caret < lineEnd(text, caret)) {
                    changes.push(editor.undoDepth());
                    delete(caret, caret + 1);
                }
            }
            case 'p' -> paste(text, caret);
            case 'u' -> undoChange();
            case 'v' -> {
                mode = Mode.VISUAL;
                editor.setSelection(caret, caret);
            }
            case ':' -> mode = Mode.EX;
            default -> {
                // Unbekannte Befehle werden ignoriert.
            }
        }
    }

    private void visual(char ch) {
        String text = editor.getText();
        int caret = editor.caret();
        int anchor = editor.anchor();
        int target = motion(pending + ch, text, caret);
        pending = "";
        if (target >= 0) {
            editor.setSelection(anchor, target);
            return;
        }
        if (ch == 'g') {
            pending = "g";
            return;
        }
        int from = Math.min(anchor, caret);
        int to = Math.min(text.length(), Math.max(anchor, caret) + 1);
        if (ch == 'y' || ch == 'd' || ch == 'x' || ch == 'c') {
            register = text.substring(from, to);
            if (ch != 'y') {
                changes.push(editor.undoDepth());
                delete(from, to);
            } else {
                editor.setSelection(from, from);
            }
            mode = ch == 'c' ? Mode.INSERT : Mode.NORMAL;
        } else if (ch == 'v') {
            editor.setSelection(caret, caret);
            mode = Mode.NORMAL;
        }
    }

    private void operator(char op, String object) {
        String text = editor.getText();
        int caret = editor.caret();
        int from = caret;
        int to;
        if (object.equals(String.valueOf(op))) {
            from = lineStart(text, caret);
            to = Math.min(text.length(), lineEnd(text, caret) + 1);
            if (op == 'c') {
                from = firstNonBlank(text, caret);
                to = lineEnd(text, caret);
            }
        } else if (object.equals("i\"")) {
            int[] quotes = quotes(text, caret);
            if (quotes == null) {
                return;
            }
            from = quotes[0] + 1;
            to = quotes[1];
        } else if (object.equals("iw")) {
            to = caret;
            while (from > 0 && isWord(text.charAt(from - 1))) {
                from--;
            }
            while (to < text.length() && isWord(text.charAt(to))) {
                to++;
            }
        } else {
            int target = motion(object, text, caret);
            if (target < 0) {
                return;
            }
            if (object.equals("$") || object.equals("e")) {
                target = object.equals("e") ? Math.min(text.length(), target + 1) : target;
            }
            from = Math.min(caret, target);
            to = Math.max(caret, target);
        }
        register = text.substring(from, to);
        if (op == 'y') {
            return;
        }
        changes.push(editor.undoDepth());
        delete(from, to);
        if (op == 'c') {
            mode = Mode.INSERT;
        }
    }

    /** Zielposition einer Bewegung oder {@code -1}, wenn {@code keys} keine Bewegung ist. */
    private static int motion(String keys, String text, int caret) {
        return switch (keys) {
            case "h" -> Math.max(lineStart(text, caret), caret - 1);
            case "l" -> Math.min(lineEnd(text, caret), caret + 1);
            case "j" -> vertical(text, caret, 1);
            case "k" -> vertical(text, caret, -1);
            case "0" -> lineStart(text, caret);
            case "$" -> lineEnd(text, caret);
            case "w" -> nextWord(text, caret);
            case "b" -> previousWord(text, caret);
            case "e" -> wordEnd(text, caret);
            case "gg" -> 0;
            case "G" -> lineStart(text, text.length());
            default -> -1;
        };
    }

    private boolean emacsKey(int key, int mods) {
        boolean control = (mods & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean meta = (mods & GLFW.GLFW_MOD_ALT) != 0;
        if (!control && !meta) {
            return false;
        }
        String text = editor.getText();
        int caret = editor.caret();
        int target = -1;
        if (control) {
            switch (key) {
                case GLFW.GLFW_KEY_F -> target = Math.min(text.length(), caret + 1);
                case GLFW.GLFW_KEY_B -> target = Math.max(0, caret - 1);
                case GLFW.GLFW_KEY_N -> target = vertical(text, caret, 1);
                case GLFW.GLFW_KEY_P -> target = vertical(text, caret, -1);
                case GLFW.GLFW_KEY_A -> target = lineStart(text, caret);
                case GLFW.GLFW_KEY_E -> target = lineEnd(text, caret);
                case GLFW.GLFW_KEY_D -> delete(caret, Math.min(text.length(), caret + 1));
                case GLFW.GLFW_KEY_K -> {
                    int end = lineEnd(text, caret);
                    int to = end == caret ? Math.min(text.length(), end + 1) : end;
                    register = text.substring(caret, to);
                    delete(caret, to);
                }
                case GLFW.GLFW_KEY_Y -> editor.insert(register);
                case GLFW.GLFW_KEY_SLASH -> editor.undo();
                default -> {
                    return false;
                }
            }
        } else if (key == GLFW.GLFW_KEY_F) {
            target = wordEnd(text, Math.max(0, caret - 1)) + 1;
            target = Math.min(text.length(), target);
        } else if (key == GLFW.GLFW_KEY_B) {
            target = previousWord(text, caret);
        } else {
            return false;
        }
        if (target >= 0) {
            editor.setSelection(target, target);
        }
        swallowChar = true;
        return true;
    }

    private void insertMode(int caret) {
        changes.push(editor.undoDepth());
        editor.setSelection(caret, caret);
        mode = Mode.INSERT;
    }

    private void openLine(int at, String inserted, int back) {
        changes.push(editor.undoDepth());
        editor.setSelection(at, at);
        editor.insert(inserted);
        editor.setSelection(editor.caret() - back, editor.caret() - back);
        mode = Mode.INSERT;
    }

    private void paste(String text, int caret) {
        if (register.isEmpty()) {
            return;
        }
        changes.push(editor.undoDepth());
        int at = register.endsWith("\n") ? Math.min(text.length(), lineEnd(text, caret) + 1)
                : Math.min(lineEnd(text, caret), caret + 1);
        editor.setSelection(at, at);
        editor.insert(register);
    }

    /** Eine Vim-Änderung (z. B. Löschen samt folgender Eingabe) wird als Ganzes zurückgenommen. */
    private void undoChange() {
        Integer mark = changes.poll();
        if (mark == null) {
            editor.undo();
            return;
        }
        while (editor.undoDepth() > mark && editor.undo()) {
            // weiter bis zum Stand vor der Änderung
        }
    }

    private void delete(int from, int to) {
        editor.setSelection(from, to);
        if (from != to) {
            editor.insert("");
        }
    }

    private void execute(String line) {
        if (line.equals("w")) {
            writeAction.run();
            return;
        }
        boolean all = line.startsWith("%s");
        String rest = all ? line.substring(2) : line.startsWith("s") ? line.substring(1) : "";
        if (rest.length() < 2 || Character.isLetterOrDigit(rest.charAt(0))) {
            return;
        }
        String delimiter = Pattern.quote(rest.substring(0, 1));
        String[] parts = rest.substring(1).split("(?<!\\\\)" + delimiter, -1);
        if (parts.length < 2 || parts[0].isEmpty()) {
            return;
        }
        boolean global = parts.length > 2 && parts[2].contains("g");
        try {
            Pattern pattern = Pattern.compile(parts[0]);
            String replacement = Matcher.quoteReplacement(parts[1]);
            String text = editor.getText();
            int from = all ? 0 : lineStart(text, editor.caret());
            int to = all ? text.length() : lineEnd(text, editor.caret());
            String[] lines = text.substring(from, to).split("\n", -1);
            for (int i = 0; i < lines.length; i++) {
                Matcher matcher = pattern.matcher(lines[i]);
                lines[i] = global ? matcher.replaceAll(replacement) : matcher.replaceFirst(replacement);
            }
            changes.push(editor.undoDepth());
            editor.setSelection(from, to);
            editor.insert(String.join("\n", lines));
        } catch (PatternSyntaxException ex) {
            // Ungültiges Muster: Text bleibt unverändert.
        }
    }

    private static int lineStart(String text, int offset) {
        return offset == 0 ? 0 : text.lastIndexOf('\n', offset - 1) + 1;
    }

    private static int lineEnd(String text, int offset) {
        int end = text.indexOf('\n', offset);
        return end < 0 ? text.length() : end;
    }

    private static int firstNonBlank(String text, int offset) {
        int i = lineStart(text, offset);
        while (i < text.length() && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        return i;
    }

    private static String indent(String text, int offset) {
        return text.substring(lineStart(text, offset), firstNonBlank(text, offset));
    }

    private static int vertical(String text, int caret, int delta) {
        int start = lineStart(text, caret);
        int column = caret - start;
        if (delta > 0) {
            int end = lineEnd(text, caret);
            if (end == text.length()) {
                return caret;
            }
            return Math.min(lineEnd(text, end + 1), end + 1 + column);
        }
        if (start == 0) {
            return caret;
        }
        int previous = lineStart(text, start - 1);
        return Math.min(start - 1, previous + column);
    }

    private static boolean isWord(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static int nextWord(String text, int i) {
        while (i < text.length() && isWord(text.charAt(i))) {
            i++;
        }
        while (i < text.length() && !isWord(text.charAt(i))) {
            i++;
        }
        return i;
    }

    private static int previousWord(String text, int i) {
        while (i > 0 && !isWord(text.charAt(i - 1))) {
            i--;
        }
        while (i > 0 && isWord(text.charAt(i - 1))) {
            i--;
        }
        return i;
    }

    private static int wordEnd(String text, int i) {
        i++;
        while (i < text.length() && !isWord(text.charAt(i))) {
            i++;
        }
        while (i + 1 < text.length() && isWord(text.charAt(i + 1))) {
            i++;
        }
        return Math.min(i, text.length());
    }

    /** Anführungszeichenpaar der Cursorzeile, das den Cursor enthält oder als nächstes folgt. */
    private static int[] quotes(String text, int caret) {
        int end = lineEnd(text, caret);
        int open = -1;
        for (int i = lineStart(text, caret); i < end; i++) {
            if (text.charAt(i) == '"' && (i == 0 || text.charAt(i - 1) != '\\')) {
                if (open < 0) {
                    open = i;
                } else if (i >= caret) {
                    return new int[] {open, i};
                } else {
                    open = -1;
                }
            }
        }
        return null;
    }
}
