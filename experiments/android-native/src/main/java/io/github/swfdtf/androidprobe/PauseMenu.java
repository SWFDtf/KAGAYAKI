package io.github.swfdtf.androidprobe;

import android.graphics.Color;
import android.util.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Legt Speichern, Laden, Neustart und Beenden ueber das laufende Skript; solange steht das Spiel. */
public final class PauseMenu implements Game {

    private static final int RESUME = 0;
    private static final int SAVE = 1;
    private static final int LOAD = 2;
    private static final int RESTART = 3;
    private static final int QUIT = 4;

    /**
     * Ein laufendes Skript.
     *
     * @param game   Darstellungsseite
     * @param driver Sitzung zum Speichern und Laden
     */
    public record Run(ScriptGame game, ScriptDriver driver) {
    }

    private final Supplier<Run> restart;
    private final AndroidAudio audio;
    private final Runnable quit;
    private Run run;
    private boolean open;
    private String message = "";

    /**
     * @param game    laufendes Spiel
     * @param driver  seine Sitzung
     * @param restart startet das Skript neu
     * @param audio   Tonausgabe, pausiert im Menue
     * @param quit    beendet die App
     */
    public PauseMenu(ScriptGame game, ScriptDriver driver, Supplier<Run> restart, AndroidAudio audio,
                     Runnable quit) {
        run = new Run(game, driver);
        this.restart = restart;
        this.audio = audio;
        this.quit = quit;
    }

    @Override
    public void update(double dt) {
        audio.update(dt);
        if (!open) {
            run.game().update(dt);
        }
    }

    @Override
    public void advance() {
        if (!open) {
            run.game().advance();
        }
    }

    @Override
    public void submit(String text) {
        if (!open) {
            run.game().submit(text);
        }
    }

    @Override
    public void toggleMenu() {
        open = !open;
        message = "Pause";
        audio.setMenu(open);
        Log.i("Probe", "PAUSE " + open);
    }

    @Override
    public void choose(int index) {
        if (!open) {
            run.game().choose(index);
            return;
        }
        try {
            switch (index) {
                case SAVE -> {
                    run.driver().session().quickSave();
                    message = "Gespeichert.";
                    Log.i("Probe", "SAVED " + run.driver().line().replace('\n', ' '));
                }
                case LOAD -> {
                    run.driver().session().quickLoad();
                    Log.i("Probe", "LOADED " + run.driver().line().replace('\n', ' '));
                    toggleMenu();
                }
                case RESTART -> {
                    toggleMenu();
                    run = restart.get();
                }
                case QUIT -> quit.run();
                default -> toggleMenu();
            }
        } catch (IOException | RuntimeException e) {
            // Haeufigster Fall: Laden ohne Spielstand.
            Log.w("Probe", "Pausenmenue", e);
            message = (index == LOAD ? "Laden" : "Speichern") + " fehlgeschlagen: " + e.getMessage();
        }
    }

    @Override
    public View view() {
        View view = run.game().view();
        if (!open) {
            return new View(view.background(), view.sprites(), view.speaker(), view.color(), view.text(), view.nvl(),
                    view.options(), view.input(), true);
        }
        List<Option> options = new ArrayList<>();
        options.add(new Option(RESUME, "Weiter", true));
        options.add(new Option(SAVE, "Speichern", true));
        options.add(new Option(LOAD, "Laden", true));
        options.add(new Option(RESTART, "Neustart", true));
        options.add(new Option(QUIT, "Beenden", true));
        return new View(view.background(), view.sprites(), null, Color.WHITE, message, false, options, null, true);
    }
}
