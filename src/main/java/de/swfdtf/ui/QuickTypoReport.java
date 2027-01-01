package de.swfdtf.ui;

import com.google.gson.JsonObject;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.SaveManager;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Tippfehler zur aktuellen Zeile melden ({@code #2772}), mit Umschalt+F10: Eintrag mit Zeilen-ID, Sprache,
 * Vorschlag und Bildschirmfoto in {@code typos.jsonl} im Speicherordner. Es wird nichts verschickt.
 */
public final class QuickTypoReport extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "typo_report";

    /** Name der Warteschlangendatei. */
    public static final String QUEUE = "typos.jsonl";

    private final ScreenManager screens;
    private final Path directory;
    private final TextInput suggestion = new TextInput("", null);
    private final TextWidget shown = UiMediaSupport.createMutedText("", 20.0f);
    private Map<String, String> entry = Map.of();
    private byte[] screenshot = new byte[0];

    /**
     * Erzeugt das Feld.
     *
     * @param screens Screen-Stapel
     * @param directory Ordner der Warteschlange
     */
    public QuickTypoReport(ScreenManager screens, Path directory) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.directory = Objects.requireNonNull(directory, "directory");
        suggestion.setMaxLength(1000);
        suggestion.setPlaceholder("Wie muss es heißen?");
        suggestion.setOnSubmit(ignored -> submit());
        Fixed root = new Fixed();
        root.addChildAt(shown, 360.0f, 60.0f, 1200.0f, 60.0f);
        root.addChildAt(suggestion, 360.0f, 130.0f, 900.0f, 48.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Melden", 140.0f, 48.0f, this::submit),
                1280.0f, 130.0f, 140.0f, 48.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Abbrechen", 140.0f, 48.0f,
                () -> screens.hideScreen(SCREEN_NAME)), 1430.0f, 130.0f, 140.0f, 48.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    /**
     * Öffnet das Feld mit dem Stand im Moment des Aufrufs.
     *
     * @param lineId Zeilen-ID
     * @param language Spielsprache
     * @param text angezeigte Zeile
     * @param png Bildschirmfoto als PNG, leer wenn keines vorliegt
     */
    public void open(String lineId, String language, String text, byte[] png) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("lineId", Objects.requireNonNull(lineId, "lineId"));
        values.put("language", Objects.requireNonNull(language, "language"));
        values.put("text", Objects.requireNonNull(text, "text"));
        entry = values;
        screenshot = png.clone();
        suggestion.setText(text);
        shown.setText(text.replace("{", "{{").replace("[", "[["));
        screens.showScreen(this);
    }

    /** Eingabefeld.
     * @return Feld mit dem Vorschlag */
    public TextInput suggestion() {
        return suggestion;
    }

    /**
     * Hängt den Eintrag an die Warteschlange an und schließt das Feld.
     *
     * @return Warteschlangendatei
     * @throws UncheckedIOException wenn sie nicht geschrieben werden kann
     */
    public Path submit() {
        try {
            Files.createDirectories(directory);
            // JsonObject statt Gson-Reflexion: die fehlt im Web-Build.
            JsonObject values = new JsonObject();
            entry.forEach(values::addProperty);
            values.addProperty("suggestion", suggestion.getText());
            if (screenshot.length > 0) {
                int number = 1;
                while (Files.exists(directory.resolve("typo_" + number + ".png"))) {
                    number++;
                }
                Files.write(directory.resolve("typo_" + number + ".png"), screenshot);
                values.addProperty("screenshot", "typo_" + number + ".png");
            }
            Path queue = directory.resolve(QUEUE);
            Files.writeString(queue, values + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            screens.hideScreen(SCREEN_NAME);
            return queue;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static byte[] png(int width, int height, byte[] rgba) throws IOException {
        byte[] opaque = rgba.clone();
        for (int i = 3; i < opaque.length; i += 4) {
            opaque[i] = (byte) 255;
        }
        return SaveManager.encodeRgbaToPng(width, height, opaque);
    }
}
