package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Koppelt das Scrollen zweier Editor-Ansichten ({@code #1253}), wahlweise über den Zeilenabstand oder über
 * übereinstimmende {@code label}-/Say-Anker.
 *
 * <p>Im Anker-Modus werden Übersetzungsblöcke ({@code translate <sprache> <id>:} mit Originalkommentar bzw.
 * {@code old}-Zeilen) den Say-Zeilen des Originals zugeordnet.</p>
 */
public final class LockScrollLink {

    /** Kopplungsart. */
    public enum Mode {
        /** Fester Abstand der Zeilennummern. */
        LINE,
        /** Übereinstimmende Anker. */
        ANCHOR
    }

    /**
     * Ein Anker.
     *
     * @param line Zeile ab {@code 0}
     * @param key  Schlüssel, der in beiden Dokumenten denselben Block bezeichnet
     */
    public record Anchor(int line, String key) {
    }

    private static final Pattern LABEL = Pattern.compile("^\\s*label\\s+(\\w+)");
    private static final Pattern SAY = Pattern.compile(
            "^\\s*(?:(?!old\\b|new\\b)\\w+\\s+)?\"((?:[^\"\\\\]|\\\\.)*)\"\\s*(?::|->.*)?$");
    private static final Pattern OLD = Pattern.compile("^\\s*old\\s+\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern COMMENT = Pattern.compile("^\\s*#\\s*(?:\\w+\\s+)?\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final SplitEditorPane left;
    private final SplitEditorPane right;
    private Mode mode = Mode.ANCHOR;
    private boolean enabled;
    private boolean syncing;
    private int lineOffset;

    /**
     * Verbindet zwei Ansichten; die Kopplung ist zunächst aus.
     *
     * @param left  linke Ansicht
     * @param right rechte Ansicht
     */
    public LockScrollLink(SplitEditorPane left, SplitEditorPane right) {
        this.left = Objects.requireNonNull(left, "left");
        this.right = Objects.requireNonNull(right, "right");
        left.onScroll(() -> sync(left, right, lineOffset));
        right.onScroll(() -> sync(right, left, -lineOffset));
    }

    /**
     * Schaltet die Kopplung um; beim Einschalten wird der aktuelle Zeilenabstand gemerkt.
     *
     * @return {@code true}, wenn jetzt gekoppelt
     */
    public boolean toggle() {
        enabled = !enabled;
        if (enabled) {
            lineOffset = right.firstVisibleLine() - left.firstVisibleLine();
            sync(left, right, lineOffset);
        }
        return enabled;
    }

    /**
     * Setzt die Kopplungsart.
     *
     * @param value Art
     */
    public void setMode(Mode value) {
        mode = Objects.requireNonNull(value, "value");
    }

    /**
     * Liefert die Anker eines Skripts.
     *
     * @param text Quelltext
     * @return Anker in Zeilenreihenfolge
     */
    public static List<Anchor> anchors(String text) {
        List<String> lines = text.lines().toList();
        List<Anchor> anchors = new ArrayList<>();
        Map<String, Integer> seen = new HashMap<>();
        int blockLine = -1;
        boolean strings = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.startsWith("translate ")) {
                strings = line.strip().endsWith(" strings:");
                blockLine = i;
                continue;
            }
            if (blockLine >= 0 && !line.isBlank() && !Character.isWhitespace(line.charAt(0))
                    && !line.startsWith("#") && !line.startsWith("//")) {
                blockLine = -1;
            }
            Matcher m;
            if (blockLine >= 0) {
                m = (strings ? OLD : COMMENT).matcher(line);
                if (m.find()) {
                    add(anchors, seen, strings ? i : blockLine, "say:" + m.group(1));
                }
            } else if ((m = LABEL.matcher(line)).find()) {
                add(anchors, seen, i, "label:" + m.group(1));
            } else if ((m = SAY.matcher(line)).find()) {
                add(anchors, seen, i, "say:" + m.group(1));
            }
        }
        return anchors;
    }

    private static void add(List<Anchor> anchors, Map<String, Integer> seen, int line, String key) {
        int occurrence = seen.merge(key, 1, Integer::sum);
        anchors.add(new Anchor(line, key + "#" + occurrence));
    }

    private void sync(SplitEditorPane from, SplitEditorPane to, int offset) {
        if (!enabled || syncing) {
            return;
        }
        syncing = true;
        try {
            int top = from.firstVisibleLine();
            int target = mode == Mode.LINE ? top + offset : anchorTarget(from, to, top);
            if (target >= 0 || mode == Mode.LINE) {
                to.scrollTo(to.scrollX(), Math.max(0, target) * (double) SplitEditorPane.LINE_HEIGHT);
            }
        } finally {
            syncing = false;
        }
    }

    private static int anchorTarget(SplitEditorPane from, SplitEditorPane to, int top) {
        PieceTable source = from.document().table();
        Map<String, Integer> targets = new HashMap<>();
        anchors(to.document().table().text()).forEach(a -> targets.put(a.key(), a.line()));
        int result = -1;
        for (Anchor a : anchors(source.text())) {
            String key = targets.containsKey(a.key()) ? a.key()
                    : a.key().substring(0, a.key().lastIndexOf('#')) + "#1";
            Integer line = targets.get(key);
            if (line == null) {
                continue;
            }
            if (a.line() > top) {
                return result >= 0 ? result : line;
            }
            result = line;
        }
        return result;
    }
}
