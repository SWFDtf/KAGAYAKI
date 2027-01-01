package de.swfdtf.tools;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RaggednessAnalyzer;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.IcuMessageFormatter;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.GlyphPickerPopup;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Übersetzungs-Ansicht im Studio ({@code #2747}), im Studio-Modus mit Shift+F4: Zeilenliste, Quelle und Ziel
 * nebeneinander, Vorschau der Dialogbox, Vorschläge und Glossar ({@code #2699}), Steuerzeichen ({@code #2749}),
 * ICU-Proben ({@code #2751}), Lesezeit ({@code #2776}) und Satzbild ({@code #2718}).
 */
public final class LocReviewWorkspace extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "loc_review";

    /** Breite und Schriftgröße der Dialogbox, gegen die geprüft wird. */
    private static final float BOX_WIDTH = 900;
    private static final float BOX_FONT = 28;
    private static final int BOX_LINES = 3;
    private static final int LIST_ROWS = 15;
    private static final int[] COUNTS = {0, 1, 2, 5, 21, 100};
    private static final String[] GENDERS = {"female", "male", "other"};
    private static final String[][] CONTROLS = {{"LRM", "\u200E"}, {"RLM", "\u200F"}, {"LRI", "\u2066"},
        {"RLI", "\u2067"}, {"PDI", "\u2069"}, {"SHY", "\u00AD"}, {"NBSP", "\u00A0"}};

    private final Path root;
    private final Fixed panel = new Fixed();
    private final List<TextButton> list = new ArrayList<>();
    private final TextWidget source = label(22);
    private final TextInput target = new TextInput("", null);
    private final TextWidget badges = label(18);
    private final TextWidget preview = label(BOX_FONT);
    private final TextWidget metrics = label(18);
    private final List<TextButton> suggestionButtons = new ArrayList<>();
    private final TextWidget diff = label(18);
    private final TextWidget glossary = label(18);
    private final TextWidget comments = label(18);
    private final TextButton countButton;
    private final TextButton genderButton;
    private final TextButton badgeButton;
    private final TextButton languageButton;
    private final FontManager fonts = new FontManager();
    private final GlyphPickerPopup picker = new GlyphPickerPopup(520, this::insert);
    private LocalizationWorkspace workspace;
    private List<TranslationFuzzyIndex.Suggestion> suggestions = List.of();
    private String language = "";
    private int selected;
    private int count = 1;
    private int gender;
    private boolean showBadges;

    /**
     * Erzeugt die Ansicht; das Projekt wird beim ersten Öffnen gelesen.
     *
     * @param session laufende Sitzung
     * @param screens Screen-Stapel
     */
    public LocReviewWorkspace(ScriptSession session, ScreenManager screens) {
        this(session.getEngineApi().getConfig().projectDir(), screens);
    }

    LocReviewWorkspace(Path root, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.root = root;
        panel.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        for (int i = 0; i < LIST_ROWS; i++) {
            int offset = i - LIST_ROWS / 2;
            list.add(button("", 20, 80 + i * 52, 420, () -> select(selected + offset)));
        }
        languageButton = button("", 20, 20, 420, this::nextLanguage);
        add(source, 460, 20, 900, 150);
        target.setMultiline(true);
        target.setOnChanged(text -> changed());
        add(target, 460, 180, 900, 150);
        for (int i = 0; i < CONTROLS.length; i++) {
            String[] control = CONTROLS[i];
            button(control[0], 460 + i * 104, 340, 96, () -> insert(control[1]));
        }
        badgeButton = button("", 460 + CONTROLS.length * 104, 340, 170, () -> {
            showBadges = !showBadges;
            refreshText();
        });
        add(badges, 460, 392, 900, 60);
        Fixed box = new Fixed();
        box.setBackgroundColorHex(ThemePalette.ACTIVE_SELECTED);
        add(box, 450, 462, BOX_WIDTH + 20, 180);
        add(preview, 460, 472, BOX_WIDTH, 160);
        add(metrics, 460, 652, 900, 90);
        countButton = button("", 460, 750, 220, () -> {
            count = (count + 1) % COUNTS.length;
            refreshText();
        });
        genderButton = button("", 690, 750, 220, () -> {
            gender = (gender + 1) % GENDERS.length;
            refreshText();
        });
        for (int i = 0; i < 3; i++) {
            int index = i;
            suggestionButtons.add(button("", 1380, 80 + i * 52, 520, () -> apply(index)));
        }
        add(diff, 1380, 244, 520, 160);
        add(glossary, 1380, 414, 520, 180);
        add(comments, 1380, 604, 520, 200);
        button("Speichern", 460, 1000, 220, this::save);
        button("Nächste offene (Alt+↓)", 690, 1000, 320, () -> jump(1));
        button("Hinweise neu laden", 1020, 1000, 260, this::reload);
        button("Schließen", 1290, 1000, 200, () -> screens.hideScreen(SCREEN_NAME));
        button("Lektorenpaket", 1500, 1000, 200, this::exportPack);
        button("Sonderzeichen", 1710, 1000, 190, () -> picker.show(!picker.isVisible()));
        add(picker, 1380, 812, 520, GlyphPickerPopup.HEIGHT);
        setRoot(panel);
        addKeyBinding(GLFW.GLFW_KEY_DOWN, GLFW.GLFW_MOD_ALT, () -> jump(1));
        addKeyBinding(GLFW.GLFW_KEY_UP, GLFW.GLFW_MOD_ALT, () -> jump(-1));
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    private static TextWidget label(float size) {
        TextWidget widget = new TextWidget("");
        widget.setFontSize(size);
        widget.setColorHex(ThemePalette.TEXT_PRIMARY);
        return widget;
    }

    private void add(de.swfdtf.ui.UiNode node, float x, float y, float width, float height) {
        node.setPreferredSize(width, height);
        panel.addChildAt(node, x, y, width, height);
    }

    private TextButton button(String text, float x, float y, float width, Runnable action) {
        TextButton button = new TextButton(text, action);
        button.setFontSize(18);
        add(button, x, y, width, 44);
        return button;
    }

    @Override
    public void onShow() {
        if (workspace == null) {
            List<String> languages = languages();
            open(languages.isEmpty() ? "english" : languages.get(0));
        }
        super.onShow();
    }

    private List<String> languages() {
        return de.swfdtf.parser.ProjectScanner.scan(root).translations().stream()
                .map(block -> block.language()).distinct().sorted().toList();
    }

    private void nextLanguage() {
        List<String> languages = languages();
        if (!languages.isEmpty()) {
            save();
            open(languages.get((languages.indexOf(language) + 1) % languages.size()));
        }
    }

    /**
     * Öffnet eine Zielsprache und springt zur ersten offenen Zeile.
     *
     * @param targetLanguage Name des {@code translate}-Blocks
     */
    public void open(String targetLanguage) {
        try {
            workspace = LocalizationWorkspace.open(root, targetLanguage);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        language = targetLanguage;
        select(workspace.rows().isEmpty() ? 0 : workspace.nextOpen(workspace.rows().size() - 1, 1));
    }

    /**
     * Wählt eine Zeile; die Liste rückt sie in die Mitte.
     *
     * @param index Zeile, wird begrenzt
     */
    public void select(int index) {
        List<LocalizationWorkspace.Row> rows = workspace.rows();
        languageButton.setText("Sprache: " + language);
        if (rows.isEmpty()) {
            return;
        }
        selected = Math.clamp(index, 0, rows.size() - 1);
        target.setText(rows.get(selected).target());
        suggestions = workspace.suggestions(selected);
        refreshList();
        refreshSuggestions();
        refreshText();
    }

    private void jump(int step) {
        select(workspace.nextOpen(selected, step));
    }

    private void refreshList() {
        List<LocalizationWorkspace.Row> rows = workspace.rows();
        for (int i = 0; i < LIST_ROWS; i++) {
            int at = selected + i - LIST_ROWS / 2;
            TextButton button = list.get(i);
            button.setVisible(at >= 0 && at < rows.size());
            if (button.isVisible()) {
                LocalizationWorkspace.Row row = rows.get(at);
                String mark = switch (row.status()) {
                    case OPEN -> "○ ";
                    case DRAFT -> "✎ ";
                    case DONE -> "✓ ";
                };
                String text = row.speaker() + ": " + row.source().replaceAll("\\{[^{}]*}", "");
                button.setText(mark + (row.comments().isEmpty() ? "" : "! ")
                        + TokenDiff.escape(text.length() > 34 ? text.substring(0, 33) + "…" : text));
                button.setSelected(at == selected);
            }
        }
    }

    private void refreshSuggestions() {
        for (int i = 0; i < suggestionButtons.size(); i++) {
            TextButton button = suggestionButtons.get(i);
            button.setVisible(i < suggestions.size());
            if (button.isVisible()) {
                String text = suggestions.get(i).translation();
                button.setText(suggestions.get(i).score() + " %  "
                        + TokenDiff.escape(text.length() > 40 ? text.substring(0, 39) + "…" : text));
            }
        }
        LocalizationWorkspace.Row row = workspace.rows().get(selected);
        diff.setText(suggestions.isEmpty() ? ""
                : TokenDiff.markup(TokenDiff.diff(suggestions.get(0).source(), row.source())));
        String code = language.toLowerCase(Locale.ROOT).startsWith("ger") || language.startsWith("deu") ? "de"
                : language.substring(0, Math.min(2, language.length()));
        glossary.setText(workspace.terms(selected, "de", code).entrySet().stream()
                .map(e -> TokenDiff.escape(e.getKey() + " → " + e.getValue())).collect(Collectors.joining("\n")));
        comments.setText(row.comments().stream().map(c -> "! " + TokenDiff.escape(c))
                .collect(Collectors.joining("\n")));
    }

    /**
     * Übernimmt einen Vorschlag als Entwurf.
     *
     * @param index Nummer des Vorschlags
     */
    public void apply(int index) {
        if (index < suggestions.size()) {
            target.setText(suggestions.get(index).translation());
            changed();
        }
    }

    private void insert(String control) {
        String text = target.getText();
        int cursor = target.getCursorIndex();
        target.setText(text.substring(0, cursor) + control + text.substring(cursor));
        target.setCursorIndex(cursor + control.length());
        changed();
    }

    private void changed() {
        workspace.edit(selected, target.getText());
        refreshList();
        refreshText();
    }

    /** Beispielwerte für die ICU-Variablen des Texts. */
    private String sample(String text) {
        Map<String, Object> values = new LinkedHashMap<>();
        LocalizationWorkspace.variables(text).forEach((name, kind) -> values.put(name,
                kind.equals("select") ? GENDERS[gender] : (Object) COUNTS[count]));
        return IcuMessageFormatter.format(text, language, values::get);
    }

    private void refreshText() {
        LocalizationWorkspace.Row row = workspace.rows().get(selected);
        source.setText(TokenDiff.escape(row.speaker() + "\n" + row.source()));
        String shown = sample(row.target().isBlank() ? row.source() : row.target());
        preview.setText(shown);
        countButton.setText("count = " + COUNTS[count]);
        genderButton.setText("gender = " + GENDERS[gender]);
        badgeButton.setText("Zeichen " + (showBadges ? "sichtbar" : "verborgen"));
        String marked = TokenDiff.escape(row.target());
        for (String[] control : CONTROLS) {
            marked = marked.replace(control[1], "{color=#ff9800}‹" + control[0] + "›{/color}");
        }
        badges.setText(showBadges ? marked : "");
        metrics.setText(metrics(shown));
    }

    private String metrics(String text) {
        StyledTextLayout layout = new StyledTextLayout(TextTagParser.parse(text), fonts, BOX_WIDTH, BOX_FONT, 1.15f,
                "#FFFFFF", false);
        String plain = layout.getRichText().plainText();
        int syllables = (int) java.util.regex.Pattern.compile("(?iu)[aeiouyäöüàáâèéêìíîòóôùúû]+").matcher(plain)
                .results().count();
        RaggednessAnalyzer.Result shape = RaggednessAnalyzer.analyze(layout, BOX_WIDTH);
        StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "%d Zeichen · %d Silben · %.1f s · %d Zeilen",
                plain.length(), syllables, plain.length() / 15.0, shape.lines()));
        if (shape.lines() > BOX_LINES) {
            out.append("\n{color=#f44336}Passt nicht in ").append(BOX_LINES).append(" Zeilen{/color}");
        }
        if (shape.widow()) {
            out.append("\n{color=#ff9800}Einzelnes Wort in der letzten Zeile{/color}");
        }
        if (shape.orphan()) {
            out.append("\n{color=#ff9800}Einzelnes Wort in der ersten Zeile{/color}");
        }
        return out.toString();
    }

    private void exportPack() {
        try {
            save();
            PortableLqaPack.export(workspace, root, root.resolve("lqa-" + language + ".html"));
        } catch (IOException ex) {
            metrics.setText("{color=#f44336}" + TokenDiff.escape(ex.getMessage()) + "{/color}");
        }
    }

    /** Zeichenpalette, für Tests. */
    GlyphPickerPopup picker() {
        return picker;
    }

    private void save() {
        try {
            if (workspace != null) {
                workspace.save();
            }
        } catch (IOException ex) {
            metrics.setText("{color=#f44336}" + TokenDiff.escape("Nicht gespeichert: " + ex.getMessage())
                    + "{/color}");
        }
    }

    private void reload() {
        try {
            Path incoming = root.resolve(LocalizationWorkspace.COMMENTS_FILE);
            if (Files.exists(incoming)) {
                workspace.loadComments();
            }
            select(selected);
        } catch (IOException ex) {
            metrics.setText("{color=#f44336}" + TokenDiff.escape(ex.getMessage()) + "{/color}");
        }
    }

    /** Arbeitsstand, für Tests.
     * @return Stand oder {@code null} vor dem ersten Öffnen */
    LocalizationWorkspace workspace() {
        return workspace;
    }

    /** Zeilenindex, für Tests. */
    int selected() {
        return selected;
    }

    /** Eingabefeld, für Tests. */
    TextInput target() {
        return target;
    }

    /** Vorschautext, für Tests. */
    String previewText() {
        return preview.getSourceText();
    }

    /** Messzeile, für Tests. */
    String metricsText() {
        return metrics.getSourceText();
    }

    /** Badge-Zeile, für Tests. */
    String badgeText() {
        return badges.getSourceText();
    }

    /** Eingabe wie vom Autor getippt. */
    void type(String text) {
        target.setText(text);
        changed();
    }

    /** Lage der Dialogbox, für Tests. */
    Rect2f previewBounds() {
        return preview.getBounds();
    }
}
