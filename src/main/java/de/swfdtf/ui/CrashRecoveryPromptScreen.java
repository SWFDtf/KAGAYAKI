package de.swfdtf.ui;

import de.swfdtf.core.EngineVersion;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.liveops.InstalledMod;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Wiederherstellung nach einem Absturz ({@code #1985}): Grafik zurücksetzen, Mods abschalten, Diagnose exportieren.
 * Der Screen zeichnet sich selbst mit der eingebauten Bitmap-Schrift und festen Farben; Schriften, Theme und Bilder des
 * Projekts braucht er nicht. Die Laufmarke {@value #MARKER} im Speicherordner erkennt den Absturz.
 */
public final class CrashRecoveryPromptScreen extends Screen implements AutoCloseable {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "crash_recovery";

    /** Datei, die während eines Laufs existiert. */
    public static final String MARKER = "session.running";

    private final FontManager builtin = new FontManager();
    private final Path savesDir;
    private final PreferencesState prefs;
    private final ModLibrary mods;
    private final ScreenManager screens;
    private final String previous;
    private String status = "Beim letzten Start wurde das Spiel unerwartet beendet.";

    /**
     * Erzeugt den Screen.
     *
     * @param savesDir Speicherordner
     * @param prefs    Einstellungen
     * @param mods     installierte Mods
     * @param screens  Screen-Stapel
     * @param previous Inhalt der alten Laufmarke
     */
    public CrashRecoveryPromptScreen(Path savesDir, PreferencesState prefs, ModLibrary mods, ScreenManager screens,
                                     String previous) {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR + 5, true);
        this.savesDir = Objects.requireNonNull(savesDir, "savesDir");
        this.prefs = Objects.requireNonNull(prefs, "prefs");
        this.mods = Objects.requireNonNull(mods, "mods");
        this.screens = Objects.requireNonNull(screens, "screens");
        this.previous = Objects.requireNonNull(previous, "previous");
        keepUnscaled();
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::proceed);
        Fixed root = new Fixed();
        root.addChildAt(new Panel(), 0.0f, 0.0f, 1920.0f, 1080.0f);
        button(root, "crash-reset-graphics", "Grafik zurücksetzen", 420.0f, this::resetGraphics);
        button(root, "crash-disable-mods", "Mods abschalten", 510.0f, this::disableMods);
        button(root, "crash-export", "Diagnose exportieren", 600.0f, this::exportDiagnostics);
        button(root, "crash-continue", "Weiter zum Spiel", 690.0f, this::proceed);
        setRoot(root);
        setVisible(false);
    }

    /**
     * Legt die Laufmarke an.
     *
     * @param savesDir Speicherordner
     * @return Inhalt der Marke des letzten Laufs oder {@code null}, wenn er sauber endete
     * @throws IOException bei Schreibfehlern
     */
    public static String markRunning(Path savesDir) throws IOException {
        Path marker = savesDir.resolve(MARKER);
        String previous = Files.isRegularFile(marker) ? Files.readString(marker, StandardCharsets.UTF_8) : null;
        Files.createDirectories(savesDir);
        Files.writeString(marker, "", StandardCharsets.UTF_8);
        return previous;
    }

    /**
     * Hält den Fehler eines abstürzenden Laufs in der Marke fest.
     *
     * @param savesDir Speicherordner
     * @param error    Fehler
     */
    public static void markCrashed(Path savesDir, Throwable error) {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        try {
            Files.writeString(savesDir.resolve(MARKER), trace.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            error.addSuppressed(e);
        }
    }

    /**
     * Entfernt die Marke nach sauberem Ende.
     *
     * @param savesDir Speicherordner
     * @throws IOException bei Löschfehlern
     */
    public static void markStopped(Path savesDir) throws IOException {
        Files.deleteIfExists(savesDir.resolve(MARKER));
    }

    /** Setzt die Grafik-Einstellungen auf die Vorgaben und speichert sie. */
    public void resetGraphics() {
        prefs.setFullscreen(false);
        prefs.setRenderMode("2D");
        prefs.setUiScale(1.0f);
        prefs.setUiTextScale(1.0f);
        prefs.setColorVision("none");
        prefs.setWireframeSkin(false);
        prefs.setHighContrastDyslexiaFont(false);
        prefs.setDeviceProfile("auto");
        try {
            prefs.save(savesDir);
            status = "Grafik-Einstellungen zurückgesetzt.";
        } catch (IOException e) {
            status = "Speichern fehlgeschlagen: " + e.getMessage();
        }
    }

    /** Schaltet alle Mods ab. */
    public void disableMods() {
        try {
            for (InstalledMod mod : mods.installed()) {
                mods.setEnabled(mod.manifest().id(), false);
            }
            status = "Alle Mods sind abgeschaltet.";
        } catch (IOException e) {
            status = "Abschalten fehlgeschlagen: " + e.getMessage();
        }
    }

    /**
     * Schreibt das Diagnose-Bundle.
     *
     * @return ZIP-Datei
     */
    public Path exportDiagnostics() {
        Path file = savesDir.resolve("diagnose.zip");
        try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
            entry(zip, "system.txt", "engine " + EngineVersion.VERSION + "\njava " + System.getProperty("java.version")
                    + "\nos " + System.getProperty("os.name") + " " + System.getProperty("os.arch") + "\n");
            entry(zip, "crash.txt", previous.isEmpty() ? "Kein Fehlertext (Prozess beendet)\n" : previous);
            StringBuilder list = new StringBuilder();
            for (InstalledMod mod : mods.installed()) {
                list.append(mod.manifest().id()).append(' ').append(mod.manifest().version())
                        .append(mod.enabled() ? " an\n" : " aus\n");
            }
            entry(zip, "mods.txt", list.toString());
            Path stored = savesDir.resolve("preferences.json");
            if (Files.isRegularFile(stored)) {
                entry(zip, "preferences.json", Files.readString(stored, StandardCharsets.UTF_8));
            }
            status = "Gespeichert: " + file.getFileName();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return file;
    }

    /**
     * Meldung der letzten Aktion.
     *
     * @return Meldung
     */
    public String status() {
        return status;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                       double elapsedSeconds) {
        super.render(pipeline, builtin, textureManager, elapsedSeconds);
    }

    @Override
    public void close() {
        builtin.close();
    }

    private void proceed() {
        screens.hideScreenImmediate(SCREEN_NAME);
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static void button(Fixed root, String id, String label, float y, Runnable action) {
        Plain button = new Plain(label, action);
        button.setId(id);
        button.setFocusable(true);
        root.addChildAt(button, 660.0f, y, 600.0f, 70.0f);
    }

    // Überschrift und Meldung.
    private final class Panel extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            OverlayPaint.fill(pipeline, getBounds(), "#101418", 1.0f);
            OverlayPaint.fill(pipeline, new Rect2f(560.0f, 200.0f, 800.0f, 620.0f), "#1f2630", 1.0f);
            OverlayPaint.label(pipeline, fonts, textures, "Wiederherstellung", 660.0f, 250.0f, 40.0f);
            OverlayPaint.label(pipeline, fonts, textures, status, 660.0f, 340.0f, 20.0f);
        }
    }

    // Knopf ohne Theme.
    private static final class Plain extends UiNode {
        private final String label;
        private final Runnable action;

        Plain(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }

        @Override
        protected boolean isInteractive() {
            return true;
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button == 0) {
                action.run();
            }
            return true;
        }

        @Override
        protected boolean onKeyPressed(int key, int mods) {
            if (isFocused() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
                action.run();
                return true;
            }
            return false;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            Rect2f b = getBounds();
            OverlayPaint.fill(pipeline, b, isFocused() || isHovered() ? "#3b82f6" : "#374151", 1.0f);
            OverlayPaint.label(pipeline, fonts, textures, label, b.x() + 24.0f, b.y() + 22.0f, 24.0f);
        }
    }
}
