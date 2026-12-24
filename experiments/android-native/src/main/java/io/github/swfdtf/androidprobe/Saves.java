package io.github.swfdtf.androidprobe;

import android.util.Log;

import de.swfdtf.state.SaveSlotData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Spielstaende der Engine plus je Platz eine Begleitdatei {@code <platz>.audio}: der Stand der Engine kennt die
 * laufenden Kanaele nicht.
 */
public final class Saves {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());

    private final ScriptDriver driver;
    private final AndroidAudio audio;
    private final Path dir;

    /**
     * @param driver laufende Sitzung
     * @param audio  Tonausgabe
     * @param dir    Speicherverzeichnis der Sitzung
     */
    public Saves(ScriptDriver driver, AndroidAudio audio, Path dir) {
        this.driver = driver;
        this.audio = audio;
        this.dir = dir;
    }

    /**
     * @param slot Platz
     * @throws IOException wenn das Schreiben scheitert
     */
    public void save(String slot) throws IOException {
        // Zuerst weg damit: nie den Ton eines aelteren Stands zu einem neuen Stand legen.
        Files.deleteIfExists(sidecar(slot));
        driver.session().saveToSlot(slot, null, 0, 0, null);
        Files.write(sidecar(slot), audio.save());
        Log.i("Probe", "SAVED " + slot + " " + driver.line().replace('\n', ' '));
    }

    /**
     * @param slot Platz
     * @throws IOException wenn der Stand fehlt oder unlesbar ist; der Ton bleibt dann unveraendert
     */
    public void load(String slot) throws IOException {
        driver.session().loadFromSlot(slot);
        if (Files.exists(sidecar(slot))) {
            audio.restore(Files.readAllBytes(sidecar(slot)));
        }
        Log.i("Probe", "LOADED " + slot + " " + driver.line().replace('\n', ' '));
    }

    /**
     * @param slot Platz
     * @return Zeitpunkt und Textanfang oder {@code null}, wenn der Platz leer ist
     */
    public String label(String slot) {
        try {
            return driver.session().getSaveManager().readSlotMetadata(slot).map(Saves::describe).orElse(null);
        } catch (IOException | RuntimeException e) {
            Log.w("Probe", "Spielstand unlesbar: " + slot, e);
            return null;
        }
    }

    private static String describe(SaveSlotData.SaveMetadata metadata) {
        String preview = metadata.dialoguePreview().replaceAll("\\{[^}]*\\}", "").replace('\n', ' ');
        return TIME.format(metadata.savedAt()) + "  " + (preview.length() > 40 ? preview.substring(0, 40) : preview);
    }

    private Path sidecar(String slot) {
        return dir.resolve(slot + ".audio");
    }
}
