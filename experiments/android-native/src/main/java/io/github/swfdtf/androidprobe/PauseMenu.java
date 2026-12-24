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
    private static final int SLOT = 10;
    private static final int NEXT = 20;
    private static final int BACK = 21;
    private static final int PER_PAGE = 4;
    private static final int PAGES = 3;

    private enum Screen { MAIN, SAVE, LOAD }

    /**
     * Ein laufendes Skript.
     *
     * @param game  Darstellungsseite
     * @param saves Spielstaende seiner Sitzung
     */
    public record Run(ScriptGame game, Saves saves) {
    }

    private final Supplier<Run> restart;
    private final AndroidAudio audio;
    private final Runnable quit;
    private Run run;
    private boolean open;
    private Screen screen = Screen.MAIN;
    private int page;
    private String message = "";
    private List<Option> options = List.of();

    /**
     * @param first   laufendes Spiel
     * @param restart startet das Skript neu
     * @param audio   Tonausgabe, pausiert im Menue
     * @param quit    beendet die App
     */
    public PauseMenu(Run first, Supplier<Run> restart, AndroidAudio audio, Runnable quit) {
        run = first;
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
    public Fade fade() {
        return run.game().fade();
    }

    @Override
    public void cancelFade() {
        run.game().cancelFade();
    }

    @Override
    public float[] shake() {
        return run.game().shake();
    }

    @Override
    public float stageWidth() {
        return run.game().stageWidth();
    }

    @Override
    public float stageHeight() {
        return run.game().stageHeight();
    }

    /** Menueknopf oder Zurueck: aus den Speicherplaetzen eine Ebene hoch, sonst auf und zu. */
    @Override
    public void toggleMenu() {
        if (open && screen != Screen.MAIN) {
            show(Screen.MAIN, "Pause");
            return;
        }
        open = !open;
        show(Screen.MAIN, "Pause");
        audio.setMenu(open);
        Log.i("Probe", "PAUSE " + open);
    }

    @Override
    public void choose(int index) {
        if (!open) {
            run.game().choose(index);
        } else if (screen != Screen.MAIN) {
            slot(index);
        } else {
            switch (index) {
                case SAVE -> show(Screen.SAVE, "Speichern");
                case LOAD -> show(Screen.LOAD, "Laden");
                case RESTART -> {
                    toggleMenu();
                    run = restart.get();
                }
                case QUIT -> quit.run();
                default -> toggleMenu();
            }
        }
    }

    private void slot(int index) {
        if (index == BACK) {
            show(Screen.MAIN, "Pause");
            return;
        }
        if (index == NEXT) {
            page = (page + 1) % PAGES;
            show(screen, message);
            return;
        }
        String slot = "slot_" + (page * PER_PAGE + index - SLOT + 1);
        boolean loading = screen == Screen.LOAD;
        try {
            if (loading) {
                run.saves().load(slot);
                run.game().cancelFade();
                toggleBack();
            } else {
                run.saves().save(slot);
                show(Screen.SAVE, "Gespeichert.");
            }
        } catch (IOException | RuntimeException e) {
            Log.w("Probe", "Pausenmenue", e);
            show(screen, (loading ? "Laden" : "Speichern") + " fehlgeschlagen: " + e.getMessage());
        }
    }

    private void toggleBack() {
        screen = Screen.MAIN;
        toggleMenu();
    }

    /** Die Zeilen entstehen nur bei Seitenwechseln, nicht in jedem Bild (sie lesen Dateien). */
    private void show(Screen next, String text) {
        screen = next;
        message = text;
        List<Option> rows = new ArrayList<>();
        if (screen == Screen.MAIN) {
            page = 0;
            rows.add(new Option(RESUME, "Weiter", true));
            rows.add(new Option(SAVE, "Speichern", true));
            rows.add(new Option(LOAD, "Laden", true));
            rows.add(new Option(RESTART, "Neustart", true));
            rows.add(new Option(QUIT, "Beenden", true));
        } else {
            for (int i = 0; i < PER_PAGE; i++) {
                int number = page * PER_PAGE + i + 1;
                String label = run.saves().label("slot_" + number);
                rows.add(new Option(SLOT + i, number + ": " + (label == null ? "leer" : label),
                        screen == Screen.SAVE || label != null));
            }
            rows.add(new Option(NEXT, "Seite " + (page + 1) + "/" + PAGES + " \u25b6", true));
            rows.add(new Option(BACK, "Zur\u00fcck", true));
        }
        options = List.copyOf(rows);
    }

    @Override
    public View view() {
        View view = run.game().view();
        if (!open) {
            return new View(view.background(), view.sprites(), view.speaker(), view.color(), view.text(), view.nvl(),
                    view.options(), view.input(), true);
        }
        return new View(view.background(), view.sprites(), null, Color.WHITE, message, false, options, null, true);
    }
}
