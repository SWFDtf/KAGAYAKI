package io.github.swfdtf.androidprobe;

import android.util.Log;

import de.swfdtf.graphics.Transition;
import de.swfdtf.graphics.TransitionManager;
import de.swfdtf.math.Easing;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Zeitverlauf der {@code with}-Uebergaenge mit dem (headless genutzten) {@link TransitionManager} der Engine. */
public final class Fades {

    private final TransitionManager manager = new TransitionManager();
    private final Map<String, Integer> modes;
    private int id;

    /**
     * @param modeLines Zeilen {@code ART MODUS} aus dem Export
     */
    public Fades(List<String> modeLines) {
        modes = modeLines.stream().map(line -> line.split(" "))
                .collect(Collectors.toMap(p -> p[0], p -> Integer.parseInt(p[1])));
    }

    /**
     * Wie am Desktop: unbekannte Ausdruecke (etwa {@code vpunch}) werden gemeldet und uebergangen.
     *
     * @param expression {@code with}-Ausdruck oder {@code null}
     */
    public void start(String expression) {
        // vpunch/hpunch sind kein Ueberblenden: die Engine setzt dafuer selbst das Bildschirmwackeln.
        if (expression == null || expression.isBlank() || expression.trim().matches("(?i)[vh]punch")) {
            return;
        }
        try {
            manager.startTransition(Transition.parse(expression));
        } catch (IllegalArgumentException e) {
            Log.w("Probe", "Uebergang ignoriert: " + expression);
            return;
        }
        if (manager.isActive()) {
            id++;
            Log.i("Probe", "FADE " + expression);
        }
    }

    /**
     * @param dt Sekunden
     */
    public void update(double dt) {
        manager.update(dt);
    }

    /** Beendet den laufenden Uebergang. */
    public void cancel() {
        manager.cancel();
    }

    /** {@return der Stand fuer die Darstellung oder {@code null}, solange keiner begonnen wurde} */
    public Game.Fade state() {
        if (id == 0) {
            return null;
        }
        Transition t = manager.getCurrentEffectiveTransition();
        if (t == null || t.getKind() == Transition.Kind.NONE) {
            return new Game.Fade(id, false, 0, 1f, new float[4], 0f, false, 1, 0.5f, 0.5f, 0f, null);
        }
        float progress = manager.getActiveStepProgress();
        if (t.getKind() == Transition.Kind.EASE || t.getKind() == Transition.Kind.MOVE) {
            progress = Easing.evaluate(t.getEaseType(), progress);
        }
        return new Game.Fade(id, true, modes.getOrDefault(t.getKind().name(), 1), progress, t.getFadeColorRgba(),
                t.getRampLength(), t.isReverseMask(), t.getSliceCount(), t.getFocusX(), t.getFocusY(),
                t.getCurveBias(), t.getMaskImagePath());
    }
}
