package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Schublade mit fertigen Flexbox-/Grid-Mustern und den zuletzt kopierten Widget-Blöcken ({@code #1982}). Ein Klick
 * fügt den Block als eigene Zeilen an der Cursorposition ein, eingerückt wie die Umgebung.
 */
public final class UiSnippetHistoryDrawer extends VBox {

    /** Höchstzahl gemerkter Blöcke. */
    public static final int HISTORY_LIMIT = 25;

    /** Fertige Muster: Titel und Block. */
    public static final List<List<String>> PATTERNS = List.of(
            List.of("Flexbox-Zeile", """
                    flexbox:
                        direction row
                        textbutton "A" action Return()
                        textbutton "B" action Return()"""),
            List.of("Flexbox-Spalte", """
                    flexbox:
                        direction column
                        text "Titel"
                        textbutton "Weiter" action Return()"""),
            List.of("Grid 2x2", """
                    grid 2 2:
                        textbutton "1" action Return()
                        textbutton "2" action Return()
                        textbutton "3" action Return()
                        textbutton "4" action Return()"""));

    private static final Pattern WIDGET = Pattern.compile(
            "(vbox|hbox|grid|cssgrid|flexbox|fixed|frame|window|viewport|vpgrid|text|textbutton|button|imagebutton"
                    + "|bar|vbar|slider|input|imagemap)\\b[\\s\\S]*");

    private final Supplier<TextInput> editor;
    private final List<String> history = new ArrayList<>();
    private final VBox entries = new VBox();
    private String lastSeen = "";

    /**
     * Erzeugt die Schublade.
     *
     * @param editor Ziel-Editor oder {@code null}, wenn keiner offen ist
     */
    public UiSnippetHistoryDrawer(Supplier<TextInput> editor) {
        this.editor = Objects.requireNonNull(editor, "editor");
        setSpacing(4.0f);
        entries.setSpacing(4.0f);
        addChild(UiMediaSupport.createTitleText("Snippets", 16.0f));
        addChild(entries);
        rebuild();
    }

    /**
     * Übernimmt einen Inhalt der Zwischenablage, wenn er neu ist und wie ein Widget-Block aussieht.
     *
     * @param copied Zwischenablage
     */
    public void observeClipboard(String copied) {
        if (copied == null || copied.equals(lastSeen)) {
            return;
        }
        lastSeen = copied;
        String block = copied.stripIndent().strip();
        if (!WIDGET.matcher(block).matches()) {
            return;
        }
        history.remove(block);
        history.add(0, block);
        if (history.size() > HISTORY_LIMIT) {
            history.remove(history.size() - 1);
        }
        rebuild();
    }

    /**
     * Gemerkte Blöcke, neueste zuerst.
     *
     * @return Kopie
     */
    public List<String> history() {
        return List.copyOf(history);
    }

    /**
     * Fügt einen Block an der Cursorposition ein.
     *
     * @param block Block ohne Einrückung
     * @return ob ein Editor offen war
     */
    public boolean insert(String block) {
        TextInput target = editor.get();
        if (target == null) {
            return false;
        }
        String text = target.getText();
        int cursor = target.getCursorIndex();
        int start = text.lastIndexOf('\n', cursor - 1) + 1;
        int end = text.indexOf('\n', cursor);
        end = end < 0 ? text.length() : end;
        boolean blank = text.substring(start, end).isBlank();
        // Auf einer Leerzeile zählt die letzte Zeile darüber; nach einem ':' eine Stufe tiefer.
        String reference = blank ? text.substring(0, start).stripTrailing() : text.substring(0, end);
        String line = reference.substring(reference.lastIndexOf('\n') + 1);
        int indent = line.length() - line.stripLeading().length() + (line.stripTrailing().endsWith(":") ? 4 : 0);
        String inserted = block.indent(indent).stripTrailing();
        String head = blank ? text.substring(0, start) : text.substring(0, end) + "\n";
        String tail = text.substring(end);
        target.setText(head + inserted + tail);
        target.setCursorIndex(head.length() + inserted.length());
        return true;
    }

    private void rebuild() {
        entries.clearChildren();
        for (List<String> pattern : PATTERNS) {
            add(pattern.get(0), pattern.get(1));
        }
        for (String block : history) {
            add(block.lines().findFirst().orElse(""), block);
        }
    }

    private void add(String title, String block) {
        TextButton button = UiMediaSupport.createActionButton(
                title.replace("[", "[[").replace("{", "{{"), 520.0f, 30.0f, () -> insert(block));
        button.setId("snippet-" + entries.getChildren().size());
        entries.addChild(button);
    }
}
