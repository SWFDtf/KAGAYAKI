package de.swfdtf.platform;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Kindprozess für die Abbruchtests der Notsicherung ({@code #5476}). Wird nur von {@link EmergencySaveKillTest}
 * gestartet: spielt einen Dialogfortschritt vor, löst {@link EmergencySaveHook#onBackground()} aus und meldet das
 * Ergebnis auf stdout. Das Spiel läuft danach weiter, bis der Elternprozess den Prozess hart beendet.
 *
 * <p>Argumente: {@code <savesDir> <stagingDir> once|loop}. Im Modus {@code once} wird genau einmal bei Zeile 500
 * gesichert, im Modus {@code loop} bei jedem Schritt.</p>
 */
public final class EmergencySaveChild {

    /** Dialogzeile, an der der Hintergrundwechsel im Modus {@code once} erfolgt. */
    static final int BACKGROUND_LINE = 500;

    private EmergencySaveChild() {
    }

    /**
     * Startpunkt des Kindprozesses.
     *
     * @param args {@code <savesDir> <stagingDir> once|loop}
     * @throws Exception bei Ein-/Ausgabefehlern
     */
    public static void main(String[] args) throws Exception {
        Path savesDir = Path.of(args[0]);
        Path staging = Files.createDirectories(Path.of(args[1]));
        boolean loop = "loop".equals(args[2]);
        SaveManager stage = new SaveManager(staging);
        int[] line = {0};
        EmergencySaveHook.Encoder encoder = () -> {
            stage.quickSave(snapshot(line[0]));
            return Files.readAllBytes(staging.resolve(SaveManager.QUICK_SAVE_SLOT + SaveManager.SAVE_EXTENSION));
        };
        EmergencySaveHook hook = new EmergencySaveHook(
                savesDir.resolve(SaveManager.QUICK_SAVE_SLOT + SaveManager.SAVE_EXTENSION),
                encoder, Duration.ofSeconds(5), MonotonicClock.system());
        if (loop) {
            while (true) {
                line[0]++;
                report(hook.onBackground(), line[0]);
            }
        }
        while (line[0] < BACKGROUND_LINE) {
            line[0]++;
        }
        report(hook.onBackground(), line[0]);
        while (true) {
            line[0]++;
            Thread.sleep(1);
        }
    }

    private static void report(EmergencySaveHook.Result result, int position) {
        System.out.println("SAVED " + position + " " + result.outcome());
        System.out.flush();
    }

    private static SaveSlotData snapshot(int position) {
        SaveSlotData.SavedScriptPosition script = new SaveSlotData.SavedScriptPosition(
                "chapter_one", position, List.of(), "RUNNING", "", "", "", false, List.of(), null, null);
        return new SaveSlotData(null, Map.of("affinity", position), script, List.of());
    }
}
