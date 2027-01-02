package de.swfdtf.tools;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.GlyphPickerPopup;
import de.swfdtf.ui.RichCodeTextArea;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.SmartCodeTextArea;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Skript-Editor im Studio (Umschalt+F6): {@code .vjava}-Dateien bearbeiten, mit Vorschlägen für Text-Tags und
 * ICU-Gerüste in offenen Klammern ({@code #2786}, auch Strg+Leertaste) und der Zeichenpalette
 * ({@code #2775}, Strg+Umschalt+G). Strg+S speichert.
 */
public final class VJavaEditorScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "vjava_editor";

    private static final int FILE_ROWS = 18;
    private static final int HIT_ROWS = 6;

    private final Path root;
    private final VJavaAutocompleteEngine engine = new VJavaAutocompleteEngine();
    private final SmartCodeTextArea code = new SmartCodeTextArea();
    private final GlyphPickerPopup picker = new GlyphPickerPopup(520, this::insertAtCaret);
    private final TextWidget status = new TextWidget("");
    private final List<TextButton> fileButtons = new ArrayList<>();
    private final List<TextButton> hitButtons = new ArrayList<>();
    private List<Path> files = List.of();
    private List<VJavaAutocompleteEngine.Suggestion> hits = List.of();
    private VJavaAst.ProjectAst project;
    private Path file;

    /**
     * Erzeugt den Editor; das Projekt wird beim Öffnen gelesen.
     *
     * @param session laufende Sitzung
     * @param screens Screen-Stapel
     */
    public VJavaEditorScreen(ScriptSession session, ScreenManager screens) {
        this(session.getEngineApi().getConfig().projectDir(), screens);
    }

    VJavaEditorScreen(Path root, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.root = root;
        Fixed panel = new Fixed();
        panel.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        for (int i = 0; i < FILE_ROWS; i++) {
            int index = i;
            TextButton button = button("", () -> load(index));
            fileButtons.add(button);
            panel.addChildAt(button, 20, 20 + i * 50, 360, 44);
        }
        panel.addChildAt(code, 400, 20, 960, 960);
        for (int i = 0; i < HIT_ROWS; i++) {
            int index = i;
            TextButton button = button("", () -> accept(index));
            button.setVisible(false);
            hitButtons.add(button);
            panel.addChildAt(button, 1380, 20 + i * 50, 520, 44);
        }
        panel.addChildAt(picker, 1380, 340, 520, GlyphPickerPopup.HEIGHT);
        panel.addChildAt(status, 20, 1000, 900, 40);
        panel.addChildAt(button("Speichern", this::save), 940, 1000, 220, 48);
        panel.addChildAt(button("Sonderzeichen", () -> picker.show(!picker.isVisible())), 1180, 1000, 240, 48);
        panel.addChildAt(button("Schließen", () -> screens.hideScreen(SCREEN_NAME)), 1440, 1000, 220, 48);
        status.setFontSize(18);
        status.setColorHex(ThemePalette.TEXT_PRIMARY);
        setRoot(panel);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        // Der Beobachter läuft, bevor die Schreibmarke nachgezogen ist.
        code.setEditListener((offset, removed, inserted) -> suggest(offset + inserted.length(), false));
        code.setKeyInterceptor(new RichCodeTextArea.KeyInterceptor() {
            @Override
            public boolean keyPressed(int key, int mods) {
                boolean control = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
                if (control && key == GLFW.GLFW_KEY_SPACE) {
                    suggest(code.caret(), true);
                } else if (control && key == GLFW.GLFW_KEY_S) {
                    save();
                } else if (control && (mods & GLFW.GLFW_MOD_SHIFT) != 0 && key == GLFW.GLFW_KEY_G) {
                    picker.show(true);
                    code.setFocused(false);
                } else {
                    return false;
                }
                return true;
            }

            @Override
            public boolean charTyped(char ch) {
                return false;
            }
        });
        setVisible(false);
    }

    private static TextButton button(String text, Runnable action) {
        TextButton button = new TextButton(text, action);
        button.setFontSize(18);
        return button;
    }

    /** Liest Projekt und Dateiliste und öffnet die erste Datei. */
    public void open() {
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava")).sorted().limit(FILE_ROWS).toList();
            project = ProjectScanner.scan(root);
        } catch (IOException ex) {
            status.setText(TokenDiff.escape(ex.getMessage()));
        }
        for (int i = 0; i < FILE_ROWS; i++) {
            fileButtons.get(i).setVisible(i < files.size());
            if (i < files.size()) {
                fileButtons.get(i).setText(root.relativize(files.get(i)).toString());
            }
        }
        if (file == null && !files.isEmpty()) {
            load(0);
        }
    }

    @Override
    public void onShow() {
        open();
    }

    private void load(int index) {
        try {
            file = files.get(index);
            code.setText(Files.readString(file, StandardCharsets.UTF_8));
            code.setFocused(true);
            status.setText(root.relativize(file).toString());
        } catch (IOException ex) {
            status.setText(TokenDiff.escape(ex.getMessage()));
        }
    }

    /** Schreibt die offene Datei. */
    void save() {
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file, code.getText(), StandardCharsets.UTF_8);
            status.setText(root.relativize(file) + " gespeichert");
            project = ProjectScanner.scan(root);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void insertAtCaret(String text) {
        code.setFocused(true);
        code.insert(text);
    }

    private String linePrefix(int position) {
        String text = code.getText();
        int caret = Math.min(position, text.length());
        return text.substring(text.lastIndexOf('\n', caret - 1) + 1, caret);
    }

    private void suggest(int caret, boolean asked) {
        String prefix = linePrefix(caret);
        int brace = prefix.lastIndexOf('{');
        boolean open = brace >= 0 && prefix.indexOf('}', brace) < 0;
        hits = asked || open ? engine.suggest(project, prefix) : List.of();
        for (int i = 0; i < HIT_ROWS; i++) {
            hitButtons.get(i).setVisible(i < hits.size());
            if (i < hits.size()) {
                hitButtons.get(i).setText(hits.get(i).text().replace("{", "{{"));
            }
        }
    }

    /** Ersetzt das angefangene Wort durch den Vorschlag. */
    void accept(int index) {
        if (index >= hits.size()) {
            return;
        }
        String text = hits.get(index).text();
        String prefix = linePrefix(code.caret());
        int start = prefix.length();
        if (text.startsWith("{") && prefix.lastIndexOf('{') >= 0) {
            start = prefix.lastIndexOf('{');
        } else {
            while (start > 0 && Character.isJavaIdentifierPart(prefix.charAt(start - 1))) {
                start--;
            }
        }
        int caret = code.caret();
        code.setSelection(caret - (prefix.length() - start), caret);
        insertAtCaret(text);
    }

    /** Editorfläche, für Tests. */
    SmartCodeTextArea code() {
        return code;
    }

    /** Zeichenpalette, für Tests. */
    GlyphPickerPopup picker() {
        return picker;
    }
}
